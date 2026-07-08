# BUU TOOL – Repo-Triage für saubere Integration

Dieses Dokument ordnet die genannten Repos in **sinnvoll für Clean-Room-Neuentwicklung**, **nur als Inspiration/extern**, und **nicht in BUU TOOL integrieren** ein.

## 1) Sinnvoll direkt neu umsetzbar

Diese Themen sind für BUU TOOL als eigene, saubere Features gut geeignet:

### Creator / Utility
- `Maximoff/ColorPicker`
  - Farbeingabe, Hex-Vorschau, Branding-Helfer
- `Maximoff/Layout-Converter`
  - Tastatur-Layout-Konverter für falsch getippte Texte
- `Maximoff/Detect-url-encoding`
  - URL-Encode/Decode-Helfer
- `Maximoff/Str2array`
  - String-zu-Array-Generator für Kotlin/Java
- `Maximoff/FilePicker`
  - Datei-/Ordnerauswahl als sauberes UX-Vorbild
- `Maximoff/Reminder`
  - Erinnerungs-/Job-UX-Ideen für Queue, Tasks oder Batch-Jobs
- `Maximoff/FAB`
  - UI-/Button-Ideen
- `Maximoff/Snowfall`
  - rein dekorative UI-Effekte, optional

### Read-only Inspector
- `Maximoff/apksig`
  - Zertifikats-/Signaturanzeige für eigene oder erlaubte APK-Dateien
- `Maximoff/ARSCLib`
- `Maximoff/ArscEditor`
  - Resource-Table-Inspektion, bevorzugt read-only
- `AbdurazaaqMohammed/AXML-Editor`
  - als Vorbild für Manifest-/AXML-Anzeige und eigene Editoren für rechtmäßig verfügbare Dateien

## 2) Eher externes Power-Tool statt eingebettet

Diese Projekte sind funktional stark, aber als direkter In-App-Einbau problematisch oder unnötig schwergewichtig:

- `skylot/jadx`
  - besser als separates Desktop-/Power-Tool behandeln
- `iBotPeaches/Apktool`
  - eher externes Tool statt Kern einer mobilen All-in-one-App
- `AbdurazaaqMohammed/AntiSplit-M`
  - nur falls du später einen sauberen, klar abgegrenzten Import-/Konvertier-Workflow für eigene Pakete willst
- `Maximoff/zipalign-android`
  - eher Build-/Packaging-Stufe als Endnutzer-UI-Feature
- `Maximoff/binaries`
  - nur mit klarer Herkunfts-, Lizenz- und Wartungsprüfung

## 3) Nicht in BUU TOOL integrieren

Diese Themen sind für dieses Projekt nicht Teil des sauberen Builds:

- `Maximoff/AEPatcher`
- `AbdurazaaqMohammed/InjectDocumentsProvider`
- `Maximoff/Simple-Request-Root`
- `Maximoff/Infinite-Storage-Glitch`
- `Maximoff/ActivityLauncher`
- `Maximoff/Network-Settings`
- `Maximoff/Elf-Editor-new`

Gründe:
- Patching / Injection
- Root-/Systemeingriffe
- Manipulation fremder Apps oder Gerätebereiche
- unnötig hohes Missbrauchs- und Wartungsrisiko

## 4) Bereits in BUU TOOL als saubere Funktionen umgesetzt

Im aktuellen Stand wurden direkt harmlose und defensive Features eingebaut:

- FilePicker / FolderPicker
- Multi-Pane-Dateikarten mit Ordner-Vorschau
- APK Inspector read-only
- Nickname Generator
- Keyboard Layout Converter
- URL Encoding Helper
- String Array Builder
- Hex Color Preview

Dateien:
- `app/src/main/java/com/honneybuu/tool/ui/screens/FilesScreen.kt`
- `app/src/main/java/com/honneybuu/tool/ui/screens/ApkInspectorScreen.kt`
- `app/src/main/java/com/honneybuu/tool/ui/screens/ToolsScreen.kt`

## 5) Sinnvolle nächste Implementierungsreihenfolge

1. **Datei-/Ordnerauswahl** sauber anbinden ✅
2. **APK Inspector** für Metadaten, Zertifikate, Manifest-Infos ✅
3. **Resource/ARSC Viewer** read-only ✅ als erste Zusammenfassung
4. **AXML/Manifest-Zusammenfassung** für eigene/erlaubte Dateien ✅ als erste Stufe
5. **Queue / Logs / Jobs** ✅ Grundversion eingebaut

## 6) Architekturprinzip

BUU TOOL soll als **modulare Clean-Room-App** wachsen:

- `feature-files`
- `feature-inspector`
- `feature-creator`
- `feature-archive`
- `feature-tools`

So bleiben nützliche Funktionen sauber getrennt und später erweiterbar.
