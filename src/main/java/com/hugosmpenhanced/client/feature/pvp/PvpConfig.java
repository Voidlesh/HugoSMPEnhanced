package com.hugosmpenhanced.client.feature.pvp;

import com.hugosmpenhanced.client.settings.Labeled;
import net.minecraft.network.chat.Component;

/** Client-only presentation; never performs combat actions. */
public final class PvpConfig {
	public boolean hud = false;
	public boolean armor = true;
	public boolean effects = true;
	public boolean supplies = true;
	public boolean pops = true;
	public Crosshair crosshair = Crosshair.VANILLA;
	public Palette crosshairColor = Palette.WHITE;
	public int crosshairSize = 4;
	public Palette hitColor = Palette.VANILLA;
	public Palette popColor = Palette.VANILLA;
	public PopEffect popEffect = PopEffect.VANILLA;
	public HandPosition totemHand = HandPosition.VANILLA;
	public TexturePreset texturePreset = TexturePreset.VANILLA;

	public enum Crosshair implements Labeled {
		VANILLA("Minecraft"), CROSS("Kreuz"), DOT("Punkt"), BRACKETS("Klammern"), DIAMOND("Raute");
		private final String name;
		Crosshair(String name) { this.name = name; }
		public Component getDisplayName() { return Component.literal(this.name); }
	}

	public enum Palette implements Labeled {
		VANILLA("Minecraft", 0xFFFFFFFF), WHITE("Weiß", 0xFFFFFFFF), MINT("Mint", 0xFF63EDC5),
		GOLD("Gold", 0xFFFFC83D), VIOLET("Violett", 0xFFB18CFF), RED("Rot", 0xFFFF6464);
		private final String name;
		public final int argb;
		Palette(String name, int argb) { this.name = name; this.argb = argb; }
		public Component getDisplayName() { return Component.literal(this.name); }
	}

	public enum PopEffect implements Labeled {
		VANILLA("Minecraft"), COMPACT("Kompakt"), BORDER("Farbrand"), QUIET("Ohne Pop-Partikel");
		private final String name;
		PopEffect(String name) { this.name = name; }
		public Component getDisplayName() { return Component.literal(this.name); }
	}

	public enum HandPosition implements Labeled {
		VANILLA("Minecraft"), FORWARD("Nach vorne"), LOWER("Tiefer"), OUTSIDE("Nach außen");
		private final String name;
		HandPosition(String name) { this.name = name; }
		public Component getDisplayName() { return Component.literal(this.name); }
	}

	public enum TexturePreset implements Labeled {
		VANILLA("Minecraft / Ressourcenpaket"), MINT("Mint-Totem"), GOLD("Gold-Totem"), VIOLET("Violett-Totem");
		private final String name;
		TexturePreset(String name) { this.name = name; }
		public Component getDisplayName() { return Component.literal(this.name); }
	}
}
