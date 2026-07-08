# Phase 6 Architecture Diagram

## System Overview

```
┌─────────────────────────────────────────────────────────────────────────────┐
│                         UI Layer (Compose)                                  │
├─────────────────────────────────────────────────────────────────────────────┤
│                                                                               │
│  ┌────────────────────────────┐   ┌─────────────────┐   ┌─────────────────┐ │
│  │ AppManagerPane             │   │ LogcatScreen    │   │ PostBuildDialog │ │
│  │                            │   │                 │   │                 │ │
│  │ - App List                 │   │ - Live Logs     │   │ - Install Btn   │ │
│  │ - Search & Filter          │   │ - Color-coded   │   │ - Launch Btn    │ │
│  │ - Extract Button           │   │ - Stats Bar     │   │ - Logcat Btn    │ │
│  │ - Selection Checkboxes     │   │ - Controls      │   │ - Share Btn     │ │
│  │ - System Apps Toggle       │   │ - Auto-scroll   │   │                 │ │
│  │                            │   │                 │   │                 │ │
│  └─────────┬──────────────────┘   └────────┬────────┘   └────────┬────────┘ │
│            │                               │                     │          │
└────────────┼───────────────────────────────┼─────────────────────┼──────────┘
             │                               │                     │
             ▼                               ▼                     ▼
┌──────────────────────────────────────────────────────────────────────────────┐
│                     ViewModel Layer (@HiltViewModel)                         │
├──────────────────────────────────────────────────────────────────────────────┤
│                                                                               │
│  ┌───────────────────────────┐  ┌──────────────────┐  ┌────────────────────┐ │
│  │ AppManagerViewModel       │  │ LogcatViewModel  │  │ BaukastenViewModel │ │
│  │                           │  │                  │  │ (Integration)      │ │
│  │ State:                    │  │ State:           │  │                    │ │
│  │ - installedApps           │  │ - viewState      │  │ - postBuildAction  │ │
│  │ - filteredApps            │  │ - entries        │  │   → PostBuildDialog│ │
│  │ - searchQuery             │  │ - stats          │  │                    │ │
│  │ - extractProgress         │  │ - streamingJob   │  │ Callbacks:         │ │
│  │ - installStatus           │  │ - autoScroll     │  │ - onInstallLaunch  │ │
│  │ - selectedApps            │  │ - pausedStatus   │  │ - onOpenLogcat     │ │
│  │                           │  │                  │  │ - onShare          │ │
│  │ Methods:                  │  │ Methods:         │  │                    │ │
│  │ - loadInstalledApps()     │  │ - startStream()  │  │ Methods:           │ │
│  │ - searchApps()            │  │ - pauseStream()  │  │ - dismissDialog()  │ │
│  │ - extractApk()            │  │ - resumeStream() │  │ - shareResultApk() │ │
│  │ - installApk()            │  │ - clearLogs()    │  │                    │ │
│  │ - launchApp()             │  │ - exportLogs()   │  │                    │ │
│  │                           │  │                  │  │                    │ │
│  └──────────┬────────────────┘  └────────┬─────────┘  └────────┬───────────┘ │
│             │                           │                     │             │
└─────────────┼───────────────────────────┼─────────────────────┼─────────────┘
              │                           │                     │
              ▼                           ▼                     ▼
┌──────────────────────────────────────────────────────────────────────────────┐
│                      Repository/Service Layer                                │
├──────────────────────────────────────────────────────────────────────────────┤
│                                                                               │
│  ┌──────────────────────────┐  ┌──────────────────┐  ┌────────────────────┐ │
│  │ AppRepository            │  │ LiveLogcatService│  │ BackgroundInstaller│ │
│  │ (@Singleton via Hilt)    │  │ (@Singleton)     │  │ (@Singleton)       │ │
│  │                          │  │                  │  │                    │ │
│  │ Depends on:              │  │ Public Methods:  │  │ Public Methods:    │ │
│  │ - Context                │  │ - streamLogs()   │  │ - installApk()     │ │
│  │ - PackageManager         │  │ - getRecentLogs()│  │ - launchApp()      │ │
│  │                          │  │ - clearLogcat()  │  │ - uninstallApp()   │ │
│  │ Public Methods:          │  │ - exportLogs()   │  │                    │ │
│  │ - getInstalledApps()     │  │                  │  │ Dual-Mode Install: │ │
│  │ - extractApk()           │  │ Uses:            │  │ 1. Root (pm)       │ │
│  │ - extractMultipleApks()  │  │ - Process exec() │  │ 2. PackageInstaller│ │
│  │ - getRunningProcessId()  │  │ - Regex parsing  │  │    API (Fallback)  │ │
│  │ - getAppPermissions()    │  │ - Flow API       │  │                    │ │
│  │                          │  │                  │  │ Uses:              │ │
│  │ Uses:                    │  │                  │  │ - PackageInstaller │ │
│  │ - PackageManager API     │  │                  │  │ - Runtime.exec()   │ │
│  │ - FileInputStream/Output │  │                  │  │ - Context          │ │
│  │ - ZipInputStream         │  │                  │  │                    │ │
│  │                          │  │                  │  │                    │ │
│  └──────────┬───────────────┘  └────────┬─────────┘  └────────┬───────────┘ │
│             │                           │                     │             │
└─────────────┼───────────────────────────┼─────────────────────┼─────────────┘
              │                           │                     │
              ▼                           ▼                     ▼
┌──────────────────────────────────────────────────────────────────────────────┐
│                         Platform Layer                                       │
├──────────────────────────────────────────────────────────────────────────────┤
│                                                                               │
│  ┌──────────────────────────┐  ┌──────────────────┐  ┌────────────────────┐ │
│  │ Android PackageManager   │  │ Process/Runtime  │  │ PackageInstaller   │ │
│  │                          │  │                  │  │ API                │ │
│  │ - PackageInfo listing    │  │ - exec(logcat)   │  │                    │ │
│  │ - App metadata           │  │ - Logcat output  │  │ - SessionParams    │ │
│  │ - App Permissions        │  │ - PID resolution │  │ - Session write()  │ │
│  │ - Icon loading           │  │ - exec(pm)       │  │ - Async callback   │ │
│  │                          │  │                  │  │ - PendingIntent    │ │
│  └──────────────────────────┘  └──────────────────┘  └────────────────────┘ │
│                                                                               │
└──────────────────────────────────────────────────────────────────────────────┘
              ▲                           ▲                     ▲
              │                           │                     │
              └─────────────┬─────────────┴─────────────────────┘
                            │
                    ╔═══════╩════════╗
                    ║ Android System ║
                    ║  (minSdk 24)   ║
                    ╚════════════════╝
```

