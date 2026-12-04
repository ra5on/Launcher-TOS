# Android-Entwicklerverifizierung für Patrick

Stand 4. Dezember 2026. Diese Liste dient der Vorbereitung. Nur der Herausgeber
kann die Identität bestätigen, den Besitz nachweisen und die Registrierung abschließen.

## Termin und Vertriebsweg

[Googles Zeitplan](https://developer.android.com/developer-verification) nennt für
den 30. September 2026 Brasilien, Indonesien, Singapur und Thailand. Die erste Phase
betrifft [teilnehmende Stores](https://support.google.com/android-developer-console/answer/16561738)
auf zertifizierten Geräten ab Android 8. GitHub gehört nicht zu den dort genannten Stores.
Für die weltweite Ausweitung nennt Google 2027 und später. Ein allgemeiner Stichtag im
Januar ist nicht angegeben. Plane die Registrierung aller öffentlichen Pakete vor 2027 ein.

Wo die Prüfung greift, können auch Updates unregistrierter Apps scheitern.
Google beschreibt für unverifizierte Apps einen besonderen Ablauf mit einer Wartezeit
von 24 Stunden und behandelt ADB-Installationen für die Entwicklung separat.
Die [FAQ](https://developer.android.com/developer-verification/guides/faq) macht damit
keine Zusage zum Verhalten von [Play Protect](https://developers.google.com/android/play-protect/warning-dev-guidance)
oder zu [eingeschränkten Einstellungen](https://support.google.com/android/answer/12623953?hl=de).
Eine erfolgreiche Registrierung garantiert keine Freigabe für die Extras.

## Konto vorbereiten

- [ ] Bei ausschließlichem Vertrieb außerhalb von Google Play die
  [Android Developer Console](https://developer.android.com/developer-verification/guides/android-developer-console)
  nutzen. Bei bestehendem Play-Entwicklerkonto in der Play Console prüfen, welche Pakete
  bereits registriert sind, und außerhalb von Play vertriebene Pakete ergänzen.
- [ ] Für öffentliche GitHub-Downloads **Full Distribution** wählen. Die
  [FAQ zur Gebühr](https://developer.android.com/developer-verification/guides/faq)
  nennt einmalig 25 USD. Für Privatpersonen sind Lichtbildausweis, Adressnachweis,
  E-Mail-Adresse und Telefonnummer vorzubereiten. Für Organisationen kommen
  D-U-N-S-Nummer, Nachweise zur Organisation und eine in der Search Console
  verifizierte Website hinzu. Die [erforderlichen Unterlagen](https://developer.android.com/developer-verification/guides/full-distribution)
  hängen vom Land ab.
- [ ] Nur für einen geschlossenen Kreis kommt
  [Limited Distribution](https://developer.android.com/developer-verification/guides/limited-distribution)
  infrage. Das kostenlose Konto erlaubt bis zu 50 ausdrücklich zugelassene Geräte.
  Es erfordert Bestätigung in zwei Schritten, Zahlungsprofil und Kontaktadresse.
  Der Wechsel zu Full Distribution ist vorgesehen, der Rückweg nicht.
- [ ] Identität und Kontaktdaten in der Console verifizieren. Zugang zum jeweiligen
  Signaturschlüssel und Wiederherstellbarkeit der verschlüsselten Sicherung prüfen.
  Google kann einen verlorenen privaten Schlüssel nicht wiederherstellen.

## Pakete abgleichen

| Paket | Zertifikat | Vor der Registrierung |
|---|---|---|
| `de.umstieg.launcher` | Launcher | Bestehenden Paketnamen und Besitz nachweisen |
| `de.umstieg.launcher.extras` | Launcher | Neuen Paketnamen auf Verfügbarkeit prüfen |
| `io.github.ra5on.titanos` | TitanOS | Besitz für die Telefon-App nachweisen |
| `io.github.ra5on.titanos.watch` | TitanOS | Besitz für die Watch-App gesondert nachweisen |

| Signaturzertifikat | SHA-256-Fingerabdruck |
|---|---|
| Launcher | `2142791db9ee6283bbe1b7c05b5205ae96c433e363f4fe78fe71a5486c4a063c` |
| TitanOS | `636b57237912ac4a030b7c203090913a2e3e7aa5582d0f28f61a9f247602725c` |

Der Watch-Fingerabdruck wurde an Version 1.06 geprüft. Die sieben bisherigen
Launcher-Releases bis 1.4.0 enthalten keine Demo-Apps. Solange sie nur lokal für Tests
gebaut werden, sind sie nicht Teil dieser Liste.

## Registrierung abschließen

1. Prüfe den Fingerabdruck jeder signierten Release-APK lokal mit
   `apksigner verify --verbose --print-certs DATEI.apk`. Die Console benötigt den
   SHA-256-Wert des Signaturzertifikats. Die Dateiprüfsumme in `SHA256SUMS`
   identifiziert dagegen nur die einzelne APK.
2. Trage unter **Packages** den Paketnamen und den Zertifikatfingerabdruck ein.
   Prüfe bei Extras, ob die Console den Namen als neu behandelt.
3. Bei einem vorhandenen Paketnamen verlangt die Console einen Besitznachweis.
   Baue eine gesonderte APK mit dem bereitgestellten Snippet im Ordner `assets`.
   Signiere sie privat mit dem zum Paket gehörenden Schlüssel und lade nur diese
   Nachweis-APK in der Console hoch. Halte Snippet, Nachweis-APK und private Schlüssel
   aus dem Repository und dem öffentlichen Release heraus.
4. Kontrolliere nach der Prüfung die E-Mail und den Status **Registered** für jedes Paket.
   Dokumentiere Paket, öffentliches Zertifikat und Datum. Zusätzliche Zertifikate können
   separat verifiziert werden. Beide Launcher-Pakete müssen für die Verbindung weiterhin
   gleich signiert sein.
5. Bei einem Namenskonflikt hat ein Schlüssel mit mehr als 50 % der bekannten
   Installationen Vorrang. Ohne Mehrheit können Schlüssel mit mindestens 50
   Installationen berechtigt sein. Bei kleineren Beständen zählt die erste Registrierung.
   Prüfe gegebenenfalls die [Regeln für gemeinsame Paketnamen](https://developer.android.com/developer-verification/guides/android-developer-console#handle-duplicate-package-names).
6. Optional lässt sich der Status über die Android Developer ID Status API prüfen.
   Für die Registrierung bietet Google die Android Developer Console API an.
   [Googles Anleitung](https://developer.android.com/developer-verification/guides/android-developer-console)
   beschreibt die beiden APIs und den Besitznachweis.

## Prüfung auf einem echten Gerät

- [ ] Teste die signierten APKs auf einem separaten zertifizierten Android-15/16-Gerät
  mit Play Store und aktivem Play Protect. Halte Gerätemodell, Android-Version,
  Region und Installationsweg fest.
- [ ] Prüfe das Update von 1.4.0 und danach die Extras-Installation über den Launcher.
  Notiere mögliche Warnungen, Abbrüche und den vom System gemeldeten Grund.
- [ ] Wenn die Installation gelingt, prüfe Bedienungshilfe und Benachrichtigungszugriff
  einzeln. Dokumentiere, ob Android sie als eingeschränkte Einstellungen behandelt.
- [ ] Vergleiche auf einem frischen Testprofil das Verhalten beim Öffnen derselben
  signierten Extras-APK aus dem Browser. Eine Schutzentscheidung respektieren.
  Halte die Ergebnisse im PR fest, ohne private Inhalte oder Zugangsdaten zu erfassen.

Ohne diesen Test bleiben Play Protect und die Auswirkungen der Entwicklerverifizierung
auf die Launcher-Installation und Updates auf dem jeweiligen Gerät offen.
