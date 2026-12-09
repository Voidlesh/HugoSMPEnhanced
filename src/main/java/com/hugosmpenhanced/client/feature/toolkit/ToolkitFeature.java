package com.hugosmpenhanced.client.feature.toolkit;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import com.hugosmpenhanced.client.ConfigCommand;
import com.hugosmpenhanced.client.config.ModConfigManager;
import com.hugosmpenhanced.client.feature.auction.AuctionMarket;
import com.hugosmpenhanced.client.feature.auction.AuctionPriceMemory;
import com.hugosmpenhanced.client.feature.farm.FarmTracker;
import com.hugosmpenhanced.client.feature.money.MoneyTracker;
import com.hugosmpenhanced.client.feature.tpa.TpaToast;
import com.hugosmpenhanced.client.hud.HudManager;
import com.hugosmpenhanced.client.settings.*;
import com.hugosmpenhanced.client.settings.option.*;
import com.hugosmpenhanced.client.util.ServerCheck;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class ToolkitFeature {
	private static boolean dead;
	private static boolean joined;
	private static long lastTick;
	private static long sessionMs;
	private static long sessionItems;
	private static double sessionFarmValue;
	private static long itemBase;
	private static double valueBase;
	private static long priorItems;
	private static double priorValue;
	private static long lastItems;
	private static MoneyTracker.Book lastBook;
	private static long incomeBase;
	private static long spentBase;
	private static long sessionIncome;
	private static long sessionSpent;
	private static long incomePrior;
	private static long spentPrior;
	private static int sessionDeaths;
	private static int ticks;
	private ToolkitFeature() { }
	public static ToolkitConfig config() {
		if (ModConfigManager.CONFIG.toolkit == null) ModConfigManager.CONFIG.toolkit = new ToolkitConfig();
		return ModConfigManager.CONFIG.toolkit;
	}
	public static void register() {
		HudManager.add(new ToolkitHud(false));
		HudManager.add(new ToolkitHud(true));
		ConfigCommand.addSubcommand(root -> {
			root.then(ClientCommands.literal("aufgaben").executes(c -> ConfigCommand.open(p -> new ToolkitScreen(p, 0))));
			root.then(ClientCommands.literal("preisalarme").executes(c -> ConfigCommand.open(p -> new ToolkitScreen(p, 1))));
			root.then(ClientCommands.literal("tode").executes(c -> ConfigCommand.open(p -> new ToolkitScreen(p, 2))));
			root.then(ClientCommands.literal("sitzung").executes(c -> ConfigCommand.open(p -> new ToolkitScreen(p, 3))));
			root.then(ClientCommands.literal("spawnerrechner").executes(c -> ConfigCommand.open(SpawnerCalculatorScreen::new)));
		});
		ClientTickEvents.END_CLIENT_TICK.register(ToolkitFeature::tick);
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
			joined = false; dead = false; lastTick = 0;
			ToolkitData.flush();
		});
		ClientLifecycleEvents.CLIENT_STOPPING.register(c -> ToolkitData.flush());
	}
	public static SettingsTab[] settingsTabs() {
		return new SettingsTab[] {
			new SettingsTab("Preisalarme", new SettingsSection("Beobachtete Angebote",
				new ToggleOption("Preisalarme", "Nur Angebote in geöffneten AH-/Order-Menüs, kein globaler Marktscan", c -> c.toolkit.priceAlerts, (c,v) -> c.toolkit.priceAlerts = v),
				page("Alarme verwalten", "Item in der Haupthand halten und Zielpreis festlegen", "Öffnen", p -> new ToolkitScreen(p, 1)))),
			new SettingsTab("Aufgaben", new SettingsSection("Aufgaben und Timer",
				new ToggleOption("Erinnerungen", "Einmalige Timer und tägliche Aufgaben; fällige Timer auch nach Neustart", c -> c.toolkit.reminders, (c,v) -> c.toolkit.reminders = v),
				new ToggleOption("Aufgaben im HUD", null, c -> c.toolkit.tasksHud, (c,v) -> c.toolkit.tasksHud = v),
				page("Aufgaben verwalten", "Abhaken, täglicher Reset und Timer", "Öffnen", p -> new ToolkitScreen(p, 0)))),
			new SettingsTab("Todesprotokoll", new SettingsSection("Position und Zeitpunkt",
				new ToggleOption("Todesorte speichern", "Lokal, bis zu 100 Einträge; Koordinaten bei Anti-Leak verborgen", c -> c.toolkit.deathLog, (c,v) -> c.toolkit.deathLog = v),
				page("Todesprotokoll", null, "Öffnen", p -> new ToolkitScreen(p, 2)))),
			new SettingsTab("Sitzung", new SettingsSection("Sitzungsübersicht",
				new ToggleOption("Sitzungs-HUD", "Spielzeit, Geld, Farm-Ertrag und Tode", c -> c.toolkit.sessionHud, (c,v) -> c.toolkit.sessionHud = v),
				page("Sitzung ansehen", "Nur Zeit auf HugoSMP; manuell zurücksetzbar", "Öffnen", p -> new ToolkitScreen(p, 3)))),
			new SettingsTab("Spawner-Rechner", new SettingsSection("Ertrag und Amortisation",
				new InfoOption("Berechnung", "Ertrag ist eine Schätzung aus deinen Annahmen; kein garantierter Serverertrag", () -> "Investition / Nettoertrag pro Stunde"),
				page("Spawner-Rechner", "Anzahl, Einkauf, Drops und laufende Kosten bearbeiten", "Öffnen", SpawnerCalculatorScreen::new)))
		};
	}
	private static ButtonOption page(String label, String description, String text, java.util.function.Function<net.minecraft.client.gui.screens.Screen, net.minecraft.client.gui.screens.Screen> factory) {
		return ButtonOption.page(label, description, text, () -> {
			var client = Minecraft.getInstance();
			client.setScreenAndShow(factory.apply(client.gui.screen()));
		});
	}
	private static void tick(Minecraft client) {
		if (!ServerCheck.isHugoSmp() || client.player == null || client.level == null) {
			lastTick = 0; return;
		}
		long now = System.currentTimeMillis();
		if (!joined) { resetSession(); joined = true; }
		if (lastTick != 0) sessionMs += Math.max(0, Math.min(5_000, now - lastTick));
		lastTick = now;
		long items = FarmTracker.totalItems();
		double value = Math.max(0, FarmTracker.value());
		if (items < lastItems) { priorItems = sessionItems; itemBase = 0; priorValue = sessionFarmValue; valueBase = 0; }
		sessionItems = priorItems + Math.max(0, items - itemBase);
		sessionFarmValue = priorValue + Math.max(0, value - valueBase);
		lastItems = items;
		long income = MoneyTracker.session().totalIncome();
		long spent = MoneyTracker.session().totalSpent();
		if (MoneyTracker.session() != lastBook) {
			incomePrior = sessionIncome; spentPrior = sessionSpent; incomeBase = 0; spentBase = 0;
			lastBook = MoneyTracker.session();
		}
		sessionIncome = incomePrior + Math.max(0, income - incomeBase);
		sessionSpent = spentPrior + Math.max(0, spent - spentBase);
		boolean isDead = client.player.isDeadOrDying();
		if (isDead && !dead) {
			sessionDeaths++;
			if (config().deathLog) {
				var pos = client.player.blockPosition();
				String server = client.getCurrentServer() == null ? "hugosmp.net" : client.getCurrentServer().ip;
				var list = ToolkitData.get().deaths;
				list.add(0, new ToolkitData.Death(now, pos.getX(), pos.getY(), pos.getZ(), client.level.dimension().identifier().toString(), server));
				while (list.size() > 100) list.removeLast();
				ToolkitData.save();
			}
		}
		dead = isDead;
		if (++ticks % 10 == 0) scanPrices(client);
		if (ticks % 20 == 0) updateTasks(now);
	}
	private static void scanPrices(Minecraft client) {
		if (!config().priceAlerts || ToolkitData.get().watches.isEmpty()
			|| !(client.gui.screen() instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?> container)) return;
		var kind = com.hugosmpenhanced.client.util.MenuContext.kindOf(container.getTitle().getString());
		if (kind != com.hugosmpenhanced.client.util.MenuContext.Kind.AUCTION && kind != com.hugosmpenhanced.client.util.MenuContext.Kind.ORDERS) return;
		var market = kind == com.hugosmpenhanced.client.util.MenuContext.Kind.ORDERS ? AuctionMarket.ORDERS : AuctionMarket.AUCTION;
		for (var slot : container.getMenu().slots) {
			if (slot.container == client.player.getInventory()) continue;
			ItemStack stack = slot.getItem();
			var lore = stack.get(DataComponents.LORE);
			if (lore == null) continue;
			if (market == AuctionMarket.ORDERS) {
				var order = com.hugosmpenhanced.client.feature.orders.OrdersHelper.read(stack, List.of());
				if (order != null && order.open() != 0) observe(stack, order.perItem(), market);
				continue;
			}
			for (var line : lore.lines()) {
				var price = com.hugosmpenhanced.client.feature.auction.AuctionLore.parse(line.getString());
				if (price.isPresent()) {
					observe(stack, price.get().perItem() ? price.get().amount() : price.get().amount() / Math.max(1, stack.getCount()), market);
					break;
				}
			}
		}
	}
	public static void updateTasks(long now) {
		boolean changed = false;
		long today = LocalDate.now().toEpochDay();
		for (var task : ToolkitData.get().tasks) {
			if (task.done && ToolkitMath.resetDue(task.daily, task.completedDay, today)) {
				task.done = false; changed = true;
			}
			if (config().reminders && !task.done && !task.notified && task.due > 0 && task.due <= now) {
				task.notified = true; changed = true;
				TpaToast.show(Component.literal("Erinnerung"), Component.literal(task.title), new ItemStack(Items.CLOCK), 7000);
			}
		}
		if (changed) ToolkitData.save();
	}
	/** Excludes price lore and quantity while preserving equipment/potion variants. */
	public static String variant(ItemStack stack) {
		String potionKey = "";
		var potion = stack.get(DataComponents.POTION_CONTENTS);
		if (potion != null) {
			var effects = new ArrayList<String>();
			for (var effect : potion.customEffects()) {
				effects.add(holderId(effect.getEffect()) + ":" + effect.getAmplifier() + ":" + effect.getDuration()
					+ ":" + effect.isAmbient() + ":" + effect.isVisible() + ":" + effect.showIcon());
			}
			effects.sort(String::compareTo);
			potionKey = potion.potion().map(ToolkitFeature::holderId).orElse("") + ":"
				+ potion.customColor().map(String::valueOf).orElse("") + ":" + String.join(",", effects)
				+ ":" + potion.customName().orElse("");
		}
		return "v1|" + enchantments(stack.get(DataComponents.ENCHANTMENTS)) + "|"
			+ enchantments(stack.get(DataComponents.STORED_ENCHANTMENTS)) + "|" + stack.getDamageValue() + "|" + potionKey;
	}
	private static String enchantments(net.minecraft.world.item.enchantment.ItemEnchantments enchantments) {
		if (enchantments == null) return "";
		return enchantments.keySet().stream().map(holder -> holderId(holder) + "=" + enchantments.getLevel(holder))
			.sorted().collect(java.util.stream.Collectors.joining(","));
	}
	private static String holderId(net.minecraft.core.Holder<?> holder) {
		// Registered enchantments and potions retain the same key across languages and registry rebuilds.
		return holder.unwrapKey().map(key -> key.identifier().toString()).orElse("unregistered");
	}
	public static void observe(ItemStack stack, double perItem, AuctionMarket market) {
		if (!config().priceAlerts || !ServerCheck.isHugoSmp() || !Double.isFinite(perItem) || perItem <= 0) return;
		String key = AuctionPriceMemory.keyOf(stack);
		// Order icons use names such as "Auftrag: Diamant" rather than the item's name.
		if (key == null && market == AuctionMarket.ORDERS) {
			ItemStack plainIcon = stack.copy();
			plainIcon.remove(DataComponents.CUSTOM_NAME);
			key = AuctionPriceMemory.keyOf(plainIcon);
		}
		if (key == null) return;
		long now = System.currentTimeMillis();
		for (var rule : ToolkitData.get().watches) {
			if (rule.enabled && rule.orders == (market == AuctionMarket.ORDERS) && rule.key.equals(key)
				&& java.util.Objects.equals(rule.variant, variant(stack)) && ToolkitMath.matches(rule.orders, rule.threshold, perItem)
				&& (rule.lastAlert == 0 || now - rule.lastAlert >= 60_000)) {
				rule.lastAlert = now;
				String text = rule.label + " · " + String.format(java.util.Locale.GERMANY, "$%,.2f / Item", perItem);
				// Tooltip extraction can run during rendering: create the toast on the next client task.
				Minecraft.getInstance().execute(() -> TpaToast.show(Component.literal(rule.orders ? "Auftrags-Preisalarm" : "AH-Preisalarm"), Component.literal(text), stack.copy(), 6000));
			}
		}
	}
	public static void resetSession() {
		joined = ServerCheck.isHugoSmp() && Minecraft.getInstance().player != null;
		sessionMs = 0; lastTick = 0; sessionDeaths = 0;
		itemBase = lastItems = FarmTracker.totalItems(); valueBase = Math.max(0, FarmTracker.value());
		priorItems = sessionItems = 0; priorValue = sessionFarmValue = 0;
		incomeBase = MoneyTracker.session().totalIncome(); spentBase = MoneyTracker.session().totalSpent();
		incomePrior = spentPrior = sessionIncome = sessionSpent = 0;
		lastBook = MoneyTracker.session();
	}
	public static List<String> sessionLines() {
		var lines = new ArrayList<String>();
		lines.add("Spielzeit: " + FarmTracker.duration(sessionMs));
		lines.add("Einnahmen: " + money(sessionIncome));
		lines.add("Ausgaben: " + money(sessionSpent));
		lines.add("Netto: " + money(sessionIncome - sessionSpent));
		lines.add("Farm-Items: " + sessionItems);
		lines.add("Farm-Verkaufswert (Schätzung): " + money(sessionFarmValue));
		lines.add("Tode: " + sessionDeaths);
		if (!MoneyTracker.active()) lines.add("Geld-Tracker deaktiviert: Geldwerte unvollständig");
		if (!ModConfigManager.CONFIG.farmTrackerEnabled) lines.add("Farm-Tracker deaktiviert: Farmwerte unvollständig");
		return lines;
	}
	public static String money(double value) { return String.format(java.util.Locale.GERMANY, "$%,.2f", value); }
}
