# Launcher TOS

Ein anpassbarer Android-Startbildschirm mit Suche, Widgets und Schnellzugriff.
Die Standardwerte funktionieren ohne Einrichtung. Freie Software (GPLv3), ohne Werbung und Tracking.

**[Neueste Version herunterladen](https://github.com/ra5on/Launcher-TOS/releases/latest)** · Android 8.0 oder neuer

Für Version 1.5.0 genügt **`LauncherTOS-1.5.0.apk`**. Installiere sie für ein Update
über deine bisherige Version, damit das Layout und die Einstellungen erhalten bleiben.
Unter **Einstellungen → Extras** kannst du die optionale Zusatz-App nachinstallieren.
Nur sie enthält die Bedienungshilfe und den Benachrichtigungsdienst.

<p>
  <img src="design/export/store/01-store-homescreen.png" width="24%" alt="Homescreen">
  <img src="design/export/store/02-store-schnellzugriff.png" width="24%" alt="Schnellzugriff">
  <img src="design/export/store/06-store-benachrichtigungen.png" width="24%" alt="Benachrichtigungen mit Extras">
  <img src="design/export/store/07-store-raster.png" width="24%" alt="Icons und Raster">
</p>

## Funktionen

**Homescreen**
- Mehrere Seiten mit Raster (3–7 Spalten, 4–9 Reihen), Seitenrand, Abstand oben/unten,
  Seitenanzahl automatisch oder fest, Seitenindikator (Punkte, Balken, Zahl, aus) mit Lupe für die Suche.
- Seitenübergänge Schieben, Stapeln, Blenden, Würfel; Endlos blättern (optional).
- Dock mit 3–6 Apps, Hintergrund Glas/einfarbig/transparent, Rundung einstellbar.
- Original-Icons aller Apps (auch Arbeitsprofil) mit Squircle-Maske (Rundung 0–100 %), Größe,
  Schatten, Hintergrund für ältere Icons (Weiß, Farbe aus Icon, eigene Farbe), Themen-Icons (einfarbig, ab Android 13).
- Beschriftung je Bereich an/aus, Schriftgröße, -stärke, Zeilen, Textschatten, Schriftfarbe.
- Mit Extras sind Badges verfügbar (Zahl oder Punkt, Rot/Akzent/Farbe aus Icon, pro App abschaltbar, Ordner zeigen die Summe).
- Widgets auf einer eigenen Seite ganz links und im Raster (belegen mehrere Zellen).

**Bearbeiten**
- Lange drücken: Icons wackeln und lassen sich ziehen; die anderen Icons weichen aus.
  Mitte auf ein Icon = Ordner, sonst einschieben; ein volles Dock verdrängt ins Raster;
  am Rand verweilen wechselt die Seite. „–“ nimmt vom Homescreen (deinstalliert nicht).
- „+“ fügt nicht platzierte Apps hinzu, Widget-Knopf fügt Widgets hinzu, Antippen einer App
  passt Name, einfarbiges Icon und mit Extras den Badge an. Layout sperren verhindert versehentliches Verschieben.
- Ordner mit Vorschau 2×2 oder 3×3, 3–5 Spalten, scrollt bei vielen Apps, Name antippen zum Umbenennen.

**Suche und App-Übersicht**
- Suche als Overlay: findet Apps auch bei Tippfehlern, mit Umlauten/ß, nach Wortanfängen und
  Anfangsbuchstaben; Treffer hervorgehoben; Rechner; Einstellungen als Treffer; zuletzt gesucht/gestartet
  (lokal, abschaltbar, löschbar). Kontakte und Mediendateien lassen sich optional einbeziehen.
  Die Tastatur schließt beim Ziehen der Trefferliste oder beim Sprung über die Buchstabenleiste.
- App-Übersicht als letzte Seite rechts: Kategorien (aus den Angaben der Apps, plus „Zuletzt installiert“),
  A–Z-Liste mit Buchstaben-Leiste oder Raster. Lange drücken: Zum Homescreen, Anpassen, App-Info,
  Badge an/aus (mit Extras), Ausblenden, Deinstallieren. Versteckte Apps optional mit der Geräte-Sperre geschützt.

**Panels**
- Mit Extras erhältst du eine eigene Benachrichtigungsliste (Neu/Früher, nach App gruppiert, Wischen entfernt, Tippen öffnet, Alle löschen).
- Schnellzugriff mit Seiten (Steuerung, Verbindungen, Medien, eigene), Elemente in S/M/L,
  bearbeitbar: Taschenlampe, Lautstärke, Helligkeit, Drehsperre, Nicht stören, Energiesparen,
  Mediensteuerung mit Cover und Ausgabe-Auswahl (mit Extras), Rechner, Kamera, Wecker, QR (Kamera-App).
- Glas-Flächen, Unschärfe dahinter (ab Android 12), Hintergrund abdunkeln, Akzentfarbe
  (Vorgaben, aus dem Hintergrund, eigene), Hell/Dunkel/System, Kontrast erhöhen.
- Die Durchsichtigkeit steuert auch Panel-Flächen, Überschriften, Bedienelemente und Glasordner.
  Textflächen behalten eine Mindestdeckkraft. Bei 0 % Unschärfe bleibt das Hintergrundbild scharf.
- Medienlautstärke und Helligkeit folgen Änderungen am Gerät. Der Schalter **A** steuert die
  automatische Helligkeit. Ab Android 9 verwendet der Regler eine wahrnehmungsbezogene Skala.
- Ab Android 15 schaltet der Launcher einen eigenen Modus für „Nicht stören“. Ist ein anderer
  Modus aktiv, öffnet die Kachel die Systemeinstellungen. Mehrere Mediensitzungen lassen sich
  durch Wischen wechseln. Bei unterstützten Playern kann die große Karte auch spulen.

**Bedienung**
- Haptik (leicht/mittel/stark), Wackeln, Animationsgeschwindigkeit, App-Öffnen-Animation,
  Bewegung reduzieren, einfacher Modus (große Icons und Schrift, weniger Gesten), große Touch-Flächen,
  Statusleiste ausblenden. Kurze Einführung beim ersten Start (wiederholbar).
- Einstellungen mit Suche, Live-Vorschau und „Auf Standard zurücksetzen“ je Seite.
- Oberfläche in Deutsch und Englisch. Die Sprache folgt Android.
- Layout als JSON exportieren, importieren und zurücksetzen. Vor Änderungen sichert der Launcher
  den letzten gültigen Stand im privaten App-Speicher. Bei Beschädigung versucht er ihn wiederherzustellen.
- Unter **Sichern & Zurücksetzen** kannst du zusätzlich einen eigenen Ordner für wöchentliche
  Sicherungen wählen. Beim nächsten Öffnen nach sieben Tagen entsteht eine neue Datei.
  Diese Dateien enthalten auch versteckte Apps. Frühere Sicherungen bleiben im Ordner.

## Gesten

Der Wisch vom **oberen Rand** (Randzone unter der Statusleiste, 5–40 % der Bildschirmhöhe) und der Wisch nach unten
in der **Bildschirmmitte** sind getrennte Gesten. Der obere Rand ist geteilt (links/Mitte/rechts,
Breiten 20–50 %) oder ungeteilt.

| Geste | Vorlage „Launcher TOS“ (Standard) |
|---|---|
| Oberer Rand links | Android-Leiste, mit Extras eigene Benachrichtigungen |
| Oberer Rand Mitte | Suche |
| Oberer Rand rechts | eigener Schnellzugriff |
| Nach unten wischen (Bildschirmmitte) | Suche |
| Nach oben wischen | nichts |
| Doppeltipp auf leere Fläche | nichts |
| Doppeltipp unten | Assistent |

Weitere Vorlagen: **Android-Standard** (nach unten wischen überall = System-Benachrichtigungen,
nach oben = Suche), **Android + Suche** (oberer Rand = System-Benachrichtigungen, Bildschirmmitte =
Suche) und **Eigen** (jede Geste einzeln: eigene oder System-Benachrichtigungen, eigener Schnellzugriff
oder System-Schnelleinstellungen, Suche, App-Übersicht, App öffnen, Assistent, nichts). Die Suche bleibt
immer über die Lupe im Seitenindikator erreichbar.

## Optionale Zusatz-App

Wähle **Einstellungen → Extras → Extras aktivieren**. Android kann zuerst die Erlaubnis
„Unbekannte Apps installieren“ für den Launcher und danach die Bestätigung der Installation verlangen.
Der Launcher lädt und prüft `LauncherTOS-Extras-1.0.0.apk`. Danach kannst du für
**Launcher TOS Extras** jeden Zugriff einzeln erlauben, überspringen oder später widerrufen.

| Zugriff der Zusatz-App | Funktion und Grenzen |
|---|---|
| Bedienungshilfe | Wischstreifen direkt auf der Statusleiste, auf Wunsch auch in anderen Apps. Die Sperrgeste erfordert Android 9 oder neuer. Android warnt vor Vollzugriff. Der Dienst liest keine Fensterinhalte. Streifen können Berührungen abfangen, und ein Panel kann den Launcher nach vorn holen. |
| Benachrichtigungszugriff | Eigene Liste, Badges, Antworten und Mediensteuerung. Extras kann auch private Nachrichten lesen und Benachrichtigungen entfernen. Der Launcher erhält die Daten lokal. |

Extras hat keinen Eintrag in der App-Übersicht und keine Internetberechtigung.
Unter **Einstellungen → Extras** kannst du Updates anstoßen oder die Zusatz-App entfernen.
Die gespeicherten Gesten und Medienkacheln bleiben erhalten. Beim Wechsel von Version 1.4
übernimmt Android die alten Freigaben nicht für die Zusatz-App.

### Wenn Android den Zugriff oder die Installation verweigert

- [Play Protect](https://developers.google.com/android/play-protect/warning-dev-guidance)
  kann Downloads mit diesen sensiblen Diensten blockieren. Eine Installation aus dem Launcher
  garantiert keine Ausnahme. Lass den Geräteschutz aktiv und melde eine Blockade mit dem Wortlaut,
  der Android-Version und dem Gerätemodell. Der Launcher funktioniert auch ohne Extras.
- [Eingeschränkte Einstellungen](https://support.google.com/android/answer/12623953?hl=de)
  können ab Android 13 nach der Installation einzelne Zugriffe sperren. Prüfe die Herkunft.
  Nur wenn du der App vertraust und Android die Option anbietet, kannst du in der App-Info von
  **Launcher TOS Extras** unter ⋮ „Eingeschränkte Einstellungen zulassen“ wählen.
  Öffne dann die gewünschte Freigabe erneut.
- [Entwicklerverifizierung](https://developer.android.com/developer-verification) kann je nach Gerät,
  Region und Vertriebsweg auch Updates betreffen. Google plant die weltweite Ausweitung ab 2027.
  Für Herausgeber gibt es eine [Checkliste](docs/ENTWICKLERVERIFIZIERUNG.md).

## Berechtigungen der Basis-App

| Berechtigung | Wofür |
|---|---|
| `ACCESS_NOTIFICATION_POLICY` (vom Nutzer erteilt) | „Nicht stören“ im Schnellzugriff schalten |
| `WRITE_SETTINGS` (vom Nutzer erteilt) | Helligkeit und Drehsperre im Schnellzugriff |
| `EXPAND_STATUS_BAR` | System-Benachrichtigungen/-Schnelleinstellungen per Geste aufklappen |
| `ACCESS_NETWORK_STATE`, `ACCESS_WIFI_STATE` | WLAN-Zustand und verfügbare mobile Datennetze anzeigen |
| `BLUETOOTH` (bis Android 11) | Bluetooth-Status anzeigen |
| `USE_BIOMETRIC` | versteckte Apps mit der Geräte-Sperre schützen (nur wenn eingeschaltet) |
| `REQUEST_DELETE_PACKAGES` | „Deinstallieren“ im App-Menü (Android fragt immer nach) |
| `INTERNET` | Releases bei GitHub prüfen, Updates und Extras auf Wunsch herunterladen |
| `REQUEST_INSTALL_PACKAGES` | Android die geprüfte APK zur Installation übergeben |
| `de.umstieg.launcher.permission.BIND_EXTRAS` | Verbindung und Gestenübergabe zwischen gleich signierten Paketen |
| `READ_CONTACTS` (optional, Standard aus) | Kontakte in der Suche finden |
| `READ_MEDIA_IMAGES`/`_VIDEO`/`_AUDIO` bzw. `READ_EXTERNAL_STORAGE` bis Android 12 (optional, Standard aus) | Mediendateien in der Suche nach Namen finden |

Die Basis-App prüft bei Bedarf auch, ob Extras installiert ist. Unter **Einstellungen → Updates**
lässt sich die wöchentliche Prüfung ausschalten. „Jetzt suchen“ ruft beide Versionen mit
einer GitHub-Anfrage ab. Downloads und Installationen beginnen erst auf Wunsch.
Weitere Informationen stehen in der [Datenschutzerklärung](docs/DATENSCHUTZ.md).

## Bauen und prüfen

Verwende JDK 21 sowie das Android SDK mit Plattform 37 und Build Tools 37.0.0.
Setze `ANDROID_HOME` auf den SDK-Pfad. Die gemeinsame Bibliothek `:extras-api` enthält die
AIDL-Schnittstelle. Die Basis-App lässt sich einzeln mit `./gradlew :app:assembleDebug` bauen.

```sh
python3 scripts/check-ui.py
./gradlew :app:assembleDebug :extras:assembleDebug :app:assembleDebugAndroidTest
./gradlew :app:testDebugUnitTest :extras:testDebugUnitTest :app:lintDebug :extras:lintDebug
./gradlew :app:assembleRelease :extras:assembleRelease
bash scripts/check-manifests.sh
```

Die Manifestprüfung erwartet standardmäßig beide unsignierten Release-APKs. Für signierte
Dateien kannst du die beiden Pfade als Argumente angeben. Sie prüft unter anderem,
dass die Basis keine der beiden sensiblen Dienste und keine SMS-Lese- oder Empfangsrechte
enthält. Die Extras dürfen keine Internetberechtigung oder App-Übersicht-Aktivität enthalten.

Die CI nutzt Emulatoren mit API 34 und 36 für Gerätetests und prüft die Verbindung auch
mit R8 und Testsignatur. Verwende lokal einen **separaten Testemulator**. Die Tests ändern
dort Berechtigungen, Helligkeit, Lautstärke und „Nicht stören“.

```sh
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb install -r extras/build/outputs/apk/debug/extras-debug.apk
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell appops set de.umstieg.launcher REQUEST_INSTALL_PACKAGES allow
./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.deviceTests=true
adb shell appops set de.umstieg.launcher REQUEST_INSTALL_PACKAGES default
```

## Veröffentlichen auf GitHub

Das [GitHub-Release](https://github.com/ra5on/Launcher-TOS/releases) trägt den Tag
der Basis-App. Für `v1.5.0` gehören diese drei Dateien zusammen.

| Datei | Paket und Versionscode |
|---|---|
| `LauncherTOS-1.5.0.apk` | `de.umstieg.launcher` · 150 |
| `LauncherTOS-Extras-1.0.0.apk` | `de.umstieg.launcher.extras` · 100 |
| `SHA256SUMS` | Eine SHA-256-Prüfsumme je signierter APK mit exaktem Dateinamen |

1. Passe `versionName` und `versionCode` je geändertem Modul an. Für `X.Y.Z` gilt
   `100 × X + 10 × Y + Z`, mit Y und Z von 0 bis 9. Auch bei einem reinen Extras-Update
   braucht der Launcher einen neuen Patch-Tag. Unveränderte Extras behalten ihre Version.
   Aktualisiere `CHANGELOG.md` und `docs/releases/vX.Y.Z.md`.
2. Starte den [Android-Workflow](.github/workflows/android.yml) manuell auf dem passenden Tag
   `vX.Y.Z`. Schütze die GitHub-Umgebung `release` mit Freigaberegeln. Für beide APKs
   gelten die bisherigen Secrets `LAUNCHERTOS_KEYSTORE_BASE64` und `LAUNCHERTOS_KEYSTORE_PASSWORD`.
   Lokal verwenden beide Module `LAUNCHERTOS_KEYSTORE` und `LAUNCHERTOS_KEYSTORE_PASSWORD`.
   Private Schlüssel bleiben außerhalb des Repos.
3. Der Workflow kontrolliert Paket, Versionscode, Versionsname und genau einen Signierer je APK.
   Er erzeugt das Artefakt `signed-release`. Prüfe die Dateien nach dem Entpacken erneut und
   veröffentliche nach Freigabe alle drei gemeinsam. Der Workflow legt selbst kein Release an.
   `releases/latest` muss immer ein Launcher-Release liefern.

```sh
sha256sum -c SHA256SUMS
apksigner verify --verbose --print-certs LauncherTOS-1.5.0.apk
apksigner verify --verbose --print-certs LauncherTOS-Extras-1.0.0.apk
```

Für beide APKs muss der SHA-256-Fingerabdruck des einzigen Signierers
`2142791db9ee6283bbe1b7c05b5205ae96c433e363f4fe78fe71a5486c4a063c` lauten.

Der Updater prüft zusätzlich zur Dateiprüfsumme den Paketnamen, die Version und den Signierer.
Das Dateiformat bleibt mit dem Updater von 1.4.0 kompatibel.

## Demo-Apps für Screenshots

Das Modul `:demoapps` gehört nicht zum Launcher. Es erzeugt kleine Demo-Apps (je Flavor eine eigene
App, Paket `de.umstieg.launcher.demo.<name>`) mit deutschen Namen, eigenen Icons und
Beispiel-Benachrichtigungen, damit Bildschirmfotos ohne fremde Apps und Inhalte auskommen:

```sh
./gradlew :demoapps:assembleDebug
adb install -r demoapps/build/outputs/apk/chat/debug/demoapps-chat-debug.apk   # usw.
adb shell am start -n de.umstieg.launcher.demo.chat/de.umstieg.launcher.demo.NotifyActivity       # Benachrichtigungen
adb shell am start -n de.umstieg.launcher.demo.musik/de.umstieg.launcher.demo.NotifyActivity      # plus Mediensitzung
adb shell am start -n de.umstieg.launcher.demo.telefon/de.umstieg.launcher.demo.WallpaperActivity # Demo-Hintergrund
```

Icons und Texte erzeugt `demoapps/tools/generate.py` (Glyphen aus Lucide, eigene Farben).

## Installieren

```sh
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Als Standard-Launcher festlegen: Home-Taste drücken und „Launcher TOS“ wählen, oder in Launcher TOS
lange drücken → Zahnrad → „Standard-Launcher“, oder in den Android-Einstellungen unter
„Apps“ → „Standard-Apps“ → „Startbildschirm-App“.

## Grenzen der Plattform

- WLAN, Mobile Daten, Bluetooth (ab Android 13), Flugmodus, Hotspot, NFC und Standort dürfen Apps
  nicht direkt schalten: die Elemente zeigen den Zustand und öffnen das passende System-Panel.
- Zum Aufklappen der Systemleiste nutzt der Launcher die aktive Bedienungshilfe der Extras
  oder die Statusleistenschnittstelle. Unterstützt das Gerät beides nicht, erscheint ein Hinweis.
- Echte Unschärfe gibt es erst ab Android 12 und nur, wenn das Gerät Fenster-Unschärfe erlaubt;
  darunter wird halbtransparent abgedunkelt.
- Ohne Benachrichtigungszugriff keine Badges, keine eigene Liste und keine Mediensteuerung.
- Themen-Icons gibt es erst ab Android 13 und nur für Apps mit einfarbiger Icon-Ebene.
- Einen Standard-Intent für QR-Codes gibt es nicht: „QR-Scanner“ öffnet die Kamera-App.

## Geplant

- Icon-Pakete (pro App überschreibbar)
- Profile („Arbeit“, „Freizeit“, „Einfach“) und automatische tägliche Sicherung
- Mehrere Dock-Seiten, Zwei-Finger-Zoom in eine Seitenübersicht
- Schnellzugriff per Ziehen sortieren (bisher Pfeile), eigene Kategorien in der App-Übersicht

## Lizenz

GNU General Public License Version 3, siehe [LICENSE](LICENSE).
Schrift Inter (SIL OFL 1.1), Symbole Lucide (ISC) sowie AndroidX/Kotlin-Bibliotheken
(Apache 2.0): siehe [THIRD_PARTY_LICENSES](THIRD_PARTY_LICENSES).
