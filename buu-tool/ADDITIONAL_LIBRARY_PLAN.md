# BUU TOOL – Zusätzliche Repo-/Library-Einordnung

Diese Datei bewertet die zuletzt genannten Repositories für eine **saubere, wartbare Integration** in BUU TOOL.

## Gut geeignet als Inspiration oder direkte saubere Umsetzung

### 1) `apk-editor/apk-explorer-editor`
**Sinnvoll für BUU TOOL:**
- APK-Browser-Informationsarchitektur
- Screen-Namings und Inspector-Flows
- Read-only Paket-/Manifest-/Resource-Ansichten

**Nicht übernehmen:**
- fremde Ressourcen oder Strings blind 1:1 kopieren
- App-Editing-/Manipulationsfunktionen

**Clean-Room-Übernahme:**
- eigene Inspector-Screens
- eigene Labels, eigene Navigation, eigene Datenmodelle

---

### 2) `zhanghai/MaterialFiles`
**Sinnvoll für BUU TOOL:**
- Datei-Explorer-UX
- Listenaufbau
- Favoriten / History / Tabs / Pane-Ideen
- sauberes Datei-Management-Design

**Schon passend zu BUU TOOL:**
- Multi-Pane-Dateibereich
- Favoriten
- Verlauf

**Später ausbaubar:**
- echte Dateiliste im Pane
- Sortierung
- Filter
- versteckte Dateien
- kompakte Listenansicht

---

### 3) `zhanghai/AndroidFastScroll`
**Sinnvoll für BUU TOOL:**
- lange Dateilisten
- lange Ressourcenlisten
- schnelle Navigation in APK-/Datei-Ansichten

**Status:**
- im Projekt bereits als Preference vorbereitet (`preferFastScroll`)
- echte UI-Integration wäre sinnvoll, sobald lange Listen im Pane vorhanden sind

---

### 4) `zhanghai/ComposePreference`
**Sinnvoll für BUU TOOL:**
- Settings/Preferences-Struktur
- klare Toggle-/Options-UI

**Status:**
- bereits clean-room-artig als Preference-ähnlicher Bereich im `Tools`-Screen umgesetzt

---

### 5) `zhanghai/MaterialProgressBar`
**Sinnvoll für BUU TOOL:**
- Fortschrittsanzeigen bei Jobs
- Analyse-/Scan-Zustände
- Batch-Aufgaben

**Status:**
- aktuell noch nicht eingebaut
- gute Ergänzung für Queue/Jobs

---

## Eher extern oder nur sehr begrenzt relevant

### 6) `iBotPeaches/Apktool`
**Rolle für BUU TOOL:**
- eher externes Power-Tool / Companion
- nicht Kernbestandteil der mobilen Clean-Room-App

**Warum nicht direkt einkleben:**
- komplex
- reverse-engineering-lastig
- hohe Wartungslast
- besser als separates Tool behandeln

---

### 7) `skylot/jadx`
**Rolle für BUU TOOL:**
- eher externes Analyse-/Decompiler-Tool
- nicht als direkter Mobile-Kern für BUU TOOL vorgesehen

---

### 8) `zhanghai/MaterialRatingBar`
**Für BUU TOOL:**
- technisch nutzbar, aber keine hohe Priorität
- eher dekorativ oder für Bewertungs-/Preset-UI interessant

---

### 9) `zhanghai/Douya`
**Für BUU TOOL:**
- primär UI-/Architektur-Inspiration
- keine direkte Kernfunktion für Datei-/APK-/Inspector-Workflows

---

### 10) `MorpheApp/morphe-manager`
**Für BUU TOOL:**
- nur nach sehr genauer Scope-/Lizenz-/Funktionsprüfung relevant
- aktuell nicht als Kernintegration vorgesehen

---

## Nicht in BUU TOOL integrieren

### 11) `awesome-android-root/awesome-android-root`
Nicht Teil des Projekts:
- Root-Themen
- Root-Ökosystem
- Systemeingriffe
- Missbrauchsrisiko zu hoch

---

## Direkte Auswirkung auf den jetzigen Code

Die neue Repo-Liste hat bereits in BUU TOOL folgende saubere Richtung verstärkt:

- `MaterialFiles` → Files-Screen mit Favoriten / Verlauf / Explorer-Panes / Eintragslisten
- `ComposePreference` → Preference-ähnlicher Settings-Block im Tools-Screen
- `AndroidFastScroll` → vorbereitete Fast-Scroll-Preference für lange Listen
- `MaterialProgressBar` → Fortschrittsbalken im Jobs-&-Logs-Bereich
- `apk-explorer-editor` → read-only Inspector-Flows und Report-Struktur

---

## Sinnvolle nächste Coding-Schritte aus dieser Liste

1. echte Dateiliste im Pane aufbauen ✅
2. Sortierung / versteckte Dateien / kompakte Ansicht an Preferences koppeln ✅
3. lange Listen mit Fast-Scroll ergänzen ⏳ vorbereitet via Preference
4. Fortschrittsanzeige für Jobs ergänzen ✅
5. Inspector-Reports als exportierbare Text-/Markdown-Datei erzeugen ✅ plus JSON
6. Settings-Screen mit Preference-Struktur ✅
7. stärkeres Splash-/Header-Branding ✅
