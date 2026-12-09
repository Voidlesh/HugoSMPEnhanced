package com.hugosmpenhanced.client.settings;

import com.hugosmpenhanced.client.HugoSmpEnhancedClient;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/**
 * Colours and small drawing helpers of the settings menu. Warm stone surfaces throughout; colour
 * only where you click: sage for "on", amber for buttons and the selection, red for deleting.
 */
public final class Theme {
	public static final int FRAME = 0xE521201B;
	public static final int FRAME_BORDER = 0xFF655B48;
	public static final int SIDEBAR = 0xF5211F1A;
	public static final int SECTION = 0xA638342A;
	public static final int SECTION_BORDER = 0xFF595142;
	public static final int DIVIDER = 0x184F493E;
	public static final int ROW_HOVER = 0x16E7BE74;
	public static final int SELECTED = 0xFF403725;

	public static final int TEXT = 0xFFF1ECE2;
	public static final int TEXT_DIM = 0xFFD0C8BA;
	public static final int MUTED = 0xFFB5AEA0;
	public static final int FAINT = 0xFF999080;
	public static final int WHITE = 0xFFFFFFFF;

	public static final int GOLD = 0xFFE7BE74;
	public static final int GOLD_FILL = 0x46E7BE74;
	public static final int GREEN = 0xFF90B397;
	public static final int GREEN_EDGE = 0xFF334D3A;
	public static final int RED = 0xFFDC3C3C;
	public static final int RED_FILL = 0x5A781919;
	public static final int RED_TEXT = 0xFFFF7878;

	public static final int FIELD = 0xFF181713;
	public static final int FIELD_BORDER = 0xFF554D40;
	public static final int CONTROL = 0xAF494335;
	public static final int CONTROL_BORDER = 0xFF665D4B;
	public static final int ICON_SURFACE = 0x70312B21;
	public static final int CHIP = 0xFF383228;
	public static final int CHIP_BORDER = 0xFF605442;

	public static final int ICON_ON = 0xFFFFFFFF;
	public static final int ICON_OFF = 0xFFB5AEA0;

	private Theme() {
	}

	public static Identifier sprite(String name) {
		return Identifier.fromNamespaceAndPath(HugoSmpEnhancedClient.MOD_ID, "settings/" + name);
	}

	public static void icon(GuiGraphicsExtractor graphics, String name, int x, int y, int size, int color) {
		graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite(name), x, y, size, size, color);
	}

	/** Rounded pixel-aligned box; fill and border never overlap, preserving translucent surfaces. */
	public static void panel(GuiGraphicsExtractor graphics, int x, int y, int width, int height, int fill, int border) {
		if (width < 2 || height < 2) return;
		int right = x + width;
		int bottom = y + height;
		int radius = Math.min(4, Math.min(width, height) / 3);
		for (int row = 0; row < radius; row++) {
			int inset = row == 0 ? radius - 1 : row == 1 ? 1 : 0;
			int left = x + inset;
			int end = right - inset;
			for (int yy : new int[] {y + row, bottom - 1 - row}) {
				if (border == 0) {
					graphics.fill(left, yy, end, yy + 1, fill);
				} else if (row == 0) {
					graphics.fill(left, yy, end, yy + 1, border);
				} else {
					int previousInset = row == 1 ? radius - 1 : row == 2 ? 1 : 0;
					int edge = Math.max(1, previousInset - inset);
					graphics.fill(left, yy, left + edge, yy + 1, border);
					graphics.fill(end - edge, yy, end, yy + 1, border);
					graphics.fill(left + edge, yy, end - edge, yy + 1, fill);
				}
			}
		}
		int edge = border == 0 ? 0 : 1;
		graphics.fill(x + edge, y + radius, right - edge, bottom - radius, fill);
		if (border == 0) return;
		graphics.fill(x, y + radius, x + 1, bottom - radius, border);
		graphics.fill(right - 1, y + radius, right, bottom - radius, border);
	}

	public static void toggle(GuiGraphicsExtractor graphics, int x, int y, boolean on, boolean hovered) {
		if (on) {
			panel(graphics, x, y, 22, 11, GREEN, GREEN_EDGE);
			graphics.fill(x + 13, y + 2, x + 20, y + 9, WHITE);
		} else {
			panel(graphics, x, y, 22, 11, hovered ? 0xFF2A2A2A : CONTROL, hovered ? 0xFF7A7A7A : CONTROL_BORDER);
			graphics.fill(x + 2, y + 2, x + 9, y + 9, 0xFF828282);
		}
	}

	/** Small pixel glyphs drawn from patterns ('#' = pixel). */
	public static void glyph(GuiGraphicsExtractor graphics, String[] pattern, int x, int y, int color) {
		for (int row = 0; row < pattern.length; row++) {
			String line = pattern[row];
			for (int col = 0; col < line.length(); col++) {
				if (line.charAt(col) == '#') {
					graphics.fill(x + col, y + row, x + col + 1, y + row + 1, color);
				}
			}
		}
	}

	public static final String[] CROSS = {"#...#", ".#.#.", "..#..", ".#.#.", "#...#"};
	public static final String[] PLUS = {"..#..", "..#..", "#####", "..#..", "..#.."};
	public static final String[] CHEVRON = {"#...", ".#..", "..#.", ".#..", "#..."};
	public static final String[] DOWN = {"#####", ".###.", "..#.."};
	public static final String[] RESET = {"..#..", ".####", "#.#.#", "#...#", ".###."};
}
