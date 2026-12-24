# Übergabe an den nächsten Chat

Stand: 25.12.2026. 0.1.0 ist veröffentlicht. 0.2.0 (Rätsel auf dem Handy bauen): Release am 25.12.2026 angestoßen.

| Datei | Wofür |
| --- | --- |
| `app/src/main/java/…/kern/` | Regeln ohne Android: `Raetsel.kt`, `Spiel.kt` (Cursor, Schreiben, Löschen), `Einstellungen.kt`, `Woerterbuch.kt`, `Gitterbauer.kt` und `Raetselbauer.kt` (neue Rätsel) |
| `app/src/main/java/…/daten/` | `Formate.kt` (JSON lesen und schreiben), `Speicher.kt` (Dateien) |
| `app/src/main/java/…/AppCore.kt` | Die einzige Steuerung |
| `app/src/main/java/…/ui/` | Oberfläche: `Gitter.kt`, `Tastatur.kt`, `SpielSeite.kt`, `ListenSeite.kt`, `EinstellungenSeite.kt`, `Texte.kt` |
| `app/src/main/assets/raetsel.json` | Die 48 festen Rätsel. Nicht mehr ändern |
| `app/src/main/assets/woerter.txt` | Fragensammlung für neue Rätsel, erzeugt von `raetselbau/woerterliste.py` |
| `raetselbau/` | Fragensammlung und Programm, das die Rätsel baut |
| `werkzeuge/probelauf.py` | Bedient die App im Emulator auf GitHub |

Gut zu wissen:

- Die Prüfung auf GitHub legt Bilder der App in den Zweig `bilder`. Er wird jedes Mal überschrieben.
- In der Claude-Umgebung sind die Android-Bibliotheken gesperrt. `kern/` und `daten/Formate.kt` lassen sich mit dem Kotlin-Compiler von GitHub trotzdem testen, die Oberfläche nur auf GitHub.
- `raetsel_bauen.py` und `bauen.cpp` haben die 48 festen Rätsel gebaut und werden nicht mehr gebraucht. Die App hat die Technik in `Gitterbauer.kt`.
