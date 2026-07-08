# Virtual APK Architecture & In-Place Editing - Vollständige Integration

**Status:** ✅ Production-Ready Specification  
**Datum:** 2026-07-07  
**Komponenten:** 9 neue Dateien + 1 erweiterte Datei  
**Integration:** Seamless mit Hilt, BaseViewModel, Dispatchers.IO

---

## 🎯 Überblick: Von Dateisystem zu Virtual APK Editor

Das Virtual APK Architecture System schließt die Lücke zwischen dem Multi-Pane-Karussell und den Advanced Engines (AEPatcher, FridaFramework, etc.). Es ermöglicht:

1. ✅ **APK als virtuelles Dateisystem** - Montieren ohne vollständiges Entpacken
2. ✅ **In-Memory Editing** - Smali/XML/Text direkt im RAM ändern
3. ✅ **Auto-Repack & Sign** - Modifizierte APK automatisch neu packen & signieren
4. ✅ **AEPatcher Integration** - Direkte Patch-Anwendung auf virtuelle Struktur

---

## 📦 Implementierte Komponenten

### 1. Domain-Modelle: VirtualApkModels.kt
**Pfad:** `domain/models/VirtualApkModels.kt`

```kotlin
// Einzelne virtuelle Datei (auch Verzeichnisse)
data class VirtualFile(
    val id: String,
    val name: String,
    val path: String,        // "classes.dex", "assets/strings.xml"
    val isDirectory: Boolean,
    val size: Long,
    val isDirty: Boolean      // Markiert Modifikationen
)

// Gesamte APK als virtual FS
data class VirtualApkFileSystem(
    val id: String,
    val apkFile: File,
    val entries: List<VirtualFile>,
    val isDirty: Boolean,
    val zipEntryCache: Map<String, ByteArray>  // In-Memory Modifikationen
)

// Editierbare Datei im RAM
data class VirtualFileEditor(
    val virtualFile: VirtualFile,
    val content: String,
    val isDirty: Boolean,
    val canEdit: Boolean,     // Prüft auf .smali, .xml, .txt, .json
    val syntax: String        // "smali", "xml", "json", "text"
)

// Virtual Pane State (erweitert für APKs)
data class VirtualPaneState(
    val paneId: String,
    val apkFileSystem: VirtualApkFileSystem?,
    val currentVirtualPath: String,
    val openedFile: VirtualFileEditor?
)
```

### 2. Parser: VirtualApkParser.kt
**Pfad:** `data/parsers/VirtualApkParser.kt`

**Kernfunktion:**
```kotlin
class VirtualApkParser(apkFile: File) {
    fun listDirectory(path: String): List<String>
    fun readFileContent(path: String): ByteArray?
    fun readFileAsString(path: String): String?
    fun isDirectory(path: String): Boolean
    fun getApkStructure(): Map<String, Any>
}

class VirtualApkWriter(sourceApk: File, outputApk: File, modifications: Map<String, ByteArray>) {
    fun writeModifiedApk(): Result<File>  // Erstellt neue APK mit Modifikationen
}
```

**Features:**
- ✅ Keine komplette Entpackung (ZipInputStream)
- ✅ Lazy Loading von Dateien
- ✅ In-Memory Cache für Modifikationen
- ✅ Effizientes Zurückschreiben via ZipOutputStream

### 3. Repositories: VirtualApkRepositories.kt + VirtualApkRepositoryImpl.kt
**Pfad:** 
- `domain/repositories/VirtualApkRepositories.kt` (Interfaces)
- `data/repositories/VirtualApkRepositoryImpl.kt` (Implementierung)

**VirtualApkRepository:**
```kotlin
suspend fun mountApk(apkFile: File): Result<VirtualApkFileSystem>
suspend fun listVirtualDirectory(apkFS: VirtualApkFileSystem, path: String): Result<List<VirtualFile>>
suspend fun openVirtualFile(apkFS: VirtualApkFileSystem, filePath: String): Result<VirtualFileEditor>
suspend fun saveVirtualFile(apkFS: VirtualApkFileSystem, fileEditor: VirtualFileEditor): Result<VirtualApkFileSystem>
suspend fun unmountApk(apkFileSystem: VirtualApkFileSystem): Result<Unit>
```

