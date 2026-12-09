package com.hugosmpenhanced.client.feature.pvp;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import com.hugosmpenhanced.client.config.ModConfigManager;
import com.hugosmpenhanced.client.hud.HudManager;
import com.hugosmpenhanced.client.settings.SettingsSection;
import com.hugosmpenhanced.client.settings.SettingsTab;
import com.hugosmpenhanced.client.settings.option.CycleOption;
import com.hugosmpenhanced.client.settings.option.InfoOption;
import com.hugosmpenhanced.client.settings.option.SliderOption;
import com.hugosmpenhanced.client.settings.option.ToggleOption;
import com.hugosmpenhanced.client.util.ServerCheck;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

/** Observed events only: a pop outside client tracking range cannot be counted. */
public final class PvpFeature {
	public record Pops(String name, int count) { }
	private static final Map<UUID, Pops> POPS = new LinkedHashMap<>();
	private static long ownPopAt;
	private PvpFeature() { }

	public static PvpConfig config() {
		if (ModConfigManager.CONFIG.pvp == null) ModConfigManager.CONFIG.pvp = new PvpConfig();
		return ModConfigManager.CONFIG.pvp;
	}

	public static boolean active() { return ServerCheck.isHugoSmp(); }
	public static Map<UUID, Pops> pops() { return Map.copyOf(POPS); }

	public static void observePop(Entity entity) {
		if (!active() || !(entity instanceof Player player)) return;
		UUID id = player.getUUID();
		Pops before = POPS.get(id);
		POPS.put(id, new Pops(player.getName().getString(), before == null ? 1 : before.count() + 1));
		// Keep the session memory bounded even on crowded servers.
		if (POPS.size() > 128) POPS.remove(POPS.keySet().iterator().next());
		if (player == Minecraft.getInstance().player) ownPopAt = System.currentTimeMillis();
	}

