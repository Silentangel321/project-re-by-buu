# Phase 6 Quick-Start: App-Management & Logcat Integration

## Installation & Setup

### 1. Grundkonfiguration

Die Phase 6 Integration ist bereits im Build verankert:

```kotlin
// build.gradle.kts - Bereits konfiguriert
// Hilt 2.51, Coroutines 1.8.1, Room 2.6.1
// Alles ist bereit zur Verwendung
```

### 2. Berechtigungen (AndroidManifest.xml)

Stelle sicher, dass folgende Berechtigungen vorhanden sind:

```xml
<!-- Für PackageManager Zugriff -->
<uses-permission android:name="android.permission.QUERY_ALL_PACKAGES" />

<!-- Für Logcat-Zugriff -->
<uses-permission android:name="android.permission.READ_LOGS" />

<!-- Für APK-Installation -->
<uses-permission android:name="android.permission.INSTALL_PACKAGES" />

<!-- Für Datei-Zugriff -->
<uses-permission android:name="android.permission.READ_EXTERNAL_STORAGE" />
<uses-permission android:name="android.permission.WRITE_EXTERNAL_STORAGE" />

<!-- Root-Operationen (optional) -->
<uses-permission android:name="android.permission.ACCESS_SUPERUSER" />
```

---

## API Übersicht

### AppRepository

```kotlin
@Inject
constructor(context: Context, packageManager: PackageManager)

// Lade alle installierten Apps
appRepository.getInstalledApps(includeSystemApps = false)
    .collect { apps ->
        // apps: List<InstalledApp>
        // packageName, appName, icon, sourceDir, versionName, versionCode, isSystemApp, isEnabled, pid
    }

// Extrahiere APK einer App
val extractedFile = appRepository.extractApk(
    app = installedApp,
    targetDir = File("/sdcard/Download"),
    newFileName = "my_app.apk"
)

// Extrahiere mehrere APKs
appRepository.extractMultipleApks(
    apps = listOf(app1, app2, app3),
    targetDir = File("/sdcard/Download")
).collect { extractedApk ->
    // extractedApk.extractedFile, extractedApk.originalApp
}

// Finde laufende App
val pid = appRepository.getRunningProcessId("com.example.app")

// Lese Permissions
val permissions = appRepository.getAppPermissions("com.example.app")
```

### BackgroundInstaller

```kotlin
@Inject
constructor(context: Context)

// Installiere APK (automatische Root-Detektion)
backgroundInstaller.installApk(
    apkFile = File("/sdcard/Download/app.apk"),
    useRoot = false  // false = Auto-Detect, true = Force Root
).collect { status ->
    when (status) {
        is InstallStatus.Preparing -> { /* ... */ }
        is InstallStatus.Installing -> {
            val progress = status.progress  // 0-100
        }
        is InstallStatus.Success -> {
            val packageName = status.packageName
        }
        is InstallStatus.Error -> {
            val message = status.message
        }
    }
}

// Starte installierte App
backgroundInstaller.launchApp("com.example.app")

// Deinstalliere App
backgroundInstaller.uninstallApp("com.example.app")
    .collect { status -> /* ... */ }
```

### LiveLogcatService

```kotlin
val logcatService = LiveLogcatService()

// Stream Logs für eine App
logcatService.streamLogs(
    packageName = "com.example.app",
    targetPid = pid,  // Optional: Filter nach PID
    clearBefore = true  // Clear Logcat vor Start
).collect { entry ->
    // LogcatEntry:
    // - pid: Int
    // - tid: Int
    // - level: LogLevel (VERBOSE, DEBUG, INFO, WARNING, ERROR, FATAL)
    // - tag: String (z.B. "ActivityManager")
    // - message: String
    // - timestamp: String (HH:MM:SS.mmm)
}

// Lese letzte N Zeilen
val recent = logcatService.getRecentLogs(lineCount = 100)

// Exportiere Logs
val filePath = logcatService.exportLogs(
    fileName = "my_app_logs.txt",
    packageName = "com.example.app"  // Optional: Filter
)

// Cleane Logcat
logcatService.clearLogcat()
```

