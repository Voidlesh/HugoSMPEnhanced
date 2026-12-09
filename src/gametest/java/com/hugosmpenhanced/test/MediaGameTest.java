package com.hugosmpenhanced.test;

import java.util.List;
import com.hugosmpenhanced.client.feature.media.LrcTimeline;
import com.hugosmpenhanced.client.feature.media.MediaFeature;
import com.hugosmpenhanced.client.feature.streamer.TwitchChat;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;

/** Network-independent regression checks for synchronization and media settings registration. */
@SuppressWarnings("UnstableApiUsage")
public final class MediaGameTest implements FabricClientGameTest {
	@Override public void runTest(ClientGameTestContext context) {
		checkTimeline();
		checkTwitchEmotes();
		context.runOnClient(client -> {
			if (MediaFeature.settingsTabs().length != 2) throw new AssertionError("Missing media settings");
		});
	}
	public static void checkTwitchEmotes() {
		var emotes = TwitchChat.parseEmotes("25:0-4,12-16/1902:6-10", "Kappa Keepo Kappa");
		if (!"25".equals(emotes.get("Kappa")) || !"1902".equals(emotes.get("Keepo")) || emotes.size() != 2)
			throw new AssertionError("Twitch emote repeated/multiple ranges");
		if (!"25".equals(TwitchChat.parseEmotes("25:2-6", "😀 Kappa").get("Kappa")))
			throw new AssertionError("Twitch emote indices must count Unicode code points");
		if (!TwitchChat.parseEmotes("25:999-1000/not_valid!:0-4/25:3-1", "Kappa").isEmpty())
			throw new AssertionError("Malformed Twitch emote metadata must be ignored");
		if (!TwitchChat.parseEmotes(null, "Kappa").isEmpty() || !TwitchChat.parseEmotes("", "Kappa").isEmpty())
			throw new AssertionError("Messages without emote metadata must remain text");
		if (!new TwitchChat.Message("Tester", "Text", false).emotes().isEmpty())
			throw new AssertionError("Existing streamer message construction must remain compatible");
	}
	public static void checkTimeline() {
		List<LrcTimeline.Line> lines = LrcTimeline.parse("[ar:Test]\n[offset:250]\n[00:02.5][00:04.050]Repeat\n[00:01]First\n[00:99]Invalid");
		if (lines.size() != 3) throw new AssertionError("Repeated timestamps/metadata parsing");
		if (lines.get(0).millis() != 750 || lines.get(1).millis() != 2250 || lines.get(2).millis() != 3800)
			throw new AssertionError("LRC fraction, sorting or offset regression: " + lines);
		if (!lines.get(2).text().equals("Repeat")) throw new AssertionError("Repeated lyric text lost");
		if (LrcTimeline.activeIndex(lines, 0) != -1 || LrcTimeline.activeIndex(lines, 2249) != 0
			|| LrcTimeline.activeIndex(lines, 2250) != 1 || LrcTimeline.activeIndex(lines, 9999) != 2)
			throw new AssertionError("Incorrect active lyric at timestamp boundary");
		if (!LrcTimeline.parse(null).isEmpty() || !LrcTimeline.parse("instrumental").isEmpty())
			throw new AssertionError("Untimed lyrics must not fabricate timestamps");
	}
}
