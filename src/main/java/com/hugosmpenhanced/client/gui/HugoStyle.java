package com.hugosmpenhanced.client.gui;

import com.hugosmpenhanced.client.settings.Theme;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.resources.Identifier;

/**
 * The mod's widget look: a warm dark field with a quiet border and an amber hover state,
 * like a dark search bar. Vanilla widget sprites are swapped for it on the mod's own screens
 * (see {@code GuiGraphicsStyleMixin}).
 */
public final class HugoStyle {
	private static final int FILL = 0xE6302C25;
	private static final int FILL_HOVER = 0xF0403725;
	private static final int FILL_DISABLED = 0xB01D1B17;
	private static final int BORDER = 0xFF605442;
	private static final int BORDER_HOVER = 0xFFE7BE74;
	private static final int BORDER_DISABLED = 0xFF39342C;
	private static final int HANDLE = 0xFFB5A78F;
	private static final int HANDLE_HOVER = 0xFFE7BE74;

	public enum State {
		NORMAL, HOVER, DISABLED
	}

	private HugoStyle() {
	}

	public static void drawBox(GuiGraphicsExtractor graphics, int x, int y, int width, int height, State state) {
		int fill = switch (state) {
			case HOVER -> FILL_HOVER;
			case DISABLED -> FILL_DISABLED;
			default -> FILL;
		};
		int border = switch (state) {
			case HOVER -> BORDER_HOVER;
			case DISABLED -> BORDER_DISABLED;
			default -> BORDER;
		};
		Theme.panel(graphics, x, y, width, height, fill, border);
	}

	public static void drawOutline(GuiGraphicsExtractor graphics, int x, int y, int width, int height, int color) {
		int right = x + width;
		int bottom = y + height;
		graphics.fill(x, y, right, y + 1, color);
		graphics.fill(x, bottom - 1, right, bottom, color);
		graphics.fill(x, y + 1, x + 1, bottom - 1, color);
		graphics.fill(right - 1, y + 1, right, bottom - 1, color);
	}

	/** Whether the screen being shown should use this style instead of the vanilla sprites. */
	public static boolean activeFor(Screen screen) {
		return screen instanceof StyledScreen;
	}

	/**
	 * Draws the replacement for a vanilla widget sprite and returns true, or returns false for
	 * sprites this style does not cover.
	 */
	public static boolean replaceSprite(GuiGraphicsExtractor graphics, Identifier sprite, int x, int y, int width, int height) {
		if (!"minecraft".equals(sprite.getNamespace()) || !activeFor(Minecraft.getInstance().gui.screen())) {
			return false;
		}
		switch (sprite.getPath()) {
			case "widget/button", "widget/text_field", "widget/slider" -> drawBox(graphics, x, y, width, height, State.NORMAL);
			case "widget/button_highlighted", "widget/text_field_highlighted", "widget/slider_highlighted" ->
				drawBox(graphics, x, y, width, height, State.HOVER);
			case "widget/button_disabled" -> drawBox(graphics, x, y, width, height, State.DISABLED);
			case "widget/slider_handle" -> graphics.fill(x + 2, y + 2, x + width - 2, y + height - 2, HANDLE);
			case "widget/slider_handle_highlighted" -> graphics.fill(x + 2, y + 2, x + width - 2, y + height - 2, HANDLE_HOVER);
			default -> {
				return false;
			}
		}
		return true;
	}
}
