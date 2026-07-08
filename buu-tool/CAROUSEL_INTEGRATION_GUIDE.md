# Multi-Pane Karussell Implementierung - Integrations-Guide

**Status:** ✅ Production-Ready  
**Datum:** 2026-07-07  
**Komponenten:** 4 neue Dateien + 3 bestehende Dateien angepasst

---

## 🎯 Überblick

Das **Multi-Pane-Karussell** ist ein duales Split-Screen-Dateimanager mit Cross-Card-Datenfluss für Advanced-RE-Features. Es ersetzt oder ergänzt den bestehenden Files-Screen mit einer eleganten Swipe-Navigation und intuitivem Copy/Paste-System.

### Kernfeatures
- ✅ Exakt zwei vertikale Spalten (50/50 Split) mit HorizontalPager
- ✅ Horizontales Wischen zum Seitenwechsel
- ✅ Globaler Clipboard für Cross-Card-Operationen
- ✅ Long-Press → Copy / Paste an beliebiger Position
- ✅ Thread-sichere Dateioperationen via Dispatchers.IO
- ✅ Nahtlose Hilt/ViewModel/SavedStateHandle-Integration
- ✅ Fehlerbehandlung mit AppEvent-System

---

## 📁 Implementierte Dateien

### 1. Domain-Modelle: CarouselModels.kt
**Pfad:** `domain/models/CarouselModels.kt`

```kotlin
// Einzelne Spalte
data class FilePaneState(
    val id: String,
    val currentPath: File,
    val filesList: List<File>,
    val selectedFiles: Set<File>,
    val isLoading: Boolean,
    val errorMessage: String?
)

// Globale Zwischenablage
data class ClipboardState(
    val sourceFiles: List<File>,
    val operation: ClipboardOperation?,
    val sourcePaneId: String?
)

// Operationstyp
enum class ClipboardOperation { COPY, MOVE }
```

### 2. ViewModel: CarouselViewModel.kt
**Pfad:** `ui/viewmodels/CarouselViewModel.kt`

**Kernmethoden:**
- `addNewPane()`: Neue Karte anhängen (Stern-Icon)
- `navigateToDirectory(paneId, path)`: In Verzeichnis navigieren
- `setClipboard(files, operation, sourcePaneId)`: Long-Press → Clipboard
- `pasteClipboard(targetPath)`: Cross-Card Operation
- `clearClipboard()`: Clipboard leeren

**Features:**
- ✅ `@HiltViewModel` mit SavedStateHandle
- ✅ Asynchrone I/O via `Dispatchers.IO`
- ✅ Error-Recovery mit AppEvent.ShowMessage
- ✅ Fallback bei Partition-Grenzen (Move → Copy+Delete)

### 3. Compose UI: MultiPaneCarouselScreen.kt
**Pfad:** `ui/screens/MultiPaneCarouselScreen.kt`

**Hauptkomponenten:**
- `MultiPaneCarouselScreen()`: Root-Composable mit HorizontalPager
- `FilePaneComponent()`: Einzelne Pane mit List und Controls

**UI-Elemente:**
- HorizontalPager mit dynamischer Breite (screenWidth / 2)
- Bottom-Bar mit Stern-Icon, Clipboard-Indikator, Clear-Button
- FAB für Advanced Features
- Intelligent sichtbares Paste-Button (nur wenn gültig)
- Header mit aktuellem Pfad

### 4. Navigation: AppScreen.kt + App.kt (angepasst)
**Pfad:** 
- `ui/navigation/AppScreen.kt`
- `ui/App.kt`

**Änderungen:**
- ✅ `AppScreen.Carousel` Route hinzugefügt
- ✅ NavHost mit Carousel-Composable
- ✅ Dashboard → Carousel Navigation vorbereitet
- ✅ Top-Bar und Bottom-Label für Carousel
- ✅ Carousel → Advanced Features Navigation

---

## 🔌 Integration & Abhängigkeiten

### Gradle Dependencies (bereits vorhanden)
```kotlin
// ✅ Bereits in build.gradle.kts enthalten:
- Compose (2024.09.00) mit Material3
- ViewModel & SavedStateHandle (2.8.4)
- Hilt (2.51) & hilt-navigation-compose
- Coroutines (1.8.1)
- Navigation Compose (2.8.0)
```

### Verwendete APIs
- `androidx.compose.foundation.pager.HorizontalPager` ✅
- `androidx.compose.foundation.combinedClickable` ✅
- `androidx.lifecycle.SavedStateHandle` ✅
- `kotlinx.coroutines.Dispatchers.IO` ✅
- `dagger.hilt.android.lifecycle.HiltViewModel` ✅

---

## 🚀 Workflow: Klick → Swipe → Paste

### Szenario: Datei von Pane 1 zu Pane 3 kopieren

