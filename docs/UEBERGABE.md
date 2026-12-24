# Installation, Konten, Release

## Testversion
Die Prüfung auf GitHub baut bei jeder Änderung eine Test-App: Actions → letzter Lauf „Prüfung“ → Artifacts → `test-app`. Sie heißt intern anders als die echte App, beide können nebeneinander liegen. Jede Test-App hat einen neuen Schlüssel, vor der nächsten muss die alte deinstalliert werden.

## Signaturschlüssel (einmalig)
Der Schlüssel braucht drei GitHub-Secrets unter Settings → Secrets and variables → Actions:

| Name | Inhalt |
| --- | --- |
| `SIGNATUR_DATEI_BASE64` | Schlüsseldatei als Base64-Text |
| `SIGNATUR_PASSWORT` | Passwort |
| `SIGNATUR_ALIAS` | Name des Schlüssels |

Eine Kopie von Datei und Passwort sicher außerhalb von GitHub aufbewahren. Ohne sie gibt es nie wieder Updates.

## Release
1. `version` in `app/build.gradle.kts` erhöhen und Abschnitt in `CHANGELOG.md` anlegen.
2. Actions → „Release“ → Run workflow.
3. Die APK liegt danach unter Releases. Aufs Handy kommt sie mit Obtainium.

## Google-Prüfung
Bewusst nicht angemeldet (24.12.2026). Falls Google sie für Fabians Handy verlangt, bleibt der Weg für erfahrene Nutzer.
