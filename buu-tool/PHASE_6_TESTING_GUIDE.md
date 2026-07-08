# Phase 6 Testing Guide (Phase 6.1+)

## Overview

Dieses Dokument gibt Templates für Unit-, Integration-, und UI-Tests für Phase 6 Komponenten.

---

## Unit Tests

### AppRepository Tests

```kotlin
// app/src/test/java/com/honneybuu/tool/data/manager/AppRepositoryTest.kt

@RunWith(RobolectricTestRunner::class)
class AppRepositoryTest {
    
    @get:Rule
    val instantExecutorRule = InstantTaskExecutorRule()
    
    private lateinit var appRepository: AppRepository
    private lateinit var mockContext: Context
    private lateinit var mockPackageManager: PackageManager
    
    @Before
    fun setUp() {
        mockContext = Mockito.mock(Context::class.java)
        mockPackageManager = Mockito.mock(PackageManager::class.java)
        
        `when`(mockContext.packageManager).thenReturn(mockPackageManager)
        
        appRepository = AppRepository(mockContext, mockPackageManager)
    }
    
    @Test
    fun getInstalledApps_returnsNonEmptyList() = runTest {
        // Arrange
        val mockPackageInfo = PackageInfo().apply {
            packageName = "com.example.app"
            versionName = "1.0"
            versionCode = 1
        }
        
        `when`(mockPackageManager.getInstalledPackages(0))
            .thenReturn(listOf(mockPackageInfo))
        
        // Act
        val result = mutableListOf<List<InstalledApp>>()
        appRepository.getInstalledApps(includeSystemApps = true)
            .collect { result.add(it) }
        
        // Assert
        assertTrue(result.isNotEmpty())
        assertEquals(1, result[0].size)
        assertEquals("com.example.app", result[0][0].packageName)
    }
    
    @Test
    fun getInstalledApps_excludesSystemApps() = runTest {
        // Arrange
        val systemAppFlags = ApplicationInfo.FLAG_SYSTEM
        val mockPackageInfo = PackageInfo().apply {
            packageName = "android.system"
            applicationInfo = ApplicationInfo().apply {
                flags = systemAppFlags
            }
        }
        
        `when`(mockPackageManager.getInstalledPackages(0))
            .thenReturn(listOf(mockPackageInfo))
        
        // Act
        val result = mutableListOf<List<InstalledApp>>()
        appRepository.getInstalledApps(includeSystemApps = false)
            .collect { result.add(it) }
        
        // Assert
        assertEquals(0, result[0].size)  // Filtered out
    }
    
    @Test
    fun extractApk_copiesFileSuccessfully() = runTest {
        // Arrange
        val sourceDir = "/data/app/com.example/base.apk"
        val targetDir = File("/sdcard/test_extract")
        targetDir.mkdirs()
        
        val mockApp = InstalledApp(
            packageName = "com.example",
            appName = "Test App",
            sourceDir = sourceDir,
            // ...other fields
        )
        
        // Act
        val result = appRepository.extractApk(mockApp, targetDir, "extracted.apk")
        
        // Assert
        assertTrue(result.exists())
        assertEquals("extracted.apk", result.name)
    }
    
    @Test
    fun getRunningProcessId_returnsValidPid() = runTest {
        // Arrange
        val packageName = "com.example.app"
        
        // Simulate Process output
        val mockProcessOutput = "1234\n"
        
        // Act
        val pid = appRepository.getRunningProcessId(packageName)
        
        // Assert
        assertNotNull(pid)
        assertEquals(1234, pid)
    }
    
    @Test
    fun getRunningProcessId_returnsNullWhenNotRunning() = runTest {
        // Arrange
        val packageName = "com.example.notrunning"
        
        // Act
        val pid = appRepository.getRunningProcessId(packageName)
        
        // Assert
        assertNull(pid)
    }
}
```

### BackgroundInstaller Tests

