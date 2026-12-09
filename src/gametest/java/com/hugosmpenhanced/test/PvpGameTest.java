package com.hugosmpenhanced.test;

import com.hugosmpenhanced.client.config.ModConfigManager;
import com.hugosmpenhanced.client.feature.pvp.PvpConfig;
import com.hugosmpenhanced.client.feature.pvp.PvpFeature;
import com.hugosmpenhanced.client.feature.pvp.PvpHud;
import com.hugosmpenhanced.client.util.ServerCheck;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Inventory count covers offhand exactly once, and observations never run outside HugoSMP. */
@SuppressWarnings("UnstableApiUsage")
public final class PvpGameTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			context.runOnClient(client -> {
				PvpConfig previous = ModConfigManager.CONFIG.pvp;
				boolean force = ServerCheck.forceHugoSmp;
				var inventory = client.player.getInventory();
				ItemStack originalMain = inventory.getItem(0).copy();
				ItemStack originalOff = inventory.getItem(40).copy();
				try {
					ModConfigManager.CONFIG.pvp = new PvpConfig();
					int baseline = PvpHud.count(client.player, Items.TOTEM_OF_UNDYING);
					inventory.setItem(0, new ItemStack(Items.TOTEM_OF_UNDYING));
					inventory.setItem(40, new ItemStack(Items.TOTEM_OF_UNDYING));
					int expected = baseline + 2
						- (originalMain.is(Items.TOTEM_OF_UNDYING) ? originalMain.getCount() : 0)
						- (originalOff.is(Items.TOTEM_OF_UNDYING) ? originalOff.getCount() : 0);
					if (PvpHud.count(client.player, Items.TOTEM_OF_UNDYING) != expected) throw new AssertionError("Totem offhand counted incorrectly");
					ServerCheck.forceHugoSmp = false;
					int before = PvpFeature.pops().getOrDefault(client.player.getUUID(), new PvpFeature.Pops("", 0)).count();
					PvpFeature.observePop(client.player);
					if (PvpFeature.pops().getOrDefault(client.player.getUUID(), new PvpFeature.Pops("", 0)).count() != before) throw new AssertionError("Observed pop outside HugoSMP");
					ServerCheck.forceHugoSmp = true;
					PvpFeature.observePop(client.player);
					PvpFeature.observePop(client.player);
					if (PvpFeature.pops().get(client.player.getUUID()).count() != before + 2) throw new AssertionError("Two observed pops must count twice");
				} finally {
					inventory.setItem(0, originalMain);
					inventory.setItem(40, originalOff);
					ModConfigManager.CONFIG.pvp = previous;
					ServerCheck.forceHugoSmp = force;
				}
			});
		}
	}
}
