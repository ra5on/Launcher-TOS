# Launcher TOS: Zielbild und Abnahme

## Bedienung

- **Home und Dock:** Ruhige Hierarchie: Hintergrund und App-Raster im Vordergrund, kompakte Suche und Seitenanzeige, ein klar abgegrenztes Dock. Seiten, Positionen, Symbolgrößen und Dockbelegung bleiben beim Update erhalten. Keine Funktion allein hinter einer Geste verstecken.
- **Suche und App-Übersicht:** Suche mit einer Aktion erreichbar. Kategorien und alphabetische Liste bleiben alternativ bedienbar; Ergebnisse zeigen eindeutig, welche App und welches Profil geöffnet werden. Fokus, Tastatur und Zurück-Navigation haben klare Zustände.
- **Ordner, Bearbeiten und Widgets:** Lesen und Starten bleiben Standard, Bearbeiten ist bewusst und sichtbar. Zielvorschau beim Ziehen, eindeutige Ablegezonen inklusive Dock, Seitenwechsel, Abbruch ohne Layoutänderung. Ordner, Widget-Auswahl und Widget-Größen behalten ihre Daten und öffnen sich nachvollziehbar.
- **Einstellungen und Panels:** Ein ruhiges, durchgängiges Raster für Darstellung, Startbildschirm, Apps, Gesten, System und Updates. Bestehende Optionen nicht verstecken oder still zurücksetzen. Schnellzugriff und Benachrichtigungen folgen denselben Kontrast- und Abstandsregeln.
- **Material und Bewegung:** Eigene TOS-Formen und mintfarbene Akzente, kein fremdes Branding oder kopierte Assets. Glas über eine kontrastfähige Fläche mit klarer Kontur statt eines permanenten Vollbildfilters. Bewegung erklärt Zustandswechsel; die Option für reduzierte Bewegung und Systemvorgaben gelten auch für neue Effekte.

## Abnahme vor dem Release

1. Referenzansichten und Screenshots aus der laufenden App für Home, Suche, Mediathek, Ordner, Bearbeiten und Einstellungen vergleichen. Heller und dunkler Hintergrund, kompakter Bildschirm und größere Schrift.
2. Auf Android: als Standard-Launcher setzen, erste Einrichtung und System-Zurück; Apps starten und suchen; Seiten wechseln; Dock und Ordner mit genau dem berührten Icon bearbeiten; Widget hinzufügen und ändern; Hilfe für optionale Berechtigungen.
3. Signiertes v1.2.2 installieren und mehrere Seiten, Ordner, Dock, Widget und geänderte Einstellungen anlegen. Signierten Kandidaten darüber installieren, ohne Daten zu löschen. Paket-ID, Zertifikat, Zustände und Einstellungen → Updates verifizieren. Emulator und Hardware im Protokoll separat benennen.
4. Unit-Tests, Lint, optimierten Release-Build und Nachweise der Bedienabläufe festhalten. Nur mit kompatibler APK-Signatur veröffentlichen. Öffentlichen Download und SHA-256 nach Veröffentlichung unabhängig abgleichen.
