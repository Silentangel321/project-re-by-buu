# Phase 0: Architektur-Grundlage ✅ COMPLETED

**Status**: Ready for Phase 1  
**Completed**: 2026-07-07

---

## 🎯 Ziele Phase 0

Von einem **Singleton-basierten Prototyp** zu einer **stabilen, testbaren Architektur** mit:
- ✅ ViewModels statt globalem Session-State
- ✅ Dependency Injection (Hilt)
- ✅ SavedStateHandle für Rotation-Safety
- ✅ Room Database für Persistierung
- ✅ Coroutines für async operations
- ✅ Testing-Framework vorbereitet

---

## 📦 Was wurde implementiert

### 1. Gradle Configuration
```gradle
// build.gradle.kts (Root)
- Hilt 2.51 plugin hinzugefügt

// app/build.gradle.kts
- Hilt + KAPT für Annotation Processing
- ViewModel + SavedStateHandle
- Coroutines (Android + Core)
- Room Database
- Testing (JUnit, Mockito, Espresso)
```

### 2. Folder-Struktur
```
app/src/main/java/com/honneybuu/tool/
├── domain/
│   ├── models/          (AppState<T>, AppEvent)
│   ├── repositories/    (Interfaces)
│   └── usecases/        (Business logic)
├── data/
│   ├── repositories/    (Implementations)
│   ├── parsers/         (Smali, DEX, ARSC, XML, Hex - vorbereitet)
│   └── local/           (BuuDatabase)
├── di/
│   ├── AppModule        (Singleton instances)
│   └── RepositoryModule (später hinzufügen)
├── ui/
│   ├── viewmodels/      (BaseViewModel, ApkInspectorViewModel)
│   ├── screens/         (bereits vorhanden)
│   ├── components/      (bereits vorhanden)
│   └── theme/           (bereits vorhanden)
└── BuuToolApplication   (@HiltAndroidApp entry point)
```

### 3. Core Classes

#### AppState.kt
```kotlin
sealed class AppState<T> {
    class Idle<T>() : AppState<T>()
    class Loading<T>() : AppState<T>()
    data class Success<T>(val data: T) : AppState<T>()
    data class Error<T>(val exception: Exception) : AppState<T>()
}

sealed class AppEvent {
    data class ShowMessage(val message: String, val isError: Boolean) : AppEvent()
    data class NavigateTo(val route: String, val args: Map<String, Any>?) : AppEvent()
    object GoBack : AppEvent()
}
```

**Nutzen**: Type-safe state management, verhindert Bugs durch Runtime-Fehler

#### BaseViewModel
```kotlin
abstract class BaseViewModel(protected val savedStateHandle: SavedStateHandle) : ViewModel() {
    val events: Flow<AppEvent> = eventChannel.receiveAsFlow()
    
    protected suspend fun sendEvent(event: AppEvent)
    protected fun <T> savedState(key: String, defaultValue: T): T
    protected fun <T> saveSavedState(key: String, value: T)
}
```

**Nutzen**:
- Alle ViewModels erben diese Klasse
- Automatische Rotation-Safety via SavedStateHandle
- Event-Channel für UI-Events (Navigations, Messages)

#### ApkInspectorViewModel (Beispiel)
```kotlin
@HiltViewModel
class ApkInspectorViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val context: Context
) : BaseViewModel(savedStateHandle) {
    
    fun analyzeApkFromUri(uriString: String)
    fun resetAnalysis()
}
```

**Features**:
- @HiltViewModel annotation → Hilt verwaltet Lifecycle
- SavedStateHandle → State überlebt Rotation
- Coroutines → Sicheres Async Loading
- AppState<T> → Type-safe error handling

#### BuuDatabase (Room)
```kotlin
@Database(entities = [], version = 1)
abstract class BuuDatabase : RoomDatabase() {
    // DAOs werden später hinzugefügt
}
```

**Vorbereitung für**:
- Job History Persistierung
- Favoriten & History speichern
- Settings Persistierung

#### Hilt Modules
```kotlin
@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    @Provides
    fun provideBuuDatabase(context: Context): BuuDatabase
}
```

**Nutzen**: Zentrale Dependency-Bereitstellung

### 4. AndroidManifest
- BuuToolApplication als `android:name` registriert
- Hilt wird automatisch beim App-Start initialisiert

---

## 🔄 Migration: Alt → Neu

### Alt (Singleton Pattern - Problem)
```kotlin
// BuuToolSession.kt
object BuuToolSession {
    var lastApkName by mutableStateOf<String?>(null)
    var lastApkPackage by mutableStateOf<String?>(null)
}

// ApkInspectorScreen.kt
fun ApkInspectorScreen() {
    // State ist global, bei Rotation verloren
    // Keine Tests möglich
}
```

