package com.hugosmpenhanced.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import com.hugosmpenhanced.client.feature.pvp.PvpConfig;
import com.hugosmpenhanced.client.feature.pvp.PvpFeature;
import net.minecraft.client.particle.TotemParticle;

@Mixin(TotemParticle.class)
public abstract class PvpTotemParticleMixin {
	@Inject(method = "<init>", at = @At("RETURN"))
	private void hugosmpenhanced$totemStyle(CallbackInfo ci) {
		if (!PvpFeature.active()) return;
		TotemParticle particle = (TotemParticle) (Object) this;
		PvpConfig config = PvpFeature.config();
		if (config.popColor != null && config.popColor != PvpConfig.Palette.VANILLA) {
			int color = config.popColor.argb;
			particle.setColor((color >> 16 & 255) / 255f, (color >> 8 & 255) / 255f, (color & 255) / 255f);
		}
		if (config.popEffect == PvpConfig.PopEffect.COMPACT) particle.scale(0.45f);
		if (config.popEffect == PvpConfig.PopEffect.QUIET) particle.remove();
	}
}
