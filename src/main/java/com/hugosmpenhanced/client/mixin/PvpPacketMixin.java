package com.hugosmpenhanced.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import com.hugosmpenhanced.client.feature.pvp.PvpFeature;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;

/** Status 35 is the server-confirmed totem activation, not an inventory estimate. */
@Mixin(ClientPacketListener.class)
public abstract class PvpPacketMixin {
	@Inject(method = "handleEntityEvent", at = @At("HEAD"))
	private void hugosmpenhanced$observePop(ClientboundEntityEventPacket packet, CallbackInfo ci) {
		Minecraft client = Minecraft.getInstance();
		if (client.isSameThread() && client.level != null && packet.getEventId() == 35) {
			PvpFeature.observePop(packet.getEntity(client.level));
		}
	}
}
