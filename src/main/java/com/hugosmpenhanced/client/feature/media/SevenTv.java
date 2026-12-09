package com.hugosmpenhanced.client.feature.media;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.net.URI;
import java.awt.AlphaComposite;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ExecutorService;
import java.util.regex.Pattern;
import javax.imageio.ImageIO;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.hugosmpenhanced.client.HugoSmpEnhancedClient;
import com.hugosmpenhanced.client.config.ModConfigManager;
import com.hugosmpenhanced.client.feature.streamer.TwitchChat;
import com.hugosmpenhanced.client.util.ServerCheck;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ActiveTextCollector;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.TextAlignment;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Util;

/** 7TV/Twitch emotes, decoded off-thread and rendered from bounded animation atlases. */
public final class SevenTv {
	private static final int MAX_TEXTURES = 128;
	private static final long MAX_TEXTURE_BYTES = 64L * 1024 * 1024;
	private static final Pattern TOKEN = Pattern.compile("\\S+");
	private static final ExecutorService IO = Executors.newFixedThreadPool(2, runnable -> {
		Thread thread = new Thread(runnable, "HSE media"); thread.setDaemon(true); return thread;
	});
	private static Map<String, Emote> emotes = Map.of();
	private static final LinkedHashMap<String, Emote> twitchEmotes = new LinkedHashMap<>();
	private static final LinkedHashMap<String, Picture> textures = new LinkedHashMap<>(16, 0.75f, true);
	private static final Set<String> pending = ConcurrentHashMap.newKeySet();
	private static final Map<String, Long> failedUntil = new HashMap<>();
	private static boolean loading;
	private static int generation;
	private static int textureGeneration;
	private static long textureBytes;
	private static Boolean animationMode;
	private static String status = "Noch nicht geladen";
	private static String loadedKey;
	private record Emote(String id, String animatedUrl, String staticUrl) { }
	private record Atlas(byte[] png, int width, int height, int frameWidth, int frameHeight, int columns,
		EmoteAnimation.Timing timing) { }
	private record Picture(Identifier texture, int width, int height, int atlasWidth, int atlasHeight,
		int columns, EmoteAnimation.Timing timing, long startedAt) {
		long bytes() { return (long) atlasWidth * atlasHeight * 4; }
		int frame() { return timing.frameIndexAt(Math.max(0, Util.getMillis() - startedAt)); }
	}
	private record Sample(int codepoint, Style style) { }
	private record Span(int start, int end, Emote emote, Picture picture) { }
	private SevenTv() { }
	public static String status() { return status; }
	/** Native Twitch IDs come only from received IRC metadata, never from guessed user URLs. Client thread only. */
	public static void observeTwitchEmotes(Map<String, String> received) {
		for (var entry : received.entrySet()) {
			String name = entry.getKey(), id = entry.getValue();
			if (name == null || id == null || name.isBlank() || name.length() > 100 || !id.matches("[A-Za-z0-9_-]{1,128}")) continue;
			String cacheKey = "twitch_" + java.util.UUID.nameUUIDFromBytes(id.getBytes(java.nio.charset.StandardCharsets.UTF_8)).toString().replace("-", "");
			String base = "https://static-cdn.jtvnw.net/emoticons/v2/" + id;
			twitchEmotes.put(name, new Emote(cacheKey, base + "/default/light/1.0", base + "/static/light/1.0"));
			while (twitchEmotes.size() > 512) twitchEmotes.remove(twitchEmotes.keySet().iterator().next());
		}
	}
	public static void clearTwitchEmotes() { twitchEmotes.clear(); }
	public static void tick() {
		if (!ServerCheck.isHugoSmp() || !ModConfigManager.CONFIG.media.chatEmotes) return;
		boolean animated = ModConfigManager.CONFIG.media.animateEmotes;
		if (animationMode != null && animationMode != animated) releaseTextures();
		animationMode = animated;
		String key = key();
		if (!key.equals(loadedKey) && !loading) reload();
	}
	private static String key() {
		return TwitchChat.normalize(ModConfigManager.CONFIG.media.twitchChannel) + "/" + ModConfigManager.CONFIG.media.emoteSetId.strip();
	}
	public static void reload() {
		if (loading) return;
		loadedKey = key();
		String channel = TwitchChat.normalize(ModConfigManager.CONFIG.media.twitchChannel);
		String explicit = ModConfigManager.CONFIG.media.emoteSetId.strip();
		loading = true; status = "Lade 7TV …";
		int gen = ++generation;
		CompletableFuture.supplyAsync(() -> {
			Map<String, Emote> result = new LinkedHashMap<>();
			String note = "";
			try {
				parseSet(JsonParser.parseString(MediaHttp.text("https://7tv.io/v3/emote-sets/global", null)).getAsJsonObject(), result);
				if (!explicit.isEmpty() || !channel.isEmpty()) {
					try {
						String id = explicit.isEmpty() ? findSet(channel) : explicit;
						if (!id.matches("[a-zA-Z0-9]{20,32}")) throw new IllegalArgumentException("Kein 7TV-Set für diesen Kanal");
						parseSet(JsonParser.parseString(MediaHttp.text("https://7tv.io/v3/emote-sets/" + id, null)).getAsJsonObject(), result);
					} catch (Exception e) { note = " · Kanal/Set nicht verfügbar"; }
				}
				return new Loaded(Map.copyOf(result), result.size() + " Emotes · Animationen verfügbar" + note);
			} catch (Exception e) {
				HugoSmpEnhancedClient.LOGGER.warn("7TV lookup failed: {}", e.toString());
				return new Loaded(Map.of(), "7TV-Laden fehlgeschlagen; Verbindung prüfen");
			}
		}, IO).thenAccept(loaded -> Minecraft.getInstance().execute(() -> {
			if (gen != generation) return;
			loading = false; emotes = loaded.emotes(); status = loaded.status();
			releaseTextures();
		}));
	}
	private record Loaded(Map<String, Emote> emotes, String status) { }
	private static String findSet(String channel) throws Exception {
		JsonObject variables = new JsonObject(); variables.addProperty("query", channel);
		JsonObject body = new JsonObject(); body.add("variables", variables);
		body.addProperty("query", "query($query: String!) { users(query: $query, limit: 100) { connections { platform username emote_set_id } } }");
		JsonObject json = JsonParser.parseString(MediaHttp.text("https://7tv.io/v3/gql", body.toString())).getAsJsonObject();
		for (var user : json.getAsJsonObject("data").getAsJsonArray("users")) {
			for (var element : user.getAsJsonObject().getAsJsonArray("connections")) {
				JsonObject c = element.getAsJsonObject();
				if ("TWITCH".equals(c.get("platform").getAsString()) && channel.equalsIgnoreCase(c.get("username").getAsString())
					&& c.has("emote_set_id") && !c.get("emote_set_id").isJsonNull()) return c.get("emote_set_id").getAsString();
			}
		}
		return "";
	}
	private static void parseSet(JsonObject set, Map<String, Emote> target) {
		if (!set.has("emotes")) return;
		for (var element : set.getAsJsonArray("emotes")) {
			if (target.size() >= 4000) break;
			try {
				JsonObject item = element.getAsJsonObject(), data = item.getAsJsonObject("data"), host = data.getAsJsonObject("host");
				String name = item.get("name").getAsString(), id = data.get("id").getAsString();
				if (name.isBlank() || name.length() > 100 || !id.matches("[a-zA-Z0-9]{20,32}")) continue;
				for (var entry : host.getAsJsonArray("files")) {
					JsonObject file = entry.getAsJsonObject();
					if (!"1x.webp".equals(file.get("name").getAsString())) continue;
					String filename = file.has("static_name") && !file.get("static_name").isJsonNull()
						? file.get("static_name").getAsString() : "1x.webp";
					if (!filename.matches("1x(?:_static)?\\.webp")) continue;
					String base = "https://cdn.7tv.app/emote/" + id + "/";
					target.put(name, new Emote(id, base + "1x.webp", base + filename));
					break;
				}
			} catch (RuntimeException ignored) { /* One malformed emote must not discard the whole set. */ }
		}
	}
	private static Picture picture(Emote emote) {
		Picture ready = textures.get(emote.id());
		if (ready != null) return ready;
		if (pending.size() >= 16 || failedUntil.getOrDefault(emote.id(), 0L) > System.currentTimeMillis() || !pending.add(emote.id())) return null;
		int gen = textureGeneration;
		boolean animate = ModConfigManager.CONFIG.media.animateEmotes;
		CompletableFuture.supplyAsync(() -> {
			try {
				String source = animate ? emote.animatedUrl() : emote.staticUrl();
				EmoteAnimation animation;
				try {
					animation = EmoteAnimationDecoder.decode(MediaHttp.request(URI.create(source), null, 2_000_000));
				} catch (Exception failure) {
					if (!animate || source.equals(emote.staticUrl())) throw failure;
					// Keep the emote usable if a CDN has no animated variant or the file is unsupported.
					animation = EmoteAnimationDecoder.decode(MediaHttp.request(URI.create(emote.staticUrl()), null, 512_000));
				}
				return atlas(animation, animate);
			} catch (Exception e) { throw new java.util.concurrent.CompletionException(e); }
		}, IO).whenComplete((atlas, error) -> Minecraft.getInstance().execute(() -> {
			pending.remove(emote.id());
			if (gen != textureGeneration) return;
			if (error != null) {
				failedUntil.put(emote.id(), System.currentTimeMillis() + 60_000);
				status = "Ein Emote konnte nicht geladen werden; Text bleibt sichtbar";
				HugoSmpEnhancedClient.LOGGER.debug("7TV emote failed: {}", error.toString());
				return;
			}
			try {
				upload(emote.id(), atlas);
			} catch (Exception e) {
				failedUntil.put(emote.id(), System.currentTimeMillis() + 60_000);
				HugoSmpEnhancedClient.LOGGER.warn("Could not upload chat emote {}", emote.id(), e);
			}
		}));
		return null;
	}
	private static void upload(String id, Atlas atlas) throws java.io.IOException {
		NativeImage image = NativeImage.read(new ByteArrayInputStream(atlas.png()));
		Identifier texture = Identifier.fromNamespaceAndPath(HugoSmpEnhancedClient.MOD_ID, "emotes/" + id.toLowerCase(java.util.Locale.ROOT));
		try {
			Minecraft.getInstance().getTextureManager().register(texture, new DynamicTexture(() -> "Chat emote atlas", image));
		} catch (RuntimeException failure) { image.close(); throw failure; }
		Picture picture = new Picture(texture, atlas.frameWidth(), atlas.frameHeight(), atlas.width(), atlas.height(),
			atlas.columns(), atlas.timing(), Util.getMillis());
		Picture previous = textures.put(id, picture);
		if (previous != null) textureBytes -= previous.bytes();
		textureBytes += picture.bytes();
		while (textures.size() > MAX_TEXTURES || textureBytes > MAX_TEXTURE_BYTES) {
			var first = textures.entrySet().iterator();
			var old = first.next(); first.remove();
			textureBytes -= old.getValue().bytes();
			Minecraft.getInstance().getTextureManager().release(old.getValue().texture());
		}
	}
	private static Atlas atlas(EmoteAnimation animation, boolean animate) throws java.io.IOException {
		int frames = animate ? animation.frames().size() : 1;
		int columns = Math.min(frames, Math.max(1, 2048 / animation.width()));
		int rows = (frames + columns - 1) / columns;
		BufferedImage image = new BufferedImage(columns * animation.width(), rows * animation.height(), BufferedImage.TYPE_INT_ARGB);
		var graphics = image.createGraphics();
		try {
			graphics.setComposite(AlphaComposite.Src);
			for (int i = 0; i < frames; i++) graphics.drawImage(animation.frames().get(i).image(),
				i % columns * animation.width(), i / columns * animation.height(), null);
		} finally { graphics.dispose(); }
		ByteArrayOutputStream png = new ByteArrayOutputStream();
		if (!ImageIO.write(image, "PNG", png)) throw new java.io.IOException("PNG-Encoder nicht verfügbar");
		var timing = animate ? animation.timing() : new EmoteAnimation.Timing(new int[] {100}, 1);
		return new Atlas(png.toByteArray(), image.getWidth(), image.getHeight(), animation.width(), animation.height(), columns, timing);
	}
	public static void releaseTextures() {
		++textureGeneration;
		for (Picture picture : textures.values()) Minecraft.getInstance().getTextureManager().release(picture.texture());
		textures.clear(); failedUntil.clear(); textureBytes = 0;
	}
	public static void shutdown() { ++generation; releaseTextures(); IO.shutdownNow(); }

