# BUU TOOL

Saubere Android-Neuentwicklung unter:

- **Package Name:** `com.honneybuu.tool`
- **App Name:** `BUU TOOL`
- **Team/Autor:** `HonneybuuModzDevelopmentTeam`
- **Technik:** Kotlin + Jetpack Compose
- **Min SDK:** 24

## Aktueller Stand

Dieses Projekt ist bewusst als **legales Clean-Room-Grundgerüst** aufgebaut und enthält keine aus fremden APKs extrahierten Komponenten.

### Enthalten sind aktuell

- Start-Dashboard mit:
  - Statuskarten
  - letzte Aktionen
  - Schnellübersicht zu Datei, Ordner, APK, Nickname, Favoriten und Jobs
  - stärkerem BUU-Header-Design
  - Branding-Tagline
- Bottom-Navigation mit 5 Bereichen
- **Files**-Screen mit:
  - echtem Datei-Picker
  - echtem Ordner-Picker
  - Multi-Pane-Karten
  - echter Eintragsliste pro Pane
  - Unterordner-Navigation innerhalb eines Pane
  - Zurück-Navigation pro Pane
  - Datei-/Ordner-Detailsdialog
  - Text-/XML-/JSON-/Smali-Vorschau mit Encoding-Auswahl
  - Sortierung nach Name / Typ / Größe
  - Textfilter
  - Favoriten
  - Verlauf
  - Dateiverlauf
  - Hidden-files-/Compact-Mode-Anbindung
- **Jobs & Logs**-Screen mit:
  - Warteschlange
  - Fortschrittsbalken
  - abgeschlossenen Jobs
  - Log-Übersicht
  - Demo-Job-Steuerung
- **APK Inspector** mit read-only Analyse von:
  - Dateimetadaten
  - Paketname / Version / SDK
  - Manifest-/AXML-Zusammenfassung
  - ZIP-/DEX-Struktur
  - Resource-/ARSC-Zusammenfassung
  - Berechtigungen
  - SHA-256 und Signer-Fingerprints
  - Native-ABI-Übersicht
  - exportierbarem Markdown-Report
- eigenes BUU-Branding mit:
  - App-Icon / Brand-Farben
  - adaptivem Launcher-Icon
  - Splash-Screen
  - Gradient-Headern
  - pulsierenden lila Rändern
  - lila Basisfarbe und grüne Akzente als Standard
- **Settings**-Screen mit Bereichen für Workspace / Signing / Appearance / Utilities
- App ist standardmäßig **Englisch** und bietet Umschaltung auf **Deutsch**
- **Signing Center** für eigene Key-/Keystore-Dateien mit Zertifikatsübersicht
- Preference-/Settings-Block für Workspace- und Theme-Verhalten (persistiert gespeichert):
  - Hidden files
  - Compact explorer mode
  - Verlauf merken
  - Fast scroll bevorzugen
  - Dark / Light Mode
  - Base color anpassbar
  - Accent color anpassbar
  - Theme-Presets speichern
  - Theme-Presets exportieren/importieren
- direkte harmlose Creator-Utilities:
  - Nickname Generator
  - Keyboard Layout Converter
  - URL Encoding Helper
  - String Array Builder
  - Hex Color Preview
- Repo-Triage in `COMPONENT_MATRIX.md`
- detaillierte Repo-Entscheidung in `REPO_DECISIONS.md`
- Zusatzbewertung für weitere Libraries in `ADDITIONAL_LIBRARY_PLAN.md`

## Projektstruktur

```text
buu-tool/
├── build.gradle.kts
├── settings.gradle.kts
├── gradle.properties
└── app/
    ├── build.gradle.kts
    ├── proguard-rules.pro
    └── src/main/
        ├── AndroidManifest.xml
        ├── java/com/honneybuu/tool/
        │   ├── MainActivity.kt
        │   └── ui/
        │       ├── App.kt
        │       ├── navigation/AppScreen.kt
        │       ├── screens/
        │       │   ├── DashboardScreen.kt
        │       │   ├── FilesScreen.kt
        │       │   ├── ArchivesScreen.kt
        │       │   ├── ApkInspectorScreen.kt
        │       │   └── ToolsScreen.kt
        │       ├── state/BuuToolSession.kt
        │       ├── utils/ApkInspectorUtils.kt
        │       ├── utils/DocumentUtils.kt
        │       └── theme/Theme.kt
        └── res/values/
            ├── strings.xml
            └── themes.xml
```

## Nächste sinnvolle Schritte

1. Read-only Manifest-/AXML-Decoder weiter vertiefen.
2. Read-only Resource-/ARSC-Viewer ausbauen.
3. Jobs / Queue / Logs mit mehr Workflow-Status erweitern.
4. Explorer mit echter Dateiliste, Favoriten-Aktionen und History-Navigation ausbauen.
5. Branding, Icons und UI-Polish ergänzen.

## Hinweis

Wenn du später **eigene oder offen lizenzierte Quellen** hast, kann die Modulstruktur sauber erweitert werden — ohne proprietäre APKs zu zerlegen oder Binärdateien aus ihnen zu übernehmen.
