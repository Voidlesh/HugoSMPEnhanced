package com.hugosmpenhanced.test;

import com.hugosmpenhanced.client.feature.toolkit.*;
import com.hugosmpenhanced.client.config.ModConfigManager;
import com.hugosmpenhanced.client.feature.auction.AuctionPriceMemory;
import com.hugosmpenhanced.client.feature.auction.AuctionMarket;
import com.hugosmpenhanced.client.util.ServerCheck;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Exercises alert direction, variant matching, cooldown and daily reset without a live server. */
public final class ToolkitGameTest implements FabricClientGameTest {
	@Override public void runTest(ClientGameTestContext context) {
		try (var world = context.worldBuilder().create()) {
		world.getConnection().waitForChunksRender();
		context.runOnClient(client -> {
			var original = ModConfigManager.CONFIG.toolkit;
			var data = ToolkitData.get();
			var watches = new java.util.ArrayList<>(data.watches);
			var tasks = new java.util.ArrayList<>(data.tasks);
			boolean forced = ServerCheck.forceHugoSmp;
			try {
				ServerCheck.forceHugoSmp = true;
				ModConfigManager.CONFIG.toolkit = new ToolkitConfig();
				data.watches.clear(); data.tasks.clear();
				ItemStack diamond = new ItemStack(Items.DIAMOND);
				var rule = new ToolkitData.Watch(); rule.key = AuctionPriceMemory.keyOf(diamond);
				rule.variant = ToolkitFeature.variant(diamond); rule.label = "Diamant"; rule.threshold = 100;
				data.watches.add(rule);
				ToolkitFeature.observe(diamond, 120, AuctionMarket.AUCTION);
				check(rule.lastAlert == 0, "expensive AH offer must not alert");
				ToolkitFeature.observe(diamond, 80, AuctionMarket.ORDERS);
				check(rule.lastAlert == 0, "wrong market must not alert");
				ToolkitFeature.observe(new ItemStack(Items.EMERALD), 80, AuctionMarket.AUCTION);
				check(rule.lastAlert == 0, "wrong item must not alert");
				ToolkitFeature.observe(diamond, 80, AuctionMarket.AUCTION);
				check(rule.lastAlert > 0, "cheap AH offer must alert");
				long at = rule.lastAlert;
				ToolkitFeature.observe(diamond, 70, AuctionMarket.AUCTION);
				check(rule.lastAlert == at, "repeated scanning must respect cooldown");
				ToolkitData.Task daily = new ToolkitData.Task(); daily.title = "Täglich";
				daily.daily = true; daily.done = true; daily.completedDay = java.time.LocalDate.now().minusDays(2).toEpochDay();
				data.tasks.add(daily); ToolkitFeature.updateTasks(System.currentTimeMillis());
				check(!daily.done, "daily task must reset after offline interval");
			} finally {
				data.watches.clear(); data.watches.addAll(watches); data.tasks.clear(); data.tasks.addAll(tasks);
				ToolkitData.save(); ServerCheck.forceHugoSmp = forced; ModConfigManager.CONFIG.toolkit = original;
			}
		});
		}
	}
	private static void check(boolean value, String message) { if (!value) throw new AssertionError(message); }
}