---

## State Flow Diagram

### App Management Workflow

```
┌────────────────────────────────────────────────────────────────┐
│ User Action: Browse Apps                                       │
└────────────────────────────────────────────────────────────────┘
              │
              ▼
┌────────────────────────────────────────────────────────────────┐
│ AppManagerViewModel.loadInstalledApps(includeSystemApps)       │
│ ├─ appRepository.getInstalledApps()                            │
│ │  └─ PackageManager.getInstalledPackages()                    │
│ └─ Update: installedApps StateFlow                             │
└────────────────────────────────────────────────────────────────┘
              │
              ▼
┌────────────────────────────────────────────────────────────────┐
│ UI recomposes with filtered apps list                          │
│ └─ User sees: Icon, Name, Package, Version, Download btn      │
└────────────────────────────────────────────────────────────────┘
              │
              ▼
┌────────────────────────────────────────────────────────────────┐
│ User Action: Search "chrome"                                   │
└────────────────────────────────────────────────────────────────┘
              │
              ▼
┌────────────────────────────────────────────────────────────────┐
│ AppManagerViewModel.searchApps("chrome")                        │
│ └─ Filter installedApps in memory (instant)                    │
│    └─ Update: filteredApps StateFlow                           │
└────────────────────────────────────────────────────────────────┘
              │
              ▼
┌────────────────────────────────────────────────────────────────┐
│ UI recomposes with filtered list [Chrome, Chromium, ...]       │
└────────────────────────────────────────────────────────────────┘
              │
              ▼
┌────────────────────────────────────────────────────────────────┐
│ User Action: Download Chrome APK                               │
└────────────────────────────────────────────────────────────────┘
              │
              ▼
┌────────────────────────────────────────────────────────────────┐
│ AppManagerViewModel.extractApk(chrome, /sdcard/Download)       │
│ ├─ appRepository.extractApk()                                  │
│ │  ├─ Get app sourceDir: /data/app/com.android.chrome/base.apk│
│ │  └─ Copy via FileInputStream/FileOutputStream               │
│ ├─ Update: extractProgress StateFlow (0→100%)                  │
│ └─ Update: extractedApks StateFlow                             │
└────────────────────────────────────────────────────────────────┘
              │
              ▼
┌────────────────────────────────────────────────────────────────┐
│ UI shows: Progress bar (0%) → (50%) → (100%)                   │
│ Completion: "APK saved to /sdcard/Download/chrome.apk"        │
└────────────────────────────────────────────────────────────────┘
              │
              ▼
┌────────────────────────────────────────────────────────────────┐
│ Navigate to Carousel                                            │
│ └─ New file card appears with extracted APK                    │
└────────────────────────────────────────────────────────────────┘
```

