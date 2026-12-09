package com.hugosmpenhanced.client.feature.media;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Pattern;

/** Timestamp-only LRC parser. Handles repeated timestamps and file-level offsets. */
public final class LrcTimeline {
	private static final Pattern TIME = Pattern.compile("\\[(\\d{1,3}):(\\d{2})(?:[.:](\\d{1,3}))?\\]");
	private static final Pattern OFFSET = Pattern.compile("\\[offset:([+-]?\\d{1,8})\\]", Pattern.CASE_INSENSITIVE);
	public record Line(long millis, String text) { }
	private LrcTimeline() { }
	public static List<Line> parse(String lrc) {
		if (lrc == null) return List.of();
		long offset = 0;
		var offsetMatch = OFFSET.matcher(lrc);
		if (offsetMatch.find()) offset = Long.parseLong(offsetMatch.group(1));
		List<Line> lines = new ArrayList<>();
		for (String raw : lrc.split("\\R")) {
			var matcher = TIME.matcher(raw);
			List<Long> times = new ArrayList<>();
			int end = 0;
			while (matcher.find()) {
				int seconds = Integer.parseInt(matcher.group(2));
				if (seconds >= 60) continue;
				String fraction = matcher.group(3);
				long ms = fraction == null ? 0 : Integer.parseInt((fraction + "000").substring(0, 3));
				// LRC's positive file offset advances the words, rather than delaying them.
				times.add(Integer.parseInt(matcher.group(1)) * 60_000L + seconds * 1000L + ms - offset);
				end = matcher.end();
			}
			String text = raw.substring(end).strip();
			for (long time : times) lines.add(new Line(Math.max(0, time), text));
		}
		lines.sort(Comparator.comparingLong(Line::millis));
		return List.copyOf(lines);
	}
	public static int activeIndex(List<Line> lines, long elapsed) {
		int low = 0, high = lines.size() - 1, result = -1;
		while (low <= high) {
			int mid = (low + high) >>> 1;
			if (lines.get(mid).millis() <= elapsed) { result = mid; low = mid + 1; }
			else high = mid - 1;
		}
		return result;
	}
}
