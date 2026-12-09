package com.hugosmpenhanced.client.feature.media;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.metadata.IIOMetadata;
import javax.imageio.metadata.IIOMetadataNode;
import org.w3c.dom.Node;

/** Bounded off-thread decoding of animated WebP/GIF and static images; no Minecraft dependencies. */
public final class EmoteAnimationDecoder {
	public static final int MAX_DIMENSION = 256;
	public static final int MAX_FRAMES = 256;
	public static final int MAX_DECODED_PIXELS = 2_097_152;
	public static final int MAX_INPUT_BYTES = 2_097_152;
	private record WebFrame(int x, int y, int width, int height, int duration, int flags, int offset, int length) { }
	private EmoteAnimationDecoder() { }

	public static EmoteAnimation decode(byte[] bytes) throws IOException {
		if (bytes == null || bytes.length == 0 || bytes.length > MAX_INPUT_BYTES) throw new IOException("Invalid emote byte size");
		if (bytes.length >= 12 && fourCC(bytes, 0).equals("RIFF") && fourCC(bytes, 8).equals("WEBP")) return webp(bytes);
		try (var input = ImageIO.createImageInputStream(new ByteArrayInputStream(bytes))) {
			var readers = ImageIO.getImageReaders(input);
			if (!readers.hasNext()) throw new IOException("Unsupported emote image");
			ImageReader reader = readers.next();
			try {
				reader.setInput(input, false, false);
				if (reader.getFormatName().equalsIgnoreCase("gif")) return gif(reader);
				checkSize(reader.getWidth(0), reader.getHeight(0));
				return still(reader.read(0));
			} finally { reader.dispose(); }
		} catch (RuntimeException e) { throw new IOException("Malformed emote image", e); }
	}

	private static EmoteAnimation webp(byte[] bytes) throws IOException {
		long declared = u32(bytes, 4) + 8;
		if (declared < 12 || declared > bytes.length) throw new IOException("Truncated WebP container");
		int end = (int) declared, width = 0, height = 0, background = 0, loops = 1, count = 0;
		boolean animated = false, sawAnim = false, degrade = false;
		List<WebFrame> frames = new ArrayList<>();
		for (int pos = 12; pos < end;) {
			if (end - pos < 8) throw new IOException("Truncated WebP chunk");
			String type = fourCC(bytes, pos);
			long size = u32(bytes, pos + 4);
			long next = pos + 8L + size + (size & 1);
			if (next > end) throw new IOException("WebP chunk exceeds container");
			int data = pos + 8, length = (int) size;
			if (type.equals("VP8X")) {
				if (length < 10) throw new IOException("Invalid VP8X header");
				animated = (bytes[data] & 2) != 0;
				width = u24(bytes, data + 4) + 1; height = u24(bytes, data + 7) + 1;
				checkSize(width, height);
			} else if (type.equals("ANIM") && animated) {
				if (length < 6 || sawAnim) throw new IOException("Invalid WebP animation header");
				background = (int) u32(bytes, data); // BGRA bytes are ARGB in a little-endian integer.
				loops = u16(bytes, data + 4); sawAnim = true;
			} else if (type.equals("ANMF") && animated) {
				if (!sawAnim || length < 16) throw new IOException("WebP frame without animation header");
				int x = u24(bytes, data) * 2, y = u24(bytes, data + 3) * 2;
				int w = u24(bytes, data + 6) + 1, h = u24(bytes, data + 9) + 1;
				checkBounds(x, y, w, h, width, height);
				count++;
				if (count > MAX_FRAMES || (long) width * height * count > MAX_DECODED_PIXELS) degrade = true;
				if (!degrade) frames.add(new WebFrame(x, y, w, h, delay(u24(bytes, data + 12)), bytes[data + 15] & 3, data + 16, length - 16));
			}
			pos = (int) next;
		}
		if (!animated) return still(readImage(bytes, 0, 0));
		if (frames.isEmpty()) throw new IOException("WebP animation has no frames");
		if (degrade) frames = List.of(frames.getFirst());
		BufferedImage canvas = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
		fill(canvas, 0, 0, width, height, background);
		List<EmoteAnimation.Frame> decoded = new ArrayList<>();
		for (WebFrame frame : frames) {
			BufferedImage image = readImage(webpFrame(bytes, frame), frame.width(), frame.height());
			draw(canvas, image, frame.x(), frame.y(), (frame.flags() & 2) != 0 ? AlphaComposite.Src : AlphaComposite.SrcOver);
			decoded.add(new EmoteAnimation.Frame(copy(canvas), frame.duration()));
			if ((frame.flags() & 1) != 0) fill(canvas, frame.x(), frame.y(), frame.width(), frame.height(), background);
		}
		return new EmoteAnimation(decoded, degrade ? 1 : loops);
	}

