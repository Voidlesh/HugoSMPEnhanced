package com.hugosmpenhanced.client.feature.toolkit;

import com.hugosmpenhanced.client.hud.*;
import com.hugosmpenhanced.client.util.ServerCheck;

public final class ToolkitHud extends TextHudElement {
	private final boolean session;
	public ToolkitHud(boolean session) { this.session = session; }
	@Override public String id() { return session ? "session_overview" : "tasks"; }
	@Override public String label() { return session ? "Sitzungsübersicht" : "Aufgaben und Timer"; }
	@Override public boolean enabled() { return session ? ToolkitFeature.config().sessionHud : ToolkitFeature.config().tasksHud; }
	@Override public void setEnabled(boolean value) { if (session) ToolkitFeature.config().sessionHud = value; else ToolkitFeature.config().tasksHud = value; }
	@Override public HudPos defaultPos() { return new HudPos(session ? 1 : 0, session ? 0.7 : 0.35); }
	@Override protected HudText build(boolean preview) {
		if (!preview && !ServerCheck.isHugoSmp()) return null;
		HudText text = new HudText();
		text.line().add(label(), HudText.GOLD);
		if (session) {
			for (String line : ToolkitFeature.sessionLines()) text.line().add(line, HudText.TEXT);
		} else {
			int shown = 0;
			for (var task : ToolkitData.get().tasks) {
				if (!task.done && shown++ < 5) {
					String time = task.due > 0 ? " · " + ToolkitScreen.remaining(task.due) : task.daily ? " · täglich" : "";
					text.line().add("□ " + task.title + time, HudText.TEXT);
				}
			}
			if (shown == 0) {
				if (!preview) return null;
				text.line().add("□ Spawner leeren · 04:32", HudText.TEXT);
			}
		}
		return text;
	}
}