---

## ViewModel Integration

### AppManagerViewModel

```kotlin
@HiltViewModel
class MyViewModel @Inject constructor(
    private val appManagerViewModel: AppManagerViewModel
) {
    // Laden + Suchen
    appManagerViewModel.loadInstalledApps(includeSystemApps = true)
    appManagerViewModel.searchApps("chrome")
    appManagerViewModel.toggleSystemApps()
    
    // Extraktion
    appManagerViewModel.selectAppForExtraction(app)
    appManagerViewModel.extractApk(app, File("/sdcard/Download"))
    appManagerViewModel.extractMultipleApks(File("/sdcard/Download"))
    
    // Installation
    appManagerViewModel.installApk(File("/sdcard/Download/app.apk"))
    appManagerViewModel.launchApp("com.example.app")
    
    // States
    val appState by appManagerViewModel.appManagerState.collectAsState()
    val extractProgress by appManagerViewModel.extractProgress.collectAsState()
    val installStatus by appManagerViewModel.installStatus.collectAsState()
}
```

### LogcatViewModel

```kotlin
@HiltViewModel
class MyViewModel @Inject constructor(
    private val logcatViewModel: LogcatViewModel
) {
    // Stream starten
    logcatViewModel.startLogcatStream(
        packageName = "com.example.app",
        targetPid = 1234,
        clearBefore = true
    )
    
    // Streaming kontrollieren
    logcatViewModel.pauseLogcatStream()
    logcatViewModel.resumeLogcatStream()
    logcatViewModel.clearLogs()
    logcatViewModel.toggleAutoScroll()
    
    // Export
    logcatViewModel.exportLogs("app_logs.txt")
    
    // States
    val viewState by logcatViewModel.viewState.collectAsState()
    val entries by logcatViewModel.filteredEntries.collectAsState()
}
```

---

## UI Integration

### AppManagerPane verwenden

```kotlin
@Composable
fun MyScreen() {
    AppManagerPane(
        onAppSelected = { app ->
            // Navigiere zu Logcat für diese App
            navController.navigate("logcat/${app.packageName}")
        },
        onExtractApk = { app ->
            // Extrahiere diese App
        }
    )
}
```

### LogcatScreen verwenden

```kotlin
@Composable
fun MyScreen() {
    LogcatScreen(
        packageName = "com.example.app",
        targetPid = null,  // Optional
        onNavigateBack = {
            navController.navigateUp()
        }
    )
}
```

### PostBuildDialog verwenden

```kotlin
@Composable
fun MyScreen() {
    // Nach erfolgreichem Build
    val postBuildAction by viewModel.postBuildAction.collectAsState()
    
    if (postBuildAction != null) {
        PostBuildWithLogcatDialog(
            action = postBuildAction,
            onInstallAndLaunch = { apkFile, packageName ->
                // 1. Installiere
                backgroundInstaller.installApk(apkFile)
                // 2. Launch
                backgroundInstaller.launchApp(packageName)
                // 3. Öffne Logcat
                navController.navigate("logcat/$packageName")
            },
            onOpenLogcat = { packageName ->
                navController.navigate("logcat/$packageName")
            },
            onShare = { apkFile ->
                // Share Logic
            },
            onCancel = {
                viewModel.dismissPostBuildDialog()
            }
        )
    }
}
```

---

## Navigations-Integration

### AppScreen Routes

```kotlin
// Neue Routes in AppScreen
data object AppManager : AppScreen("app_manager")
data class Logcat(val packageName: String, val pid: Int? = null) 
    : AppScreen("logcat/$packageName")
```

### Navigation verwenden

```kotlin
// Zu AppManager
navController.navigate(AppScreen.AppManager.route)

// Zu Logcat
navController.navigate(AppScreen.Logcat("com.example.app", pid = 1234).route)

// Von AppManager zu Logcat
onAppSelected = { app ->
    navController.navigate(AppScreen.Logcat(app.packageName).route)
}
```