	/** Present a frame's compressed subchunks as a complete still WebP to the existing ImageIO codec. */
	private static byte[] webpFrame(byte[] bytes, WebFrame frame) throws IOException {
		ByteArrayOutputStream payload = new ByteArrayOutputStream();
		boolean alpha = false, bitstream = false, lossless = false;
		for (int pos = frame.offset(), end = frame.offset() + frame.length(); pos < end;) {
			if (end - pos < 8) throw new IOException("Truncated WebP frame subchunk");
			String type = fourCC(bytes, pos);
			long length = u32(bytes, pos + 4), next = pos + 8L + length + (length & 1);
			if (next > end) throw new IOException("WebP frame subchunk exceeds frame");
			if (type.equals("ALPH")) {
				if (alpha || bitstream) throw new IOException("Misordered WebP alpha");
				alpha = true; payload.write(bytes, pos, (int) (next - pos));
			} else if (type.equals("VP8 ") || type.equals("VP8L")) {
				if (bitstream) throw new IOException("Multiple WebP frame bitstreams");
				bitstream = true; lossless = type.equals("VP8L"); payload.write(bytes, pos, (int) (next - pos));
			}
			pos = (int) next;
		}
		if (!bitstream || alpha && lossless) throw new IOException("Invalid WebP frame payload");
		ByteArrayOutputStream body = new ByteArrayOutputStream();
		body.writeBytes("WEBP".getBytes(StandardCharsets.US_ASCII));
		if (alpha) {
			body.writeBytes("VP8X".getBytes(StandardCharsets.US_ASCII)); write32(body, 10);
			body.write(0x10); body.writeBytes(new byte[3]); write24(body, frame.width() - 1); write24(body, frame.height() - 1);
		}
		body.writeBytes(payload.toByteArray());
		ByteArrayOutputStream result = new ByteArrayOutputStream();
		result.writeBytes("RIFF".getBytes(StandardCharsets.US_ASCII)); write32(result, body.size()); result.writeBytes(body.toByteArray());
		return result.toByteArray();
	}

	private static EmoteAnimation gif(ImageReader reader) throws IOException {
		Node stream = tree(reader.getStreamMetadata(), "javax_imageio_gif_stream_1.0");
		Node screen = child(stream, "LogicalScreenDescriptor");
		int width = number(screen, "logicalScreenWidth", reader.getWidth(0)), height = number(screen, "logicalScreenHeight", reader.getHeight(0));
		checkSize(width, height);
		int count = reader.getNumImages(true);
		if (count < 1) throw new IOException("GIF has no frames");
		boolean degrade = count > MAX_FRAMES || (long) width * height * count > MAX_DECODED_PIXELS;
		if (degrade) count = 1;
		Node table = child(stream, "GlobalColorTable");
		int bgIndex = number(table, "backgroundColorIndex", -1), background = 0;
		if (table != null) for (Node entry = table.getFirstChild(); entry != null; entry = entry.getNextSibling()) {
			if (entry.getNodeName().equals("ColorTableEntry") && number(entry, "index", -2) == bgIndex)
				background = 0xFF000000 | number(entry, "red", 0) << 16 | number(entry, "green", 0) << 8 | number(entry, "blue", 0);
		}
		BufferedImage canvas = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
		List<EmoteAnimation.Frame> frames = new ArrayList<>();
		int loops = 1;
		for (int i = 0; i < count; i++) {
			Node metadata = tree(reader.getImageMetadata(i), "javax_imageio_gif_image_1.0");
			Node descriptor = child(metadata, "ImageDescriptor"), control = child(metadata, "GraphicControlExtension");
			int x = number(descriptor, "imageLeftPosition", 0), y = number(descriptor, "imageTopPosition", 0);
			int w = reader.getWidth(i), h = reader.getHeight(i);
			checkBounds(x, y, w, h, width, height);
			boolean transparent = attribute(control, "transparentColorFlag", "FALSE").equalsIgnoreCase("TRUE");
			int frameBackground = transparent ? 0 : background;
			if (i == 0) {
				fill(canvas, 0, 0, width, height, frameBackground);
				loops = gifLoops(metadata);
			}
			String disposal = attribute(control, "disposalMethod", "none");
			BufferedImage previous = disposal.equals("restoreToPrevious") ? copy(canvas) : null;
			BufferedImage image = reader.read(i);
			if (image.getWidth() != w || image.getHeight() != h) throw new IOException("GIF frame size changed while reading");
			draw(canvas, image, x, y, AlphaComposite.SrcOver);
			frames.add(new EmoteAnimation.Frame(copy(canvas), delay(number(control, "delayTime", 0) * 10)));
			if (disposal.equals("restoreToBackgroundColor")) fill(canvas, x, y, w, h, frameBackground);
			else if (previous != null) canvas = previous;
		}
		return new EmoteAnimation(frames, degrade ? 1 : loops);
	}

