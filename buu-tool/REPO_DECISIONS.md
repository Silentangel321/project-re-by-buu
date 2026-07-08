# BUU TOOL – Entscheidungsmappe für die genannten Repositories

Ziel: Aus der Repo-Liste nur das übernehmen, was sich **sauber, wartbar und legal als Neuentwicklung** in BUU TOOL abbilden lässt.

## Status-Legende

- **JETZT** = sinnvoll direkt als Clean-Room-Feature umsetzbar
- **SPÄTER** = möglich, aber nur als klar abgegrenztes, defensives oder read-only Modul
- **EXTERN** = besser als separates Tool/Companion statt direkt eingebettet
- **NEIN** = nicht in BUU TOOL integrieren

---

## 1. Repo-für-Repo Entscheidung

| Repository | Status | BUU TOOL Verwendung | Notiz |
|---|---|---|---|
| AbdurazaaqMohammed/AntiSplit-M | SPÄTER | Import-/Konvertiermodul für eigene APKS/APKM/XAPK-Dateien | Nur klar abgegrenzt, nicht Kern der App |
| AbdurazaaqMohammed/AXML-Editor | SPÄTER | AXML-/Manifest-Viewer, evtl. später Editor für eigene Dateien | Erst read-only anfangen |
| AbdurazaaqMohammed/InjectDocumentsProvider | NEIN | – | Injection-/Bypass-Thema, nicht in Clean-Room-Build |
| skylot/jadx | EXTERN | Optionaler Companion-Hinweis für Desktop/Power-User | Zu groß/spezialisiert für direkten Mobile-Einbau |
| iBotPeaches/Apktool | EXTERN | Optionales Companion-/Export-Tool | Kein direkter Kernbaustein für BUU TOOL |
| Maximoff/Reminder | JETZT | Jobs, Queue, Erinnerungen, Batch-Status | Gute UX-Ideen für Workflows |
| Maximoff/Apktool-M-translations | SPÄTER | Internationalisierung/Sprachdateien als Referenz | Kein Kernfeature |
| Maximoff/binaries | EXTERN | Höchstens nach Lizenz-/Wartungsprüfung als optionale Assets | Nicht blind übernehmen |
| Maximoff/AEPatcher | NEIN | – | Patch-/Manipulationsfunktion |
| Maximoff/Snowfall | SPÄTER | Dekorativer UI-Effekt | Rein kosmetisch |
| Maximoff/Nickname-Generator | JETZT | Creator-Helfer / Namensgenerator | Unkritisches Utility |
| Maximoff/Infinite-Storage-Glitch | NEIN | – | Glitch/Exploit-Thema |
| Maximoff/ARSCLib | SPÄTER | Resource-Table-Viewer / read-only Inspector | Sinnvoll für Analyse eigener Dateien |
| Maximoff/apksig | SPÄTER | Zertifikat-/Signatur-Inspector | Sehr sinnvoll im APK-Inspector |
| Maximoff/EasyImages2.0 | EXTERN | Eher Web-/Image-Hosting-Thema | Nicht passend als Kernmodul |
| Maximoff/Charging-Detect | SPÄTER | Optionales Geräte-/Power-Event-Modul | Nicht priorisiert |
| Maximoff/ColorPicker | JETZT | Farbwähler / Hex-Vorschau / Branding-Helfer | Sehr gut als Creator-Utility |
| Maximoff/Layout-Converter | JETZT | Layout-Konverter | Bereits als Clean-Room-Variante abgebildet |
| Maximoff/TalkBack | SPÄTER | Accessibility-Inspiration | Keine direkte Integration vorgesehen |
| Maximoff/maximoff.github.io | EXTERN | Nur Referenz/Info | Keine App-Funktion |
| Maximoff/ActivityLauncher | NEIN | – | Missbrauchsrisiko / nicht Kern von BUU TOOL |
| Maximoff/Network-Settings | EXTERN | Eher System-Shortcut als BUU-Funktion | Off-scope |
| Maximoff/Detect-url-encoding | JETZT | URL-Encode/Decode-Helfer | Bereits als Clean-Room-Variante abgebildet |
| Maximoff/Elf-Editor-new | NEIN | – | Native Binary Editing, zu riskant / off-scope |
| Maximoff/zipalign-android | SPÄTER | Export-/Build-Pipeline für eigene Artefakte | Eher Hintergrundprozess als UI-Feature |
| Maximoff/FAB | JETZT | UI-Komponenten-/Interaction-Ideen | Als UX-Inspiration nutzbar |
| Maximoff/Str2array | JETZT | String-zu-Array-Generator | Bereits als Clean-Room-Variante abgebildet |
| Maximoff/Simple-Request-Root | NEIN | – | Root-Anfrage, nicht Teil dieses Projekts |
| Maximoff/FilePicker | JETZT | Datei-/Ordnerauswahl | Hohe Priorität für nächsten Build-Schritt |
| Maximoff/night-mode-tile | EXTERN | System-Tile-Idee, optional | Kein Kernfeature |
| Maximoff/ArscEditor | SPÄTER | Read-only Resource-Viewer | Später ergänzen |
| **—** | **—** | **—** | **—** |
| **Neue RE-Tools-Evaluierung** | | | |
| JesusFreke/smali (google/smali) | SPÄTER | Smali-/Bytecode-Viewer mit Syntax-Highlighting | Core-Feature für echte RE, aber starke Code-Komplexität |
| radareorg/radare2 | EXTERN | Companion für erweiterte Binary-Analyse | Zu monumental für Mobile-Einbau, Desktop-Tool |
| google/bundletool | SPÄTER | Split-APK-/Bundle-Import-/Analyzer | Read-only Struktur-Analyse möglich, später für Builds |
| frida/frida | NEIN | – | Dynamic Instrumentation ist zu mächtig / außerhalb defensiver Grenzen |
| Storyyeller/Krakatau | EXTERN | DEX-Decompiler/Recompiler Companion | Sehr spezialisiert, besser als separates Desktop-Tool |
| patrickfav/uber-apk-signer | SPÄTER | Signing-Helper für eigene APKs | Read-only Zertifikats-Check, optional für Re-Signing eigener Dateien |
| TheQmaks/areclaw | ? | Unclear — Resource Editor | Klärungsbedarf: Ist es read-only oder manipulativ? |
| Perfare/Il2CppDumper | SPÄTER | IL2CPP-Dump-Analyzer (Unity Games) | Spezialisiert auf Unity, aber read-only Analyse möglich |
| androguard/androguard | EXTERN | Umfassende APK-Analyse-Library | **Technisch ideal**, aber zu groß + zu spezialisiert → besser als Companion/Desktop |

