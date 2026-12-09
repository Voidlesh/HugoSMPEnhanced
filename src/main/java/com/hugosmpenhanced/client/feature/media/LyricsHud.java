package com.hugosmpenhanced.client.feature.media;

import com.hugosmpenhanced.client.config.ModConfigManager;
import com.hugosmpenhanced.client.hud.HudPos;
import com.hugosmpenhanced.client.hud.HudText;
import com.hugosmpenhanced.client.hud.TextHudElement;

public final class LyricsHud extends TextHudElement {
	public static final LyricsHud INSTANCE = new LyricsHud();
	private LyricsHud() { }
	@Override public String id() { return "lyrics"; }
	@Override public String label() { return "Lyrics"; }
	@Override public boolean enabled() { return ModConfigManager.CONFIG.media.lyricsHud; }
	@Override public void setEnabled(boolean value) { ModConfigManager.CONFIG.media.lyricsHud = value; }
	@Override public HudPos defaultPos() { return new HudPos(0.5, 0.83); }
	@Override protected HudText build(boolean preview) {
		if (!preview && !com.hugosmpenhanced.client.util.ServerCheck.isHugoSmp()) return null;
		HudText text = new HudText();
		if (Lyrics.lines().isEmpty()) {
			if (!preview) return null;
			text.line().add("Lyrics", HudText.GOLD);
			text.line().add("Lied laden und mit der Musik starten", HudText.TEXT);
			return text;
		}
		text.line().add(shorten(Lyrics.title()), HudText.MUTED);
		int index = Lyrics.activeIndex();
		if (index < 0) text.line().add(Lyrics.playing() ? "♪ Intro" : "♪ Bereit", HudText.GOLD);
		for (int i = Math.max(0, index); i < Math.min(Lyrics.lines().size(), Math.max(0, index) + 2); i++) {
			text.line().add(shorten(Lyrics.lines().get(i).text()), i == index ? HudText.GOLD : HudText.MUTED);
		}
		return text;
	}
	private static String shorten(String s) { return s.length() > 76 ? s.substring(0, 73) + "…" : s; }
}
