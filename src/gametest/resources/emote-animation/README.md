# Emote animation decoder fixtures

These four tiny lossless WebP images contain only solid red, solid blue, or full transparency. They were generated specifically for the decoder regression test, without third-party artwork, using FFmpeg's `color` filter and `libwebp -lossless 1`.

The standalone Java test builds animated RIFF containers from these still-image bitstreams. It generates its GIF fixture with Java's ImageIO writer, so timing, subframe offsets, blending and disposal are tested independently of downloaded emotes.

Sources for the decoder's format handling:

- WebP RIFF/ANIM/ANMF specification: https://developers.google.com/speed/webp/docs/riff_container
- Java GIF metadata: https://docs.oracle.com/en/java/javase/21/docs/api/java.desktop/javax/imageio/metadata/doc-files/gif_metadata.html
- TwelveMonkeys 3.12.0 WebP reader: https://github.com/haraldk/TwelveMonkeys/blob/twelvemonkeys-3.12.0/imageio/imageio-webp/src/main/java/com/twelvemonkeys/imageio/plugins/webp/WebPImageReader.java
