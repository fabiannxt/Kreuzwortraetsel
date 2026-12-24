# Kreuzworträtsel – Projektregeln

Zweck: Kreuzworträtsel angenehm am Handy lösen. Mehr soll die App nicht können.
Erste Funktionen: klassische Rätsel und Schwedenrätsel, eigene Tastatur mit mitdenkendem Cursor, Hilfe auf Wunsch.
Aktueller Stand: docs/OFFEN.md und docs/CHAT-UEBERGABE.md – immer aktuell halten.

## Datenschutz (nicht verhandelbar)
- Kein Tracking, keine Analytics, keine Werbung, kein Crash-Reporting.
- Keine Google Play Services, kein Firebase. Läuft auch ohne Google-Dienste.
- Keine Verbindungen zu Drittservern. Abgesprochene Ausnahmen mit Datum: keine.
- So wenige Berechtigungen wie möglich, jede im Manifest begründet. Stand jetzt: keine einzige.
- Daten bleiben lokal, allowBackup="false", eigene Sicherungsdatei (kommt später).
- Keine persönlichen Daten in Logs, Dateinamen, Tests oder Commits.
- Signaturschlüssel und Passwörter nie ins Repository.

## Zusammenarbeit
- Fabian ist eher Laie: kurz und verständlich erklären, ihm die Programmierarbeit abnehmen.
- Frage ist kein Auftrag: erst antworten, dann auf sein Ok warten.
- Bei klarem Auftrag die beste Lösung umsetzen. Nur fragen, was wirklich seine Entscheidung ist.
- Große Ideen zuerst als Vorschlag, mit Grenzen.
- Ähnliche Stellen für eine Funktion vorschlagen, er entscheidet.
- Ehrlich sagen, was nicht getestet wurde.

## Arbeitsweise
- Keine bestehende Funktion entfernen, außer er sagt es ausdrücklich. Vor jedem Commit den Diff darauf prüfen.
- Neue Datenfelder nur zusätzlich und mit Standardwert, damit ältere Versionen weiter funktionieren.
- Die 48 festen Rätsel in raetsel.json nie ändern, umnummerieren oder ergänzen: Spielstände hängen daran, und ab Nummer 7 zählen die auf dem Handy gebauten. Mehr Abwechslung kommt über neue Fragen.
- Fragen nur in raetselbau/ ändern, danach `python3 raetselbau/woerterliste.py` laufen lassen.
- Texte in der App auf Deutsch, Du-Form, kurz.
- Bei jeder Änderung Build und Unit-Tests, Testdaten künstlich.
- Bei jeder neuen Funktion mitpflegen: CHANGELOG, OFFEN, TESTSCHRITTE, Anleitung und Info-Texte in der App (ui/Texte.kt).
- Sparsam: gezielt lesen, kurze Antworten, keine Unter-Agenten, Änderungen in einem Push bündeln.
- Fertiges kommt nach main. CI abwarten und Fehler beheben.
- In Commits und Release-Texten nie ein nacktes At-Zeichen-Wort schreiben.

## Release
- Nur, wenn Fabian es sagt.
- Version (app/build.gradle.kts) und CHANGELOG prüfen, docs/UEBERGABE.md pflegen, Ablauf „Release“ anstoßen.
- Nicht warten und nicht nachschauen. Kurze Liste der Änderungen schicken.
- Die letzte Änderung davor darf nicht nur .github/workflows/ betreffen.

## Absprachen
- 24.12.2026: Klassisch und Schwedenrätsel, beides wählbar. Größe und Schwierigkeit in den Optionen.
- 24.12.2026: Keine Google-Anmeldung. Vorerst nutzt nur Fabian die App.
- 24.12.2026: Fragen aus der KWDB (CC BY-NC 4.0, nicht kommerziell, Quelle nennen) plus eigene.
- 24.12.2026: Paketname io.github.fabiannxt.kreuzwortraetsel.
- 25.12.2026: Neue Rätsel entstehen auf dem Handy, mit Vorrat und „Frage nicht mehr zeigen“.
- 24.12.2026: Bewusst weg: Punkte, Ranglisten, tägliche Erinnerungen.