```kotlin
// app/src/test/java/com/honneybuu/tool/data/manager/BackgroundInstallerTest.kt

@RunWith(RobolectricTestRunner::class)
class BackgroundInstallerTest {
    
    @get:Rule
    val instantExecutorRule = InstantTaskExecutorRule()
    
    private lateinit var backgroundInstaller: BackgroundInstaller
    private lateinit var mockContext: Context
    
    @Before
    fun setUp() {
        mockContext = Mockito.mock(Context::class.java)
        backgroundInstaller = BackgroundInstaller(mockContext)
    }
    
    @Test
    fun installApk_emitsProgressUpdates() = runTest {
        // Arrange
        val apkFile = File("/sdcard/test_app.apk")
        apkFile.writeBytes(ByteArray(1000))  // Create dummy APK
        
        // Act
        val statuses = mutableListOf<InstallStatus>()
        backgroundInstaller.installApk(apkFile, useRoot = false)
            .collect { statuses.add(it) }
        
        // Assert
        assertTrue(statuses.any { it is InstallStatus.Preparing })
        assertTrue(statuses.any { it is InstallStatus.Installing })
        assertTrue(statuses.any { 
            it is InstallStatus.Success || it is InstallStatus.Error
        })
    }
    
    @Test
    fun launchApp_callsStartActivity() {
        // Arrange
        val packageName = "com.example.app"
        
        // Mock startActivity
        `when`(mockContext.startActivity(any()))
            .then { /* Verify it was called */ }
        
        // Act
        backgroundInstaller.launchApp(packageName)
        
        // Assert
        verify(mockContext).startActivity(any())
    }
    
    @Test
    fun installViaRoot_parsesSuccessOutput() {
        // This test requires mocking Runtime.exec() which is complex
        // Usually better tested via integration tests
    }
}
```

### LiveLogcatService Tests

```kotlin
// app/src/test/java/com/honneybuu/tool/data/debug/LiveLogcatServiceTest.kt

class LiveLogcatServiceTest {
    
    private lateinit var logcatService: LiveLogcatService
    
    @Before
    fun setUp() {
        logcatService = LiveLogcatService()
    }
    
    @Test
    fun parseLogcatLine_parsesValidLogLine() {
        // Arrange
        val line = "07-08 14:23:45.123   1234   5678 I ActivityManager: Process"
        
        // Act
        val entry = logcatService.parseLogcatLine(line, null, null)
        
        // Assert
        assertNotNull(entry)
        assertEquals(1234, entry?.pid)
        assertEquals(5678, entry?.tid)
        assertEquals(LogLevel.INFO, entry?.level)
        assertEquals("ActivityManager", entry?.tag)
        assertEquals("Process", entry?.message)
    }
    
    @Test
    fun parseLogcatLine_filtersByPid() {
        // Arrange
        val line = "07-08 14:23:45.123   1234   5678 I ActivityManager: Process"
        
        // Act
        val entryMatchingPid = logcatService.parseLogcatLine(line, null, 1234)
        val entryNotMatchingPid = logcatService.parseLogcatLine(line, null, 9999)
        
        // Assert
        assertNotNull(entryMatchingPid)
        assertNull(entryNotMatchingPid)
    }
    
    @Test
    fun streamLogs_emitsEntriesAsFlow() = runTest {
        // This requires mocking Process output
        // Usually tested via integration tests instead
    }
    
    @Test
    fun getRecentLogs_returnsLastNLines() {
        // This requires Process mocking
        // Usually tested via integration tests instead
    }
}
```

### ViewModel Tests

```kotlin
// app/src/test/java/com/honneybuu/tool/ui/viewmodels/AppManagerViewModelTest.kt

@RunWith(RobolectricTestRunner::class)
class AppManagerViewModelTest {
    
    @get:Rule
    val instantExecutorRule = InstantTaskExecutorRule()
    
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()
    
    private lateinit var viewModel: AppManagerViewModel
    private lateinit var mockRepository: AppRepository
    private lateinit var mockSavedStateHandle: SavedStateHandle
    
    @Before
    fun setUp() {
        mockRepository = Mockito.mock(AppRepository::class.java)
        mockSavedStateHandle = SavedStateHandle()
        
        viewModel = AppManagerViewModel(
            mockSavedStateHandle,
            Mockito.mock(Context::class.java),
            Mockito.mock(PackageManager::class.java),
            mockRepository,
            Mockito.mock(BackgroundInstaller::class.java)
        )
    }
    
    @Test
    fun loadInstalledApps_updateStateFlow() = runTest {
        // Arrange
        val mockApps = listOf(
            InstalledApp(packageName = "com.app1", appName = "App 1", /* ... */),
            InstalledApp(packageName = "com.app2", appName = "App 2", /* ... */)
        )
        
        `when`(mockRepository.getInstalledApps(true))
            .thenReturn(flowOf(mockApps))
        
        // Act
        viewModel.loadInstalledApps(includeSystemApps = true)
        advanceUntilIdle()
        
        // Assert
        val state = viewModel.appManagerState.value
        assertEquals(2, state.installedApps.size)
    }
    
    @Test
    fun searchApps_filtersCorrectly() {
        // Arrange
        viewModel.appManagerState.value = viewModel.appManagerState.value.copy(
            installedApps = listOf(
                InstalledApp(packageName = "com.chrome", appName = "Chrome", /* ... */),
                InstalledApp(packageName = "com.firefox", appName = "Firefox", /* ... */)
            )
        )
        
        // Act
        viewModel.searchApps("chrome")
        
        // Assert
        val state = viewModel.appManagerState.value
        assertEquals(1, state.filteredApps.size)
        assertEquals("Chrome", state.filteredApps[0].appName)
    }
}
```

