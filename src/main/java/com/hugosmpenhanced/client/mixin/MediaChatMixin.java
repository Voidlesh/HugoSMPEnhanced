package com.hugosmpenhanced.client.mixin;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import com.hugosmpenhanced.client.feature.media.SevenTv;
import net.minecraft.client.gui.ActiveTextCollector;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.TextAlignment;
import net.minecraft.util.FormattedCharSequence;

/** Local rendering only: signed messages and the server-bound chat text remain untouched. */
public final class MediaChatMixin {
	private MediaChatMixin() { }
	@Mixin(targets = "net.minecraft.client.gui.components.ChatComponent$DrawingBackgroundGraphicsAccess")
	public abstract static class Background {
		@Shadow @Final private GuiGraphicsExtractor graphics;
		@Redirect(method = "handleMessage", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/gui/ActiveTextCollector;accept(Lnet/minecraft/client/gui/TextAlignment;IILnet/minecraft/client/gui/ActiveTextCollector$Parameters;Lnet/minecraft/util/FormattedCharSequence;)V"))
		private void hse$emoteLine(ActiveTextCollector collector, TextAlignment alignment, int x, int y,
			ActiveTextCollector.Parameters parameters, FormattedCharSequence text) {
			SevenTv.renderLine(this.graphics, collector, alignment, x, y, parameters, text);
		}
	}
	@Mixin(targets = "net.minecraft.client.gui.components.ChatComponent$DrawingFocusedGraphicsAccess")
	public abstract static class Focused {
		@Shadow @Final private GuiGraphicsExtractor graphics;
		@Redirect(method = "handleMessage", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/gui/ActiveTextCollector;accept(Lnet/minecraft/client/gui/TextAlignment;IILnet/minecraft/client/gui/ActiveTextCollector$Parameters;Lnet/minecraft/util/FormattedCharSequence;)V"))
		private void hse$emoteLine(ActiveTextCollector collector, TextAlignment alignment, int x, int y,
			ActiveTextCollector.Parameters parameters, FormattedCharSequence text) {
			SevenTv.renderLine(this.graphics, collector, alignment, x, y, parameters, text);
		}
	}
}