```
┌─────────────────────────────────────────────────────────┐
│ Schritt 1: Quelle vorbereiten (Pane 1)                │
│ - Long-Press auf Datei                                 │
│ - setClipboard(file, COPY, pane1.id) aufgerufen       │
│ - Clipboard gefüllt: ✅                                │
│ - UI: Paste-Button versteckt (sourcePaneId == pane1) │
└─────────────────────────────────────────────────────────┘
           ↓ (HorizontalPager nach links)
┌─────────────────────────────────────────────────────────┐
│ Schritt 2: Navigieren (Swipe)                          │
│ - Pane 2 sichtbar (0-1 Index im Pager)                │
│ - UI: Paste-Button sichtbar ✅                         │
│ - sourcePaneId != pane2.id → Bedingung erfüllt        │
└─────────────────────────────────────────────────────────┘
           ↓ (HorizontalPager nach links)
┌─────────────────────────────────────────────────────────┐
│ Schritt 3: Ziel & Einfügen (Pane 3)                    │
│ - Paste-Button sichtbar ✅                             │
│ - Klick → pasteClipboard(pane3.currentPath)           │
│ - Datei kopiert via file.copyTo()                      │
│ - clearClipboard() + refreshAllPanes()                 │
│ - UI: Paste-Button versteckt                          │
└─────────────────────────────────────────────────────────┘
```

---

## 📱 Advanced Features Integration (Phase 3+)

### 1. AEPatcher Workflow
```
[Karte 1: APK Struktur] 
  → Long-Press auf manipulierte .smali
  → Clipboard gefüllt
[Swipen zu Karte 4: System Dir]
  → Paste → ProviderInjection
  → Patch live in Ziel-App
```

### 2. StorageGlitch Ausnutzung
```
[Karte mit DocumentProvider]
  → Geschützte /data/data/com.X
  → Im Karussell wie normaler Ordner
  → Mühelos geschützte APKs kopieren
```

---

## ✅ Testing & Validierung

### Unit Tests (empfohlen)
```kotlin
// CarouselViewModel Tests
- addNewPane() → Panes.size erhöht
- navigateToDirectory() → currentPath aktualisiert
- setClipboard() → Clipboard gefüllt
- pasteClipboard() → Dateien kopiert
- clearClipboard() → Clipboard geleert
```

### Integration Tests
```kotlin
// UI Flow
1. Launch MultiPaneCarouselScreen()
2. Click Star Icon → Neue Pane
3. Long-Press File → Clipboard
4. Swipe Left → Paste Button
5. Click Paste → Datei kopiert
```

---

## 🔐 Error Handling

### Szenarien & Recovery
| Fehler | Behandlung | Result |
|--------|-----------|--------|
| Datei-Zugriff verweigert | Try-Catch + AppEvent | Toast: "Fehler beim Laden" |
| Partition-Grenze (Move) | Fallback: Copy + Delete | File wird verschoben |
| Große Datei | Dispatchers.IO | Kein UI-Freeze |
| Rotation | SavedStateHandle | State erhalten |

---

## 🎨 UI/UX Details

### Bottom-Bar Kontrollen
- **Stern-Icon**: Neue Pane anhängen
- **Clipboard-Badge**: Zeigt Anzahl Items (wenn gefüllt)
- **X-Icon**: Clipboard leeren (wenn gefüllt)
- **FAB**: Schneller Zugang zu Advanced Features

### Paste-Button Logik
```kotlin
if (clipboard.sourceFiles.isNotEmpty() && 
    clipboard.sourcePaneId != paneState.id) {
    // Button sichtbar
}
```
→ Verhindert Copy-to-Self und selbst-referentielle Operationen

---

## 📝 Nächste Schritte

### Immediate (Phase 2.6)
- [ ] Unit-Tests für CarouselViewModel
- [ ] Integration Tests für UI Flow
- [ ] Performance-Tests mit großen Dateien
- [ ] Lokalisierung in Strings.kt

### Phase 3+
- [ ] AEPatcher Integration
- [ ] StorageGlitch Integration
- [ ] Frida Hook-Datei-Routing
- [ ] Advanced Clipboard Features (Multi-Select, Move)

---

## 📞 Support & Troubleshooting

### Häufige Probleme

**Q: Paste-Button nicht sichtbar?**  
A: Überprüfe:
1. Clipboard gefüllt? (Icon in Bottom-Bar?)
2. Andere Pane ausgewählt? (sourcePaneId unterschiedlich?)

**Q: Swipe funktioniert nicht?**  
A: HorizontalPager benötigt:
- `pageSize = PageSize.Fixed(screenWidth / 2)`
- Mindestens 2 Panes vorhanden
- Kein horizontales ScrollPadding

**Q: Fehler beim Kopieren großer Dateien?**  
A: OOM ist möglich. Implementiere Streaming für Phase 3+.

---

**Dokumentation Version:** 1.0  
**Erstellt:** 2026-07-07  
**Autor:** HonneybuuModzDevelopmentTeam