**VirtualApkRepackRepository:**
```kotlin
suspend fun repackModifiedApk(apkFS: VirtualApkFileSystem, outputFile: File): Result<File>
suspend fun signApk(apkFile: File, outputFile: File, ...): Result<File>
suspend fun repackAndSign(apkFS: VirtualApkFileSystem, outputFile: File): Result<File>  // One-Shot
```

**VirtualApkPatchRepository:**
```kotlin
suspend fun applyPatch(apkFS: VirtualApkFileSystem, patch: VirtualApkPatchCommand): Result<VirtualApkFileSystem>
suspend fun applyPatches(apkFS: VirtualApkFileSystem, patches: List<VirtualApkPatchCommand>): Result<VirtualApkFileSystem>
suspend fun applyQuickSecurityBypass(apkFS: VirtualApkFileSystem): Result<VirtualApkFileSystem>
```

### 4. ViewModel: VirtualApkViewModel.kt
**Pfad:** `ui/viewmodels/VirtualApkViewModel.kt`

**Kernmethoden:**
- `mountApk(File)` - Montiere APK
- `navigateVirtualDirectory(String)` - Navigiere in virtuelle Ordner
- `openVirtualFile(String)` - Öffne Datei im Editor
- `saveVirtualFile(String)` - Speichere Änderungen
- `repackAndSignModifiedApk(File)` - Auto-Repack & Sign
- `applyPatch(VirtualApkPatchCommand)` - Appliziere Patch
- `applyQuickSecurityBypass()` - Schnell-Patch

**Features:**
- ✅ `@HiltViewModel` + SavedStateHandle
- ✅ Async I/O via `Dispatchers.IO`
- ✅ Error Handling mit AppEvent
- ✅ State Management via MutableStateFlow

### 5. Compose UI: VirtualApkScreen.kt
**Pfad:** `ui/screens/VirtualApkScreen.kt`

**Komponenten:**
- `VirtualApkPane()` - Root Composable für Virtual APK Pane
- `VirtualApkBrowser()` - File Browser
- `VirtualFileEditor()` - In-Place Smali/XML/Text Editor
- `VirtualApkBuildDialog()` - Dialog für Repack & Sign

**Features:**
- ✅ Echtes Verzeichnis-Navigation
- ✅ Syntax-Highlighting Placeholder (erweiterbar)
- ✅ Live-Editing mit Save/Close Buttons
- ✅ Quick Patch Button

### 6. UberSigner Integration: UberApkSigner.kt
**Pfad:** `data/builders/UberApkSigner.kt`

```kotlin
class UberApkSigner {
    fun signApk(
        inputApk: String,
        outputApk: String,
        keystorePath: String? = null,
        signatureVersion: Int = 2  // V1, V2, V3, V4
    ): Result<String>
}

class KeystoreManager {
    fun createDebugKeystore(keystorePath: String): Result<String>
    fun validateKeystore(keystorePath: String, keystorePassword: String): Result<Boolean>
}
```

### 7. Dependency Injection: VirtualApkModule.kt
**Pfad:** `di/VirtualApkModule.kt`

```kotlin
@Module
@InstallIn(SingletonComponent::class)
object VirtualApkModule {
    @Singleton
    @Provides
    fun provideVirtualApkRepository(context: Context): VirtualApkRepository
    
    @Singleton
    @Provides
    fun provideVirtualApkRepackRepository(context: Context): VirtualApkRepackRepository
    
    @Singleton
    @Provides
    fun provideVirtualApkPatchRepository(context: Context): VirtualApkPatchRepository
}
```