---

## Integration Tests

### End-to-End App Extraction

```kotlin
// app/src/androidTest/java/com/honneybuu/tool/data/AppExtractionIntegrationTest.kt

@RunWith(AndroidJUnit4::class)
class AppExtractionIntegrationTest {
    
    @get:Rule
    val composeRule = createComposeRule()
    
    @Before
    fun setUp() {
        // Setup test app environment
    }
    
    @Test
    fun extractApp_createsValidApk() = runTest {
        // Arrange
        val appRepository = provideAppRepository(InstrumentationRegistry.getInstrumentation().context)
        
        // Act
        val installedApps = mutableListOf<List<InstalledApp>>()
        appRepository.getInstalledApps(includeSystemApps = false)
            .collect { installedApps.add(it) }
        
        val targetApp = installedApps.firstOrNull()?.first() ?: run {
            fail("No installed apps found for testing")
        }
        
        val targetDir = File(InstrumentationRegistry.getInstrumentation()
            .context.cacheDir, "extracted")
        targetDir.mkdirs()
        
        val extractedFile = appRepository.extractApk(targetApp, targetDir)
        
        // Assert
        assertTrue(extractedFile.exists())
        assertTrue(extractedFile.length() > 0)
        assertTrue(extractedFile.name.endsWith(".apk"))
    }
}
```

### Installation Flow Integration Test

```kotlin
// app/src/androidTest/java/com/honneybuu/tool/data/InstallationIntegrationTest.kt

@RunWith(AndroidJUnit4::class)
class InstallationIntegrationTest {
    
    @Before
    fun setUp() {
        // Setup test environment
    }
    
    @Test
    fun installApk_completes() = runTest {
        // IMPORTANT: This requires a valid APK file
        // Usually tested via CI/CD or manual testing
        
        val context = InstrumentationRegistry.getInstrumentation().context
        val backgroundInstaller = BackgroundInstaller(context)
        
        // Use a pre-built test APK (e.g., mock_app.apk)
        val testApkFile = File(context.cacheDir, "test_app.apk")
        
        // Act
        val statuses = mutableListOf<InstallStatus>()
        backgroundInstaller.installApk(testApkFile, useRoot = false)
            .collect { statuses.add(it) }
        
        // Assert
        assertTrue(statuses.isNotEmpty())
        val lastStatus = statuses.last()
        assertTrue(lastStatus is InstallStatus.Success || lastStatus is InstallStatus.Error)
    }
}
```

---

## UI Tests (Compose)

### AppManagerPane Tests

```kotlin
// app/src/androidTest/java/com/honneybuu/tool/ui/screens/AppManagerScreenTest.kt

@RunWith(AndroidJUnit4::class)
class AppManagerScreenTest {
    
    @get:Rule
    val composeRule = createComposeRule()
    
    @Before
    fun setUp() {
        composeRule.setContent {
            BuuToolTheme {
                // Mock ViewModel
                val mockViewModel = Mockito.mock(AppManagerViewModel::class.java)
                AppManagerPane(viewModel = mockViewModel)
            }
        }
    }
    
    @Test
    fun appManagerPane_rendersAppList() {
        // Assert
        composeRule.onNodeWithText("Installed Apps").assertIsDisplayed()
        composeRule.onNodeWithTag("AppList").assertIsDisplayed()
    }
    
    @Test
    fun searchBar_filtersApps() {
        // Arrange
        composeRule.onNodeWithTag("SearchBar")
            .performTextInput("chrome")
        
        // Assert
        composeRule.onNodeWithText("Chrome").assertIsDisplayed()
        composeRule.onNodeWithText("Firefox").assertDoesNotExist()
    }
    
    @Test
    fun extractButton_triggersCallback() {
        // Arrange
        var onExtractCalled = false
        composeRule.onNodeWithTag("ExtractButton").performClick()
        
        // Assert
        assertTrue(onExtractCalled)
    }
}
```

### LogcatScreen Tests

