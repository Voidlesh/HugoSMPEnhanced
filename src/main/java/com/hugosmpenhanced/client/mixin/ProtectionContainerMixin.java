package com.hugosmpenhanced.client.mixin;

import com.hugosmpenhanced.client.feature.protection.ProtectionFeature;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Intercepts every vanilla inventory click path before local mutation and packet transmission. */
@Mixin(MultiPlayerGameMode.class)
public abstract class ProtectionContainerMixin {
	//? if modern
	@Inject(method = "handleContainerInput", at = @At("HEAD"), cancellable = true)
	//? else
	@Inject(method = "handleInventoryMouseClick", at = @At("HEAD"), cancellable = true)
	//? end
	private void hugosmpenhanced$protectInventory(int containerId, int slotId, int button, ContainerInput type, Player player, CallbackInfo ci) {
		if (ProtectionFeature.preventContainerInput(slotId, type, player) || ProtectionFeature.preventSwap(slotId, button, type, player)) {
			ci.cancel();
		}
	}

	@Inject(method = "handleCreativeModeItemDrop", at = @At("HEAD"), cancellable = true)
	private void hugosmpenhanced$protectCreativeDrop(ItemStack stack, CallbackInfo ci) {
		if (ProtectionFeature.preventDrop(stack)) ci.cancel();
	}
}
