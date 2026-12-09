package com.hugosmpenhanced.client.settings;

import java.util.ArrayList;
import java.util.List;

/** Geometry shared by rendering and input for the existing category/tab overview. */
public final class SettingsDashboard {
	public static final int GAP = 10;
	public static final int ROW = 40;
	public record Card(int category, int tab, int x, int y, int width, int height) {
		public boolean contains(double mx, double my) {
			return mx >= x && mx < x + width && my >= y && my < y + height;
		}
	}
	public record Group(int category, int x, int y, int width, int height) { }
	private final List<Card> cards = new ArrayList<>();
	private final List<Group> groups = new ArrayList<>();
	private final int height;

	public SettingsDashboard(int width) {
		// Two featured groups above a row of five compact categories, like the reference menu.
		int columns = width >= 740 ? 5 : width >= 540 ? 3 : width >= 360 ? 2 : 1;
		int columnWidth = (width - (columns - 1) * GAP) / columns;
		int[] bottoms = new int[columns];
		List<SettingsCategory> categories = ModSettings.categories();
		for (int c = 0; c < categories.size(); c++) {
			if (c < 2 && width >= 540) {
				int featuredWidth = (width - GAP) / 2;
				int x = c * (featuredWidth + GAP);
				int cardWidth = (featuredWidth - 18) / 2;
				int h = 32 + 2 * ROW;
				this.groups.add(new Group(c, x, 0, featuredWidth, h));
				for (int t = 0; t < categories.get(c).tabs().size(); t++) {
					this.cards.add(new Card(c, t, x + 6 + (t % 2) * (cardWidth + 6), 28 + (t / 2) * ROW,
						cardWidth, categories.get(c).tabs().size() <= 2 ? 2 * ROW - 4 : ROW - 4));
				}
				for (int i = 0; i < columns; i++) bottoms[i] = h + GAP;
				continue;
			}
			int column = 0;
			for (int i = 1; i < columns; i++) {
				if (bottoms[i] < bottoms[column]) column = i;
			}
			int x = column * (columnWidth + GAP);
			int y = bottoms[column];
			int h = 32 + categories.get(c).tabs().size() * ROW;
			this.groups.add(new Group(c, x, y, columnWidth, h));
			for (int t = 0; t < categories.get(c).tabs().size(); t++) {
				this.cards.add(new Card(c, t, x + 6, y + 28 + t * ROW, columnWidth - 12, ROW - 4));
			}
			bottoms[column] = y + h + GAP;
		}
		int max = 0;
		for (int bottom : bottoms) max = Math.max(max, bottom);
		this.height = Math.max(0, max - GAP);
	}

	public List<Card> cards() { return List.copyOf(this.cards); }
	public List<Group> groups() { return List.copyOf(this.groups); }
	public int height() { return this.height; }
}
