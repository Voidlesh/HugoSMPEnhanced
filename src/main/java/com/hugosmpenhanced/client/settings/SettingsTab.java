package com.hugosmpenhanced.client.settings;

import java.util.List;

/** A tab at the top of a category, holding one or more sections. */
public record SettingsTab(String name, List<SettingsSection> sections, String icon, String description) {
	public SettingsTab(String name, List<SettingsSection> sections) {
		this(name, sections, "general", name);
	}
	public SettingsTab(String name, SettingsSection... sections) {
		this(name, List.of(sections));
	}
}