---

## Praktische Beispiele

### Beispiel 1: App extrahieren & modifizieren

```kotlin
viewModelScope.launch {
    // 1. Lade alle Apps
    appManagerViewModel.loadInstalledApps()
    
    val appState by appManagerViewModel.appManagerState.collectAsState()
    val app = appState.filteredApps.firstOrNull { 
        it.packageName == "com.example.app" 
    }
    
    if (app != null) {
        // 2. Extrahiere APK
        appManagerViewModel.extractApk(
            app,
            File(context.cacheDir, "extracted")
        )
        
        // 3. Navigiere zu Carousel (zeige neue Datei)
        navController.navigate(AppScreen.Carousel.route)
        
        // 4. Im Carousel: Öffne in Baukasten
        navController.navigate(AppScreen.Baukasten.route)
    }
}
```

### Beispiel 2: App debuggen mit Live-Logcat

```kotlin
@Composable
fun DebugApp(packageName: String, viewModel: LogcatViewModel) {
    // 1. Start Logcat Stream
    LaunchedEffect(packageName) {
        viewModel.startLogcatStream(packageName, clearBefore = true)
    }
    
    // 2. Display Logs
    LogcatScreen(packageName = packageName)
    
    // 3. User kann pausieren, exportieren, etc.
}
```

### Beispiel 3: Post-Build Installation + Launch

```kotlin
// In BaukastenViewModel
override fun onSuccess(result: BaukastenBuildResult) {
    _postBuildAction.value = PostBuildAction(
        outputApkFile = result.outputFile,
        packageName = generatedPackageName,
        appName = generatedAppName,
        buildTimeMs = result.buildTimeMs
    )
}

// Im UI
PostBuildWithLogcatDialog(
    onInstallAndLaunch = { apkFile, packageName ->
        // 1. Install
        backgroundInstaller.installApk(apkFile)
            .collect { status ->
                if (status is InstallStatus.Success) {
                    // 2. Launch
                    backgroundInstaller.launchApp(packageName)
                    
                    // 3. Auto-Logcat
                    navController.navigate("logcat/$packageName")
                }
            }
    }
)
```

---

## Troubleshooting

### Logcat liest nichts
- ✅ Stelle sicher, dass die App wirklich läuft: `adb shell pidof com.example.app`
- ✅ Überprüfe Logcat Buffer: `adb logcat -g`
- ✅ Versuche Buffer zu clearen: `adb logcat -c`

### Installation fehlgeschlagen
- ✅ Prüfe ob Root verfügbar: `adb shell su -c 'pm list packages'`
- ✅ Überprüfe Dateiberechtigungen
- ✅ Versuche: `adb install -r app.apk`

### APK-Extraktion fehlgeschlagen
- ✅ Prüfe ob Zielverzeichnis beschreibbar ist
- ✅ Überprüfe ob App tatsächlich installiert ist
- ✅ Versuche Dateibrücke von `/data/app/...` zu `/sdcard/...`

---

## Performance Tipps

1. **APK-Extraktion**: Nutze `extractMultipleApks()` für Batch-Operationen
2. **Logcat**: Limit Buffer auf max 1000 Zeilen (Performance)
3. **Installation**: Root ist schneller als PackageInstaller API
4. **UI**: Nutze `collectAsState()` für Recomposition-Effizienz

---

## Security Best Practices

1. ✅ Nutze Root nur wenn nötig (Fallback zu API)
2. ✅ Cleane Temp-Files regelmäßig
3. ✅ Validiere Datei-Pfade (keine Pfad-Traversal)
4. ✅ Nutze SavedStateHandle für Rotation-Safety
5. ✅ Handle IOException & SecurityException graceful

---

## Next Steps

- [ ] Unit Tests für AppRepository
- [ ] Integration Tests für Installation
- [ ] Logcat Export UI
- [ ] App Uninstall UI
- [ ] Batch Processing UI
