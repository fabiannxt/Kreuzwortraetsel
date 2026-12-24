# Aufbau

Oberfläche (`ui`) → Steuerung (`AppCore`) → Regeln (`kern`) und Speichern (`daten`).

- **Regeln getrennt von Android.** `Spiel` bekommt einen Stand und eine Aktion und liefert einen neuen Stand. So lässt sich jedes Verhalten ohne Handy testen.
- **Gitter als eine Zeichenfläche.** Buchstaben und Fragen werden einmal gesetzt und dann nur noch gezeichnet. Zoomen verschiebt nur die fertige Ebene. Das hält die Bedienung flüssig.
- **Eigene Tastatur.** Sie reagiert beim Berühren statt beim Loslassen, hat keine Autokorrektur und ändert nie ihre Höhe.
- **48 Rätsel sind fest dabei, weitere baut das Handy.** `Raetselbauer` wählt Wörter und verteilt Fragen, `Gitterbauer` baut das Gitter. Das läuft in einem eigenen, leicht nachrangigen Faden. Je Sorte liegt höchstens ein fertiges Rätsel im Vorrat. Ist die App nicht zu sehen, beginnt kein neuer Bau.
- **Gegen Wiederholungen** kosten Wörter und Fragen aus den letzten 25 Rätseln beim Bauen Punkte, die neuesten am meisten.
- **Zwei JSON-Dateien** im privaten Ordner: `spielstand.json` und `eigene-raetsel.json` (gebaute Rätsel und Vorrat). Beide werden sicher ersetzt per `AtomicFile`, eine kaputte Datei wird mit `-defekt` im Namen aufgehoben.

## Wie die Rätsel entstehen

`raetselbau/bauen.cpp` probiert Millionen Wortlagen durch, bis das Gitter dicht ist und jede Buchstabenfolge ein Wort ergibt. `raetsel_bauen.py` wählt Wörter nach Häufigkeit (leicht = bekannte Wörter), verteilt Fragen, meidet Wiederholungen und schreibt `raetsel.json`. Die KWDB enthält nur Wörter mit 8 bis 12 Buchstaben, alle kürzeren stehen in `eigene_fragen.csv`.
