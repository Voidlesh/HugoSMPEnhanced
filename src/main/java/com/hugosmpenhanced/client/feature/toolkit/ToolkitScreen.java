package com.hugosmpenhanced.client.feature.toolkit;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import com.hugosmpenhanced.client.config.ModConfigManager;
import com.hugosmpenhanced.client.gui.PanelScreen;
import com.hugosmpenhanced.client.settings.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class ToolkitScreen extends PanelScreen {
	private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss").withZone(ZoneId.systemDefault());
	private boolean clearArmed;
	public ToolkitScreen(Screen parent, int selected) {
		super(Component.literal("Allround-Werkzeuge"), parent, Theme.GOLD, 470);
		tabs(List.of("Aufgaben", "Preisalarme", "Tode", "Sitzung"), i -> clearArmed = false);
		this.tab = selected;
		footer("Neu", () -> {
			if (tab < 2) Minecraft.getInstance().setScreenAndShow(new ToolkitEditorScreen(this, tab == 1));
		});
		footer(() -> tab == 3 ? "Sitzung neu" : clearArmed ? "Bestätigen" : "Bereinigen", () -> {
			if (tab == 3) { ToolkitFeature.resetSession(); return; }
			if (!clearArmed) { clearArmed = true; return; }
			if (tab == 0) ToolkitData.get().tasks.removeIf(t -> t.done);
			if (tab == 1) ToolkitData.get().watches.removeIf(w -> !w.enabled);
			if (tab == 2) ToolkitData.get().deaths.clear();
			ToolkitData.save(); clearArmed = false;
		});
	}
	@Override protected String subtitle() {
		return switch(tab) {
			case 0 -> "Klick: abhaken · Rechtsklick: löschen · Bereinigen: erledigte entfernen";
			case 1 -> "Klick: pausieren · Rechtsklick: löschen · nur empfangene Angebote";
			case 2 -> "Lokal gespeicherte Todesorte mit Zeitpunkt und Dimension";
			default -> "HugoSMP-Spielzeit und Trackerwerte seit Sitzungsbeginn";
		};
	}
	@Override protected int rowHeight() { return tab == 3 ? 19 : 30; }
	@Override protected List<? extends Row> rows() {
		List<Row> rows = new ArrayList<>();
		if (tab == 0) for (var task : new ArrayList<>(ToolkitData.get().tasks)) {
			rows.add(row((task.done ? "✓ " : "□ ") + task.title,
				task.due > 0 ? remaining(task.due) : task.daily ? "Täglich · Reset um Mitternacht" : "Einmalige Aufgabe", task.done ? Theme.MUTED : Theme.WHITE,
				button -> { if (button == 1) ToolkitData.get().tasks.remove(task); else task.toggle(); ToolkitData.save(); }));
		}
		if (tab == 1) for (var watch : new ArrayList<>(ToolkitData.get().watches)) {
			rows.add(row((watch.enabled ? "● " : "○ ") + watch.label,
				(watch.orders ? "Aufträge ≥ " : "AH ≤ ") + ToolkitFeature.money(watch.threshold) + " / Item · genaue Variante",
				watch.enabled ? Theme.GOLD : Theme.MUTED,
				button -> { if (button == 1) ToolkitData.get().watches.remove(watch); else watch.enabled = !watch.enabled; ToolkitData.save(); }));
		}
		if (tab == 2) for (var death : ToolkitData.get().deaths) {
			boolean hide = ModConfigManager.CONFIG.antiLeakEnabled;
			rows.add(row(TIME.format(Instant.ofEpochMilli(death.at())),
				(hide ? "Position verborgen (Anti-Leak)" : death.x() + " / " + death.y() + " / " + death.z())
				+ " · " + death.dimension() + " · " + death.server(), Theme.WHITE, null));
		}
		if (tab == 3) for (String line : ToolkitFeature.sessionLines()) rows.add(row(line, "", Theme.WHITE, null));
		return rows;
	}
	private Row row(String title, String detail, int color, java.util.function.IntConsumer action) {
		return new Row() {
			@Override public void render(GuiGraphicsExtractor graphics, Font font, int x, int y, int width, int height, boolean hovered) {
				graphics.text(font, font.plainSubstrByWidth(title, width - 12), x + 6, y + 4, color, false);
				if (!detail.isEmpty()) graphics.text(font, font.plainSubstrByWidth(detail, width - 12), x + 6, y + 17, Theme.MUTED, false);
			}
			@Override public boolean click(int button) { if (action == null || button > 1) return false; action.accept(button); return true; }
			@Override public List<Component> tooltip() { return List.of(Component.literal(title), Component.literal(detail)); }
		};
	}
	public static String remaining(long due) {
		long seconds = Math.max(0, (due - System.currentTimeMillis() + 999) / 1000);
		return seconds == 0 ? "Fällig" : String.format(java.util.Locale.ROOT, "%d:%02d:%02d", seconds / 3600, seconds / 60 % 60, seconds % 60);
	}
}