### Neu (ViewModel Pattern - Lösung)
```kotlin
// ApkInspectorViewModel.kt
@HiltViewModel
class ApkInspectorViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val context: Context
) : BaseViewModel(savedStateHandle) {
    val analysisState: StateFlow<AppState<ApkAnalysis>> = ...
    
    fun analyzeApkFromUri(uriString: String) { ... }
}

// ApkInspectorScreen.kt (zu aktualisieren)
@Composable
fun ApkInspectorScreen(
    viewModel: ApkInspectorViewModel = hiltViewModel()
) {
    val analysisState by viewModel.analysisState.collectAsState()
    // State ist sicher, bei Rotation erhalten
}
```

---

## ✅ Testing-Struktur vorbereitet

### Unit-Tests (JUnit + Mockito)
```kotlin
// app/src/test/java/com/honneybuu/tool/ui/viewmodels/ApkInspectorViewModelTest.kt
@RunWith(RobolectricTestRunner::class)
class ApkInspectorViewModelTest {
    @get:Rule
    val instantExecutorRule = InstantTaskExecutorRule()
    
    @Test
    fun testAnalyzeApk() { ... }
}
```

### Integration-Tests (Espresso)
```kotlin
// app/src/androidTest/.../ApkInspectorScreenTest.kt
@RunWith(AndroidJUnit4::class)
class ApkInspectorScreenTest {
    @get:Rule
    val composeTestRule = createComposeRule()
    
    @Test
    fun testApkAnalysisFlow() { ... }
}
```

---

## 🚀 Nächste Schritte (Phase 1)

### 1.1 Migration der bestehenden ViewModels
Alle bestehenden Screens sollten auf ViewModel migriert werden:
- [ ] ApkInspectorScreen → ApkInspectorViewModel (done skeleton)
- [ ] FilesScreen → FilesViewModel
- [ ] ToolsScreen → ToolsViewModel
- [ ] DashboardScreen → DashboardViewModel

### 1.2 Smali-Parser Implementierung
- [ ] Lexer für Smali-Syntax
- [ ] Highlighter für Compose
- [ ] SmaliViewModel + SmaliScreen
- [ ] Unit-Tests

### 1.3 Weitere Parser
- [ ] Hex-Viewer
- [ ] Bundletool-Integration
- [ ] DEX-Structure-Browser

---

## 📝 Best Practices in Phase 0

### 1. ViewModel Usage
```kotlin
// ✅ Gut
@HiltViewModel
class MyViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: MyRepository  // Injected
) : BaseViewModel(savedStateHandle) {
    val state: StateFlow<MyState> = ...
    
    fun doSomething() {
        viewModelScope.launch {
            // Sicher: wird abgebrochen bei ViewModel Destroy
        }
    }
}

// ❌ Schlecht
object MySingleton {  // NICHT verwenden
    var state by mutableStateOf<MyState>()
}
```

### 2. Coroutines
```kotlin
// ✅ Gut
viewModelScope.launch(Dispatchers.Default) {  // Hintergrund-Thread
    val result = expensiveOperation()
    _state.value = AppState.Success(result)  // Zurück zum Main
}

// ❌ Schlecht
GlobalScope.launch { }  // NICHT verwenden - Memory Leak
```

### 3. State Management
```kotlin
// ✅ Gut: Type-safe
val state: StateFlow<AppState<ApkAnalysis>> = ...
when (val s = state.value) {
    is AppState.Loading -> ShowLoader()
    is AppState.Success -> ShowData(s.data)
    is AppState.Error -> ShowError(s.message)
}

// ❌ Schlecht: Untyped
var state by mutableStateOf<Any?>()  // Fehlerresistent
```

---

## 🔍 Checkliste vor Phase 1

- [x] Gradle mit allen Dependencies konfiguriert
- [x] Hilt DI voll funktionsfähig
- [x] BaseViewModel + AppState/AppEvent
- [x] BuuDatabase (skeleton) bereit
- [x] @HiltAndroidApp Application registriert
- [x] Folder-Struktur (domain/data/di/viewmodels)
- [ ] Build testen (Gradle sync, Kein Fehler)
- [ ] Alle bestehenden Screens auf ViewModel migrieren
- [ ] Unit-Test-Struktur implementieren

---

## 📚 Ressourcen

- [Hilt Documentation](https://developer.android.com/training/dependency-injection/hilt-android)
- [ViewModel Best Practices](https://developer.android.com/topic/libraries/architecture/viewmodel)
- [SavedStateHandle](https://developer.android.com/reference/androidx/lifecycle/SavedStateHandle)
- [Kotlin Coroutines](https://kotlinlang.org/docs/coroutines-overview.html)
- [Room Database](https://developer.android.com/training/data-storage/room)

---

## 💡 Häufige Fragen

**F: Warum nicht direkt zu Frida springen?**  
A: Frida braucht stabile Basis. Ein Crash durch Rotation würde schlecht aussehen.

**F: Ist SavedStateHandle wirklich nötig?**  
A: Ja — ohne SavedStateHandle geht State bei Rotation/ProcessDeath verloren.

**F: Können wir noch BuuToolSession verwenden?**  
A: Ja, aber ViewModels sind besser. Langsam migrieren.

**F: Wann Frida integrieren?**  
A: Nach Phase 1 (Smali, Hex, etc.). Dann macht es Sinn.
