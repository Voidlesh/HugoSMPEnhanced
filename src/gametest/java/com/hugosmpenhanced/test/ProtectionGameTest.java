package com.hugosmpenhanced.test;

import java.util.List;

import com.hugosmpenhanced.client.config.ModConfigManager;
import com.hugosmpenhanced.client.feature.protection.ProtectionConfig;
import com.hugosmpenhanced.client.feature.protection.ProtectionFeature;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Safety boundaries: ordinary drops remain possible, valuable drops are protected, sound rules stay scoped. */
@SuppressWarnings("UnstableApiUsage")
public final class ProtectionGameTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		try (var world = context.worldBuilder().create()) {
		world.getConnection().waitForChunksRender();
		context.runOnClient(client -> {
			ProtectionConfig previous = ModConfigManager.CONFIG.protection;
			try {
				ProtectionConfig c = new ProtectionConfig();
				ModConfigManager.CONFIG.protection = c;
				ItemStack ordinary = new ItemStack(Items.COBBLESTONE, 64);
				check(!ProtectionFeature.isProtected(ordinary), "Ordinary farm drops must remain droppable");
				ItemStack named = new ItemStack(Items.DIAMOND_PICKAXE);
				named.set(DataComponents.CUSTOM_NAME, Component.literal("Mein Werkzeug"));
				check(ProtectionFeature.isProtected(named), "Named tools must be protected");
				c.protectNamed = false;
				check(!ProtectionFeature.isProtected(named), "The named-item switch must be respected");
				c.protectedItems = List.of("minecraft:diamond_pickaxe");
				check(ProtectionFeature.isProtected(named), "Explicit item types override the category switches");
				c.itemProtection = false;
				check(!ProtectionFeature.isProtected(named), "Global disable must allow deliberate transfers");
				check(ProtectionFeature.lowDurability(5, 100, 5), "Threshold boundary must stop mining");
				check(!ProtectionFeature.lowDurability(6, 100, 5), "Above threshold must allow mining");
				check(ProtectionFeature.lowDurability(1, 10, 1), "Low-durability tools must keep their final use");
				check(!ProtectionFeature.lowDurability(0, 0, 5), "Undamageable items must never be blocked");
				c.hostileVolume = 20;
				c.soundRules = List.of("minecraft:entity.zombie.ambient=7", "minecraft:entity.zombie.hurt=oops", "minecraft:entity.skeleton.ambient=200");
				check(ProtectionFeature.volumePercent("minecraft:entity.zombie.ambient", SoundSource.HOSTILE, c) == 7, "Exact sound must override its group");
				check(ProtectionFeature.volumePercent("minecraft:entity.zombie.hurt", SoundSource.HOSTILE, c) == 20, "Malformed rule must preserve group volume");
				check(ProtectionFeature.volumePercent("minecraft:entity.skeleton.ambient", SoundSource.HOSTILE, c) == 20, "Out-of-range exact rule must be ignored");
				check(ProtectionFeature.volumePercent("minecraft:entity.player.hurt", SoundSource.PLAYERS, c) == 100, "Player combat sounds must remain unchanged");
			} finally {
				ModConfigManager.CONFIG.protection = previous;
			}
		});
		}
	}

	private static void check(boolean value, String message) {
		if (!value) throw new AssertionError(message);
	}
}
