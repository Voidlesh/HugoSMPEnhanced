package com.hugosmpenhanced.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import com.hugosmpenhanced.client.feature.pvp.PvpConfig;
import com.hugosmpenhanced.client.feature.pvp.PvpFeature;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.ARGB;

/** Changes the player's model tint while hurt, retaining vanilla white overlays and all other mobs. */
@Mixin(LivingEntityRenderer.class)
public abstract class PvpHitColorMixin {
	private static boolean hugosmpenhanced$colored(LivingEntityRenderState state) {
		return state instanceof AvatarRenderState && state.hasRedOverlay && PvpFeature.active()
			&& PvpFeature.config().hitColor != null && PvpFeature.config().hitColor != PvpConfig.Palette.VANILLA;
	}

	@Inject(method = "getModelTint", at = @At("RETURN"), cancellable = true)
	private void hugosmpenhanced$hitTint(LivingEntityRenderState state, CallbackInfoReturnable<Integer> cir) {
		if (hugosmpenhanced$colored(state)) cir.setReturnValue(ARGB.multiply(cir.getReturnValue(), PvpFeature.config().hitColor.argb));
	}

	@Inject(method = "getOverlayCoords", at = @At("RETURN"), cancellable = true)
	private static void hugosmpenhanced$removeRed(LivingEntityRenderState state, float white, CallbackInfoReturnable<Integer> cir) {
		if (hugosmpenhanced$colored(state)) cir.setReturnValue(OverlayTexture.pack(OverlayTexture.u(white), OverlayTexture.v(false)));
	}
}
