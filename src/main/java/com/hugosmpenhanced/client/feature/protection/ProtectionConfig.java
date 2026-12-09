package com.hugosmpenhanced.client.feature.protection;

import java.util.ArrayList;
import java.util.List;

/** Client-side safety and sound preferences. No server actions are automated. */
public final class ProtectionConfig {
	public boolean toolGuard = true;
	public int durabilityPercent = 5;
	public List<String> guardedTools = new ArrayList<>(List.of(
		"minecraft:diamond_pickaxe", "minecraft:netherite_pickaxe",
		"minecraft:diamond_axe", "minecraft:netherite_axe",
		"minecraft:diamond_shovel", "minecraft:netherite_shovel",
		"minecraft:diamond_hoe", "minecraft:netherite_hoe"));
	public boolean itemProtection = true;
	public boolean protectNamed = true;
	public boolean protectEnchanted = true;
	public boolean protectFilled = true;
	public boolean protectTransfers = false;
	public boolean protectDirectSellCommands = true;
	public List<String> protectedItems = new ArrayList<>();
	public boolean muffler = false;
	public int hostileVolume = 100;
	public int passiveVolume = 100;
	public int blockVolume = 100;
	public int ambientVolume = 100;
	public int weatherVolume = 100;
	/** Exact sound id followed by = and a volume from 0 to 100. */
	public List<String> soundRules = new ArrayList<>();
}