### Installation Workflow

```
┌─────────────────────────────────────────────────────────────────┐
│ User Action: Click "Install APK"                                │
└─────────────────────────────────────────────────────────────────┘
                │
                ▼
┌─────────────────────────────────────────────────────────────────┐
│ BaukastenViewModel: Post-Build Dialog appears                   │
│ └─ User clicks "Installieren & Starten"                         │
└─────────────────────────────────────────────────────────────────┘
                │
                ▼
┌─────────────────────────────────────────────────────────────────┐
│ BackgroundInstaller.installApk(file, useRoot=false)             │
│ ├─ Detect Root: Runtime.exec("su -c 'pm list'")                │
│ │  ├─ SUCCESS: Use Root mode                                    │
│ │  └─ FAIL: Use PackageInstaller API                            │
└─────────────────────────────────────────────────────────────────┘
                │
        ┌───────┴───────┐
        ▼               ▼
   ┌─────────┐     ┌──────────────────────────────┐
   │ROOT MODE│     │ PACKAGEINSTALLER API MODE    │
   └────┬────┘     └──────────┬───────────────────┘
        │                     │
        ▼                     ▼
   installViaRoot()    installViaPackageInstaller()
   │                    │
   ├─ exec("pm          ├─ Create SessionParams
   │   install -r       ├─ Session.openWrite()
   │   file.apk")       ├─ Split into 64KB chunks
   ├─ Parse output      ├─ Write each chunk
   ├─ "Success" →       ├─ Calculate progress
   │  Status.SUCCESS    ├─ On finish:
   ├─ "Fail" →          │  └─ Session.commit()
   │  Status.ERROR      ├─ PendingIntent callback
   └─ Progress: N/A     └─ Status updates
                           (0→10→50→100)
                │
                └─────────────┬─────────────────┘
                              │
                              ▼
                    ┌──────────────────────────┐
                    │ Update installStatus     │
                    │ Preparing                │
                    │ → Installing (50%)       │
                    │ → Success / Error        │
                    └──────────────────────────┘
                              │
                              ▼
                    ┌──────────────────────────┐
                    │ On Success:              │
                    │ BackgroundInstaller.     │
                    │ launchApp(packageName)   │
                    │                          │
                    │ context.startActivity()  │
                    │ with getLaunchIntent()   │
                    └──────────────────────────┘
                              │
                              ▼
                    ┌──────────────────────────┐
                    │ App starts               │
                    │ Auto-navigate to         │
                    │ LogcatScreen             │
                    │ with packageName param   │
                    └──────────────────────────┘
```

### Logcat Streaming Workflow

