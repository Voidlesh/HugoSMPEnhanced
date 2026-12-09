package com.hugosmpenhanced.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import com.hugosmpenhanced.client.feature.pvp.PvpConfig;
import com.hugosmpenhanced.client.feature.pvp.PvpFeature;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.InteractionHand;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.HumanoidArm;
//? if v263
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
//? else
import net.minecraft.client.renderer.ItemInHandRenderer;
//? end

//? if v263
@Mixin(FirstPersonHandsAndItemsRenderer.class)
//? else
@Mixin(ItemInHandRenderer.class)
//? end
public abstract class PvpTotemHandMixin {
	//? if v262
	@Inject(method = "submitArmWithItem", at = @At("HEAD"))
	//? else
	@Inject(method = "renderArmWithItem", at = @At("HEAD"))
	//? end
	private void hugosmpenhanced$moveTotem(CallbackInfo ci, @Local(argsOnly = true) PoseStack poseStack,
		@Local(argsOnly = true) ItemStack stack, @Local(argsOnly = true) InteractionHand hand) {
		// Always balance this pose, including the vanilla path. The called method has its own inner pose.
		poseStack.pushPose();
		if (!PvpFeature.active() || !stack.is(Items.TOTEM_OF_UNDYING)) return;
		PvpConfig.HandPosition position = PvpFeature.config().totemHand;
		int direction = 1;
		if (Minecraft.getInstance().player != null) {
			boolean rightHanded = Minecraft.getInstance().player.getMainArm() == HumanoidArm.RIGHT;
			direction = (hand == InteractionHand.MAIN_HAND) == rightHanded ? 1 : -1;
		}
		if (position == PvpConfig.HandPosition.FORWARD) poseStack.translate(0.0F, 0.08F, -0.24F);
		if (position == PvpConfig.HandPosition.LOWER) poseStack.translate(0.0F, -0.22F, 0.0F);
		if (position == PvpConfig.HandPosition.OUTSIDE) poseStack.translate(direction * 0.20F, -0.06F, 0.0F);
	}

	//? if v262
	@Inject(method = "submitArmWithItem", at = @At("RETURN"))
	//? else
	@Inject(method = "renderArmWithItem", at = @At("RETURN"))
	//? end
	private void hugosmpenhanced$restorePose(CallbackInfo ci, @Local(argsOnly = true) PoseStack poseStack) {
		poseStack.popPose();
	}
}
