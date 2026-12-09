package com.hugosmpenhanced.client.feature.media;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import com.google.gson.JsonParser;
import com.hugosmpenhanced.client.HugoSmpEnhancedClient;
import com.hugosmpenhanced.client.config.ModConfigManager;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Util;

/** LRCLIB exact artist/title lookup. Playback is started by the user alongside their music. */
public final class Lyrics {
	private static List<LrcTimeline.Line> lines = List.of();
	private static String status = "Noch kein Lied geladen";
	private static String title = "";
	private static boolean loading, playing;
	private static long startedAt, pausedAt;
	private Lyrics() { }
	public static void load() {
		if (loading) return;
		MediaConfig c = ModConfigManager.CONFIG.media;
		String artist = c.lyricsArtist.strip(), track = c.lyricsTitle.strip();
		if (artist.isEmpty() || track.isEmpty()) { status = "Interpret und Titel eingeben"; return; }
		loading = true; playing = false; lines = List.of(); pausedAt = 0;
		status = "Lade von LRCLIB …";
		CompletableFuture.supplyAsync(() -> {
			try {
				String url = "https://lrclib.net/api/get?artist_name=" + encode(artist) + "&track_name=" + encode(track);
				var data = JsonParser.parseString(MediaHttp.text(url, null)).getAsJsonObject();
				if (!data.has("syncedLyrics") || data.get("syncedLyrics").isJsonNull()) return List.<LrcTimeline.Line>of();
				return LrcTimeline.parse(data.get("syncedLyrics").getAsString());
			} catch (Exception e) {
				HugoSmpEnhancedClient.LOGGER.warn("Lyrics lookup failed: {}", e.toString());
				throw new java.util.concurrent.CompletionException(e);
			}
		}, Util.ioPool()).whenComplete((loaded, error) -> Minecraft.getInstance().execute(() -> {
			loading = false;
			if (error != null) { status = "Laden fehlgeschlagen; Titel/Interpret und Verbindung prüfen"; return; }
			lines = loaded; title = artist + " – " + track;
			status = lines.isEmpty() ? "Keine synchronisierten Lyrics für diesen Titel" : "Bereit – mit der Musik starten";
		}));
	}
	private static String encode(String value) { return URLEncoder.encode(value, StandardCharsets.UTF_8); }
	public static void toggle() {
		if (lines.isEmpty()) return;
		if (playing) { pausedAt = elapsed(); playing = false; }
		else { startedAt = Util.getMillis() - pausedAt; playing = true; }
	}
	public static void restart() { pausedAt = 0; startedAt = Util.getMillis(); playing = !lines.isEmpty(); }
	public static void pause() { if (playing) toggle(); }
	public static long elapsed() { return playing ? Math.max(0, Util.getMillis() - startedAt) : pausedAt; }
	public static String status() {
		return playing ? "Läuft · " + elapsed() / 1000 + " s" : !lines.isEmpty() && pausedAt > 0
			? "Pausiert · " + elapsed() / 1000 + " s" : status;
	}
	public static String title() { return title; }
	public static boolean playing() { return playing; }
	public static List<LrcTimeline.Line> lines() { return lines; }
	public static int activeIndex() { return LrcTimeline.activeIndex(lines, elapsed() + ModConfigManager.CONFIG.media.lyricsOffsetSeconds * 1000L); }
}