---

## 2. Was BUU TOOL daraus konkret werden kann

### A. Creator Utilities
Bereits passend für sofortige Umsetzung:
- Farbtools
- Layout-Konverter
- URL-Encoding-Helper
- String-Array-Generator
- Namensgenerator

### B. File & Workspace
Sinnvolle Ausbaustufe:
- Datei-/Ordnerauswahl
- Multi-Pane-Explorer
- Favoriten
- Verlauf
- Queue / Jobs

### C. APK Inspector
Defensive, read-only Features:
- Paketname
- Version
- minSdk / targetSdk
- Signatur / Zertifikat
- Manifest-Vorschau
- Resource-Table-Vorschau

### D. Optionales Advanced-Modul
Nur später und klar getrennt:
- Import von Split-Paketen eigener Dateien
- Export-Helfer für eigene Artefakte
- Ressourcen-Viewer mit starker Eingrenzung

---

## 3. Klare Nicht-Ziele

Diese Themen bleiben bewusst draußen:
- Patcher
- Injection
- Root-Funktionen
- Glitch-/Exploit-Features
- Native Binary Editing
- Fremd-App-Manipulation

---

## 4. Empfohlene Umsetzungsreihenfolge

### Phase 1
- FilePicker / FolderPicker ✅
- APK-Datei auswählen ✅
- Grunddaten anzeigen ✅

### Phase 2
- APK Inspector read-only ✅
- Manifest-Zusammenfassung ✅
- Signatur-/Zertifikatsansicht ✅

### Phase 3
- Resource/ARSC Viewer read-only ✅ erste Stufe
- Multi-Pane-Dateisystem mit Favoriten/History ✅ Grundversion
- Jobs / Logs / Exportstatus ✅ Grundversion

### Phase 4
- Creator-Utilities weiter ausbauen ✅
- Nickname-Generator ✅
- Reminder-/Queue-Verbesserungen ⏳ offen
- UI-/Branding-Polish ⏳ offen

---

## 5. Sofort umsetzbare Coding-Tasks

Diese Punkte wurden bereits in der aktuellen Workspace-Version umgesetzt:

1. `FilesScreen` mit echtem Datei- und Ordnerpicker
2. `ApkInspectorScreen` mit APK-Auswahl und read-only Metadatenanzeige
3. `ToolsScreen` mit Nickname-Generator
4. `DashboardScreen` mit Statuskarten / letzten Aktionen

Sinnvolle nächste Ausbaustufen danach:

5. read-only Manifest-/AXML-Zusammenfassung ✅ vertieft
6. read-only Resource-/ARSC-Viewer ✅ erste größere Detailansicht
7. Jobs / Queue / Logs / Exportstatus ✅ Grundversion mit Fortschritt
8. Pane-Navigation / Datei-Details / Sortierung ✅
9. Settings-Screen / Branding / Splash ✅
