# PHASE 0: ARCHITECTURE REFACTORING ✅ IN PROGRESS

## ✅ Already Completed in Phase 0

### 1. Gradle Configuration
- [x] Hilt Dependency Injection plugin added
- [x] ViewModel + SavedStateHandle dependencies
- [x] Room Database dependencies
- [x] Coroutines dependencies
- [x] Testing framework dependencies (JUnit, Mockito, Espresso)
- [x] Kapt plugin for annotation processing

### 2. New Folder Structure
- [x] `domain/models/` - Business logic models & state classes
- [x] `domain/repositories/` - Repository interfaces
- [x] `domain/usecases/` - Use case implementations
- [x] `data/repositories/` - Repository implementations
- [x] `data/parsers/` - Smali, DEX, ARSC, XML parsers (structure prepared)
- [x] `data/local/` - Room Database
- [x] `di/` - Hilt Dependency Injection modules
- [x] `ui/viewmodels/` - ViewModel implementations

### 3. Core Classes
- [x] `AppState<T>` - Sealed class for type-safe state management
- [x] `AppEvent` - Sealed class for UI events (navigation, messages)
- [x] `BaseViewModel` - Abstract ViewModel with SavedStateHandle, Event Channel
- [x] `ApkInspectorViewModel` - Example ViewModel (with Hilt @HiltViewModel)
- [x] `BuuToolApplication` - Hilt @HiltAndroidApp entry point
- [x] `BuuDatabase` - Room Database skeleton
- [x] `AppModule` - Hilt module for singleton instances

### 4. Android Manifest
- [x] Registered BuuToolApplication in manifest
- [x] Ready for Hilt initialization

---

## 🚀 Architecture Benefits

1. **Rotation Safety**: SavedStateHandle preserves state during device rotation
2. **Memory Management**: Proper ViewModel lifecycle prevents memory leaks
3. **Dependency Injection**: Hilt manages all dependencies automatically
4. **Async Operations**: Coroutines for safe background tasks
5. **Type-safe State**: AppState<T> sealed class prevents runtime errors
6. **Testability**: ViewModels can be tested without Android context

---

## 📋 PHASE 1: CORE RE-FEATURES (Next)

### 1.1 Smali Parser + Viewer
- [ ] Smali token lexer (registers, instructions, labels)
- [ ] Syntax highlighting in Compose
- [ ] Line numbers, search, scroll
- [ ] Smali file detection
- [ ] Unit tests for lexer
- [ ] SmaliViewModel + SmaliScreen

### 1.2 Hex Viewer
- [ ] Byte-to-hex conversion
- [ ] ASCII representation (16-byte rows)
- [ ] Offset navigation
- [ ] File search by offset
- [ ] HexViewerViewModel + HexViewerScreen

### 1.3 Bundletool Integration
- [ ] APK Bundle structure parsing
- [ ] Split-APK listing
- [ ] XAPK/APKM extraction (read-only)
- [ ] Module dependency visualization
- [ ] BundleAnalyzerViewModel

### 1.4 DEX Structure Browser
- [ ] DEX header parsing
- [ ] Class listing from DEX
- [ ] Method enumeration
- [ ] String pool preview
- [ ] DexAnalyzerViewModel

**Timeline**: 2 weeks  
**Deliverables**: 4 new screens, 4 ViewModels, >50% unit test coverage

---

## 📊 PHASE 2: ADVANCED ANALYSIS (Later)

### 2.1 ARSC Parser
- [ ] ARSC chunk parsing
- [ ] Resource type enumeration
- [ ] String pool decoding
- [ ] Resource entries listing

### 2.2 XML Decoder
- [ ] XML chunk parsing from APK
- [ ] String pool linking
- [ ] Resource ID resolution
- [ ] Pretty-print XML

### 2.3 Enhanced Manifest Viewer
- [ ] AXML → XML conversion
- [ ] Activity/Service tree
- [ ] Intent filter display
- [ ] Permissions detailed view

### 2.4 Signing Workflow
- [ ] Keystore listing
- [ ] Certificate details
- [ ] Re-signing helper UI