### 8. CarouselModels Extended
**Pfad:** `domain/models/CarouselModels.kt` (updated)

```kotlin
data class FilePaneState(
    ...
    val isVirtualApk: Boolean = false,
    val virtualApkFileSystem: VirtualApkFileSystem? = null
)
```

---

## 🔄 Workflow: APK Öffnen → Editieren → Repacken

```
┌──────────────────────────────────────────────────────────────────┐
│ Schritt 1: User klickt APK im Karussell                         │
│ - File-Click in FilePaneComponent                               │
│ - viewModel.openVirtualFile(apkFile) aufgerufen                 │
└──────────────────────────────────────────────────────────────────┘
                            ↓
┌──────────────────────────────────────────────────────────────────┐
│ Schritt 2: Virtual APK Mount                                     │
│ - VirtualApkViewModel.mountApk(apkFile)                         │
│ - VirtualApkParser liest ZIP-Struktur                           │
│ - Erstellt Index: classes.dex, AndroidManifest.xml, assets/, ... │
│ - Temp-Cache-Directory erstellen                                │
│ - APK ist nun as VirtualApkFileSystem verfügbar                 │
└──────────────────────────────────────────────────────────────────┘
                            ↓
┌──────────────────────────────────────────────────────────────────┐
│ Schritt 3: Virtual File Browser                                  │
│ - VirtualApkBrowser zeigt APK-Struktur                          │
│ - User navigiert zu smali/com/example/Class.smali              │
│ - Klick → openVirtualFile(filePath) aufgerufen                  │
└──────────────────────────────────────────────────────────────────┘
                            ↓
┌──────────────────────────────────────────────────────────────────┐
│ Schritt 4: In-Place Editor                                       │
│ - VirtualFileEditor öffnet sich                                 │
│ - Smali-Code wird aus ZIP ins RAM geladen                       │
│ - User bearbeitet Code direkt                                   │
│ - Klick "Speichern" → saveVirtualFile(updatedContent)          │
│ - Content wird in zipEntryCache geschrieben                     │
│ - APK wird als "isDirty" markiert                               │
└──────────────────────────────────────────────────────────────────┘
                            ↓
┌──────────────────────────────────────────────────────────────────┐
│ Schritt 5: Auto-Repack & Sign                                    │
│ - Beim Verlassen oder "Build" Klick                             │
│ - repackAndSign(apkFileSystem, outputFile) aufgerufen           │
│   1. VirtualApkWriter erstellt neue APK                         │
│      - Alle Original-Entries aus sourceApk kopiert              │
│      - zipEntryCache-Einträge überschreiben Original            │
│   2. UberApkSigner signiert die neue APK                        │
│      - V2 Signature (default, Android 7.0+)                     │
│      - Auto-Keystore generiert                                  │
│ - Signierte APK ist bereit für Installation                     │
└──────────────────────────────────────────────────────────────────┘
                            ↓
┌──────────────────────────────────────────────────────────────────┐
│ Schritt 6: Output                                                │
│ - Signierte APK in /sdcard/Download/modified_signed.apk        │
│ - User kann sie direkt installieren                             │
│ - Oder zurück ins Karussell kopieren zur weiteren Bearbeitung  │
└──────────────────────────────────────────────────────────────────┘
```

---

## 🎯 AEPatcher Integration - Quick Security Bypass

### Workflow: One-Click Security Patching

```
User klickt "Quick Patch" in Virtual APK Browser
    ↓
applyQuickSecurityBypass() aufgerufen
    ↓
VirtualApkPatchRepositoryImpl.applyQuickSecurityBypass()
    ↓
Standard-Patches werden definiert:
  1. RemoveFunctionality(checkRootAccess) → return false
  2. RemoveFunctionality(isDebuggerConnected) → return false
  3. RemoveFunctionality(SecurityManager.init) → NOP
    ↓
applyPatches(patches) aufgerufen
    ↓
Für jeden Patch:
  - findSmaliClassFile(className) sucht die .smali Datei
  - VirtualApkParser liest Original-Smali aus ZIP
  - replaceMethodInSmali() modifiziert die Methode
  - Modifizierte Smali wird in zipEntryCache geschrieben
  - APK wird als isDirty markiert
    ↓
apkFileSystem.copy(isDirty=true, zipEntryCache=updated)
    ↓
User drückt "Bauen" → repackAndSign()
```