	private static int gifLoops(Node metadata) {
		Node applications = child(metadata, "ApplicationExtensions");
		if (applications != null) for (Node app = applications.getFirstChild(); app != null; app = app.getNextSibling()) {
			if (!(app instanceof IIOMetadataNode node)) continue;
			String id = attribute(app, "applicationID", "");
			if (!id.equals("NETSCAPE") && !id.equals("ANIMEXTS")) continue;
			if (node.getUserObject() instanceof byte[] data && data.length >= 3 && data[0] == 1) {
				int repeats = (data[1] & 255) | (data[2] & 255) << 8;
				return repeats == 0 ? 0 : repeats + 1;
			}
		}
		return 1;
	}
	private static BufferedImage readImage(byte[] bytes, int expectedWidth, int expectedHeight) throws IOException {
		try (var input = ImageIO.createImageInputStream(new ByteArrayInputStream(bytes))) {
			var readers = ImageIO.getImageReaders(input);
			if (!readers.hasNext()) throw new IOException("Emote image decoder unavailable");
			ImageReader reader = readers.next();
			try {
				reader.setInput(input, false, true);
				int width = reader.getWidth(0), height = reader.getHeight(0); checkSize(width, height);
				if (expectedWidth > 0 && (width != expectedWidth || height != expectedHeight)) throw new IOException("WebP frame dimensions do not match container");
				return reader.read(0);
			} finally { reader.dispose(); }
		} catch (RuntimeException e) { throw new IOException("Malformed emote frame", e); }
	}
	private static EmoteAnimation still(BufferedImage image) { return new EmoteAnimation(List.of(new EmoteAnimation.Frame(image, 100)), 1); }
	private static int delay(int ms) { return ms <= 10 ? 100 : Math.max(20, ms); }
	private static void checkSize(int width, int height) throws IOException {
		if (width < 1 || height < 1 || width > MAX_DIMENSION || height > MAX_DIMENSION) throw new IOException("Emote canvas exceeds size limit");
	}
	private static void checkBounds(int x, int y, int width, int height, int canvasWidth, int canvasHeight) throws IOException {
		checkSize(width, height);
		if (x < 0 || y < 0 || (long) x + width > canvasWidth || (long) y + height > canvasHeight) throw new IOException("Emote frame exceeds canvas");
	}
	private static BufferedImage copy(BufferedImage image) {
		BufferedImage result = new BufferedImage(image.getWidth(), image.getHeight(), BufferedImage.TYPE_INT_ARGB);
		draw(result, image, 0, 0, AlphaComposite.Src); return result;
	}
	private static void draw(BufferedImage canvas, BufferedImage image, int x, int y, AlphaComposite composite) {
		Graphics2D graphics = canvas.createGraphics();
		try { graphics.setComposite(composite); graphics.drawImage(image, x, y, null); } finally { graphics.dispose(); }
	}
	private static void fill(BufferedImage image, int x, int y, int width, int height, int argb) {
		Graphics2D graphics = image.createGraphics();
		try { graphics.setComposite(AlphaComposite.Src); graphics.setColor(new Color(argb, true)); graphics.fillRect(x, y, width, height); } finally { graphics.dispose(); }
	}
	private static Node tree(IIOMetadata metadata, String format) { return metadata == null ? null : metadata.getAsTree(format); }
	private static Node child(Node node, String name) {
		if (node != null) for (Node item = node.getFirstChild(); item != null; item = item.getNextSibling()) if (item.getNodeName().equals(name)) return item;
		return null;
	}
	private static String attribute(Node node, String name, String fallback) {
		if (node == null || node.getAttributes() == null) return fallback;
		Node attribute = node.getAttributes().getNamedItem(name); return attribute == null ? fallback : attribute.getNodeValue();
	}
	private static int number(Node node, String name, int fallback) throws IOException {
		try { return Integer.parseInt(attribute(node, name, Integer.toString(fallback))); }
		catch (NumberFormatException e) { throw new IOException("Malformed GIF metadata", e); }
	}
	private static String fourCC(byte[] bytes, int offset) { return new String(bytes, offset, 4, StandardCharsets.US_ASCII); }
	private static int u16(byte[] bytes, int pos) { return (bytes[pos] & 255) | (bytes[pos + 1] & 255) << 8; }
	private static int u24(byte[] bytes, int pos) { return u16(bytes, pos) | (bytes[pos + 2] & 255) << 16; }
	private static long u32(byte[] bytes, int pos) { return (u24(bytes, pos) | (bytes[pos + 3] & 255L) << 24); }
	private static void write24(ByteArrayOutputStream out, int value) { out.write(value); out.write(value >>> 8); out.write(value >>> 16); }
	private static void write32(ByteArrayOutputStream out, int value) { write24(out, value); out.write(value >>> 24); }
}
