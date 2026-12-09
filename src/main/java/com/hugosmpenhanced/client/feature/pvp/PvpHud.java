package com.hugosmpenhanced.client.feature.pvp;

import com.hugosmpenhanced.client.hud.HudPos;
import com.hugosmpenhanced.client.hud.HudText;
import com.hugosmpenhanced.client.hud.TextHudElement;
import net.minecraft.client.Minecraft;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Movable combat inventory overview, populated solely from the local player's inventory. */
public final class PvpHud extends TextHudElement {
	public static final PvpHud INSTANCE = new PvpHud();
	private PvpHud() { }
	public String id() { return "pvp"; }
	public String label() { return "PvP-Übersicht"; }
	public boolean enabled() { return PvpFeature.config().hud; }
	public void setEnabled(boolean enabled) { PvpFeature.config().hud = enabled; }
	public HudPos defaultPos() { return new HudPos(1, 0.45); }

	@Override
	protected HudText build(boolean preview) {
		Minecraft client = Minecraft.getInstance();
		if (preview) return new HudText().line().add("PvP", HudText.GOLD)
			.line().add("Helm 82% · Brust 91%", HudText.TEXT)
			.line().add("Hose 67% · Schuhe 74%", HudText.TEXT)
			.line().add("Totems 6 · Kristalle 128 · Anker 32", HudText.TEXT)
			.line().add("Stärke II 1:24 · Tempo II 2:10", HudText.MUTED)
			.line().add("Eigene Pops 1 · Ziel 2", HudText.GOLD);
		if (!PvpFeature.active() || client.player == null) return null;
		Player player = client.player;
		PvpConfig c = PvpFeature.config();
		HudText text = new HudText().line().add("PvP", HudText.GOLD);
		if (c.armor) {
			armor(text, player, EquipmentSlot.HEAD, "Helm");
			armor(text, player, EquipmentSlot.CHEST, "Brust");
			armor(text, player, EquipmentSlot.LEGS, "Hose");
			armor(text, player, EquipmentSlot.FEET, "Schuhe");
		}
		if (c.supplies) {
			text.line().add("Totems " + count(player, Items.TOTEM_OF_UNDYING), HudText.GOLD)
				.add(" · Kristalle " + count(player, Items.END_CRYSTAL), HudText.TEXT);
			text.line().add("Anker " + count(player, Items.RESPAWN_ANCHOR)
				+ " · Glowstone " + count(player, Items.GLOWSTONE), HudText.TEXT);
			text.line().add("Äpfel " + (count(player, Items.GOLDEN_APPLE) + count(player, Items.ENCHANTED_GOLDEN_APPLE))
				+ " · Perlen " + count(player, Items.ENDER_PEARL), HudText.TEXT);
		}
		if (c.effects) {
			int shown = 0;
			for (MobEffectInstance effect : player.getActiveEffects()) {
				if (shown++ >= 6) {
					text.line().add("+ weitere Effekte", HudText.MUTED);
					break;
				}
				int seconds = Math.max(0, effect.getDuration() / 20);
				String duration = effect.isInfiniteDuration() ? "∞" : seconds / 60 + ":" + String.format(java.util.Locale.ROOT, "%02d", seconds % 60);
				text.line().add(effect.getEffect().value().getDisplayName().getString()
					+ " " + (effect.getAmplifier() + 1) + " · " + duration, HudText.MUTED);
			}
		}
		if (c.pops) {
			var pops = PvpFeature.pops();
			var own = pops.get(player.getUUID());
			text.line().add("Eigene Pops " + (own == null ? 0 : own.count()), HudText.GOLD);
			if (client.crosshairPickEntity instanceof Player target && target != player) {
				var targetPops = pops.get(target.getUUID());
				text.line().add("Ziel: " + target.getName().getString() + " · "
					+ (targetPops == null ? 0 : targetPops.count()) + " beobachtet", HudText.MUTED);
			}
		}
		return text;
	}

	public static int count(Player player, Item item) {
		int total = 0;
		for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
			ItemStack stack = player.getInventory().getItem(slot);
			if (stack.is(item)) total += stack.getCount();
		}
		return total;
	}

	private static void armor(HudText text, Player player, EquipmentSlot slot, String label) {
		ItemStack stack = player.getItemBySlot(slot);
		if (stack.isEmpty()) {
			text.line().add(label + " fehlt", HudText.RED);
		} else if (!stack.isDamageableItem()) {
			text.line().add(label + " · " + stack.getHoverName().getString(), HudText.TEXT);
		} else {
			int left = stack.getMaxDamage() - stack.getDamageValue();
			int percent = Math.clamp(left * 100 / Math.max(1, stack.getMaxDamage()), 0, 100);
			int color = percent <= 15 ? HudText.RED : percent <= 35 ? HudText.ORANGE : HudText.GREEN;
			text.line().column(label, HudText.TEXT, 48).add(percent + "% · " + left, color).bar(percent, color);
		}
	}
}
