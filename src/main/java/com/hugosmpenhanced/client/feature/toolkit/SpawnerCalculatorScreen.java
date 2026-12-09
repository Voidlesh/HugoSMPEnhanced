package com.hugosmpenhanced.client.feature.toolkit;

import java.util.ArrayList;
import java.util.List;
import com.hugosmpenhanced.client.config.ModConfigManager;
import com.hugosmpenhanced.client.feature.spawnerprices.SpawnerMob;
import com.hugosmpenhanced.client.feature.spawnerprices.SpawnerPrices;
import com.hugosmpenhanced.client.gui.PanelScreen;
import com.hugosmpenhanced.client.settings.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** All assumptions remain editable; supplier prices never stand in for measured production. */
public final class SpawnerCalculatorScreen extends PanelScreen {
	private final List<EditBox> fields = new ArrayList<>();
	private int mobIndex;
	public SpawnerCalculatorScreen(Screen parent) {
		super(Component.literal("Spawner-Rechner"), parent, Theme.GOLD, 450);
		footer(() -> SpawnerMob.values()[mobIndex].label, () -> mobIndex = (mobIndex + 1) % SpawnerMob.values().length);
		footer("Shoppreis einsetzen", this::useShopPrice);
	}
	@Override protected void init() {
		super.init(); fields.clear();
		ToolkitConfig c = ToolkitFeature.config();
		String[] values = {c.spawnerCount, c.spawnerCost, c.spawnerDrops, c.spawnerDropPrice, c.spawnerCostsPerHour, c.spawnerHours};
		String[] labels = {"Spawner-Anzahl", "Einkauf / Spawner", "Drops / Spawner / Stunde", "Verkaufspreis / Drop", "Kosten / Stunde gesamt", "Betriebsstunden"};
		for (int i = 0; i < values.length; i++) {
			final int index = i;
			int cellWidth = (panelWidth - 24) / 2;
			int cellX = left + 10 + i % 2 * (cellWidth + 4);
			EditBox field = new EditBox(font, cellX + cellWidth - 75, top + 40 + i / 2 * 24, 75, 18, Component.literal(labels[i]));
			field.setMaxLength(18); field.setValue(values[i] == null ? "0" : values[i]);
			field.setResponder(value -> { set(index, value); ModConfigManager.save(); });
			fields.add(field); addRenderableWidget(field);
		}
	}
	private void set(int i, String value) {
		ToolkitConfig c = ToolkitFeature.config();
		switch(i) {
			case 0 -> c.spawnerCount = value; case 1 -> c.spawnerCost = value;
			case 2 -> c.spawnerDrops = value; case 3 -> c.spawnerDropPrice = value;
			case 4 -> c.spawnerCostsPerHour = value; case 5 -> c.spawnerHours = value;
		}
	}
	private void useShopPrice() {
		var snapshot = SpawnerPrices.snapshot();
		if (snapshot == null) { SpawnerPrices.refresh(); return; }
		// Shop's sell quote is the amount the player pays to acquire a spawner.
		Long price = snapshot.server().sell(SpawnerMob.values()[mobIndex]);
		if (price != null && fields.size() > 1) fields.get(1).setValue(Long.toString(price));
	}
	@Override protected String subtitle() { return "Eigene Annahmen · Dezimalpunkt oder Komma · kein garantierter Ertrag"; }
	@Override protected int summaryHeight() { return 78; }
	@Override protected void renderSummary(GuiGraphicsExtractor graphics, int x, int y, int width, int mx, int my) {
		String[] labels = {"Anzahl", "Einkauf/Stück", "Drops/Stück/h", "Preis/Drop", "Kosten/h ges.", "Betriebsstunden"};
		int cellWidth = (panelWidth - 24) / 2;
		for (int i = 0; i < labels.length; i++) graphics.text(font, font.plainSubstrByWidth(labels[i], cellWidth - 80),
			x + i % 2 * (cellWidth + 4), top + 45 + i / 2 * 24, Theme.TEXT_DIM, false);
	}
	@Override protected List<? extends Row> rows() {
		ToolkitConfig c = ToolkitFeature.config();
		var p = ToolkitMath.profit(Math.floor(ToolkitMath.number(c.spawnerCount)), ToolkitMath.number(c.spawnerCost),
			ToolkitMath.number(c.spawnerDrops), ToolkitMath.number(c.spawnerDropPrice), ToolkitMath.number(c.spawnerCostsPerHour), ToolkitMath.number(c.spawnerHours));
		List<String> lines = new ArrayList<>(List.of("Investition: " + ToolkitFeature.money(p.investment()),
			"Brutto / Stunde: " + ToolkitFeature.money(p.grossPerHour()), "Netto / Stunde: " + ToolkitFeature.money(p.netPerHour()),
			"Netto im Zeitraum: " + ToolkitFeature.money(p.total()),
			"Amortisation: " + (Double.isFinite(p.breakEvenHours()) ? String.format(java.util.Locale.GERMANY, "%.1f Stunden", p.breakEvenHours()) : "Kein positiver Nettoertrag")));
		var snapshot = SpawnerPrices.snapshot();
		lines.add(snapshot == null ? "Referenzpreise nicht verfügbar · Rechnung aus deinen Eingaben" : "Referenz: VOID Market · abgerufen "
			+ java.time.Instant.ofEpochMilli(snapshot.fetchedAt()).atZone(java.time.ZoneId.systemDefault()).toLocalDateTime().withNano(0));
		return lines.stream().map(line -> (Row) (graphics, f, x, y, width, height, hovered) ->
			graphics.text(f, f.plainSubstrByWidth(line, width - 12), x + 6, y + 4, Theme.WHITE, false)).toList();
	}
	@Override public void onClose() { ModConfigManager.save(); super.onClose(); }
}

