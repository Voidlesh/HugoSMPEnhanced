package com.hugosmpenhanced.test;

import java.util.ArrayList;
import com.hugosmpenhanced.client.config.ModConfig;
import com.hugosmpenhanced.client.config.ModConfigManager;
import com.hugosmpenhanced.client.feature.auction.AuctionMarket;
import com.hugosmpenhanced.client.feature.auction.AuctionPriceMemory;
import com.hugosmpenhanced.client.feature.farm.FarmTracker;
import com.hugosmpenhanced.client.feature.toolkit.*;
import com.hugosmpenhanced.client.settings.SettingsScreen;
import com.hugosmpenhanced.client.util.ServerCheck;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;

/** Real-client regression: named order books, tracker resets, screen rendering and death transition. */
@SuppressWarnings("UnstableApiUsage")
public final class AllroundUiGameTest implements FabricClientGameTest {
	@Override public void runTest(ClientGameTestContext context) {
		ModConfig[] previous = new ModConfig[1];
		boolean[] forced = new boolean[1];
		var deaths = new ArrayList<>(ToolkitData.get().deaths);
		var watches = new ArrayList<>(ToolkitData.get().watches);
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			context.runOnClient(client -> {
				previous[0] = ModConfigManager.CONFIG; forced[0] = ServerCheck.forceHugoSmp;
				ModConfigManager.CONFIG = new ModConfig(); ServerCheck.forceHugoSmp = true;
				ItemStack protectedStack = new ItemStack(Items.COBBLESTONE, 64);
				protectedStack.set(DataComponents.CUSTOM_NAME, Component.literal("Baumaterial"));
				client.player.containerMenu.setCarried(protectedStack);
				check(!com.hugosmpenhanced.client.feature.protection.ProtectionFeature.preventContainerInput(-999,
					net.minecraft.world.inventory.ContainerInput.QUICK_CRAFT, client.player), "Drag distribution must remain available for protected stacks");
				check(com.hugosmpenhanced.client.feature.protection.ProtectionFeature.preventContainerInput(-999,
					net.minecraft.world.inventory.ContainerInput.PICKUP, client.player), "Throwing the same protected stack outside must be blocked");
				client.player.containerMenu.setCarried(ItemStack.EMPTY);
				ToolkitData.get().deaths.clear(); ToolkitData.get().watches.clear();
				var enchantment = client.level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.MENDING);
				ItemStack book = new ItemStack(Items.ENCHANTED_BOOK);
				var stored = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
				stored.set(enchantment, 1); book.set(DataComponents.STORED_ENCHANTMENTS, stored.toImmutable());
				var watch = new ToolkitData.Watch(); watch.key = AuctionPriceMemory.keyOf(book);
				watch.variant = ToolkitFeature.variant(book); watch.label = "Mending"; watch.orders = true; watch.threshold = 100;
				check(watch.variant.contains("minecraft:mending=1"), "Price variants must use stable registry keys");
				ToolkitData.get().watches.add(watch);
				book.set(DataComponents.CUSTOM_NAME, Component.literal("Auftrag: Mending"));
				ToolkitFeature.observe(book, 150, AuctionMarket.ORDERS);
				check(watch.lastAlert > 0, "Named order book must match held enchanted-book watch");
				FarmTracker.reset(); ToolkitFeature.resetSession();
				FarmTracker.add(new ItemStack(Items.DIAMOND), 10);
			});
			context.waitTicks(3);
			context.runOnClient(client -> {
				check(ToolkitFeature.sessionLines().contains("Farm-Items: 10"), "First farm batch missing");
				FarmTracker.reset();
			});
			context.waitTicks(3);
			context.runOnClient(client -> {
				check(ToolkitFeature.sessionLines().contains("Farm-Items: 10"), "Farm reset must preserve session count");
				FarmTracker.add(new ItemStack(Items.DIAMOND), 5);
			});
			context.waitTicks(3);
			context.runOnClient(client -> check(ToolkitFeature.sessionLines().contains("Farm-Items: 15"), "Farm count after reset must accumulate"));
			// Let the deliberately triggered price toasts disappear before taking UI evidence.
			context.waitTicks(140);
			context.runOnClient(client -> client.setScreenAndShow(new SettingsScreen(null).select("PvP", "PvP-HUD")));
			context.waitTicks(3); context.takeScreenshot("allround-pvp-settings");
			context.runOnClient(client -> client.setScreenAndShow(new ToolkitScreen(null, 0)));
			context.waitTicks(3); context.takeScreenshot("allround-tasks");
			context.runOnClient(client -> client.setScreenAndShow(new ToolkitEditorScreen(null, false)));
			context.waitTicks(3); context.takeScreenshot("allround-task-editor");
			context.runOnClient(client -> client.setScreenAndShow(new SpawnerCalculatorScreen(null)));
			context.waitTicks(3); context.takeScreenshot("allround-spawner-calculator");
			context.runOnClient(client -> client.setScreenAndShow(new SettingsScreen(null).select("Medien", "Twitch & 7TV")));
			context.waitTicks(3); context.takeScreenshot("allround-media-settings");
			context.runOnClient(client -> client.setScreenAndShow(null));
			context.runOnClient(client -> {
				var pvp = ModConfigManager.CONFIG.pvp;
				pvp.hud = true;
				pvp.crosshair = com.hugosmpenhanced.client.feature.pvp.PvpConfig.Crosshair.CROSS;
				pvp.crosshairColor = com.hugosmpenhanced.client.feature.pvp.PvpConfig.Palette.MINT;
				pvp.texturePreset = com.hugosmpenhanced.client.feature.pvp.PvpConfig.TexturePreset.MINT;
				pvp.totemHand = com.hugosmpenhanced.client.feature.pvp.PvpConfig.HandPosition.FORWARD;
				client.player.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, new ItemStack(Items.TOTEM_OF_UNDYING));
			});
			context.waitTicks(5); context.takeScreenshot("allround-pvp-active");
			context.runOnClient(client -> client.player.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, ItemStack.EMPTY));
			world.getServer().runCommand("kill @a");
			context.waitTicks(20);
			context.runOnClient(client -> {
				check(ToolkitData.get().deaths.size() == 1, "Death transition must create exactly one entry");
				check(System.currentTimeMillis() - ToolkitData.get().deaths.getFirst().at() < 30_000, "Death time must be current");
			});
			context.waitTicks(10);
			context.runOnClient(client -> check(ToolkitData.get().deaths.size() == 1, "Dead ticks must not duplicate entries"));
		} finally {
			context.runOnClient(client -> {
				if (previous[0] != null) ModConfigManager.CONFIG = previous[0];
				ServerCheck.forceHugoSmp = forced[0];
				ToolkitData.get().deaths.clear(); ToolkitData.get().deaths.addAll(deaths);
				ToolkitData.get().watches.clear(); ToolkitData.get().watches.addAll(watches); ToolkitData.save();
			});
		}
	}
	private static void check(boolean condition, String message) { if (!condition) throw new AssertionError(message); }
}
