package com.hugosmpenhanced.client.feature.media;

import java.util.ArrayDeque;
import com.hugosmpenhanced.client.config.ModConfigManager;
import com.hugosmpenhanced.client.feature.streamer.TwitchChat;
import com.hugosmpenhanced.client.hud.HudManager;
import com.hugosmpenhanced.client.settings.SettingsSection;
import com.hugosmpenhanced.client.settings.SettingsTab;
import com.hugosmpenhanced.client.settings.option.ButtonOption;
import com.hugosmpenhanced.client.settings.option.InfoOption;
import com.hugosmpenhanced.client.settings.option.SliderOption;
import com.hugosmpenhanced.client.settings.option.TextOption;
import com.hugosmpenhanced.client.settings.option.ToggleOption;
import com.hugosmpenhanced.client.util.ServerCheck;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;

public final class MediaFeature {
	private static final ArrayDeque<TwitchChat.Message> MESSAGES = new ArrayDeque<>();
	private static final TwitchChat TWITCH = new TwitchChat(message -> {
		synchronized (MESSAGES) {
			if (MESSAGES.size() == 50) MESSAGES.removeFirst();
			MESSAGES.addLast(message);
		}
	});
	private static long lastMessage;
	private MediaFeature() { }
	public static void register() {
		HudManager.add(LyricsHud.INSTANCE);
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			boolean active = ServerCheck.isHugoSmp();
			MediaConfig config = ModConfigManager.CONFIG.media;
			String wantedChannel = TwitchChat.normalize(config.twitchChannel);
			boolean wantsTwitch = active && config.twitchChat && !wantedChannel.isEmpty();
			if (wantsTwitch) {
				// FAILED owns a scheduled retry in TwitchChat; reconnecting each tick resets its backoff.
				if (TWITCH.status() == TwitchChat.Status.OFF || !wantedChannel.equals(TWITCH.channel())) {
					synchronized (MESSAGES) { MESSAGES.clear(); }
					SevenTv.clearTwitchEmotes();
					TWITCH.connect(wantedChannel);
				}
			}
			else {
				if (TWITCH.status() != TwitchChat.Status.OFF) TWITCH.disconnect();
				synchronized (MESSAGES) { MESSAGES.clear(); }
			}
			SevenTv.tick();
			if (!wantsTwitch || client.player == null || Util.getMillis() - lastMessage < 250) return;
			TwitchChat.Message message;
			synchronized (MESSAGES) { message = MESSAGES.pollFirst(); }
			if (message == null) return;
			lastMessage = Util.getMillis();
			SevenTv.observeTwitchEmotes(message.emotes());
			String user = clean(message.user(), 30), text = clean(message.text(), 500);
			//? if modern
			client.gui.hud.getChat().addClientSystemMessage(
			//? else
			client.gui.getChat().addMessage(
			//? end
				Component.literal("[Twitch] ").withStyle(ChatFormatting.DARK_PURPLE)
					.append(Component.literal(user + ": ").withStyle(ChatFormatting.LIGHT_PURPLE))
					.append(Component.literal(text).withStyle(ChatFormatting.WHITE)));
		});
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
			TWITCH.disconnect(); Lyrics.pause();
			SevenTv.clearTwitchEmotes();
			synchronized (MESSAGES) { MESSAGES.clear(); }
		});
		ClientLifecycleEvents.CLIENT_STOPPING.register(client -> { TWITCH.disconnect(); SevenTv.shutdown(); });
	}
	private static String clean(String text, int maximum) {
		if (text == null) return "";
		String value = text.replaceAll("[\\p{Cntrl}§]", "");
		return value.length() > maximum ? value.substring(0, maximum) : value;
	}
	public static SettingsTab[] settingsTabs() {
		return new SettingsTab[] {
			new SettingsTab("Lyrics", new SettingsSection("Lied auswählen",
				new TextOption("Interpret", "Exakter Interpret für LRCLIB", "Interpret", 120,
					c -> c.media.lyricsArtist, (c, v) -> c.media.lyricsArtist = v),
				new TextOption("Titel", "Exakter Titel; keine automatische Musikerkennung", "Liedtitel", 160,
					c -> c.media.lyricsTitle, (c, v) -> c.media.lyricsTitle = v),
				ButtonOption.action("Lyrics laden", "Ruft synchronisierte Texte von lrclib.net ab", "Laden", Lyrics::load),
				new InfoOption("Status", null, Lyrics::status)),
				new SettingsSection("Wiedergabe",
					new ToggleOption("Lyrics-HUD", "Verschiebbar im HUD-Editor", c -> c.media.lyricsHud, (c, v) -> c.media.lyricsHud = v),
					ButtonOption.action("Start / Pause", "Zusammen mit deiner Musik starten", "Umschalten", Lyrics::toggle),
					ButtonOption.action("Von vorne", "Setzt die Lyrics-Zeit auf null und startet", "Start", Lyrics::restart),
					SliderOption.ofInt("Zeitversatz", "Positiv: Text früher anzeigen", -30, 30, v -> (int) v + " s",
						c -> c.media.lyricsOffsetSeconds, (c, v) -> c.media.lyricsOffsetSeconds = v))),
			new SettingsTab("Twitch & 7TV", new SettingsSection("Twitch-/7TV-Emotes im Chat",
				new ToggleOption("Emote-Bilder", "Ersetzt bekannte Emote-Wörter lokal durch Bilder; originaler Text bleibt beim Senden erhalten.",
					c -> c.media.chatEmotes, (c, v) -> c.media.chatEmotes = v),
				new ToggleOption("Emotes animieren", "Spielt animierte 7TV- und Twitch-Emotes ab. Ausgeschaltet: Standbilder. Übergroße Animationen bleiben statisch.",
					c -> c.media.animateEmotes, (c, v) -> c.media.animateEmotes = v),
				new TextOption("Twitch-Kanal", "Lädt dessen 7TV-Emotes zusätzlich zu den globalen Emotes", "z. B. letshugotv", 80,
					c -> c.media.twitchChannel, (c, v) -> c.media.twitchChannel = v),
				new TextOption("7TV-Set-ID (optional)", "Überschreibt das automatisch gefundene Kanal-Set", "7TV-Set-ID", 32,
					c -> c.media.emoteSetId, (c, v) -> c.media.emoteSetId = v),
				ButtonOption.action("Emotes neu laden", "Öffentliche 7TV-API, kein Login nötig", "Laden", SevenTv::reload),
				new InfoOption("7TV", null, SevenTv::status)),
				new SettingsSection("Twitch-Chat lesen",
					new ToggleOption("Twitch-Chat in Minecraft", "Liest öffentlichen Chat anonym und lernt dessen native Twitch-Emotes. Sendet keine Nachrichten.",
						c -> c.media.twitchChat, (c, v) -> c.media.twitchChat = v),
					new InfoOption("Verbindung", "Bei hohem Aufkommen werden ältere wartende Nachrichten ausgelassen", () ->
						TWITCH.error() == null ? TWITCH.status().name() : "Verbindung fehlgeschlagen")))
		};
	}
}
