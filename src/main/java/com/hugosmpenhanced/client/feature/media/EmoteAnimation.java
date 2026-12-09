package com.hugosmpenhanced.client.feature.media;

import java.awt.image.BufferedImage;
import java.util.List;
import java.util.Objects;

/** Decoded, composited frames. Uploaders can retain only {@link Timing} after packing an atlas. */
public final class EmoteAnimation {
	public record Frame(BufferedImage image, int durationMs) {
		public Frame {
			Objects.requireNonNull(image, "image");
			if (durationMs <= 0) throw new IllegalArgumentException("Frame duration must be positive");
		}
	}

	/** Frame selection without retaining pixel data. A loop count of zero means infinite playback. */
	public static final class Timing {
		private final int[] durations;
		private final long[] ends;
		private final int loopCount;
		private final long durationMs;
		public Timing(int[] durationsMs, int loopCount) {
			if (durationsMs.length == 0 || loopCount < 0) throw new IllegalArgumentException("Empty/invalid animation");
			this.durations = durationsMs.clone();
			this.ends = new long[this.durations.length];
			long total = 0;
			for (int i = 0; i < this.durations.length; i++) {
				if (this.durations[i] <= 0) throw new IllegalArgumentException("Frame duration must be positive");
				total = Math.addExact(total, this.durations[i]);
				this.ends[i] = total;
			}
			this.durationMs = total;
			this.loopCount = loopCount;
		}
		public int frameCount() { return this.durations.length; }
		public int loopCount() { return this.loopCount; }
		public long durationMs() { return this.durationMs; }
		public int[] durationsMs() { return this.durations.clone(); }
		public int frameIndexAt(long elapsedMs) {
			long elapsed = Math.max(0, elapsedMs);
			// Division avoids overflowing duration * loopCount for arbitrary callers.
			if (this.loopCount > 0 && elapsed / this.durationMs >= this.loopCount) return this.ends.length - 1;
			long local = elapsed % this.durationMs;
			int low = 0, high = this.ends.length - 1;
			while (low < high) {
				int mid = (low + high) >>> 1;
				if (local < this.ends[mid]) high = mid;
				else low = mid + 1;
			}
			return low;
		}
	}

	private final List<Frame> frames;
	private final Timing timing;
	public EmoteAnimation(List<Frame> frames, int loopCount) {
		this.frames = List.copyOf(frames);
		if (this.frames.isEmpty()) throw new IllegalArgumentException("Empty animation");
		int width = this.frames.getFirst().image().getWidth(), height = this.frames.getFirst().image().getHeight();
		for (Frame frame : this.frames) {
			if (frame.image().getWidth() != width || frame.image().getHeight() != height)
				throw new IllegalArgumentException("Frames must share a canvas");
		}
		this.timing = new Timing(this.frames.stream().mapToInt(Frame::durationMs).toArray(), loopCount);
	}
	public List<Frame> frames() { return this.frames; }
	public int width() { return this.frames.getFirst().image().getWidth(); }
	public int height() { return this.frames.getFirst().image().getHeight(); }
	public int loopCount() { return this.timing.loopCount(); }
	public long durationMs() { return this.timing.durationMs(); }
	public int frameIndexAt(long elapsedMs) { return this.timing.frameIndexAt(elapsedMs); }
	public Timing timing() { return this.timing; }
}
