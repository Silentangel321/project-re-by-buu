# BUU TOOL - Schnell-Referenz Guide

## 🎯 5-Minuten Überblick

**Was ist BUU TOOL?**
> Moderner Android Workspace & Safe Reverse-Engineering Inspector built mit Kotlin + Compose

**Was macht es?**
1. 📁 **Files:** Multi-pane explorer mit search & filter
2. 🔍 **APK Inspector:** Analyze APKs (Manifest, Resources, Signatures, etc.)
3. 🎨 **Baukasten:** Build modifizierte APKs mit Feature-Injection
4. 📱 **App Manager:** List + Extract installierte Apps
5. 📊 **Logcat Viewer:** Live logcat stream mit color-coding
6. ⚙️ **Advanced RE:** Patches, Instrumentation, Provider-Injection

**Stack:**
- Kotlin 2.0 + Jetpack Compose 2024
- Hilt DI + StateFlow + Coroutines
- Min SDK 24 (Android 7.0), Target SDK 35

**Status:** 🟢 **Production-Ready** (Phase 6 Complete)

---

## 📂 Schnell-Navigation

### Wichtige Files

| Datei | Pfad | Zweck |
|-------|------|-------|
| **App Entry** | `MainActivity.kt` | Single Activity |
| **Navigation** | `AppScreen.kt` | Route Definitions |
| **Theme** | `ui/theme/` | Colors, Typography |
| **Dashboard** | `DashboardScreen.kt` | Home Screen |
| **Files** | `FilesScreen.kt` | Multi-Pane Explorer |
| **APK Inspector** | `ApkInspectorScreen.kt` | APK Analysis |
| **Baukasten** | `BaukastenScreen.kt` | APK Generator |
| **App Manager** | `AppManagerScreen.kt` | App Listing (Phase 6) |
| **Logcat** | `LogcatScreen.kt` | Live Logs (Phase 6) |

### Important Modules

