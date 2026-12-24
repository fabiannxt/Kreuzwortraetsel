# Aufbau

Oberfläche (`ui`) → Steuerung (`AppCore`) → Regeln (`kern`) und Speichern (`daten`).

- **Regeln getrennt von Android.** `Spiel` bekommt einen Stand und eine Aktion und liefert einen neuen Stand. So lässt sich jedes Verhalten ohne Handy testen.
- **Gitter als eine Zeichenfläche.** Buchstaben und Fragen werden einmal gesetzt und dann nur noch gezeichnet. Zoomen verschiebt nur die fertige Ebene. Das hält die Bedienung flüssig.
- **Eigene Tastatur.** Sie reagiert beim Berühren statt beim Loslassen, hat keine Autokorrektur und ändert nie ihre Höhe.
- **Rätsel sind fest dabei.** Sie werden vorher gebaut, nicht auf dem Handy. So kann man sie prüfen, bevor sie jemand löst.
- **Eine JSON-Datei** `spielstand.json` im privaten Ordner, sicher ersetzt per `AtomicFile`. Eine kaputte Datei wird als `spielstand-defekt.json` aufgehoben.

## Wie die Rätsel entstehen

`raetselbau/bauen.cpp` probiert Millionen Wortlagen durch, bis das Gitter dicht ist und jede Buchstabenfolge ein Wort ergibt. `raetsel_bauen.py` wählt Wörter nach Häufigkeit (leicht = bekannte Wörter), verteilt Fragen, meidet Wiederholungen und schreibt `raetsel.json`. Die KWDB enthält nur Wörter mit 8 bis 12 Buchstaben, alle kürzeren stehen in `eigene_fragen.csv`.