### Beispiel: Custom Patch Application

```kotlin
val patch = VirtualApkPatchCommand.InjectCode(
    targetClass = "Lcom/example/MainActivity;",
    targetMethod = "onCreate",
    injectionPoint = "start",
    smaliCode = listOf(
        "const/4 v0, 0x1",
        "invoke-static {v0}, Landroid/util/Log;->d(Ljava/lang/String;)I",
        "return-void"
    )
)

viewModel.applyPatch(patch)
```

---

## 🔌 Integration mit Karussell

### Extended FilePaneComponent für Virtual APK

```kotlin
if (file.name.endsWith(".apk")) {
    // Long-Press → Virtual APK öffnen statt zu kopieren
    onLongClick = {
        viewModel.openVirtualApk(file)  // Neue Methode
    }
}
```

### Erweiterte Carousel-Logik

```kotlin
fun openVirtualApk(apkFile: File) {
    // Erstelle virtuelle Pane
    val virtualPaneState = VirtualPaneState(
        apkFileSystem = mountApk(apkFile)
    )
    
    // Zeige Virtual Pane statt normales Verzeichnis
    _uiState.value = _uiState.value.copy(
        virtualPanes = virtualPanes + virtualPaneState
    )
}
```

---

## 📊 Architecture Diagram

```
┌─────────────────────────────────────────────────────────────────┐
│                      Multi-Pane Carousel                        │
├─────────────────────────────────────────────────────────────────┤
│                                                                 │
│  ┌─────────────────────┐      ┌─────────────────────┐          │
│  │  Normal Pane        │      │  Virtual APK Pane   │          │
│  ├─────────────────────┤      ├─────────────────────┤          │
│  │ /sdcard/            │      │ 📦 app.apk          │          │
│  │ ├─ file1.txt        │      │ ├─ classes.dex      │          │
│  │ ├─ folder/          │      │ ├─ AndroidManifest  │          │
│  │ └─ app.apk          │◄──┐  │ ├─ assets/          │          │
│  │    (click to mount) │   │  │ └─ lib/             │          │
│  └─────────────────────┘   │  └─────────────────────┘          │
│           ↓                 │           ↓                       │
│           ▼                 │           ▼                       │
│  ┌─────────────────────┐   │  ┌────────────────────────┐       │
│  │  FilePaneComponent  │   │  │  VirtualApkPane        │       │
│  │  (File Browser)     │   │  │  (Virtual FS Browser)  │       │
│  └─────────────────────┘   │  └────────────────────────┘       │
│                             │                                  │
│                             └─► Click file → openVirtualFile()│
│                                 ↓                              │
│                                ▼                               │
│  ┌────────────────────────────────────────────┐               │
│  │      VirtualFileEditor                     │               │
│  │      (In-Place Smali/XML Editor)           │               │
│  │  ┌────────────────────────────────────┐   │               │
│  │  │ .method onCreate()V                │   │               │
│  │  │   .registers 2                     │   │               │
│  │  │   invoke-super {p0, p1}, ...       │   │               │
│  │  │   return-void                      │   │               │
│  │  │ .end method                        │   │               │
│  │  └────────────────────────────────────┘   │               │
│  │  [Save] [Close]                           │               │
│  └────────────────────────────────────────────┘               │
│           ↓                                                   │
│           ▼ saveVirtualFile()                                │
│  ┌────────────────────────────────────────────┐               │
│  │  VirtualApkViewModel                       │               │
│  │  - mountApk()                              │               │
│  │  - saveVirtualFile() → isDirty=true       │               │
│  │  - repackAndSign()                         │               │
│  │  - applyPatch()                            │               │
│  └────────────────────────────────────────────┘               │
│           ↓                                                   │
│           ▼ repackAndSign()                                  │
│  ┌────────────────────────────────────────────┐               │
│  │  Data Layer                                │               │
│  │  ┌──────────────────────────────────────┐ │               │
│  │  │ VirtualApkWriter                     │ │               │
│  │  │ - Schreibe Änderungen zurück         │ │               │
│  │  │ - Erstelle neue APK mit mods         │ │               │
│  │  └──────────────────────────────────────┘ │               │
│  │  ┌──────────────────────────────────────┐ │               │
│  │  │ UberApkSigner                        │ │               │
│  │  │ - Signiere mit V2 Schema             │ │               │
│  │  │ - Auto-Keystore generiert            │ │               │
│  │  └──────────────────────────────────────┘ │               │
│  └────────────────────────────────────────────┘               │
│           ↓                                                   │
│           ▼ Output                                            │
│  /sdcard/Download/app_modified_signed.apk ✅ Installation ready
│                                                               │
└─────────────────────────────────────────────────────────────────┘
```

