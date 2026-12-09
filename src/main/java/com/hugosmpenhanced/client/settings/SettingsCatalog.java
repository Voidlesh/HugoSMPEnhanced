package com.hugosmpenhanced.client.settings;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Presentation groups reuse every original section and keep old deep links working. */
public final class SettingsCatalog {
	private record Source(String category, String tab) { }
	private record Module(String name, String icon, String description, List<Source> sources) { }
	private record Group(String name, String icon, String description, List<Module> modules) { }
	public record Target(int category, int tab, SettingsSection section) { }
	private static final Map<Source, Target> ALIASES = new HashMap<>();

	private SettingsCatalog() { }

	private static Source from(String category, String tab) { return new Source(category, tab); }
	private static Module module(String name, String icon, String description, Source... sources) {
		return new Module(name, "modules/" + icon, description, List.of(sources));
	}
	private static Group group(String name, String icon, String description, Module... modules) {
		return new Group(name, "modules/" + icon, description, List.of(modules));
	}

	private static List<Group> groups() {
		return List.of(
			group("Streamer & Medien", "stream", "Streams, Emotes, Lyrics und Privatsphäre",
				module("Streamer-Tools", "stream", "Auktion, Giveaway & Glücksrad", from("Werkzeuge", "Streamer")),
				module("Stream-Schutz", "privacy", "Namen & Koordinaten verbergen", from("Allgemein", "Streamer-Modus"), from("Allgemein", "Anti-Leak")),
				module("Twitch & 7TV", "emotes", "Animierte Emotes im Chat", from("Medien", "Twitch & 7TV")),
				module("Lyrics", "lyrics", "Liedtexte im Spiel", from("Medien", "Lyrics"))),
			group("Farmen", "farm", "Ertrag, Lager und Verkauf",
				module("Farm-Tracker", "farm", "Ertrag & Werkzeug-Warnungen", from("Wirtschaft", "Farm")),
				module("Spawner-Lager", "storage", "Füllstand & Erinnerungen", from("Wirtschaft", "Spawner-Lager")),
				module("Entity-Heatmap", "heatmap", "Mobs & Items im Überblick", from("Werkzeuge", "Heatmap")),
				module("Verkaufs-Assistent", "sell", "Verkaufsregeln & AFK-Farm", from("Inventar & Handel", "Verkaufen"))),
			group("PvP & Schutz", "pvp", "Kampfanzeigen und sichere Items",
				module("PvP-HUD", "pvp", "Kampfübersicht", from("PvP", "PvP-HUD")),
				module("PvP-Darstellung", "crosshair", "Crosshair, Treffer & Totem", from("PvP", "PvP-Darstellung")),
				module("Itemschutz", "shield", "Tool Guard & wertvolle Items", from("Schutz & Sound", "Itemschutz")),
				module("Todesprotokoll", "death", "Position & Zeitpunkt", from("Allround", "Todesprotokoll"))),
			group("Handel", "auction", "Preise, Angebote und Einnahmen",
				module("Auktionshaus", "auction", "Suche & Preisvergleich", from("Inventar & Handel", "Auktionshaus")),
				module("Preisalarme", "alarm", "Zielpreise beobachten", from("Allround", "Preisalarme")),
				module("Geld & Zahlungen", "wallet", "Kontostand & Zahlungs-Log", from("Wirtschaft", "Geld"), from("Wirtschaft", "Zahlungen")),
				module("Aufträge", "orders", "Lieferungen & Ertrag", from("Wirtschaft", "Aufträge")),
				module("Spawner-Preise", "prices", "Ankauf & Verkauf", from("Inventar & Handel", "Spawner")),
				module("Spawner-Rechner", "calculator", "Ertrag & Amortisation", from("Allround", "Spawner-Rechner"))),
			group("Chat & Spieler", "messages", "Unterhaltungen, Anzeigen und Teleportation",
				module("Nachrichten", "messages", "Privatnachrichten & zweiter Chat", from("Chat", "Nachrichten")),
				module("Erwähnungen", "alerts", "Stichwort-Alarme & Hinweise", from("Chat", "Erwähnungen"), from("Chat", "Stichwörter")),
				module("Chat-Werkzeuge", "filter", "Filter, Rechner & Verlauf", from("Chat", "Filter"), from("Chat", "Rechner")),
				module("HugoGuard", "guard", "Spieler prüfen & Clan-Schutz", from("Spieler", "HugoGuard")),
				module("Nametags", "players", "Tabliste & Spieleranzeigen", from("Spieler", "Nametags"), from("Spieler", "Tabliste")),
				module("TPA-Anfragen", "teleport", "Teleport-Hinweise & Annahme", from("Chat", "TPA"))),
			group("Inventar & Extras", "inventory", "Ordnung und kreative Werkzeuge",
				module("Inventar", "inventory", "Buttons & gespeicherte Layouts", from("Inventar & Handel", "Inventar"), from("Inventar & Handel", "Layouts")),
				module("Farbcodes", "palette", "Farben, Verläufe & Vorlagen", from("Chat", "Farben")),
				module("Notizen", "notes", "Notizblock & angeheftete Texte", from("Werkzeuge", "Notizen")),
				module("Aufgaben", "tasks", "Aufgaben, Timer & Erinnerungen", from("Allround", "Aufgaben")),
				module("Sitzung", "session", "Spielzeit, Geld & Ertrag", from("Allround", "Sitzung")),
				module("Galerie", "gallery", "Screenshots durchsuchen", from("Werkzeuge", "Galerie"))),
			group("Client", "settings", "Darstellung und Konfiguration",
				module("Anzeige & HUD", "display", "Fullbright, FPS & HUD-Editor", from("Client", "Anzeige")),
				module("Sounds", "sound", "Sound Muffler & Regeln", from("Schutz & Sound", "Sounds")),
				module("Hauptmenü", "home", "Startbildschirm gestalten", from("Allgemein", "Hauptmenü")),
				module("Discord", "discord", "Status & Rich Presence", from("Allgemein", "Discord")),
				module("Tastatur", "keyboard", "Tastenbelegungen im Überblick", from("Werkzeuge", "Tastatur")),
				module("Einstellungen", "settings", "Menü, Updates & Mod-Daten", from("Allgemein", "Menü")))
		);
	}

