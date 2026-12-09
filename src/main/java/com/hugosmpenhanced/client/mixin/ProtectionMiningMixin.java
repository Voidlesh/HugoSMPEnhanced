package com.hugosmpenhanced.client.mixin;

import com.hugosmpenhanced.client.feature.protection.ProtectionFeature;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Both first-click and held-click mining are checked; combat input is deliberately untouched. */
@Mixin(MultiPlayerGameMode.class)
public abstract class ProtectionMiningMixin {
	@Inject(method = {"startDestroyBlock", "continueDestroyBlock"}, at = @At("HEAD"), cancellable = true)
	private void hugosmpenhanced$protectTool(BlockPos pos, Direction direction, CallbackInfoReturnable<Boolean> cir) {
		if (ProtectionFeature.preventMining()) {
			((MultiPlayerGameMode) (Object) this).stopDestroyBlock();
			cir.setReturnValue(false);
		}
	}
}