	/** Offline client-test fixture, using exactly the production atlas/upload/render path. */
	static void installForTest(String token, EmoteAnimation animation) throws java.io.IOException {
		if (!ServerCheck.forceHugoSmp) throw new IllegalStateException("Client test mode required");
		releaseTextures();
		loadedKey = key(); animationMode = ModConfigManager.CONFIG.media.animateEmotes;
		emotes = Map.of(token, new Emote("fixture_animation", "", ""));
		upload("fixture_animation", atlas(animation, animationMode));
	}
	static int seekForTest(long elapsed) {
		if (!ServerCheck.forceHugoSmp) throw new IllegalStateException("Client test mode required");
		Picture p = textures.get("fixture_animation");
		Picture sought = new Picture(p.texture(), p.width(), p.height(), p.atlasWidth(), p.atlasHeight(), p.columns(), p.timing(), Util.getMillis() - elapsed);
		textures.put("fixture_animation", sought);
		return sought.frame();
	}
	static void clearForTest() { emotes = Map.of(); loadedKey = null; releaseTextures(); }

	/** Keeps the original token's advance, so vanilla wrapping, clicking and hovering still agree. */
	public static void renderLine(GuiGraphicsExtractor graphics, ActiveTextCollector collector, TextAlignment alignment,
		int x, int y, ActiveTextCollector.Parameters parameters, FormattedCharSequence sequence) {
		if (!ServerCheck.isHugoSmp() || !ModConfigManager.CONFIG.media.chatEmotes || emotes.isEmpty() && twitchEmotes.isEmpty()) {
			collector.accept(alignment, x, y, parameters, sequence); return;
		}
		List<Sample> samples = new ArrayList<>();
		StringBuilder text = new StringBuilder();
		sequence.accept((index, style, cp) -> { samples.add(new Sample(cp, style)); text.appendCodePoint(cp); return true; });
		List<Span> spans = new ArrayList<>();
		var matcher = TOKEN.matcher(text);
		while (matcher.find()) {
			Emote emote = twitchEmotes.get(matcher.group());
			if (emote == null) emote = emotes.get(matcher.group());
			if (emote == null) continue;
			Picture picture = picture(emote);
			if (picture != null) spans.add(new Span(text.codePointCount(0, matcher.start()), text.codePointCount(0, matcher.end()), emote, picture));
		}
		if (spans.isEmpty()) { collector.accept(alignment, x, y, parameters, sequence); return; }
		Font font = Minecraft.getInstance().font;
		int start = 0, cursor = x;
		for (Span span : spans) {
			FormattedCharSequence before = slice(samples, start, span.start());
			collector.accept(alignment, cursor, y, parameters, before);
			cursor += font.width(before);
			int advance = font.width(slice(samples, span.start(), span.end()));
			// Retain the original styled hit region (links, insertion and hover) without drawing its glyphs.
			collector.accept(alignment, cursor, y, parameters.withOpacity(0), slice(samples, span.start(), span.end()));
			Picture image = span.picture();
			int frame = image.frame();
			float scale = Math.min(9f / image.height(), Math.max(1, advance) / (float) image.width());
			int w = Math.max(1, Math.round(image.width() * scale)), h = Math.max(1, Math.round(image.height() * scale));
			graphics.blit(RenderPipelines.GUI_TEXTURED, image.texture(), cursor + (advance - w) / 2, y + (9 - h) / 2,
				frame % image.columns() * image.width(), frame / image.columns() * image.height(), w, h,
				image.width(), image.height(), image.atlasWidth(), image.atlasHeight(),
				(Math.round(Math.max(0, Math.min(1, parameters.opacity())) * 255) << 24) | 0xFFFFFF);
			cursor += advance; start = span.end();
		}
		collector.accept(alignment, cursor, y, parameters, slice(samples, start, samples.size()));
	}
	private static FormattedCharSequence slice(List<Sample> samples, int start, int end) {
		return sink -> {
			for (int i = start; i < end; i++) {
				Sample sample = samples.get(i);
				if (!sink.accept(i - start, sample.style(), sample.codepoint())) return false;
			}
			return true;
		};
	}
}
