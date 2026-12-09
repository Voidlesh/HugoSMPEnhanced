package com.hugosmpenhanced.client.mixin;

import com.hugosmpenhanced.client.feature.protection.ProtectionFeature;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Runs after vanilla's category volume, also when a looping sound updates its volume. */
@Mixin(SoundEngine.class)
public abstract class ProtectionSoundMixin {
	@Inject(method = "calculateVolume(Lnet/minecraft/client/resources/sounds/SoundInstance;)F", at = @At("RETURN"), cancellable = true)
	private void hugosmpenhanced$muffle(SoundInstance sound, CallbackInfoReturnable<Float> cir) {
		float multiplier = ProtectionFeature.soundMultiplier(sound);
		if (multiplier != 1) cir.setReturnValue(cir.getReturnValueF() * multiplier);
	}
}