**Timeline**: 2 weeks

---

## ✅ PHASE 3: ADVANCED MANIPULATION ENGINE (COMPLETE)

⚠️ **MAJOR SCOPE CHANGE**: Project transformed from "Inspector" → "Full Manipulation Engine"

### 3.1 Frida Dynamic Instrumentation ✅ COMPLETE
- [x] Feature design complete
- [x] FridaServer (binary management on :27042)
- [x] ProcessBrowser (ActivityManager enumeration)
- [x] HookEngine (injection framework with logging)
- [x] FridaViewModel (process list + hook management)
- [x] FridaScreen (Compose UI with process cards)
- [x] Real-time hook log tracking (max 1000 logs)
- [x] 3 JavaScript hook templates (disable_net_security, log_strings, bypass_ssl)

### 3.2 InjectDocumentsProvider ✅ COMPLETE
- [x] Feature design complete
- [x] ProviderInjectionEngine (6-step workflow)
- [x] DocumentProvider Smali generation
- [x] AndroidManifest.xml patching
- [x] APK ZIP extraction/repackaging
- [x] SafeDocumentProviderInjector (validation wrapper)
- [x] ProviderInjectionViewModel (progress tracking)
- [x] ProviderInjectionScreen (0/25/100% progress UI)

### 3.3 AEPatcher (Encryption Patcher) ✅ COMPLETE
- [x] Feature design complete
- [x] AEPatcherEngine (detection + patching)
- [x] Protection identification (DEX, String, Anti-debug, Root, Signature)
- [x] 5 protection types detected with confidence scoring
- [x] Smali patch generation (3 patch templates)
- [x] SmaliPatcher (method injection utility)
- [x] AEPatcherViewModel (analysis + patching)
- [x] AEPatcherScreen (protection list + patch UI)

### 3.4 Simple-Request-Root (Optional) ✅ COMPLETE
- [x] Feature design complete
- [x] RootExecutor (su binary detection)
- [x] RootAccessInfo (rooted status + method)
- [x] Command execution as root (/system/bin/su -c)
- [x] RealRoot verification (uid=0 check)
- [x] SafeRootRequestHandler (safety gates + validation)
- [x] Dangerous pattern blocking (rm -rf, dd, fork bombs)
- [x] RootAccessViewModel (status + executor)
- [x] RootAccessScreen (root status + command UI)

### 3.5 Infinite-Storage-Glitch (Optional) ✅ COMPLETE
- [x] Feature design complete
- [x] StorageGlitchEngine (exploitation logic)
- [x] DocumentProvider enumeration (all installed apps)
- [x] Storage exploit opportunity detection
- [x] Safe file copy with progress (8KB buffer streaming)
- [x] SafeStorageGlitchHandler (size limits + permission checks)
- [x] StorageGlitchViewModel (detection + copy)
- [x] StorageGlitchScreen (opportunity list UI)

### 3.6 Safety & Legal ⏳ IN PROGRESS
- [ ] Opt-in dialog system
- [ ] Legal disclaimers for each feature
- [ ] Feature gating in SettingsStore
- [ ] User approval workflows
- [ ] Consent tracking

**Timeline**: Complete (3 weeks) - Core engines + ViewModels + Screens all implemented (2500+ LOC)
**Next Phase**: Integration + Legal system + User approvals

---

## 📊 PHASE 4: OPTIMIZATION & POLISH (Future)

After Advanced Features Complete:
- [ ] Performance profiling
- [ ] Memory optimization
- [ ] UI responsiveness improvements
- [ ] Crash reporting
- [ ] Analytics
- [ ] Plugin architecture

---

## ⚠️ INTENTIONALLY EXCLUDED (By Design)

These features will NOT be implemented:

### Intentionally Out of Scope
- Kill signature verification globally
- Inject logging into foreign APKs
- Dex string auto-decryption for third-party
- Foreign private-key reuse
- Automated integrity bypass
- Native binary patching
- Foreign app activity auto-launching

**Reason**: These would cross from "testing own apps" into "unauthorized third-party manipulation"
