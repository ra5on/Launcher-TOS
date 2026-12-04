# Datenschutzerklärung für Launcher TOS und Launcher TOS Extras

Stand 4. Dezember 2026 · Launcher TOS 1.5.0 und Extras 1.0.0
Verantwortlich ist [ra5on](https://github.com/ra5on).

## Was auf dem Gerät bleibt

Beide Apps verarbeiten die Daten für den Startbildschirm lokal. Sie enthalten keine
Werbung, Analyse- oder Tracking-Werkzeuge. Nur die Basis-App hat eine Internetberechtigung.
Sie ruft Releases und Installationsdateien bei GitHub ab.

## Basis-App

- Das Layout mit Ordnern, Widgets, App-Namen und ausgeblendeten Apps liegt zusammen
  mit den Einstellungen und einer Wiederherstellungskopie im privaten App-Speicher.
  Die Cloud-Sicherung und Geräteübertragung von Android sind ausgeschaltet.
- Die App liest die Liste der installierten Apps für die Anzeige und merkt sich bekannte
  Apps für den Abgleich mit dem Layout. Du kannst den lokalen Suchverlauf und die Liste
  zuletzt gestarteter Apps abschalten oder löschen.
- Unter **Einstellungen → Berechtigungen** sind die Zugriffe der Basis-App erklärt,
  etwa „Nicht stören“, Systemeinstellungen und Netzwerkstatus. Beim Entsperren
  versteckter Apps übernimmt Android die Prüfung. Der Launcher erhält keine biometrischen Daten.
- Die Suche nach Kontakten und Mediendateien ist zunächst ausgeschaltet. Nach deiner
  Freigabe sucht der Launcher auf dem Gerät. Die Treffer werden nicht gespeichert.
  Wenn du „Im Web suchen“ antippst, übergibt der Browser den Suchbegriff an die
  gewählte Suchmaschine.

## GitHub und Installationen

Bei einer automatischen oder manuellen Prüfung ruft die Basis-App die
[neueste Release-Beschreibung](https://api.github.com/repos/ra5on/Launcher-TOS/releases/latest)
für beide Pakete ab. Unter **Einstellungen → Updates** kannst du die wöchentliche
Prüfung abschalten. Manuelle Anfragen, auch über „Extras aktivieren“, bleiben möglich.

Erst auf Wunsch lädt der Launcher die gewählte APK und die Datei `SHA256SUMS`
von GitHub. Bei solchen Anfragen erhält GitHub unter anderem die IP-Adresse und
die Programmkennung `LauncherTOS-Updater`. Es gilt die
[Datenschutzerklärung von GitHub](https://docs.github.com/en/site-policy/privacy-policies/github-general-privacy-statement).
Der Updater sendet weder das Layout noch Benachrichtigungen, Kontaktdaten oder Suchbegriffe.
Er übergibt Android die geprüfte APK und bei Extras auch die Herkunftsadresse.

## Optionale Zusatz-App

Nur **Launcher TOS Extras** enthält die Bedienungshilfe und den Benachrichtigungsdienst.
Beide Zugriffe sind einzeln wählbar und jederzeit in Android widerrufbar.
Die Zusatz-App hat keine Internetberechtigung. Sie spricht über eine lokale, durch die
Signatur geschützte Verbindung mit dem Launcher.

**Wischgesten und Sperren.** Der Dienst erkennt Berührungen auf schmalen Streifen
am oberen Bildschirmrand. Für die Einstellung „Nur Homescreen“ wertet er bei
Fensterwechseln den Paketnamen der App im Vordergrund aus. Es gibt kein Protokoll
der App-Wechsel. Der Dienst liest keine Fensterinhalte (`canRetrieveWindowContent=false`)
oder Tastenereignisse. Damit die Wischstreifen nach einem Neustart funktionieren,
speichert Extras die Belegung, Breite und Geltung der Zonen in eigenen Einstellungen.

**Benachrichtigungen und Medien.** Mit deiner Erlaubnis kann Extras Benachrichtigungen
einschließlich privater Nachrichten lesen und entfernen. Der Dienst übergibt dem Launcher
Benachrichtigungen und Zugriffstoken für aktive Mediensitzungen. Beide Apps verwenden
diese Informationen im Arbeitsspeicher für Zahlen an Icons, die eigene Liste und die
Wiedergabesteuerung. Wenn du eine Antwort sendest oder eine Aktion antippst, erhält
die zuständige App die Eingabe und kann sie entsprechend ihrer Funktion weiterleiten.
Benachrichtigungsinhalte und Sitzungstoken sind nicht Teil der Layoutsicherungen.

## Sicherungen

Ein manueller JSON-Export an einen Ort deiner Wahl enthält das Layout, die
Einstellungen, gespeicherte Suchbegriffe und zuletzt gestartete Apps.

Die optionale wöchentliche Sicherung und die interne Wiederherstellungskopie enthalten
keine Suchbegriffe und keine Liste der zuletzt gestarteten Apps. Layout und Liste
versteckter Apps sind in den JSON-Dateien lesbar. Frühere Exporte bleiben auch nach
dem Abschalten erhalten. Für einen gewählten Speicheranbieter können eigene Regeln
zur Übertragung und Sicherung gelten.

## Kontakt

Bitte stelle Fragen über die [Projektseite](https://github.com/ra5on/Launcher-TOS/issues).
Veröffentliche dort keine privaten Nachrichten, Kontakte oder Sicherungsdateien.
