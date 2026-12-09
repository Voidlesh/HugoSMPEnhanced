package com.hugosmpenhanced.client.feature.media;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/** Fixed public endpoints only, bounded bodies and no redirects to arbitrary hosts. */
final class MediaHttp {
	private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();
	private static final ScheduledExecutorService TIMEOUTS = Executors.newSingleThreadScheduledExecutor(runnable -> {
		Thread thread = new Thread(runnable, "HSE media read timeout"); thread.setDaemon(true); return thread;
	});
	private MediaHttp() { }
	static byte[] request(URI uri, String json, int limit) throws IOException, InterruptedException {
		if (!"https".equals(uri.getScheme()) || !("lrclib.net".equals(uri.getHost())
			|| "7tv.io".equals(uri.getHost()) || "cdn.7tv.app".equals(uri.getHost())
			|| "static-cdn.jtvnw.net".equals(uri.getHost()))) {
			throw new IOException("Nicht erlaubte Medienquelle");
		}
		var builder = HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(15))
			.header("User-Agent", "HugoSMPEnhanced/1.0 (+https://github.com/Voidlesh/HugoSMPEnhanced)");
		if (json != null) builder.header("Content-Type", "application/json").POST(HttpRequest.BodyPublishers.ofString(json));
		var response = HTTP.send(builder.build(), HttpResponse.BodyHandlers.ofInputStream());
		try (var in = response.body()) {
			if (response.statusCode() != 200) throw new IOException("HTTP " + response.statusCode());
			// HttpRequest.timeout ends once headers/input-stream arrive; also bound the body read itself.
			var deadline = TIMEOUTS.schedule(() -> { try { in.close(); } catch (IOException ignored) { } }, 15, TimeUnit.SECONDS);
			try {
				byte[] bytes = in.readNBytes(limit + 1);
				if (bytes.length > limit) throw new IOException("Medienantwort zu groß");
				return bytes;
			} finally { deadline.cancel(false); }
		}
	}
	static String text(String url, String json) throws IOException, InterruptedException {
		return new String(request(URI.create(url), json, 2_000_000), StandardCharsets.UTF_8);
	}
}