	public static List<SettingsCategory> regroup(List<SettingsCategory> original) {
		Map<Source, SettingsTab> remaining = new HashMap<>();
		for (SettingsCategory category : original) {
			for (SettingsTab tab : category.tabs()) remaining.put(from(category.name(), tab.name()), tab);
		}
		List<SettingsCategory> result = new ArrayList<>();
		ALIASES.clear();
		for (Group group : groups()) {
			List<SettingsTab> tabs = new ArrayList<>();
			for (Module module : group.modules()) {
				List<SettingsSection> sections = new ArrayList<>();
				for (Source source : module.sources()) {
					SettingsTab tab = remaining.remove(source);
					if (tab == null) throw new IllegalStateException("Missing or repeated settings source: " + source);
					sections.addAll(tab.sections());
					ALIASES.put(source, new Target(result.size(), tabs.size(), tab.sections().getFirst()));
				}
				tabs.add(new SettingsTab(module.name(), sections, module.icon(), module.description()));
			}
			result.add(new SettingsCategory(group.name(), group.icon(), group.description(), List.copyOf(tabs)));
		}
		if (!remaining.isEmpty()) throw new IllegalStateException("Ungrouped settings: " + remaining.keySet());
		return List.copyOf(result);
	}

	/** Old names take precedence, so existing shortcuts still land on the same options. */
	public static Target resolve(String category, String tab) {
		return ALIASES.get(from(category, tab));
	}
}
