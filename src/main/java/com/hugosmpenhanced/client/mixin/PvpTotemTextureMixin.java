package com.hugosmpenhanced.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import com.hugosmpenhanced.client.feature.pvp.PvpConfig;
import com.hugosmpenhanced.client.feature.pvp.PvpFeature;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Only the resolver's local rendering copy is changed. The real inventory and network stack stay untouched. */
@Mixin(ItemModelResolver.class)
public abstract class PvpTotemTextureMixin {
	@ModifyVariable(method = "appendItemLayers", at = @At("HEAD"), argsOnly = true)
	private ItemStack hugosmpenhanced$totemModel(ItemStack stack) {
		if (!stack.is(Items.TOTEM_OF_UNDYING) || !PvpFeature.active()) return stack;
		PvpConfig.TexturePreset preset = PvpFeature.config().texturePreset;
		if (preset == null || preset == PvpConfig.TexturePreset.VANILLA) return stack;
		ItemStack rendered = stack.copy();
		rendered.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath("hugosmpenhanced", "pvp/totem_" + preset.name().toLowerCase(java.util.Locale.ROOT)));
		return rendered;
	}
}
