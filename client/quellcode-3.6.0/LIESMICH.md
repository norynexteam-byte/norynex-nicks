# Norynex Client 3.6.0 – Änderungen

Test-Branch. `version.txt` ist absichtlich noch 3.5.4. Erst nach dem Test auf `main` mergen und `version.txt` auf 3.6.0 setzen, dann verteilt der Auto-Updater die neue Version.

## Bugfix: RTP-Invsee
Die Ersatz-Erkennung `(?:Gegner|Spieler)\W+(Name)` hat bei jeder Chatzeile mit „Gegner“ das nächste Wort als Spielernamen genommen
(„Gegner hat 3 Totems“ -> `/invsee hat`, „Kein Gegner verfügbar“ -> `/invsee verf`). Auch die eigene Meldung
„Gegner X » Inventar wird geöffnet“ hat das Modul erneut ausgelöst. Jetzt zählt nur noch „Gegner gefunden … <Name>“.

## Weitere Bugfixes
- `KeyMappingMixin` hatte keine @Mixin-Annotation und erzeugte bei jedem Start einen Fehler im Log. Ist jetzt entfernt (er hatte keine Wirkung).
- `assets/norynexclient/font/OFL-Montserrat.txt` lag am falschen Ort und erzeugte einen Fehler im Log. Die Lizenz liegt schon in META-INF/licenses.

## Neues Design
- Neues Logo: ein geometrisches „N“ (Quelle: logo/make.py).
- Neutrales Graphit-Farbschema statt Lila-Pink, Akzentfarbe Blau. Themes: Blau, Violett, Türkis, Rot, Gold.
- Chat-Präfix „NRXN »“ (blau), klassisches Menü heißt jetzt „NORYNEX CLIENT“.

## Neu: Einführung im Hauptmenü
- Erscheint beim ersten Start im Minecraft-Hauptmenü (6 Seiten, mit Weiter/Zurück, Pfeiltasten und Esc).
- Im Hauptmenü oben links gibt es „Norynex“ (öffnet das Menü) und „?“ (öffnet die Einführung erneut).
- Gespeichert wird das in der Client-Config über das Flag `onboardingDone_v1`.
