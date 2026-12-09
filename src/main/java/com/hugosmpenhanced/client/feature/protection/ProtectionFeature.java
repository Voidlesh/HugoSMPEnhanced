package com.hugosmpenhanced.client.feature.protection;

import java.util.List;
import java.util.Locale;

import com.hugosmpenhanced.client.config.ModConfigManager;
import com.hugosmpenhanced.client.settings.SettingsSection;
import com.hugosmpenhanced.client.settings.SettingsTab;
import com.hugosmpenhanced.client.settings.option.InfoOption;
import com.hugosmpenhanced.client.settings.option.SliderOption;
import com.hugosmpenhanced.client.settings.option.StringListOption;
import com.hugosmpenhanced.client.settings.option.ToggleOption;
import com.hugosmpenhanced.client.util.ServerCheck;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;

/** Decisions shared by all input paths, before the client changes its inventory or sends packets. */
public final class ProtectionFeature {
	private static long lastNotice;

	private ProtectionFeature() { }

	public static void register() {
		config();
		ClientSendMessageEvents.ALLOW_COMMAND.register(command -> !preventSellCommand(command));
	}

	/** Only explicit destructive variants are intercepted; opening the /sell menu stays possible. */
	public static boolean preventSellCommand(String command) {
		Minecraft client = Minecraft.getInstance();
		if (!ServerCheck.isHugoSmp() || client.player == null || !config().protectDirectSellCommands) return false;
		String configured = ModConfigManager.CONFIG.sellCommand;
		if (configured == null || configured.isBlank()) configured = "sell";
		String base = configured.strip().replaceFirst("^/", "").split("\\s+", 2)[0];
		String[] parts = command.strip().split("\\s+");
		if (parts.length < 2 || !parts[0].equalsIgnoreCase(base)) return false;
		if (parts[1].equalsIgnoreCase("hand")) return preventDrop(client.player.getMainHandItem());
		if (parts[1].equalsIgnoreCase("all") || parts[1].equalsIgnoreCase("inventory")) {
			for (int i = 0; i < client.player.getInventory().getContainerSize(); i++) {
				if (preventDrop(client.player.getInventory().getItem(i))) return true;
			}
		}
		return false;
	}

	public static ProtectionConfig config() {
		if (ModConfigManager.CONFIG.protection == null) {
			ModConfigManager.CONFIG.protection = new ProtectionConfig();
		}
		return ModConfigManager.CONFIG.protection;
	}

	public static boolean preventMining() {
		Minecraft client = Minecraft.getInstance();
		if (!ServerCheck.isHugoSmp() || client.player == null || client.player.isCreative() || !config().toolGuard) {
			return false;
		}
		ItemStack stack = client.player.getMainHandItem();
		if (!stack.isDamageableItem() || !contains(config().guardedTools, itemId(stack))) {
			return false;
		}
		int remaining = stack.getMaxDamage() - stack.getDamageValue();
		if (!lowDurability(remaining, stack.getMaxDamage(), config().durabilityPercent)) {
			return false;
		}
		notice("Tool Guard: " + stack.getHoverName().getString() + " hat nur noch " + remaining + " Haltbarkeit.");
		return true;
	}

	public static boolean lowDurability(int remaining, int maximum, int percent) {
		return maximum > 0 && remaining <= Math.max(1, (long) maximum * Math.clamp(percent, 1, 50) / 100);
	}

	public static boolean preventDrop(ItemStack stack) {
		if (!ServerCheck.isHugoSmp() || !isProtected(stack)) {
			return false;
		}
		notice("Itemschutz: " + stack.getHoverName().getString() + " bleibt im Inventar. Schutz in den Einstellungen ändern.");
		return true;
	}

	/** Protects throw keys, cursor drops and optional quick transfers to external containers. */
	public static boolean preventContainerInput(int slotId, ContainerInput type, Player player) {
		if (player == null || !ServerCheck.isHugoSmp()) {
			return false;
		}
		var menu = player.containerMenu;
		if (slotId == -999 && type == ContainerInput.PICKUP) {
			return preventDrop(menu.getCarried());
		}
		if (slotId < 0 || slotId >= menu.slots.size()) {
			return false;
		}
		Slot slot = menu.getSlot(slotId);
		if (type == ContainerInput.THROW) {
			return preventDrop(slot.getItem());
		}
		if (config().protectTransfers && menu != player.inventoryMenu) {
			if (type == ContainerInput.QUICK_MOVE && slot.container == player.getInventory()) {
				return preventDrop(slot.getItem());
			}
			if ((type == ContainerInput.PICKUP || type == ContainerInput.QUICK_CRAFT) && slot.container != player.getInventory()) {
				return preventDrop(menu.getCarried());
			}
		}
		return false;
	}

