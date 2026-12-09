# Animierte Chat-Emotes — Prüfung vom 2026-11-16

Animierte 7TV-WebP- und native Twitch-GIF-Emotes werden direkt im bestehenden Minecraft-Chat abgespielt. Der Schalter **Medien → Twitch & 7TV → Emotes animieren** erlaubt weiterhin Standbilder. Ausgehende Nachrichten und Textumbruch bleiben unverändert.

## Nachweise

- Gesamtbuild und Kompilierung der Testquellen für 1.21.11, 26.1.2, 26.2 und 26.3: **PASS**.
- Echte Offline-Clienttests auf 1.21.11 und 26.3: **PASS**. Der Test nutzt denselben Atlas-/Upload-/Renderpfad wie echte Emotes und zeigt nacheinander Rot, Grün und nach Deaktivierung wieder das rote Standbild. Die Screenshots wurden visuell geprüft.
- 25 eigenständige Decoder-Prüfungen mit Java-21-Ziel: **PASS**. Abgedeckt sind Framezeiten, Loopgrenzen, defensive Timing-Daten, WebP-Offsets/Blend/Disposal, GIF-Restore-Previous, ungültige oder abgeschnittene Dateien, Ressourcenlimits und statische Bilder.
- Echtes 7TV-Emote **RainTime** vom offiziellen CDN: **PASS**, 15 wechselnde Frames, 32×32 Pixel, 450 ms pro Durchlauf, Endlosschleife.
- Unabhängiger Java-Review: **APPROVE**, keine offenen CRITICAL-/HIGH-/MEDIUM-Findings.

Protokolle: `build/reports/animations/build-and-client-tests.log`, `decoder-regression.log`, `live-decoding.log`, `live-source.json`. Screenshots liegen unter `versions/1.21.11/build/run/clientGameTest/screenshots/` und entsprechend unter `versions/26.3/`.

Die fertige gemeinsame Jar liegt unter `build/libs/hugosmpenhanced-0.1.16-alpha.jar`. SHA256: `D273A4A471C37462DF0245BDD72EF3669B81888CD7FDDA1EC03347FF61F970E7`.

## Ressourcen und Grenzen

Pro Datei höchstens 2 MiB, 256×256 Canvas, 256 gespeicherte Frames und 2.097.152 gespeicherte Canvas-Pixel. Bei überschrittenem Frame-/Pixelbudget wird nur das erste zusammengesetzte Bild behalten. Der GPU-Cache ist auf 128 Texturen beziehungsweise 64 MiB begrenzt; während eines Uploads wird vorübergehend zusätzlich Platz für die neue Textur benötigt. Die CPU-Bilder werden nach dem Atlas-Upload nicht im Cache gehalten.

Dekodierung und Atlasbildung laufen auf zwei Hintergrundthreads, Upload und Freigabe auf dem Clientthread. Generationen verhindern veraltete Uploads nach einem Wechsel. Der Decoder hat Ressourcenlimits, aber keinen separaten CPU-Zeitabbruch. Fehler versuchen die statische CDN-Variante; bei endgültigem Fehler bleibt Text sichtbar.

Keine Live-Verbindung zu einem persönlichen Twitch-Kanal und kein HugoSMP-Liveserver-Test. GIF-Verarbeitung wurde mit kontrollierten synthetischen Dateien geprüft. Native Twitch-Emotes bleiben auf tatsächlich im eingelesenen Chat beobachtete Emotes beschränkt.

## Quellen

- [Offizielle WebP-Containerspezifikation](https://developers.google.com/speed/webp/docs/riff_container): ANIM-/ANMF-Frameaufbau, Blend und Disposal.
- [TwelveMonkeys, fehlende öffentliche Zeitmetadaten](https://github.com/haraldk/TwelveMonkeys/issues/711): eigener Containerparser, bestehender Codec für die einzelnen komprimierten Frames.
- [Twitch-Emote-API](https://dev.twitch.tv/docs/api/reference/chat): CDN-Varianten für native Emotes.

## Abschlussbewertung

Separater Evaluator: **4,8/5** (Genauigkeit 5, Vollständigkeit 5, Klarheit 4, Umsetzbarkeit 5, Kürze 5). Der einzige Verbesserungspunkt war, den statischen Fallback für übergroße Animationen auch in der kurzen Lieferung ausdrücklich zu nennen. Er ist in Anleitung und Lieferung berücksichtigt.
