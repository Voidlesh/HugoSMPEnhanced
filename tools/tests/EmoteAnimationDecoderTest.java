import com.hugosmpenhanced.client.feature.media.EmoteAnimation;
import com.hugosmpenhanced.client.feature.media.EmoteAnimationDecoder;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageTypeSpecifier;
import javax.imageio.metadata.IIOMetadataNode;

/** Standalone regression test; requires the six bundled TwelveMonkeys jars on the runtime classpath. */
public final class EmoteAnimationDecoderTest {
	private static int checks;
	private record Part(int x, int y, int width, int height, int delay, int flags, byte[] image) { }
	public static void main(String[] args) throws Exception {
		Path fixtures = Path.of("src/gametest/resources/emote-animation");
		byte[] red = Files.readAllBytes(fixtures.resolve("solid-red-4x2.webp"));
		byte[] smallRed = Files.readAllBytes(fixtures.resolve("solid-red-2x2.webp"));
		byte[] blue = Files.readAllBytes(fixtures.resolve("solid-blue-2x2.webp"));
		byte[] clear = Files.readAllBytes(fixtures.resolve("transparent-2x2.webp"));
		EmoteAnimation animation = EmoteAnimationDecoder.decode(webp(4, 2, 0, 2,
			new Part(0, 0, 4, 2, 50, 2, red), new Part(2, 0, 2, 2, 100, 3, blue), new Part(0, 0, 2, 2, 20, 2, clear)));
		check(animation.frames().size() == 3 && animation.width() == 4 && animation.height() == 2, "WebP canvas and frame count");
		check(animation.loopCount() == 2 && animation.durationMs() == 170, "WebP loop count and real durations");
		check(animation.frames().get(0).image().getRGB(3, 0) == 0xFFFF0000, "WebP first frame fills canvas");
		check(animation.frames().get(1).image().getRGB(0, 0) == 0xFFFF0000 && animation.frames().get(1).image().getRGB(3, 0) == 0xFF0000FF, "WebP subframe offset preserves previous pixels");
		check(animation.frames().get(2).image().getRGB(0, 0) == 0 && animation.frames().get(2).image().getRGB(3, 0) == 0, "WebP transparent replace and disposal-to-background");
		check(animation.frameIndexAt(-20) == 0 && animation.frameIndexAt(49) == 0 && animation.frameIndexAt(50) == 1, "Frame boundaries and negative time");
		check(animation.frameIndexAt(150) == 2 && animation.frameIndexAt(170) == 0 && animation.frameIndexAt(340) == 2, "Loop boundary and finite playback");
		int[] durations = animation.timing().durationsMs(); durations[0] = 1;
		check(animation.frameIndexAt(49) == 0, "Timing durations are defensive copies");
		var infinite = new EmoteAnimation.Timing(new int[] {30, 70}, 0);
		check(infinite.frameIndexAt(100) == 0 && infinite.frameIndexAt(Long.MAX_VALUE) >= 0, "Infinite loops cannot overflow");

		var blend = EmoteAnimationDecoder.decode(webp(2, 2, 0, 0,
			new Part(0, 0, 2, 2, 0, 2, smallRed), new Part(0, 0, 2, 2, 10, 0, clear), new Part(0, 0, 2, 2, 25, 2, clear)));
		check(blend.frames().get(1).image().getRGB(0, 0) == 0xFFFF0000, "WebP source-over transparency retains previous frame");
		check(blend.frames().get(2).image().getRGB(0, 0) == 0, "WebP no-blend transparency replaces previous frame");
		check(blend.timing().durationsMs()[0] == 100 && blend.timing().durationsMs()[1] == 100 && blend.timing().durationsMs()[2] == 25, "Browser-like zero/10ms normalization");

		Part[] many = new Part[EmoteAnimationDecoder.MAX_FRAMES + 1];
		Arrays.fill(many, new Part(0, 0, 2, 2, 50, 2, smallRed));
		check(EmoteAnimationDecoder.decode(webp(2, 2, 0, 0, many)).frames().size() == 1, "Excess frame count falls back to first canvas");
		Part[] budget = new Part[33]; Arrays.fill(budget, many[0]);
		check(EmoteAnimationDecoder.decode(webp(256, 256, 0, 0, budget)).frames().size() == 1, "Decoded canvas-pixel budget falls back to first frame");
		expectIo(() -> EmoteAnimationDecoder.decode(webp(4, 2, 0, 0, new Part(4, 0, 2, 2, 50, 2, blue))), "Out-of-canvas frame is rejected");
		expectIo(() -> EmoteAnimationDecoder.decode(webp(257, 2, 0, 0, new Part(0, 0, 2, 2, 50, 2, blue))), "Oversized canvas is rejected before allocation");
		byte[] truncated = webp(2, 2, 0, 0, new Part(0, 0, 2, 2, 50, 2, smallRed));
		expectIo(() -> EmoteAnimationDecoder.decode(Arrays.copyOf(truncated, truncated.length - 1)), "Truncated RIFF is rejected");
		expectIo(() -> EmoteAnimationDecoder.decode(webp(4, 2, 0, 0, new Part(0, 0, 4, 2, 50, 2, blue))), "Frame header/bitstream mismatch is rejected");
		check(EmoteAnimationDecoder.decode(red).frames().size() == 1, "Static WebP remains supported");

		var gif = EmoteAnimationDecoder.decode(gif());
		check(gif.frames().size() == 3 && gif.width() == 4 && gif.height() == 2, "GIF logical screen and frame count");
		check(gif.loopCount() == 2 && gif.durationMs() == 170, "GIF Netscape repeats convert to complete loops");
		check(gif.frames().get(1).image().getRGB(3, 0) == 0xFF0000FF, "GIF partial frame offset");
		check(gif.frames().get(2).image().getRGB(3, 0) == 0xFFFF0000 && gif.frames().get(2).image().getRGB(0, 0) == 0xFF00FF00, "GIF restore-to-previous disposal");
		ByteArrayOutputStream png = new ByteArrayOutputStream(); ImageIO.write(solid(2, 2, 0xFF123456), "PNG", png);
		check(EmoteAnimationDecoder.decode(png.toByteArray()).frames().getFirst().image().getRGB(0, 0) == 0xFF123456, "Static PNG remains supported");
		expectIo(() -> EmoteAnimationDecoder.decode(new byte[] {1, 2, 3}), "Unsupported image retains safe failure");
		System.out.println("EmoteAnimationDecoder: " + checks + " regression checks passed");
	}
	private static byte[] webp(int width, int height, int background, int loops, Part... parts) throws IOException {
		ByteArrayOutputStream body = new ByteArrayOutputStream(); text(body, "WEBP");
		ByteArrayOutputStream header = new ByteArrayOutputStream(); header.write(0x12); header.writeBytes(new byte[3]);
		le(header, width - 1, 3); le(header, height - 1, 3); chunk(body, "VP8X", header.toByteArray());
		ByteArrayOutputStream anim = new ByteArrayOutputStream(); le(anim, background, 4); le(anim, loops, 2); chunk(body, "ANIM", anim.toByteArray());
		for (Part part : parts) {
			ByteArrayOutputStream frame = new ByteArrayOutputStream();
			le(frame, part.x() / 2, 3); le(frame, part.y() / 2, 3); le(frame, part.width() - 1, 3); le(frame, part.height() - 1, 3);
			le(frame, part.delay(), 3); frame.write(part.flags()); frame.write(part.image(), 12, part.image().length - 12);
			chunk(body, "ANMF", frame.toByteArray());
		}
		ByteArrayOutputStream result = new ByteArrayOutputStream(); text(result, "RIFF"); le(result, body.size(), 4); result.writeBytes(body.toByteArray()); return result.toByteArray();
	}
	private static byte[] gif() throws IOException {
		var writer = ImageIO.getImageWritersByFormatName("GIF").next();
		ByteArrayOutputStream bytes = new ByteArrayOutputStream();
		try (var output = ImageIO.createImageOutputStream(bytes)) {
			writer.setOutput(output); writer.prepareWriteSequence(null);
			BufferedImage[] images = {solid(4, 2, 0xFFFF0000), solid(2, 2, 0xFF0000FF), solid(1, 1, 0xFF00FF00)};
			for (int i = 0; i < images.length; i++) {
				var metadata = writer.getDefaultImageMetadata(ImageTypeSpecifier.createFromRenderedImage(images[i]), null);
				var root = (IIOMetadataNode) metadata.getAsTree("javax_imageio_gif_image_1.0");
				var descriptor = (IIOMetadataNode) root.getElementsByTagName("ImageDescriptor").item(0);
				descriptor.setAttribute("imageLeftPosition", i == 1 ? "2" : "0"); descriptor.setAttribute("imageTopPosition", "0");
				var control = (IIOMetadataNode) root.getElementsByTagName("GraphicControlExtension").item(0);
				control.setAttribute("disposalMethod", i == 1 ? "restoreToPrevious" : "doNotDispose");
				control.setAttribute("delayTime", i == 0 ? "5" : i == 1 ? "10" : "2");
				control.setAttribute("transparentColorFlag", "FALSE");
				if (i == 0) {
					var apps = new IIOMetadataNode("ApplicationExtensions");
					var app = new IIOMetadataNode("ApplicationExtension");
					app.setAttribute("applicationID", "NETSCAPE"); app.setAttribute("authenticationCode", "2.0");
					app.setUserObject(new byte[] {1, 1, 0}); apps.appendChild(app); root.appendChild(apps);
				}
				metadata.setFromTree("javax_imageio_gif_image_1.0", root);
				writer.writeToSequence(new IIOImage(images[i], null, metadata), null);
			}
			writer.endWriteSequence();
		} finally { writer.dispose(); }
		return bytes.toByteArray();
	}
	private static BufferedImage solid(int width, int height, int color) {
		BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
		for (int y = 0; y < height; y++) for (int x = 0; x < width; x++) image.setRGB(x, y, color);
		return image;
	}
	private static void chunk(ByteArrayOutputStream out, String type, byte[] data) throws IOException {
		text(out, type); le(out, data.length, 4); out.writeBytes(data); if (data.length % 2 != 0) out.write(0);
	}
	private static void text(ByteArrayOutputStream out, String value) { out.writeBytes(value.getBytes(StandardCharsets.US_ASCII)); }
	private static void le(ByteArrayOutputStream out, int value, int bytes) { for (int i = 0; i < bytes; i++) out.write(value >>> (8 * i)); }
	private static void check(boolean valid, String message) { checks++; if (!valid) throw new AssertionError(message); }
	@FunctionalInterface private interface IoAction { void run() throws IOException; }
	private static void expectIo(IoAction action, String message) throws IOException {
		checks++; try { action.run(); } catch (IOException expected) { return; } throw new AssertionError(message);
	}
}
