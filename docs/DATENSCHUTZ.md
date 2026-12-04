# Datenschutzerklärung – Launcher TOS

Stand 4. Dezember 2026 · Entwicklungszweig

**Verantwortlich:** ra5on (https://github.com/ra5on)

## Kurzfassung

Launcher TOS erhebt keine personenbezogenen Daten. Die einzige Verbindung ins Internet ist die
Update-Prüfung bei GitHub (abschaltbar). Keine Werbung, keine Analyse- oder Tracking-Werkzeuge, keine
Bibliotheken Dritter, die Daten senden.

## Update-Prüfung (einzige Internetverbindung)

Ist „Automatisch prüfen“ eingeschaltet (höchstens einmal pro Woche) oder tippt man auf „Jetzt suchen“,
ruft die App `https://api.github.com/repos/ra5on/Launcher-TOS/releases/latest` ab und lädt bei einem Update
die APK und die Datei `SHA256SUMS` von `github.com`. Dabei werden keine Daten der App gesendet – nur die
normale Anfrage, die GitHub wie bei jedem Abruf erhält (z. B. IP-Adresse und eine allgemeine
Programmkennung „LauncherTOS-Updater“); für deren Verarbeitung gilt die Datenschutzerklärung von GitHub.
Die Prüfung lässt sich unter „Einstellungen → Updates“ abschalten; dann baut die App keine Verbindung auf.

## Welche Daten die App auf dem Gerät verarbeitet

- **Homescreen-Layout und Einstellungen** (Seiten, Ordner, Dock, Widgets, eigene App-Namen,
  ausgeblendete Apps) liegen einschließlich einer Wiederherstellungskopie im privaten App-Speicher.
  Die Cloud-Sicherung und die Geräteübertragung von Android sind ausgeschaltet.
- **Suchverlauf und zuletzt gestartete Apps:** nur lokal, in den Einstellungen abschaltbar und löschbar.
- **Liste der installierten Apps:** wird zur Anzeige gelesen, nicht gespeichert außer als Teil des Layouts.
- **Benachrichtigungen und Medien-Informationen** (nur wenn der Nutzer den Benachrichtigungszugriff
  erteilt): werden ausschließlich im Arbeitsspeicher gehalten, um Badges, die Benachrichtigungsliste
  und die Mediensteuerung anzuzeigen. Sie werden nicht gespeichert und nicht weitergegeben. Der Zugriff
  lässt sich jederzeit in den Android-Einstellungen widerrufen.
- **Geräte-Sperre** (optional, für versteckte Apps): die Prüfung übernimmt Android; die App erhält
  keine biometrischen Daten.

## Bedienungshilfe „Systemweite Wischgesten“ (optional)

Nur wenn der Nutzer sie selbst in den Android-Bedienungshilfen einschaltet. Der Dienst legt schmale,
unsichtbare Streifen auf die Statusleiste und erkennt dort einen Wisch nach unten. Er liest keine
Bildschirminhalte (`canRetrieveWindowContent` ist aus), keine Eingaben und keine Tastenereignisse. Von den
Fensterwechsel-Ereignissen, die Android ihm zustellt, wertet er nur den Paketnamen der App im Vordergrund aus,
um auf Wunsch nur auf dem Homescreen aktiv zu sein. Nichts davon wird gespeichert oder übertragen.

## Suche in Kontakten und Dateien (optional)

Standardmäßig aus. Schaltet der Nutzer „Kontakte“ bzw. „Dateien“ in den Sucheinstellungen ein, fragt Android
nach der Berechtigung. Gesucht wird nur auf dem Gerät, während man tippt; Ergebnisse werden nicht
gespeichert. Ein Treffer in „Im Web suchen“ öffnet den Browser erst beim Antippen; dabei erhält die gewählte
Suchmaschine den Suchbegriff.

## Export

Beim Exportieren schreibt die App das Layout als JSON-Datei an einen Ort, den der Nutzer selbst
auswählt. Ein manueller Export enthält auch gespeicherte Suchbegriffe und zuletzt gestartete Apps.

Die freiwillige wöchentliche Sicherung schreibt beim Öffnen des Launchers in einen vom Nutzer
freigegebenen Ordner. Sie enthält wie die interne Wiederherstellungskopie keine Suchbegriffe
und keine Liste der zuletzt gestarteten Apps. Layout und Liste versteckter Apps sind in den
JSON-Dateien lesbar. Ältere Exporte bleiben erhalten, auch nach dem Abschalten der Funktion.
Ein gewählter Speicheranbieter kann eigene Übertragungs- und Sicherungsregeln haben.

## Berechtigungen

Besondere Zugriffe sind optional und in der App unter „Einstellungen → Berechtigungen“ erklärt
(Benachrichtigungszugriff, „Nicht stören“, Systemeinstellungen ändern, Statusleiste aufklappen,
Netzwerk- und WLAN-Status lesen, Bluetooth-Status bis Android 11, Geräte-Sperre, Deinstallation anfragen, Bedienungshilfe, Kontakte, Mediendateien).
Internet nutzt die App nur für die Update-Prüfung bei GitHub (siehe oben).

## Kontakt

Fragen zum Datenschutz: https://github.com/ra5on/Launcher-TOS/issues
