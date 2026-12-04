# Änderungen

## 1.5.0 (versionCode 150) und Extras 1.0.0 (versionCode 100)

- **Optionale Extras** – Die Bedienungshilfe und der Benachrichtigungsdienst liegen in einer separaten App ohne Internetberechtigung. Unter „Einstellungen → Extras“ kannst du sie installieren, Zugriffe einzeln erlauben, Updates suchen oder Extras entfernen.
- **Update von 1.4.0** – Das Layout, die Gesten und Medienkacheln bleiben gespeichert. Bei Hinweisen auf eine bisherige Nutzung erklärt eine Karte den Umzug. Alte Namen von Einrichtungsschritten machen Sicherungen nicht unlesbar.
- **Suche** – Die Tastatur schließt beim Ziehen der Trefferliste und bei Sprüngen über die Buchstabenleiste. Während der Eingabe bleibt sie offen.
- **Download** – `LauncherTOS-1.5.0.apk` und `LauncherTOS-Extras-1.0.0.apk` haben je einen Eintrag in `SHA256SUMS`. Der Updater prüft zusätzlich Paket, Version und Signatur.

## 1.4.0 (versionCode 140)

- **Schnellzugriff** – Lautstärke und Helligkeit folgen Änderungen am Gerät. Der Schalter „A“ steuert die automatische Helligkeit. Ab Android 15 öffnet „Nicht stören“ bei einem fremden Modus die Systemeinstellungen.
- **Glas und Farben** – Panels, Ordner und Bedienelemente folgen der Durchsichtigkeit und dem hellen oder dunklen Thema. Textflächen behalten eine Mindestdeckkraft. Bei 0 % Unschärfe bleibt das Hintergrundbild scharf.
- **Medien** – Wische zwischen aktiven Sitzungen. Die große Karte zeigt den Wiedergabefortschritt und erlaubt das Spulen, wenn der Player es unterstützt.
- **Sicherung** – Bei einer beschädigten Layoutdatei versucht der Launcher, die letzte lokale Sicherung wiederherzustellen. Optional erstellt er wöchentlich beim Öffnen eine neue JSON-Datei im gewählten Ordner. Sie enthält auch versteckte Apps. Suchverlauf und zuletzt gestartete Apps sind ausgenommen.
- **Sprache und Bedienung** – Die Oberfläche unterstützt Deutsch und Englisch. TalkBack liest Schalterzustände vor. Die Seitenpunkte im Schnellzugriff haben größere Tippflächen.

## 1.3.0 (versionCode 130)

- Sichtbare Suche auf dem Startbildschirm, wenn die Seitenanzeige ausgeblendet ist.
- App-Übersicht mit direkt auswählbaren Ansichten: Kacheln, Kategorien, A–Z und Raster.
- Neues Glas-Finish im Dock, klarere Ordneransicht mit Schließen und verlässlicherem Umbenennen.
- Übersichtliche Einstellungsgruppen und Widget-Aktionen am oberen Seitenrand.

## 1.2.2 (versionCode 122)

- **Langes Drücken nahm die App eine Reihe darüber auf (seit 1.2.0):** Die Trefferprüfung rechnete mit der
  ganzen Pager-Höhe, obwohl das Raster seit 1.2.0 unten Platz für Seitenpunkte und Dock freihält. Die Zellen
  waren dadurch rechnerisch zu hoch, und je tiefer man drückte, desto eher traf es die Reihe darüber. Jetzt wird
  die Rasterfläche genau so berechnet, wie sie gezeichnet wird (GridHit, mit Tests); das gilt für Aufnehmen,
  Ablegen und Ordnerbilden.

## 1.2.1 (versionCode 121)

- **Suche und Panels decken die Statusleiste wieder vollständig ab:** Der Homescreen nutzte für die Tastatur
  „adjustPan“; beim Öffnen der Tastatur konnte Android das ganze Fenster verschieben (heller, nicht
  weichgezeichneter Balken oben, Inhalt um die Statusleistenhöhe zu tief). Jetzt „adjustResize“ mit eigener
  Behandlung der Tastatur-Insets, und das Fenster passt sich ausdrücklich nicht an Systemleisten an
  (auch mit Fenster-Unschärfe).

## 1.2.0 (versionCode 120)

- **Ordner per Ziehen repariert:** Ziel ist die Mitte des gezogenen Icons, nach kurzem Verweilen (400 ms)
  erscheint die Ordner-Vorschau mit Glasrahmen; währenddessen weicht nichts mehr aus.
- **Benachrichtigungszugriff bei eingeschränkten Einstellungen:** eindeutige Erkennung über die Paketquelle,
  immer zuerst die Hilfe (Schritt 1/2) und die App-Info, danach der Zugriff – auch aus Einstellungen und Panels.
- **Schnellzugriff neu:** kompakt, Seiten untereinander und senkrecht blätterbar mit Punkten rechts,
  flache Regler, kompakte Medienzeile.
- **Benachrichtigungen neu:** nach App gestapelt, Wisch links entfernt, rechts/lange Optionen, Aktionen und
  Direktantwort, große Bilder, Medienkarte oben.
- **Gesten:** interaktives Handy-Bild mit allen Zonen und Auswahlkarten; optionale Bedienungshilfe für Wische
  direkt auf der Statusleiste (links+rechts oder ganze Breite, nur Homescreen oder überall), Bildschirm sperren.
