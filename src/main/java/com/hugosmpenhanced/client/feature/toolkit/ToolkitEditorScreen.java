package com.hugosmpenhanced.client.feature.toolkit;

import com.hugosmpenhanced.client.feature.auction.AuctionPriceMemory;
import com.hugosmpenhanced.client.gui.StyledScreen;
import com.hugosmpenhanced.client.settings.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** A real form for creating tasks/timers or an exact-variant price watch from the held item. */
public final class ToolkitEditorScreen extends Screen implements StyledScreen {
	private final Screen parent;
	private final boolean watch;
	private final ItemStack item;
	private EditBox title;
	private EditBox number;
	private boolean mode;
	private String error = "";
	private String titleValue = "";
	private String numberValue = "";
	public ToolkitEditorScreen(Screen parent, boolean watch) {
		super(Component.literal(watch ? "Preisalarm hinzufügen" : "Aufgabe / Timer hinzufügen"));
		this.parent = parent; this.watch = watch;
		var player = Minecraft.getInstance().player;
		item = player == null ? ItemStack.EMPTY : player.getMainHandItem().copy();
	}
	@Override protected void init() {
		int x = width / 2 - 135, y = height / 2 - 75;
		title = new EditBox(font, x, y + 22, 270, 20, Component.literal("Bezeichnung"));
		title.setMaxLength(80); title.setValue(titleValue.isEmpty() && watch && !item.isEmpty() ? item.getHoverName().getString() : titleValue);
		title.setResponder(v -> titleValue = v); addRenderableWidget(title);
		number = new EditBox(font, x, y + 66, 270, 20, Component.literal(watch ? "Preis / Item" : "Minuten"));
		number.setMaxLength(18); number.setValue(numberValue); number.setResponder(v -> numberValue = v); addRenderableWidget(number);
		addRenderableWidget(Button.builder(Component.literal(modeLabel()), b -> { mode = !mode; b.setMessage(Component.literal(modeLabel())); })
			.bounds(x, y + 92, 270, 20).build());
		addRenderableWidget(Button.builder(Component.literal("Speichern"), b -> save()).bounds(x, y + 119, 132, 20).build());
		addRenderableWidget(Button.builder(Component.literal("Abbrechen"), b -> onClose()).bounds(x + 138, y + 119, 132, 20).build());
	}
	private String modeLabel() { return watch ? (mode ? "Auftrag: mindestens Zielpreis" : "AH: höchstens Zielpreis") : (mode ? "Täglich wiederkehrend" : "Einmalige Aufgabe / Timer"); }
	private void save() {
		String label = title.getValue().strip();
		if (label.isEmpty()) { error = "Bitte eine Bezeichnung eingeben."; return; }
		double value = ToolkitMath.number(number.getValue());
		if (!number.getValue().isBlank() && (value <= 0 || value > (watch ? 1e15 : 525600))) { error = "Bitte eine gültige positive Zahl eingeben."; return; }
		if (watch) {
			String key = AuctionPriceMemory.keyOf(item);
			if (key == null || value <= 0) { error = "Vergleichbares Item halten und positiven Zielpreis eingeben."; return; }
			if (ToolkitData.get().watches.size() >= 100) { error = "Maximal 100 Preisalarme."; return; }
			var rule = new ToolkitData.Watch(); rule.key = key; rule.variant = ToolkitFeature.variant(item);
			rule.label = label; rule.orders = mode; rule.threshold = value;
			ToolkitData.get().watches.add(rule);
		} else {
			if (ToolkitData.get().tasks.size() >= 100) { error = "Maximal 100 Aufgaben."; return; }
			if (mode && value > 0) { error = "Tägliche Aufgaben ohne Timer anlegen (Minuten leer lassen)."; return; }
			var task = new ToolkitData.Task(); task.title = label; task.daily = mode;
			task.due = value > 0 ? System.currentTimeMillis() + (long)(value * 60_000) : 0;
			ToolkitData.get().tasks.add(task);
		}
		ToolkitData.save(); onClose();
	}
	@Override public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		int x = width / 2 - 145, y = height / 2 - 85;
		graphics.fill(x, y, x + 290, y + 180, Theme.FRAME);
		graphics.centeredText(font, super.title, width / 2, y + 8, Theme.GOLD);
		graphics.text(font, watch ? "Item: " + (item.isEmpty() ? "Kein Item in der Hand" : item.getHoverName().getString()) : "Bezeichnung", x + 10, y + 20, Theme.MUTED, false);
		graphics.text(font, watch ? "Zielpreis pro Item (z. B. 125,50)" : "Timer in Minuten (leer = ohne Timer)", x + 10, y + 62, Theme.MUTED, false);
		graphics.text(font, font.plainSubstrByWidth(error, 270), x + 10, y + 158, Theme.RED_TEXT, false);
		super.extractRenderState(graphics, mouseX, mouseY, partialTick);
	}
	@Override public void onClose() { Minecraft.getInstance().setScreenAndShow(parent); }
	@Override public boolean isPauseScreen() { return false; }
}