	public static void register() {
		HudManager.add(PvpHud.INSTANCE);
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
			POPS.clear();
			ownPopAt = 0;
		});
		HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("hugosmpenhanced", "pvp_pop"), (graphics, delta) -> {
			Minecraft client = Minecraft.getInstance();
			//? if modern
			if (client.gui.hud.isHidden() || client.getDebugOverlay().showDebugScreen()) return;
			//? else
			if (client.options.hideGui || client.getDebugOverlay().showDebugScreen()) return;
			//? end
			if (!active() || config().popEffect != PvpConfig.PopEffect.BORDER) return;
			long age = System.currentTimeMillis() - ownPopAt;
			if (age < 0 || age >= 800) return;
			int color = config().popColor == PvpConfig.Palette.VANILLA ? 0xFF63EDC5 : config().popColor.argb;
			color = (int) (100 * (1 - age / 800.0)) << 24 | color & 0xFFFFFF;
			int w = graphics.guiWidth(), h = graphics.guiHeight();
			graphics.fill(0, 0, w, 3, color);
			graphics.fill(0, h - 3, w, h, color);
			graphics.fill(0, 3, 3, h - 3, color);
			graphics.fill(w - 3, 3, w, h - 3, color);
		});
	}

	/** True when the vanilla crosshair should be replaced. Debug and spectator rendering stay vanilla. */
	public static boolean drawCrosshair(GuiGraphicsExtractor graphics) {
		Minecraft client = Minecraft.getInstance();
		PvpConfig c = config();
		if (!active() || c.crosshair == null || c.crosshair == PvpConfig.Crosshair.VANILLA
			|| client.player == null || client.player.isSpectator() || !client.options.getCameraType().isFirstPerson()
			|| client.getDebugOverlay().showDebugScreen()) return false;
		int x = graphics.guiWidth() / 2, y = graphics.guiHeight() / 2;
		int s = Math.clamp(c.crosshairSize, 2, 12);
		int color = c.crosshairColor == null ? 0xFFFFFFFF : c.crosshairColor.argb;
		switch (c.crosshair) {
			case DOT -> graphics.fill(x - 1, y - 1, x + 2, y + 2, color);
			case CROSS -> {
				graphics.fill(x - s, y, x - 1, y + 1, color);
				graphics.fill(x + 2, y, x + s + 1, y + 1, color);
				graphics.fill(x, y - s, x + 1, y - 1, color);
				graphics.fill(x, y + 2, x + 1, y + s + 1, color);
			}
			case BRACKETS -> {
				graphics.fill(x - s, y - s, x - s + 1, y + s + 1, color);
				graphics.fill(x + s, y - s, x + s + 1, y + s + 1, color);
				for (int sign : new int[] {-1, 1}) {
					int yy = y + sign * s;
					graphics.fill(x - s, yy, x - s + 3, yy + 1, color);
					graphics.fill(x + s - 2, yy, x + s + 1, yy + 1, color);
				}
			}
			case DIAMOND -> {
				for (int i = -s; i <= s; i++) {
					int yy = s - Math.abs(i);
					graphics.fill(x + i, y + yy, x + i + 1, y + yy + 1, color);
					graphics.fill(x + i, y - yy, x + i + 1, y - yy + 1, color);
				}
			}
			default -> { return false; }
		}
		return true;
	}

	public static SettingsTab[] settingsTabs() {
		return new SettingsTab[] {
			new SettingsTab("PvP-HUD", new SettingsSection("Kampfübersicht",
				new ToggleOption("PvP-HUD", "Rüstung, Effekte und Vorräte für beide PvP-Arten", c -> c.pvp.hud, (c, v) -> c.pvp.hud = v),
				new ToggleOption("Rüstung und Haltbarkeit", null, c -> c.pvp.armor, (c, v) -> c.pvp.armor = v),
				new ToggleOption("Aktive Effekte", null, c -> c.pvp.effects, (c, v) -> c.pvp.effects = v),
				new ToggleOption("Vorräte", "Totems, Kristalle, Anker, Glowstone, Äpfel und Perlen", c -> c.pvp.supplies, (c, v) -> c.pvp.supplies = v),
				new ToggleOption("Totem-Pops", "Nur vom Client beobachtete Ereignisse; zurückgesetzt beim Verlassen", c -> c.pvp.pops, (c, v) -> c.pvp.pops = v))),
			new SettingsTab("PvP-Darstellung",
				new SettingsSection("Fadenkreuz",
					new CycleOption<>("Form", "Vier eigene Formen zusätzlich zu Minecraft", PvpConfig.Crosshair.class, c -> c.pvp.crosshair, (c, v) -> c.pvp.crosshair = v),
					new CycleOption<>("Farbe", null, PvpConfig.Palette.class, c -> c.pvp.crosshairColor, (c, v) -> c.pvp.crosshairColor = v),
					SliderOption.ofInt("Größe", "In GUI-Pixeln", 2, 12, v -> Integer.toString((int) v), c -> c.pvp.crosshairSize, (c, v) -> c.pvp.crosshairSize = v)),
				new SettingsSection("Treffer und Totems",
					new CycleOption<>("Trefferfarbe", "Färbt getroffene Spieler statt des roten Minecraft-Overlays", PvpConfig.Palette.class, c -> c.pvp.hitColor, (c, v) -> c.pvp.hitColor = v),
					new CycleOption<>("Pop-Farbe", "Farbe der Totem-Partikel", PvpConfig.Palette.class, c -> c.pvp.popColor, (c, v) -> c.pvp.popColor = v),
					new CycleOption<>("Pop-Effekt", "Farbrand erscheint nur bei deinem eigenen Pop", PvpConfig.PopEffect.class, c -> c.pvp.popEffect, (c, v) -> c.pvp.popEffect = v),
					new CycleOption<>("Totem in der Hand", "Ändert nur die Ich-Perspektive", PvpConfig.HandPosition.class, c -> c.pvp.totemHand, (c, v) -> c.pvp.totemHand = v),
					new CycleOption<>("Totem-Textur", "Drei mitgelieferte Farbvarianten; andere Items bleiben beim Ressourcenpaket", PvpConfig.TexturePreset.class, c -> c.pvp.texturePreset, (c, v) -> c.pvp.texturePreset = v),
					new InfoOption("Daten", "Keine Gegner-Inventare und keine Kampfautomatisierung", () -> "Nur eigene Daten und empfangene Ereignisse")))
		};
	}
}

