# Norynex Client 3.6.0 – Änderungen

Test-Branch. `version.txt` steht absichtlich noch auf 3.5.4. Erst nach dem Test auf `main` mergen und `version.txt` auf 3.6.0 setzen, dann verteilt der Auto-Updater die neue Version.

## RTP-Invsee (Bugfix)
Die alte Version hat bei jeder Chatzeile mit „Gegner“ einfach das nächste Wort als Namen genommen und `/invsee <Wort>` geschickt,
zum Beispiel „Gegner gefunden! Teleport in 3…“ -> `/invsee Teleport`, „Gegner hat 3 Totems“ -> `/invsee hat`. Daher kam das dauernde „Spieler nicht gefunden“.
Neu (`fix/RtpLogic` + `RtpMixin`):
- Nur echte „Gegner gefunden“-Zeilen zählen. Eigene NRXN-Meldungen, „nicht gefunden“ und „kein Gegner“ werden ignoriert.
- Ein Name zählt nur, wenn der Spieler **in der Tab-Liste online** ist. Ränge wie `[VIP]` werden übersprungen.
- Ist der Gegner noch nicht auf dem Server, prüft der Client 6 Sekunden lang weiter.
- Derselbe Gegner wird höchstens einmal in 30 Sekunden geprüft.
Getestet in Minecraft 26.3 mit /tellraw, alt und neu nebeneinander.

## Design
- **Stile** (Laufzeit, ohne Neustart): Graphit, Mitternacht, OLED, Klassisch. Alle Farben der alten Menüs laufen über `fix/Palette`
  (Mixin-Plugin `NrxnMixinPlugin`). Gilt für das klassische Menü, ClickGUI, HUD, HUD-Editor, Inventar- und Kisten-Viewer.
- **Akzentfarben:** Blau, Violett, Türkis, Rot, Gold.
- **Darstellungs-Einstellungen** (`DesignScreen`): Stil, Akzent, Menü-Ansicht, Schrift (Minecraft/Modern), Animationen.
  Öffnen mit `/nrxn` oder im Hauptmenü über „Design“.
- **Neue Icons:** 45 eigene 8x8-Pixel-Icons statt Unicode-Symbolen (☀ ⚙ ⌕ …), über eine Bitmap-Schrift (`grafik/icons.py`).
- Neues Logo (`grafik/logo.py`), Chat-Präfix „NRXN »“, Titel „NORYNEX CLIENT“.

## Einführung
- Erscheint beim ersten Start im Minecraft-Hauptmenü. Erneut öffnen mit „?“ oder `/nrxn hilfe`.
- Im Hauptmenü oben links gibt es die Knöpfe „Norynex“, „Design“ und „?“.

## Weitere Fixes
- `KeyMappingMixin` ohne @Mixin-Annotation (Fehler bei jedem Start) entfernt.
- `font/OFL-Montserrat.txt` (falscher Ort, Fehler im Log) entfernt; die Lizenz liegt in META-INF/licenses.

## Bauen
`patch-tools/assemble.sh`: nimmt die Original-Jar, wendet `restyle.py` (Texte, Version) und `cp_patch.py` (RTP) an
und packt die kompilierten Klassen aus `src/` (Fabric Loom, MC 26.3, Java 25) mit hinein.

## 3.7.0 – Neue Module (`src/extra`)
- **Info-HUD** (HUD): FPS, Ping, Koordinaten, Richtung, Uhrzeit. Jede Zeile einzeln schaltbar, Position und Größe einstellbar.
- **Rüstungs-HUD** (HUD): Rüstung und Hand-Items mit Haltbarkeit (grün/gelb/rot, als Zahl oder in Prozent) und Totem-Zähler.
- **Tastenanzeige** (HUD): WASD, Leertaste, linke/rechte Maustaste mit CPS.
- **Haltbarkeits-Warnung** (Utility): Chat-Warnung mit Ton, wenn ein Rüstungsteil oder Werkzeug unter X % fällt (Standard 15 %).
Alle vier erscheinen über `ModulesMixin` im normalen Norynex-Menü.
Freigeben: auf `main` mergen und `client/version.txt` auf 3.7.0 setzen.