```
┌──────────────────────────────────────────────────────┐
│ User Navigation: Click App → LogcatScreen             │
└──────────────────────────────────────────────────────┘
              │
              ▼
┌──────────────────────────────────────────────────────┐
│ LogcatViewModel.startLogcatStream(                    │
│   packageName="com.example.app",                      │
│   targetPid=1234,                                     │
│   clearBefore=true                                   │
│ )                                                     │
└──────────────────────────────────────────────────────┘
              │
              ▼
┌──────────────────────────────────────────────────────┐
│ Coroutine: viewModelScope.launch(Dispatchers.IO)     │
│ ├─ logcatService.clearLogcat()                       │
│ │  └─ exec("logcat -c")                              │
│ ├─ logcatService.streamLogs(...)                     │
│ │  └─ Process: exec("logcat -v threadtime")          │
│ └─ Collect entries via Flow                          │
└──────────────────────────────────────────────────────┘
              │
              ▼
┌──────────────────────────────────────────────────────┐
│ For each Logcat line:                                │
│ ├─ Read: BufferedReader.readLine()                   │
│ ├─ Parse: Regex matching                             │
│ │  "MM-DD HH:MM:SS.mmm PID TID LEVEL TAG: MSG"       │
│ ├─ Extract: pid, tid, level, tag, message           │
│ ├─ Filter: If targetPid set and pid != targetPid    │
│ │           Skip this line                           │
│ ├─ Emit: Flow.emit(LogcatEntry)                      │
│ └─ Repeat                                            │
└──────────────────────────────────────────────────────┘
              │
              ▼
┌──────────────────────────────────────────────────────┐
│ LogcatViewModel.addLogEntry(entry, packageName)      │
│ ├─ Add to entries list (max 1000)                    │
│ ├─ Update stats: errorCount, warningCount, etc.      │
│ ├─ Filter by searchQuery                             │
│ └─ Update filteredEntries StateFlow                  │
└──────────────────────────────────────────────────────┘
              │
              ▼
┌──────────────────────────────────────────────────────┐
│ UI Recompose:                                        │
│ ├─ LazyColumn displays filtered entries              │
│ ├─ Each line color-coded:                            │
│ │  V=GRAY, D=PURPLE, I=BLUE, W=ORANGE, E=RED       │
│ ├─ Show stats: 500 total, 12 errors, 8 warnings     │
│ ├─ Auto-scroll to bottom                             │
│ └─ Status: "Streaming..." (green)                    │
└──────────────────────────────────────────────────────┘
              │
              ▼
┌──────────────────────────────────────────────────────┐
│ User Action: Click [Pause]                           │
│ └─ Cancel streamingJob                               │
│    └─ Status changes to "Paused" (yellow)            │
│    └─ Last 500 entries stay visible                  │
└──────────────────────────────────────────────────────┘
              │
              ▼
┌──────────────────────────────────────────────────────┐
│ User Action: Click [Export]                          │
│ └─ logcatViewModel.exportLogs("app_logs.txt")        │
│    └─ Save filtered entries to file                  │
│    └─ Toast: "Exported to /sdcard/Download/..."     │
└──────────────────────────────────────────────────────┘
```

---

## Data Flow Diagram

### AppModels Hierarchy

```
┌──────────────────────────────────────┐
│ InstalledApp                         │
├──────────────────────────────────────┤
│ - packageName: String                │
│ - appName: String                    │
│ - icon: Drawable?                    │
│ - sourceDir: String (/data/app/...)  │
│ - versionName: String                │
│ - versionCode: Int                   │
│ - isSystemApp: Boolean               │
│ - isEnabled: Boolean                 │
│ - targetSdkVersion: Int              │
│ - minSdkVersion: Int                 │
│ - permissions: List<String>          │
│ - pid: Int? (running process)        │
└──────────────────────────────────────┘

┌──────────────────────────────────────┐
│ InstallStatus (sealed)               │
├──────────────────────────────────────┤
│ ├─ Idle                              │
│ ├─ Preparing                         │
│ ├─ Reading(progress: Int)            │
│ ├─ Installing(progress: Int)         │
│ ├─ Success(packageName: String)      │
│ └─ Error(message: String)            │
└──────────────────────────────────────┘

┌──────────────────────────────────────┐
│ LogcatEntry                          │
├──────────────────────────────────────┤
│ - pid: Int                           │
│ - tid: Int                           │
│ - level: LogLevel                    │
│ - tag: String                        │
│ - message: String                    │
│ - timestamp: String (HH:MM:SS.mmm)   │
│ - date: String (MM-DD)               │
└──────────────────────────────────────┘

┌──────────────────────────────────────┐
│ LogcatLevel (enum)                   │
├──────────────────────────────────────┤
│ - VERBOSE (V)                        │
│ - DEBUG (D)                          │
│ - INFO (I)                           │
│ - WARNING (W)                        │
│ - ERROR (E)                          │
│ - FATAL (F)                          │
└──────────────────────────────────────┘

┌──────────────────────────────────────┐
│ LogcatStatus (sealed)                │
├──────────────────────────────────────┤
│ ├─ Idle                              │
│ ├─ Starting                          │
│ ├─ Streaming                         │
│ ├─ Paused                            │
│ └─ Error(message: String)            │
└──────────────────────────────────────┘

┌──────────────────────────────────────┐
│ PostBuildAction                      │
├──────────────────────────────────────┤
│ - outputApkFile: File                │
│ - packageName: String                │
│ - appName: String                    │
│ - buildTimeMs: Long                  │
└──────────────────────────────────────┘
```

