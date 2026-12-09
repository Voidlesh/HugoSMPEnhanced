package com.hugosmpenhanced.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.hugosmpenhanced.client.feature.pvp.PvpFeature;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
//? if v263
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
//? else
import com.mojang.blaze3d.pipeline.RenderPipeline;
//? end

@Mixin(Hud.class)
public abstract class PvpCrosshairMixin {
	@WrapOperation(
		//? if modern
		method = "extractCrosshair",
		//? else
		method = "renderCrosshair",
		//? end
		at = @At(value = "INVOKE", ordinal = 0,
			//? if v263
			target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V"))
			//? elif modern
			target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V"))
			//? else
			target = "Lnet/minecraft/client/gui/GuiGraphics;blitSprite(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V"))
			//? end
	private void hugosmpenhanced$crosshair(GuiGraphicsExtractor graphics, RenderPipeline pipeline, Identifier sprite,
		int x, int y, int width, int height, Operation<Void> original) {
		// Replace only the crosshair sprite, preserving Minecraft's attack cooldown indicator.
		if (!PvpFeature.drawCrosshair(graphics)) original.call(graphics, pipeline, sprite, x, y, width, height);
	}
}
