package com.hugosmpenhanced.client.feature.toolkit;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import com.hugosmpenhanced.client.util.JsonStore;

public final class ToolkitData {
	public static final class Task {
		public String id = UUID.randomUUID().toString();
		public String title = "";
		public boolean daily;
		public boolean done;
		public long completedDay;
		public long due;
		public boolean notified;
		public void toggle() {
			done = !done;
			completedDay = LocalDate.now().toEpochDay();
		}
	}
	public static final class Watch {
		public String key;
		public String variant;
		public String label;
		public boolean orders;
		public double threshold;
		public boolean enabled = true;
		public transient long lastAlert;
	}
	public record Death(long at, int x, int y, int z, String dimension, String server) { }
	public static final class Data {
		public List<Task> tasks = new ArrayList<>();
		public List<Watch> watches = new ArrayList<>();
		public List<Death> deaths = new ArrayList<>();
	}
	private static final JsonStore<Data> STORE = new JsonStore<>("allround-tools.json", Data.class, Data::new);
	private static Data data;
	private ToolkitData() { }
	public static Data get() {
		if (data == null) {
			data = STORE.load();
			if (data.tasks == null) data.tasks = new ArrayList<>();
			if (data.watches == null) data.watches = new ArrayList<>();
			if (data.deaths == null) data.deaths = new ArrayList<>();
			data.tasks.removeIf(t -> t == null || t.title == null);
			data.watches.removeIf(w -> w == null || w.key == null || w.label == null || !Double.isFinite(w.threshold) || w.threshold <= 0);
			data.deaths.removeIf(d -> d == null || d.dimension() == null || d.server() == null);
		}
		return data;
	}
	public static void save() { STORE.save(get()); }
	public static void flush() { if (data != null) STORE.saveNow(data); }
}