---

## Thread Safety & Dispatchers

```
┌────────────────────────────────────────────────────────┐
│ Main Thread (UI)                                       │
│ ├─ Compose Recomposition                              │
│ ├─ StateFlow collection via collectAsState()          │
│ └─ User Input (onClick, onChange)                     │
└────────────────────────────────────────────────────────┘
         △
         │ .collect() on Main
         │
┌────────────────────────────────────────────────────────┐
│ IO Thread (Dispatchers.IO)                             │
│ ├─ PackageManager queries                             │
│ ├─ File I/O (FileInputStream/OutputStream)            │
│ ├─ Process execution (Runtime.exec)                   │
│ ├─ Network (if needed)                                │
│ └─ Database queries                                    │
└────────────────────────────────────────────────────────┘
         △
         │ withContext(Dispatchers.IO)
         │
┌────────────────────────────────────────────────────────┐
│ ViewModel Scope                                        │
│ ├─ viewModelScope.launch()                            │
│ ├─ Lifecycle-aware                                     │
│ ├─ Cancelled on Fragment/Activity destroy             │
│ └─ Suspended during config change (SavedStateHandle)  │
└────────────────────────────────────────────────────────┘
```

---

## Error Handling Pattern

```
┌─────────────────────────────────────────────────────┐
│ Try-Catch-Finally (Traditional)                      │
├─────────────────────────────────────────────────────┤
│ ❌ Doesn't propagate via Flow                         │
│ ❌ Hard to test                                       │
│ ❌ Lose context across async boundaries              │
└─────────────────────────────────────────────────────┘

┌─────────────────────────────────────────────────────┐
│ Result<T> Sealed Class (Used in Phase 6)             │
├─────────────────────────────────────────────────────┤
│ sealed class Result<T> {                             │
│     data class Success<T>(val data: T) : Result<T>() │
│     data class Error<T>(val message: String)         │
│         : Result<T>()                                │
│ }                                                     │
│                                                       │
│ ✅ Explicit error handling                            │
│ ✅ Propagates via Flow/StateFlow                      │
│ ✅ Easy to test                                       │
│ ✅ Composable error transformations                   │
└─────────────────────────────────────────────────────┘

┌─────────────────────────────────────────────────────┐
│ Flow.catch() for Streaming                          │
├─────────────────────────────────────────────────────┤
│ appRepository                                         │
│     .getInstalledApps()                              │
│     .catch { e →                                     │
│         emit(Result.Error(e.message ?: "Unknown"))   │
│     }                                                 │
│     .collect { result → ... }                        │
└─────────────────────────────────────────────────────┘
```

---

## Performance Characteristics

```
┌──────────────────┬────────────┬──────────┐
│ Operation        │ Time       │ RAM      │
├──────────────────┼────────────┼──────────┤
│ Load 100 Apps    │ 100-200ms  │ 5MB      │
│ Extract 1 APK    │ 200-500ms  │ 10MB     │
│ Install (Root)   │ 1-3s       │ 15MB     │
│ Install (API)    │ 2-5s       │ 20MB     │
│ Stream 1000 Logs │ 500ms      │ 8MB      │
│ Full Workflow    │ 5-10s      │ 50MB     │
└──────────────────┴────────────┴──────────┘
```

---

## Integration with Other Phases

```
Phase 2: RE Engine
    ▲
    │ (Logcat for debugging)
    │
Phase 3: RE Engine Advanced
    ▲
    │ (Installation, app extraction)
    │
Phase 4: Virtual APK
    ▲
    │ (Extract, modify, re-install)
    │
Phase 5: Baukasten Generator
    ├─────┤ Post-Build → Phase 6
    │     │ (Install new APK, Launch, Open Logcat)
    │
Phase 6: App-Management & Logcat ◄─── YOU ARE HERE
    ├─ AppRepository ─────► Carousel/FilesScreen
    ├─ BackgroundInstaller ─► Post-Build Integration
    └─ LiveLogcatService ──► Debugging Tab
```