- **Suche:** Kurzbefehle der Apps, Android-Einstellungen, optional Kontakte und Dateien, Websuche mit wählbarer
  Suchmaschine, Play Store, Adressen öffnen, Enter öffnet den ersten Treffer.
- **App-Übersicht:** quadratische Kacheln, feinere Kategorien (Finanzen, Browser, KI, Werkzeuge, Einkaufen,
  Smart Home, Auto & Verkehr, Gesundheit), „Kategorie ändern“ im App-Menü; Namen im Kategorie-Panel zweizeilig.
- **Glas:** der Standard 50 % ist jetzt deutlich sichtbar, auf hellen Fotos kräftiger; Vorlagen Klar/Ausgewogen/Kräftig.
- Auswahlseiten mit Karten und Vorschau, Einrichtung um „Von ganz oben wischen“ ergänzt.

## 1.1.0 (versionCode 110)

- **Einrichtung beim ersten Start:** Standard-Startbildschirm, Benachrichtigungen (mit Hilfe zu „Eingeschränkten
  Einstellungen“), Nicht stören, Helligkeit/Drehsperre, Updates, Gesten; erledigte Schritte werden übersprungen,
  Karte „Einrichtung fortsetzen“, „Einrichtung erneut starten“.
- **Updates über GitHub:** wöchentliche Prüfung (abschaltbar), Prüfsumme und Signatur werden vor der Installation
  geprüft, Versionshinweise in den Einstellungen. Dafür neu: Internet (nur GitHub) und „Unbekannte Apps installieren“.
- **Gesten:** Wisch nach unten funktioniert überall auf dem Raster, auch auf Icons; Panels folgen dem Finger und
  schließen per Gegenwisch; Randzone oben 25 % (einstellbar); eigene Benachrichtigungen auch ohne Zugriff mit
  Erklärkarte.
- **Seitenpunkte:** im Ruhezustand ausgeblendet, beim Blättern sichtbar, Tipp öffnet die Suche.
- **App-Übersicht als Kacheln** (4/6/9 Apps je Kachel, „+N“ öffnet die Kategorie mit Zoom), alte Ansichten bleiben wählbar.
- **Seiten links/rechts/aus** für App-Übersicht und Widget-Seite (Widget-Seite neu standardmäßig aus).
- **Einstellungen „Einfach / Alle“**, jede Einstellung mit erklärendem Satz und verständlicheren Namen.
- **Kontrast auf hellen Fotos**, stärker getöntes Glas als Standard.
- **Bewegung:** Ordner und Kategorien öffnen mit Zoom aus der Herkunft, Icons drücken sich ein, weicheres Wackeln,
  Baseline Profile für flüssigeren Start.

## 1.0.0 (versionCode 100)

- Umbenennung in „Launcher TOS“.
- Suche als Overlay: Tippfehler-tolerant, Umlaute/ß, Hervorhebung, Rechner, Einstellungen als Treffer,
  zuletzt gesucht/gestartet.
- App-Übersicht als letzte Seite: Kategorien, A–Z mit Buchstaben-Leiste, Raster; App-Menü
  (Zum Homescreen, Anpassen, App-Info, Badge, Ausblenden, Deinstallieren); versteckte Apps mit Geräte-Sperre.
- Widget-Seite links und Widgets im Raster (mehrere Zellen, Größe ändern, verschieben, entfernen).
- Badges über den optionalen Benachrichtigungszugriff; eigene Benachrichtigungsliste.
- Schnellzugriff mit Seiten und Elementen in S/M/L, Mediensteuerung, Bearbeiten-Modus.
- Gesten getrennt nach oberem Rand (geteilt/ungeteilt) und Bildschirmmitte, System-Panels als Aktion,
  Vorlagen „Launcher TOS“, „Android-Standard“, „Android + Suche“, „Eigen“.
- Unschärfe hinter Panels (ab Android 12), Glas getönt/durchsichtig, Hintergrund abdunkeln, Akzentfarbe,
  Kontrast, Seitenübergänge, Endlos blättern, Animationsgeschwindigkeit, App-Öffnen-Animation,
  einfacher Modus, Bewegung reduzieren, Statusleiste ausblenden.
- Beim Ziehen weichen Icons aus; Ablegen schiebt ein statt zu tauschen; volles Dock verdrängt ins Raster.
- Ordner scrollen, Vorschau 2×2/3×3, Spalten und Hintergrund einstellbar.
- Feste Seitenanzahl, Auto-Add-Ziel, eigene Farbe für ältere Icons, Themen-Icons, Name/Icon je App.
- Pausiertes Arbeitsprofil: Dialog zum Fortsetzen.
- Einstellungen mit Suche, „Auf Standard zurücksetzen“ je Seite, Berechtigungs-Übersicht,
  „Anleitung erneut zeigen“.
- Release-Build mit R8.

## 0.1.0 (Phase 1)

- Homescreen mit Seiten, Raster, Dock, Seitenindikator; Original-Icons mit Squircle-Maske.
- Bearbeitungsmodus mit Ziehen über Seiten und ins Dock, Ordner, „–“ und „+“.
- Neue Apps automatisch, deinstallierte verschwinden; Raster verkleinern ohne Verlust.
- Einstellungen mit Live-Vorschau, Export/Import als JSON, Layout zurücksetzen.
