# Allround-Prüfung — 2026-11-16

Die angefragten Module sind implementiert und in das vorhandene Einstellungsmenü eingebunden. Bedienung und Grenzen stehen in [ALLROUND.md](ALLROUND.md).

## Ergebnis

- Gemeinsamer Build für Minecraft 1.21.11, 26.1.2, 26.2 und 26.3: **PASS**.
- Fünf gezielte Client-Testklassen auf allen vier Minecraft-Linien: **PASS**. Die bestehende vollständige GameTest-Suite wurde nicht ausgeführt.
- Abschließender 26.3-Lauf mit aktiviertem PvP-HUD, Mint-Crosshair, Totem-Textur und geänderter Handposition: **PASS**, Screenshot visuell geprüft.
- Abschließende Kompilierung der Testquellen aller vier Linien: **PASS**.
- Zwölf unabhängige Rechenprüfungen für Preisrichtung, Spawner-Ertrag und tägliche Resets: **PASS**.
- Unabhängiger Code-Review, zusätzlicher Java-Review und Python-Review des Assetgenerators: **APPROVE**, keine offenen bestätigten Findings.
- `git diff --check`: **PASS**.

Die Clienttests prüfen unter anderem Angebotsrichtung, Itemvariante, Alarm-Cooldown, benannte Auftragsbücher, tägliche Aufgaben, Farm-Reset innerhalb einer Sitzung, geschützte Drops gegenüber erlaubter Drag-Verteilung, Todeszeitpunkt ohne Doppeleinträge, Totem-Zählung, Serverbegrenzung, Soundregeln, LRC-Zeitgrenzen und Unicode-Positionen nativer Twitch-Emotes. Neue Menüs wurden im Client gerendert und als Screenshots geprüft.

## Artefakt und Nachweise

`build/libs/hugosmpenhanced-0.1.16-alpha.jar`

SHA256 der anschließend um animierte Emotes erweiterten Jar: `D273A4A471C37462DF0245BDD72EF3669B81888CD7FDDA1EC03347FF61F970E7`

Die Jar enthält die Versionsweiterleitung für `1.21.11` und `>=26.1`, sechs benötigte ImageIO-Bibliotheken und alle drei Totem-Texturen.

Lokale Protokolle unter `build/reports/allround/`:

- `final-verification.log`: letzter Gesamtbuild und 26.3-Clientlauf, `BUILD SUCCESSFUL`.
- `intermediate-runtimes.log`: erfolgreiche Clientläufe für 26.1.2 und 26.2.
- `final-build-and-runtimes.log`: erfolgreicher abschließender Legacy-Lauf; danach ein inzwischen behobener Entwicklungsmanifest-Fehler der Zwischenversion.
- `test-compilation.log`: abschließende Testquellen-Kompilierung.

Die PvP-Aufnahme liegt unter `versions/26.3/build/run/clientGameTest/screenshots/0005_allround-pvp-active.png`. Weitere Aufnahmen zeigen Aufgaben, Editor, Spawner-Rechner und Einstellungen.

## Grenzen

Kein Live-Test auf HugoSMP. Erkennung echter Angebote und Zahlungen hängt weiterhin von den vorhandenen Serverformaten und eingeschalteten Trackern ab. Externe Lyrics-/Emote-Dienste sind nicht Teil der deterministischen Clienttests; 7TV-Kanalsuche und WebP-Decodierung wurden separat live geprüft. Lyrics starten manuell. Native Twitch-Emotes werden aus empfangenen Twitch-Nachrichten gelernt. Preisalarme beobachten bereits empfangene Angebote im geöffneten Menü. Es wurde nichts veröffentlicht oder auf einen Live-Client installiert.

Die anschließend beauftragten Emote-Animationen wurden mit eigenem Decoder- und Clienttest geprüft; siehe [ANIMATION-VERIFICATION.md](ANIMATION-VERIFICATION.md). Die oben beschriebenen Allround-Laufzeittests gehören zur ursprünglichen Feature-Erweiterung.

## Selbstbewertung

Der separate Evaluator bewertete den Lieferentwurf vor Abschluss der letzten Tests mit **4,4/5**:

| Achse | Wert | Begründung des Evaluators |
|---|---:|---|
| Genauigkeit | 4/5 | Implementierung und Grenzen stimmen; letzter Laufnachweis war zu diesem Zeitpunkt noch offen. |
| Vollständigkeit | 4/5 | Alle angefragten Gruppen vorhanden; aktiver PvP-Screenshot und Abschlussbuild waren noch offen. |
| Klarheit | 5/5 | Konkrete Befehle, Bedienung, Speicherung und Grenzen sind dokumentiert. |
| Umsetzbarkeit | 4/5 | Jar und Anleitung vorhanden; finalen Build vor Lieferung bestätigen. |
| Kürze | 5/5 | Kurze Lieferung mit Artefakt und Anleitung statt Wiederholung aller Details. |

Die vom Evaluator verlangten Abschlussnachweise wurden anschließend erbracht: erfolgreicher Build, erfolgreicher Clientlauf und Sichtprüfung des aktiven PvP-Screenshots. Live-Server-Verhalten bleibt ausdrücklich ungeprüft.