	public static boolean preventSwap(int slotId, int button, ContainerInput type, Player player) {
		if (type != ContainerInput.SWAP || player == null || !ServerCheck.isHugoSmp() || !config().protectTransfers
			|| player.containerMenu == player.inventoryMenu || slotId < 0 || slotId >= player.containerMenu.slots.size()
			|| player.containerMenu.getSlot(slotId).container == player.getInventory()) {
			return false;
		}
		return button >= 0 && button < player.getInventory().getContainerSize()
			&& preventDrop(player.getInventory().getItem(button));
	}

	public static boolean isProtected(ItemStack stack) {
		ProtectionConfig c = config();
		if (!c.itemProtection || stack == null || stack.isEmpty()) {
			return false;
		}
		if (contains(c.protectedItems, itemId(stack)) || c.protectNamed && stack.has(DataComponents.CUSTOM_NAME)) {
			return true;
		}
		ItemEnchantments enchantments = stack.get(DataComponents.ENCHANTMENTS);
		ItemEnchantments stored = stack.get(DataComponents.STORED_ENCHANTMENTS);
		if (c.protectEnchanted && (enchantments != null && !enchantments.isEmpty() || stored != null && !stored.isEmpty())) {
			return true;
		}
		ItemContainerContents container = stack.get(DataComponents.CONTAINER);
		BundleContents bundle = stack.get(DataComponents.BUNDLE_CONTENTS);
		return c.protectFilled && (container != null && container.nonEmptyItems().iterator().hasNext()
			|| bundle != null && !bundle.isEmpty());
	}

	private static String itemId(ItemStack stack) {
		return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
	}

	private static boolean contains(List<String> ids, String id) {
		return ids != null && ids.stream().anyMatch(entry -> entry != null && entry.trim().equalsIgnoreCase(id));
	}

	private static void notice(String message) {
		long now = System.currentTimeMillis();
		Minecraft client = Minecraft.getInstance();
		if (now - lastNotice >= 1500 && client.player != null) {
			lastNotice = now;
			//? if modern
			client.gui.hud.setOverlayMessage(Component.literal(message), false);
			//? else
			client.gui.setOverlayMessage(Component.literal(message), false);
			//? end
		}
	}

	public static float soundMultiplier(SoundInstance sound) {
		if (!ServerCheck.wasHugoSmp() || !config().muffler) {
			return 1;
		}
		String id = sound.getIdentifier().toString();
		return volumePercent(id, sound.getSource(), config()) / 100.0f;
	}

	/** Exact rules override the group; malformed rules are ignored rather than muting unrelated sounds. */
	public static int volumePercent(String id, SoundSource source, ProtectionConfig c) {
		int volume = switch (source) {
			case HOSTILE -> c.hostileVolume;
			case NEUTRAL -> c.passiveVolume;
			case BLOCKS -> c.blockVolume;
			case AMBIENT -> c.ambientVolume;
			case WEATHER -> c.weatherVolume;
			default -> 100;
		};
		if (c.soundRules != null) {
			for (String rule : c.soundRules) {
				if (rule == null) continue;
				int equals = rule.lastIndexOf('=');
				if (equals < 1 || !rule.substring(0, equals).trim().toLowerCase(Locale.ROOT).equals(id)) continue;
				try {
					int exact = Integer.parseInt(rule.substring(equals + 1).trim());
					if (exact >= 0 && exact <= 100) volume = exact;
				} catch (NumberFormatException ignored) {
					// An unfinished text entry does not affect playback.
				}
			}
		}
		return Math.clamp(volume, 0, 100);
	}

