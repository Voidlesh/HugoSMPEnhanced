package com.hugosmpenhanced.client.mixin;

import com.hugosmpenhanced.client.feature.protection.ProtectionFeature;
import net.minecraft.client.player.LocalPlayer;
//? if v263
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
//? end
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
//? if v263
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//? else
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
//? end

//? if v263
@Mixin(MultiPlayerGameMode.class)
//? else
@Mixin(LocalPlayer.class)
//? end
public abstract class ProtectionDropMixin {
	//? if v263
	@Inject(method = "dropItem", at = @At("HEAD"), cancellable = true)
	private void hugosmpenhanced$protectDrop(LocalPlayer player, boolean entireStack, CallbackInfo ci) {
		if (ProtectionFeature.preventDrop(player.getMainHandItem())) ci.cancel();
	}
	//? else
	@Inject(method = "drop", at = @At("HEAD"), cancellable = true)
	private void hugosmpenhanced$protectDrop(boolean entireStack, CallbackInfoReturnable<Boolean> cir) {
		LocalPlayer player = (LocalPlayer) (Object) this;
		if (ProtectionFeature.preventDrop(player.getMainHandItem())) cir.setReturnValue(false);
	}
	//? end
}
