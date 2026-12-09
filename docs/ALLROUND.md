# Allround-Funktionen

Die Module stehen unter `/hse` in **PvP**, **Schutz & Sound**, **Allround** und **Medien**. HUD-Elemente lassen sich im vorhandenen HUD-Editor positionieren. Alle Funktionen sind auf HugoSMP begrenzt.

## PvP und Schutz

- Das PvP-HUD zeigt eigene Rüstung und Haltbarkeit, Effekte, Vorräte für Schwert-/Axt- und Crystal-/Anchor-PvP und empfangene Totem-Pops. Ereignisse außerhalb der Client-Sichtweite können nicht gezählt werden.
- Vier Crosshair-Formen und Farbpresets, Trefferfarbe, Totem-Partikelfarbe und Pop-Effekt, Handposition und drei Totem-Texturen sind einstellbar. Die serverseitigen Items ändern sich nicht.
- Tool Guard verhindert den Blockabbau mit ausgewählten Werkzeugen unter der eingestellten Haltbarkeitsgrenze. Angriffe werden nicht blockiert.
- Der Itemschutz schützt benannte, verzauberte, gefüllte und explizit konfigurierte Items vor Drops. Container-Transfers lassen sich zusätzlich schützen. Der Schutz gilt auch für den Verkaufs-Assistenten und explizite `/sell hand`, `/sell all` und `/sell inventory`-Befehle. Er ist keine Garantie für beliebige serverseitige Shop-Menüs oder fremde Modifikationen.
- Sound Muffler regelt Geräuschgruppen oder exakte IDs mit `minecraft:block.portal.ambient=20` (0–100 Prozent). Exakte Regeln haben Vorrang.

## Alltag und Wirtschaft

- `/hse preisalarme`: Item in der Haupthand halten, **Neu** wählen und Zielpreis pro Item eingeben. AH meldet Angebote unter oder gleich dem Zielpreis, Aufträge melden Auszahlungen über oder gleich dem Zielpreis. Verzauberung, Trankvariante und Haltbarkeit werden unterschieden. Die Mod scannt nur bereits empfangene Angebote im geöffneten Menü, kauft nichts und erhält keine globale Echtzeit-Marktsicht. Pro Regel gibt es eine Minute Meldungspause.
- `/hse aufgaben`: einmalige oder tägliche Aufgaben und Timer anlegen. Linksklick hakt ab, Rechtsklick löscht. Tägliche Aufgaben werden nach lokalem Datumswechsel zurückgesetzt. Timer bleiben über Neustarts erhalten; überfällige Timer melden sich beim nächsten Aufenthalt auf HugoSMP. Timer-Minuten bei täglichen Aufgaben leer lassen.
- `/hse tode`: bis zu 100 lokale Todesorte mit Zeitpunkt, Dimension und Server. Bei aktiviertem Anti-Leak werden die Koordinaten verborgen. Kein Inventar-Abbild wird gespeichert.
- `/hse sitzung`: Spielzeit auf HugoSMP, Einnahmen/Ausgaben, Farm-Items und geschätzter Farmwert sowie Tode. Die Zahlen hängen von den eingeschalteten Trackern und ihren erkannten Daten ab. **Sitzung neu** setzt die Übersicht zurück; eine neue Verbindung startet eine neue Sitzung.
- `/hse spawnerrechner`: Anzahl, Einkaufspreis je Spawner, Drops je Spawner und Stunde, Verkaufspreis je Drop, gesamte laufende Stundenkosten und Betriebsdauer bearbeiten. Der Shoppreis-Knopf übernimmt optional den Verkaufspreis von VOID Market für die ausgewählte Spawner-Art. Produktion und Drop-Preise bleiben eigene Annahmen. Amortisation = Investition / positiver Netto-Stundenertrag.

Aufgaben, Preisalarme und Todesorte liegen lokal in `config/hugosmpenhanced/allround-tools.json`. Einstellungen liegen in der bestehenden `hugosmpenhanced.json`.

## Lyrics und Emotes

Unter **Medien → Lyrics** Interpret und Titel eingeben, laden und die Anzeige zusammen mit der Musik starten. Start/Pause, Neustart und Zeitversatz sind vorhanden. Musik wird nicht automatisch erkannt. Die öffentliche Quelle ist [LRCLIB](https://lrclib.net/docs.txt); nicht jedes Lied besitzt synchronisierte Texte.

Unter **Medien → Twitch & 7TV** Emote-Bilder einschalten und optional den Twitch-Kanal oder eine 7TV-Set-ID eingeben. Globale und kanalbezogene 7TV-Emotes werden im normalen Minecraft-Chat lokal als Bilder dargestellt. **Emotes animieren** ist standardmäßig eingeschaltet: animierte 7TV-WebP- und native Twitch-GIF-Emotes spielen ihre Frames mit den jeweiligen Zeitabständen ab. Ausschalten zeigt Standbilder. Die ursprüngliche Wortbreite bleibt für Umbruch, Hover und Klick erhalten. Nachrichten werden unverändert gesendet. Optional kann der öffentliche Twitch-Chat anonym mitgelesen werden; die Mod sendet keine Twitch-Nachrichten.

Die Netzwerkfunktionen sind standardmäßig aus. Bilder werden bei Bedarf mit Größen-, Zeit- und Cachegrenzen geladen. WebP wird mit dem mitgelieferten [TwelveMonkeys ImageIO](https://github.com/haraldk/TwelveMonkeys) decodiert.

Native Twitch-Emotes werden zusätzlich aus den Metadaten empfangener Twitch-Nachrichten erkannt. Anschließend können auch gleichnamige Wörter im Minecraft-Chat als Bild erscheinen. Dafür wird kein vollständiger Twitch-Katalog geladen; unbekannte native Emotes bleiben zunächst Text. Die Mod lädt die passende animierte oder statische Variante vom offiziellen Twitch-CDN und braucht dafür keinen Login.

Der Cache behält höchstens 128 Texturen beziehungsweise 64 MiB Texturdaten. Downloads, Dekodierung und Atlasbildung laufen im Hintergrund. Emotes mit mehr als 256 Frames oder über dem dekodierten Pixelbudget bleiben als erstes zusammengesetztes Standbild sichtbar. Nicht unterstützte Animationen versuchen die statische CDN-Variante. Einzelne Bilder sind auf 256×256 Pixel begrenzt.

## Prüfung

`./gradlew build` baut die gemeinsame Jar für alle vier Minecraft-Linien. Die neuen Client-Regressionstests lassen sich mit `./gradlew :mc1_21_11:runClientGameTest -PallroundTests` gezielt ausführen (entsprechend auch `:mc26_3:`). Ohne Property wird die bisherige vollständige Suite ausgeführt.

Nur die Medien-/Animationsprüfungen: `./gradlew :mc1_21_11:runClientGameTest -PmediaAnimationTests`. Die Animationsnachweise stehen in [ANIMATION-VERIFICATION.md](ANIMATION-VERIFICATION.md).

Ein zusätzlicher unabhängiger Rechentest benötigt keinen Minecraft-Client:

```powershell
javac -d build/toolkit-tests src/main/java/com/hugosmpenhanced/client/feature/toolkit/ToolkitMath.java tools/tests/ToolkitMathTest.java
java -cp build/toolkit-tests ToolkitMathTest
```