	public static SettingsTab[] settingsTabs() {
		return new SettingsTab[] {
			new SettingsTab("Itemschutz",
				new SettingsSection("Werkzeug schützen",
					new ToggleOption("Tool Guard", "Stoppt nur den Blockabbau mit ausgewählten, fast kaputten Werkzeugen; Angriffe bleiben möglich.", c -> c.protection.toolGuard, (c, v) -> c.protection.toolGuard = v),
					SliderOption.ofInt("Resthaltbarkeit", "Ab dieser Grenze keinen weiteren Block abbauen", 1, 50, v -> (int) v + " %", c -> c.protection.durabilityPercent, (c, v) -> c.protection.durabilityPercent = v),
					new StringListOption("Geschützte Werkzeuge", "Exakte Item-IDs, z. B. minecraft:netherite_pickaxe", "Keine Werkzeuge ausgewählt", c -> list(c.protection.guardedTools), (c, v) -> c.protection.guardedTools = v)),
				new SettingsSection("Wertvolle Items behalten",
					new ToggleOption("Itemschutz", "Verhindert Q, Strg+Q und Herauswerfen mit der Maus. Kein Schutz vor Tod oder serverseitigem Verlust.", c -> c.protection.itemProtection, (c, v) -> c.protection.itemProtection = v),
					new ToggleOption("Umbenannte Items", null, c -> c.protection.protectNamed, (c, v) -> c.protection.protectNamed = v),
					new ToggleOption("Verzauberte Items", "Auch verzauberte Bücher", c -> c.protection.protectEnchanted, (c, v) -> c.protection.protectEnchanted = v),
					new ToggleOption("Gefüllte Behälter", "Shulker und Bündel mit Inhalt", c -> c.protection.protectFilled, (c, v) -> c.protection.protectFilled = v),
					new ToggleOption("Auch Container-Transfers schützen", "Blockiert das Ablegen geschützter Items in fremde Menüs, z. B. Shops und Kisten. Zum bewussten Einlagern ausschalten.", c -> c.protection.protectTransfers, (c, v) -> c.protection.protectTransfers = v),
					new ToggleOption("Direkte Sell-Befehle prüfen", "Blockiert /sell hand, all und inventory bei geschützten Items. Andere Aliase und serverseitige Aktionen werden nicht erfasst.", c -> c.protection.protectDirectSellCommands, (c, v) -> c.protection.protectDirectSellCommands = v),
					new StringListOption("Zusätzliche Item-IDs", "Schützt alle Exemplare dieser Itemtypen", "Keine zusätzlichen Typen", c -> list(c.protection.protectedItems), (c, v) -> c.protection.protectedItems = v))),
			new SettingsTab("Sounds",
				new SettingsSection("Sound Muffler",
					new ToggleOption("Sound Muffler", "Nur auf HugoSMP; reduziert ausgewählte Sounds zusätzlich zur Minecraft-Lautstärke.", c -> c.protection.muffler, (c, v) -> c.protection.muffler = v),
					SliderOption.ofInt("Feindliche Mobs", "Betrifft auch Kampfgeräusche dieser Mobs", 0, 100, v -> (int) v + " %", c -> c.protection.hostileVolume, (c, v) -> c.protection.hostileVolume = v),
					SliderOption.ofInt("Friedliche Mobs", null, 0, 100, v -> (int) v + " %", c -> c.protection.passiveVolume, (c, v) -> c.protection.passiveVolume = v),
					SliderOption.ofInt("Blöcke", null, 0, 100, v -> (int) v + " %", c -> c.protection.blockVolume, (c, v) -> c.protection.blockVolume = v),
					SliderOption.ofInt("Umgebung", null, 0, 100, v -> (int) v + " %", c -> c.protection.ambientVolume, (c, v) -> c.protection.ambientVolume = v),
					SliderOption.ofInt("Wetter", null, 0, 100, v -> (int) v + " %", c -> c.protection.weatherVolume, (c, v) -> c.protection.weatherVolume = v)),
				new SettingsSection("Einzelne Sounds",
					new InfoOption("Format", "Exakte Sound-ID=Lautstärke von 0 bis 100. Einzelregeln ersetzen den Gruppenwert.", () -> "minecraft:block.portal.ambient=20"),
					new StringListOption("Sound-Regeln", "Ungültige Einträge werden ignoriert", "Keine Einzelregeln", c -> list(c.protection.soundRules), (c, v) -> c.protection.soundRules = v)))
		};
	}

	private static List<String> list(List<String> value) {
		return value == null ? List.of() : value;
	}
}
