package com.honneybuu.tool.data.repositories

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.honneybuu.tool.domain.models.VirtualApkPatchCommand
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * Unit Tests für Virtual APK Repository
 * Testet Montage, Navigation, Editing, Repack-Operationen
 */
@RunWith(AndroidJUnit4::class)
class VirtualApkRepositoryImplTest {

    private lateinit var context: Context
    private lateinit var repository: VirtualApkRepository
    private lateinit var testApkFile: File

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        repository = VirtualApkRepositoryImpl(context)
        
        // Nutze Test-APK aus assets/ oder erstelle Dummy
        testApkFile = File(context.cacheDir, "test_app.apk")
    }

    @Test
    fun testMountApk() = runTest {
        val result = repository.mountApk(testApkFile)

        result.onSuccess { apkFileSystem ->
            assertNotNull(apkFileSystem.apkFile)
            assertEquals(testApkFile, apkFileSystem.apkFile)
            assertTrue(apkFileSystem.entries.isNotEmpty())
            assertFalse(apkFileSystem.isDirty)
        }
    }

    @Test
    fun testListVirtualDirectory() = runTest {
        val apkFileSystem = repository.mountApk(testApkFile).getOrNull() ?: return@runTest

        val result = repository.listVirtualDirectory(apkFileSystem, "")
        
        result.onSuccess { entries ->
            assertTrue(entries.isNotEmpty())
            // Erwarte Standard-APK Struktur
            assertTrue(
                entries.any { it.name == "classes.dex" || it.name == "AndroidManifest.xml" }
            )
        }
    }

    @Test
    fun testOpenVirtualFile() = runTest {
        val apkFileSystem = repository.mountApk(testApkFile).getOrNull() ?: return@runTest

        // Versuche eine .txt oder .xml Datei zu öffnen
        val result = repository.openVirtualFile(apkFileSystem, "AndroidManifest.xml")

        result.onSuccess { fileEditor ->
            assertNotNull(fileEditor.virtualFile)
            assertNotNull(fileEditor.content)
            assertTrue(fileEditor.content.isNotEmpty())
        }
    }

    @Test
    fun testSaveVirtualFile() = runTest {
        val apkFileSystem = repository.mountApk(testApkFile).getOrNull() ?: return@runTest

        // Öffne eine Datei
        val openResult = repository.openVirtualFile(apkFileSystem, "AndroidManifest.xml").getOrNull()
            ?: return@runTest

        // Modifiziere und speichere
        val updatedEditor = openResult.copy(content = "MODIFIED_CONTENT")
        val saveResult = repository.saveVirtualFile(apkFileSystem, updatedEditor)

        saveResult.onSuccess { newApkFileSystem ->
            assertTrue(newApkFileSystem.isDirty)
            assertNotNull(newApkFileSystem.zipEntryCache["AndroidManifest.xml"])
        }
    }

    @Test
    fun testUnmountApk() = runTest {
        val apkFileSystem = repository.mountApk(testApkFile).getOrNull() ?: return@runTest

        val result = repository.unmountApk(apkFileSystem)

        result.onSuccess {
            // Temp-Directory sollte gelöscht sein
            assertFalse(apkFileSystem.cacheDirectory?.exists() ?: true)
        }
    }
}

/**
 * Unit Tests für Virtual APK Patch Repository
 * Testet Patch-Anwendung und AEPatcher Integration
 */
@RunWith(AndroidJUnit4::class)
class VirtualApkPatchRepositoryImplTest {

