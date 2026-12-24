# Übergabe an den nächsten Chat

Stand: 24.12.2026, Version 0.1.0 gebaut, noch kein Release, noch nicht auf einem echten Handy getestet.

| Datei | Wofür |
| --- | --- |
| `app/src/main/java/…/kern/` | Regeln ohne Android: `Raetsel.kt`, `Spiel.kt` (Cursor, Schreiben, Löschen), `Einstellungen.kt` |
| `app/src/main/java/…/daten/` | `Formate.kt` (JSON lesen und schreiben), `Speicher.kt` (Dateien) |
| `app/src/main/java/…/AppCore.kt` | Die einzige Steuerung |
| `app/src/main/java/…/ui/` | Oberfläche: `Gitter.kt`, `Tastatur.kt`, `SpielSeite.kt`, `ListenSeite.kt`, `EinstellungenSeite.kt`, `Texte.kt` |
| `app/src/main/assets/raetsel.json` | Alle Rätsel, erzeugt von `raetselbau/` |
| `raetselbau/` | Fragensammlung und Programm, das die Rätsel baut |
| `werkzeuge/probelauf.py` | Bedient die App im Emulator auf GitHub |

Gut zu wissen:

- Die Prüfung auf GitHub legt Bilder der App in den Zweig `bilder`. Er wird jedes Mal überschrieben.
- In der Claude-Umgebung sind die Android-Bibliotheken gesperrt. `kern/` und `daten/Formate.kt` lassen sich mit dem Kotlin-Compiler von GitHub trotzdem testen, die Oberfläche nur auf GitHub.
- Neue Rätsel: `cd raetselbau && pip install wordfreq && python3 raetsel_bauen.py 12` füllt jede Sorte auf 12 auf. Dauert etwa 30 Sekunden je Rätsel.