| Modul | Zweck | Key Files |
|-------|-------|-----------|
| **data/parsers/** | APK Parsing | ArscParser, AXmlParser, DexParser |
| **data/builders/** | APK Building (Phase 5) | ApkRepacker, SigningEngine |
| **data/manager/** | App Management (Phase 6) | AppRepository, BackgroundInstaller |
| **data/debug/** | Debugging (Phase 6) | LiveLogcatService |
| **ui/viewmodels/** | State Management | BaukastenViewModel, LogcatViewModel |
| **di/** | Dependency Injection | AppModule, AppManagerModule |

---

## 🚀 Quick Commands

### Build & Run
```bash
# Debug APK
./gradlew assembleDebug

# Release APK  
./gradlew assembleRelease

# Run on device
./gradlew installDebug

# Tests
./gradlew test
```

### Clean & Rebuild
```bash
./gradlew clean build
```

### View Gradle Tasks
```bash
./gradlew tasks
```

---

## 🏗️ Project Phases

| Phase | Status | Features |
|-------|--------|----------|
| **0** | ✅ | Setup, Theme, Architecture |
| **1** | ✅ | Dashboard, Files Explorer |
| **2** | ✅ | RE Engine, APK Inspector |
| **3** | ✅ | Advanced RE Features |
| **4** | ✅ | Virtual APK System |
| **5** | ✅ | Baukasten-Generator |
| **6** | ✅ | App-Management + Logcat |

---

## 📚 Documentation Map

```
PROJECT ROOT
│
├── PROJECT_OVERVIEW_2024.md ◄── YOU ARE HERE
│
├── buu-tool/
│   ├── README.md ................... Main Docs
│   ├── REPO_DECISIONS.md ........... Design Decisions
│   │
│   ├── PHASE_0_COMPLETE.md ......... Setup & Architecture
│   ├── PHASE_3_ADVANCED_FEATURES.md Phase 3 Details
│   ├── PHASE_5_COMPLETE.md ......... Baukasten Complete
│   ├── PHASE_6_COMPLETE.md ......... App-Management Summary
│   ├── PHASE_6_QUICK_START.md ...... Phase 6 API Guide
│   ├── PHASE_6_ARCHITECTURE.md ..... Phase 6 System Design
│   ├── PHASE_6_TESTING_GUIDE.md .... Phase 6 Test Templates
│   ├── PHASE_6_VERIFICATION.md ..... Phase 6 Checklist
│   │
│   ├── RE_ENGINE_README.md ......... RE Engine Documentation
│   ├── VIRTUAL_APK_ARCHITECTURE.md . Phase 4 Details
│   ├── BAUKASTEN_GENERATOR_ARCHITECTURE.md Phase 5 Details
│   ├── BAUKASTEN_QUICK_START.md .... Phase 5 API Guide
│   ├── CAROUSEL_INTEGRATION_GUIDE.md Multi-Pane Explorer
│   ├── COMPONENT_MATRIX.md ......... Component Overview
│   └── ADDITIONAL_LIBRARY_PLAN.md .. Future Features
```

---

## 🎯 Common Tasks

### Add a New Screen

```kotlin
// 1. Create Screen
@Composable
fun MyNewScreen() { 
    // ... UI code
}

// 2. Add Route
data object MyNewScreen : AppScreen("my_new_screen")

// 3. Register Navigation
composable(AppScreen.MyNewScreen.route) {
    MyNewScreen()
}

// 4. Link from other screen
navController.navigate(AppScreen.MyNewScreen.route)
```

### Add a ViewModel

```kotlin
@HiltViewModel
class MyViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: MyRepository
) : ViewModel() {
    
    private val _state = MutableStateFlow(MyState())
    val state: StateFlow<MyState> = _state.asStateFlow()
    
    fun updateState() {
        viewModelScope.launch(Dispatchers.IO) {
            // Do work
        }
    }
}
```

### Use ViewModel in Compose

```kotlin
@Composable
fun MyScreen(viewModel: MyViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsState()
    
    LazyColumn {
        items(state.items) { item ->
            // Render item
        }
    }
}
```

### Add DI Module

```kotlin
@Module
@InstallIn(SingletonComponent::class)
object MyModule {
    
    @Provides
    @Singleton
    fun provideMyRepository(context: Context): MyRepository {
        return MyRepository(context)
    }
}
```

---

## 🔍 Code Navigation Tips

### Find a Screen
```
Search: "Screen.kt" → AppManagerScreen, LogcatScreen, etc.
```

### Find a ViewModel
```
Search: "ViewModel.kt" → Matches all ViewModels
```

### Find Routes
```
Search: "AppScreen" → All route definitions
```

### Find DI Configuration
```
Search: "@Module" or "@Provides" → DI config files
```

### Find a Composable
```
Search: "@Composable fun" → All UI components
```

---

## 🧪 Testing Quick Reference

### Unit Test Template
```kotlin
@RunWith(AndroidJUnit4::class)
class MyFeatureTest {
    
    @get:Rule
    val instantExecutorRule = InstantTaskExecutorRule()
    
    @Test
    fun myFeature_workAsExpected() {
        // Arrange
        // Act
        // Assert
    }
}
```

### UI Test Template
```kotlin
@RunWith(AndroidJUnit4::class)
class MyScreenTest {
    
    @get:Rule
    val composeRule = createComposeRule()
    
    @Test
    fun screen_rendersCorrectly() {
        composeRule.setContent {
            MyScreen()
        }
        
        composeRule.onNodeWithText("Title").assertIsDisplayed()
    }
}
```

---

## 🎨 Theme Customization

### Change Colors

Edit `ui/theme/Color.kt`:
```kotlin
val Purple = Color(0xFF7C3AED)  // Primary
val Green = Color(0xFF10B981)   // Accent
```

### Use Theme in Compose

```kotlin
@Composable
fun MyScreen() {
    Surface(
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.fillMaxSize()
    ) {
        // Content
    }
}
```

---

## 🚨 Common Issues & Fixes

| Issue | Fix |
|-------|-----|
| Build fails | `./gradlew clean build` |
| Hilt can't find injection | Add `@Inject` to constructor |
| Recomposition loops | Check `StateFlow.collect()` |
| Memory leaks | Verify `viewModelScope` usage |
| Dark mode not working | Check `isSystemInDarkTheme()` |
| Rotation loses state | Use `SavedStateHandle` |

---

## 📱 Android Version Support

| API Level | Version | Min SDK | Target |
|-----------|---------|---------|--------|
| 24 | Android 7.0 | ✅ Yes | - |
| 28 | Android 9.0 | ✅ Yes | - |
| 31 | Android 12 | ✅ Yes | - |
| 34 | Android 14 | ✅ Yes | ✅ Yes |
| 35 | Android 15 | ✅ Yes | ✅ Yes |

---

## 🔐 Permissions

### AndroidManifest.xml Permissions

```xml
<!-- Package querying -->
<uses-permission android:name="android.permission.QUERY_ALL_PACKAGES" />

<!-- File access -->
<uses-permission android:name="android.permission.READ_EXTERNAL_STORAGE" />
<uses-permission android:name="android.permission.WRITE_EXTERNAL_STORAGE" />

<!-- Logcat (Phase 6) -->
<uses-permission android:name="android.permission.READ_LOGS" />

<!-- Installation (Phase 6) -->
<uses-permission android:name="android.permission.INSTALL_PACKAGES" />

<!-- Root operations (optional) -->
<uses-permission android:name="android.permission.ACCESS_SUPERUSER" />
```

---

## 🌍 Internationalization (i18n)

### Supported Languages

- **English** (Default)
- **Deutsch** (German) - Optional

### Access Strings

```kotlin
@Composable
fun MyScreen() {
    Text(text = stringResource(id = R.string.my_string))
}
```

### Add New String

Edit `res/values/strings.xml`:
```xml
<string name="my_string">My Text</string>
```

---

## 📊 Performance Tips

1. **Use LazyColumn** instead of Column for large lists
2. **Use StateFlow** instead of MutableState for complex state
3. **Use Dispatchers.IO** for all I/O operations
4. **Avoid recomposition** with proper key usage
5. **Cache resources** in Singleton components
6. **Use Flow** for streaming data

---

## 🔄 Git Workflow

```bash
# Clone project
git clone <repo-url>

# Create feature branch
git checkout -b feature/my-feature

# Commit changes
git add .
git commit -m "feat: add my feature"

# Push to origin
git push origin feature/my-feature

# Create Pull Request
# (via GitHub/GitLab interface)
```

---

## 📞 Troubleshooting Checklist

- [ ] Did you run `./gradlew clean`?
- [ ] Did you check the logcat?
- [ ] Did you verify Hilt setup?
- [ ] Did you add `@HiltViewModel` to ViewModel?
- [ ] Did you add routes to `AppScreen.kt`?
- [ ] Did you register composable in `App.kt`?
- [ ] Did you add DI module to `@InstallIn`?
- [ ] Did you test on physical device?
- [ ] Did you check manifest permissions?
- [ ] Did you verify Android version support?

---

## 📈 Next Steps

### For New Features
1. Check `PHASE_X_COMPLETE.md` for your phase
2. Review `REPO_DECISIONS.md` for design decisions
3. Follow established patterns in existing code
4. Write tests using templates in `PHASE_6_TESTING_GUIDE.md`

### For Bug Fixes
1. Check logcat for error messages
2. Use Android Studio debugger
3. Search codebase for similar implementations
4. Add test case to prevent regression

### For Performance Improvements
1. Profile with Android Profiler
2. Check for memory leaks
3. Optimize database queries
4. Use proper caching strategies

---

## 🎓 Learning Paths

### Beginner
1. Read `README.md`
2. Explore `DashboardScreen.kt`
3. Check `ui/theme/` for styling
4. Try modifying colors/strings

### Intermediate
1. Review `BaukastenViewModel.kt`
2. Understand `AppScreen.kt` routing
3. Explore `AppRepository.kt` (Phase 6)
4. Study `VIRTUAL_APK_ARCHITECTURE.md`

### Advanced
1. Deep dive into `LiveLogcatService.kt`
2. Understand `BackgroundInstaller.kt` dual-mode
3. Review `BAUKASTEN_GENERATOR_ARCHITECTURE.md`
4. Implement new Phase features

---

## 🎊 Key Metrics

- **Phases Complete:** 6 ✅
- **Total Files:** 100+ source files
- **Total LOC:** 15,000+
- **Documentation:** 20+ guides
- **Test Templates:** 50+
- **Compilation Errors:** 0 ✅

---

**Quick Links:**
- 📖 Full Overview: `PROJECT_OVERVIEW_2024.md`
- 🚀 Phase 6 Details: `PHASE_6_QUICK_START.md`
- 🏗️ Architecture: `PHASE_6_ARCHITECTURE.md`
- 🧪 Testing: `PHASE_6_TESTING_GUIDE.md`
- ✅ Verification: `PHASE_6_VERIFICATION.md`

**Last Updated:** July 2026 | **Status:** 🟢 Production-Ready