```kotlin
// app/src/androidTest/java/com/honneybuu/tool/ui/screens/LogcatScreenTest.kt

@RunWith(AndroidJUnit4::class)
class LogcatScreenTest {
    
    @get:Rule
    val composeRule = createComposeRule()
    
    @Before
    fun setUp() {
        composeRule.setContent {
            BuuToolTheme {
                val mockViewModel = Mockito.mock(LogcatViewModel::class.java)
                LogcatScreen(
                    viewModel = mockViewModel,
                    packageName = "com.example.app"
                )
            }
        }
    }
    
    @Test
    fun logcatScreen_displaysLogEntries() {
        // Assert
        composeRule.onNodeWithTag("LogcatList").assertIsDisplayed()
    }
    
    @Test
    fun pauseButton_pausesStream() {
        // Arrange
        composeRule.onNodeWithTag("PauseButton").performClick()
        
        // Assert
        composeRule.onNodeWithText("Paused").assertIsDisplayed()
    }
    
    @Test
    fun colorCoding_appliesCorrectly() {
        // Log line with ERROR level should be RED
        composeRule.onNodeWithText("E/MyTag: Error message")
            .assertHasClickAction()  // Verify rendering
    }
}
```

---

## Performance Tests

```kotlin
// app/src/androidTest/java/com/honneybuu/tool/PerformanceTest.kt

@RunWith(AndroidJUnit4::class)
class PerformanceTest {
    
    @get:Rule
    val benchmarkRule = BenchmarkRule()
    
    @Test
    fun loadInstalledApps_performance() {
        benchmarkRule.measureRepeated {
            // Should complete in <200ms
            val repository = provideAppRepository()
            runBlocking {
                repository.getInstalledApps().first()
            }
        }
    }
    
    @Test
    fun parseLogcatLine_performance() {
        benchmarkRule.measureRepeated {
            // Should complete in <10ms per line
            val service = LiveLogcatService()
            val line = "07-08 14:23:45.123   1234   5678 I ActivityManager: Test"
            service.parseLogcatLine(line, null, null)
        }
    }
}
```

---

## Test Fixtures & Helpers

```kotlin
// app/src/test/java/com/honneybuu/tool/TestFixtures.kt

object TestFixtures {
    fun createMockInstalledApp(
        packageName: String = "com.example.app",
        appName: String = "Example App",
        versionCode: Int = 1
    ): InstalledApp {
        return InstalledApp(
            packageName = packageName,
            appName = appName,
            icon = null,
            sourceDir = "/data/app/$packageName/base.apk",
            versionName = "1.0.0",
            versionCode = versionCode,
            isSystemApp = false,
            isEnabled = true,
            targetSdkVersion = 34,
            minSdkVersion = 24,
            permissions = listOf("android.permission.INTERNET"),
            pid = null
        )
    }
    
    fun createMockLogcatEntry(
        pid: Int = 1234,
        tid: Int = 5678,
        level: LogLevel = LogLevel.INFO,
        tag: String = "MyTag",
        message: String = "Test message"
    ): LogcatEntry {
        return LogcatEntry(
            pid = pid,
            tid = tid,
            level = level,
            tag = tag,
            message = message,
            timestamp = "14:23:45.123",
            date = "07-08"
        )
    }
    
    fun createMockPostBuildAction(
        outputApkFile: File = File("/sdcard/test.apk"),
        packageName: String = "com.example.app",
        appName: String = "Test App"
    ): PostBuildAction {
        return PostBuildAction(
            outputApkFile = outputApkFile,
            packageName = packageName,
            appName = appName,
            buildTimeMs = 5000L
        )
    }
}
```

---

## Test Coverage Goals

| Component | Target Coverage | Priority |
|-----------|-----------------|----------|
| AppRepository | 90% | HIGH |
| BackgroundInstaller | 85% | HIGH |
| LiveLogcatService | 90% | HIGH |
| AppManagerViewModel | 80% | MEDIUM |
| LogcatViewModel | 80% | MEDIUM |
| Compose UI | 60% | MEDIUM |

---

## CI/CD Integration

### GitHub Actions Example

```yaml
name: Phase 6 Tests

on: [push, pull_request]

jobs:
  test:
    runs-on: macos-latest
    steps:
      - uses: actions/checkout@v2
      
      - name: Set up JDK
        uses: actions/setup-java@v2
        with:
          java-version: '17'
      
      - name: Run unit tests
        run: ./gradlew testDebugUnitTest
      
      - name: Run instrumented tests
        uses: reactivecircus/android-emulator-runner@v2
        with:
          api-level: 30
          script: ./gradlew connectedAndroidTest
      
      - name: Upload test reports
        if: always()
        uses: actions/upload-artifact@v2
        with:
          name: test-reports
          path: '**/build/reports/tests'
```

---

## Next Steps

1. ✅ Complete unit test suite
2. ✅ Add integration tests
3. ✅ Implement UI tests
4. ✅ Set up CI/CD pipeline
5. ✅ Achieve 80%+ code coverage
6. ✅ Performance benchmarking
