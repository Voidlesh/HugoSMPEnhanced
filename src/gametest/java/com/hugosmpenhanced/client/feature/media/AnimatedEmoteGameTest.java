package com.hugosmpenhanced.client.feature.media;

import java.awt.image.BufferedImage;
import java.util.List;
import com.hugosmpenhanced.client.config.ModConfigManager;
import com.hugosmpenhanced.client.util.ServerCheck;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.network.chat.Component;

/** Offline evidence of actual inline atlas rendering and the static-mode switch. */
@SuppressWarnings("UnstableApiUsage")
public final class AnimatedEmoteGameTest implements FabricClientGameTest {
	@Override public void runTest(ClientGameTestContext context) {
		MediaConfig[] previous = new MediaConfig[1];
		boolean[] forced = new boolean[1];
		EmoteAnimation animation = new EmoteAnimation(List.of(
			new EmoteAnimation.Frame(frame(0xFFFF3030), 1000),
			new EmoteAnimation.Frame(frame(0xFF30FF30), 1000)), 0);
		try (var world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			context.runOnClient(client -> {
				previous[0] = ModConfigManager.CONFIG.media; forced[0] = ServerCheck.forceHugoSmp;
				ModConfigManager.CONFIG.media = new MediaConfig(); ServerCheck.forceHugoSmp = true;
				ModConfigManager.CONFIG.media.chatEmotes = true;
				install(animation);
				//? if modern
				client.gui.hud.getChat().addClientSystemMessage(Component.literal("Animationstest: AnimProbe"));
				//? else
				client.gui.getChat().addMessage(Component.literal("Animationstest: AnimProbe"));
				//? end
				check(SevenTv.seekForTest(100) == 0, "First frame must be selected");
			});
			context.waitTicks(2); context.takeScreenshot("emote-animation-red");
			context.runOnClient(client -> check(SevenTv.seekForTest(1300) == 1, "Animation must select the green second frame"));
			context.waitTicks(2); context.takeScreenshot("emote-animation-green");
			context.runOnClient(client -> {
				ModConfigManager.CONFIG.media.animateEmotes = false;
				install(animation);
				check(SevenTv.seekForTest(1300) == 0, "Disabled animations must stay on the first frame");
			});
			context.waitTicks(2); context.takeScreenshot("emote-animation-disabled");
		} finally {
			context.runOnClient(client -> {
				SevenTv.clearForTest();
				if (previous[0] != null) ModConfigManager.CONFIG.media = previous[0];
				ServerCheck.forceHugoSmp = forced[0];
			});
		}
	}
	private static void install(EmoteAnimation animation) {
		try { SevenTv.installForTest("AnimProbe", animation); }
		catch (java.io.IOException e) { throw new AssertionError("Could not upload animation fixture", e); }
	}
	private static BufferedImage frame(int color) {
		BufferedImage image = new BufferedImage(8, 8, BufferedImage.TYPE_INT_ARGB);
		for (int y = 0; y < 8; y++) for (int x = 0; x < 8; x++) image.setRGB(x, y, color);
		return image;
	}
	private static void check(boolean condition, String message) { if (!condition) throw new AssertionError(message); }
}