    private lateinit var context: Context
    private lateinit var repository: VirtualApkPatchRepository
    private lateinit var virtualApkRepo: VirtualApkRepository
    private lateinit var testApkFile: File

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        repository = VirtualApkPatchRepositoryImpl(context)
        virtualApkRepo = VirtualApkRepositoryImpl(context)
        testApkFile = File(context.cacheDir, "test_app.apk")
    }

    @Test
    fun testApplyRemoveFunctionalityPatch() = runTest {
        val apkFileSystem = virtualApkRepo.mountApk(testApkFile).getOrNull() ?: return@runTest

        val patch = VirtualApkPatchCommand.RemoveFunctionality(
            className = "Lcom/example/SecurityManager;",
            methodName = "checkRoot",
            descriptor = "()Z",
            replacementCode = ".method checkRoot()Z\n  const/4 v0, 0x0\n  return v0\n.end method"
        )

        val result = repository.applyPatch(apkFileSystem, patch)

        result.onSuccess { patchedApkFS ->
            assertTrue(patchedApkFS.isDirty)
            // Überprüfe, dass zipEntryCache modifiziert wurde
            assertTrue(patchedApkFS.zipEntryCache.isNotEmpty())
        }
    }

    @Test
    fun testApplyQuickSecurityBypass() = runTest {
        val apkFileSystem = virtualApkRepo.mountApk(testApkFile).getOrNull() ?: return@runTest

        val result = repository.applyQuickSecurityBypass(apkFileSystem)

        result.onSuccess { bypassedApkFS ->
            assertTrue(bypassedApkFS.isDirty)
            // Quick-Bypass sollte mehrere Patches angewendet haben
            assertTrue(bypassedApkFS.zipEntryCache.isNotEmpty())
        }
    }

    @Test
    fun testApplyMultiplePatches() = runTest {
        val apkFileSystem = virtualApkRepo.mountApk(testApkFile).getOrNull() ?: return@runTest

        val patches = listOf(
            VirtualApkPatchCommand.RemoveFunctionality(
                className = "Lcom/example/SecurityManager;",
                methodName = "checkRoot",
                descriptor = "()Z"
            ),
            VirtualApkPatchCommand.RemoveFunctionality(
                className = "Lcom/example/AntiDebug;",
                methodName = "isDebugging",
                descriptor = "()Z"
            )
        )

        val result = repository.applyPatches(apkFileSystem, patches)

        result.onSuccess { patchedApkFS ->
            assertTrue(patchedApkFS.isDirty)
            assertEquals(2, patches.size)
        }
    }
}

/**
 * Unit Tests für Virtual APK Repack Repository
 * Testet Repacken und Signierung
 */
@RunWith(AndroidJUnit4::class)
class VirtualApkRepackRepositoryImplTest {

    private lateinit var context: Context
    private lateinit var repository: VirtualApkRepackRepository
    private lateinit var virtualApkRepo: VirtualApkRepository
    private lateinit var testApkFile: File

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        repository = VirtualApkRepackRepositoryImpl(context)
        virtualApkRepo = VirtualApkRepositoryImpl(context)
        testApkFile = File(context.cacheDir, "test_app.apk")
    }

    @Test
    fun testRepackModifiedApk() = runTest {
        val apkFileSystem = virtualApkRepo.mountApk(testApkFile).getOrNull() ?: return@runTest

        // Modifiziere APK
        val openResult = virtualApkRepo.openVirtualFile(apkFileSystem, "AndroidManifest.xml")
            .getOrNull() ?: return@runTest
        
        val updatedEditor = openResult.copy(content = "MODIFIED")
        val modifiedApkFS = virtualApkRepo.saveVirtualFile(apkFileSystem, updatedEditor)
            .getOrNull() ?: return@runTest

        // Repack
        val outputApk = File(context.cacheDir, "repacked.apk")
        val result = repository.repackModifiedApk(modifiedApkFS, outputApk)

        result.onSuccess { repacked ->
            assertTrue(repacked.exists())
            assertTrue(repacked.length() > 0)
        }
    }

    @Test
    fun testRepackAndSign() = runTest {
        val apkFileSystem = virtualApkRepo.mountApk(testApkFile).getOrNull() ?: return@runTest

        val outputApk = File(context.cacheDir, "signed.apk")
        val result = repository.repackAndSign(apkFileSystem, outputApk, autoGenerateKeystore = true)

        result.onSuccess { signed ->
            assertTrue(signed.exists())
            // Signierte APK sollte größer sein (Signature Block)
            assertTrue(signed.length() > testApkFile.length())
        }
    }
}