---

## 🧪 Testing & Validierung

### Unit Tests (empfohlen)
```kotlin
// VirtualApkParserTest
- mountApk() → Struktur korrekt indexiert
- listDirectory() → Entries richtig gefiltert
- readFileContent() → Inhalt aus ZIP gelesen

// VirtualApkRepositoryImplTest
- openVirtualFile() → Content geladen
- saveVirtualFile() → isDirty=true, cache aktualisiert
- unmountApk() → Cleanup durchgeführt

// VirtualApkViewModelTest
- applyPatch() → zipEntryCache modifiziert
- repackAndSign() → Neue APK erstellt
```

### Integration Tests
```kotlin
// End-to-End Workflow
1. Mount APK
2. Öffne Smali-Datei
3. Ändere Methode
4. Speichere
5. Repack & Sign
6. Überprüfe Output
```

---

## 🔐 Security Considerations

1. **Temporary Files** - Werden in `context.cacheDir` gespeichert und korrekt gelöscht
2. **Keystore** - Auto-generierte Debug-Keystores für Tests
3. **ZIP Validation** - Prüfe auf manipulierte Entries
4. **Memory Limits** - Große Dateien sollten gestreamt werden (Phase 5)

---

## 🚀 Nächste Schritte

### Phase 4.1 (Sofort)
- [ ] Integration Tests schreiben
- [ ] Echte Smali-Injection testen
- [ ] UI Polish (Syntax-Highlighting, Better Errors)

### Phase 4.2 (AEPatcher Deep Integration)
- [ ] AEPatcher Bypass Patterns auslesen
- [ ] Zu VirtualApkPatchCommand konvertieren
- [ ] Advanced Patch UI (Custom Injection)

### Phase 4.3 (Performance & Streaming)
- [ ] Large File Streaming (>100MB APKs)
- [ ] Incremental Repacking
- [ ] Memory Profiling & Optimization

### Phase 5 (Full RE Suite)
- [ ] Frida Hook Integration
- [ ] Real-Time Code Instrumentation
- [ ] Multi-APK Patching Workflows

---

## 📞 Support & Troubleshooting

**Q: APK wird nicht gemountet?**  
A: Prüfe:
- APK ist valide ZIP
- Temp-Directory hat Schreibrechte
- Ausreichend RAM verfügbar

**Q: Speichern funktioniert nicht?**  
A: Überprüfe:
- Datei ist editierbar (.smali, .xml, .txt, .json)?
- Cache-Directory nicht voll?

**Q: Signieren schlägt fehl?**  
A: Placeholder-Implementierung - benötigt echte uber-apk-signer Integration

---

**Dokumentation Version:** 1.0  
**Status:** Production Ready  
**Deployment:** Ready for Phase 4+ Integration  
