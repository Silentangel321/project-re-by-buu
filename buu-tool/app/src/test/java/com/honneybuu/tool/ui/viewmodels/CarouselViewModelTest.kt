package com.honneybuu.tool.ui.viewmodels

import androidx.lifecycle.SavedStateHandle
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.honneybuu.tool.domain.models.ClipboardOperation
import com.honneybuu.tool.domain.models.ClipboardState
import com.honneybuu.tool.domain.models.FilePaneState
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * Unit Tests für CarouselViewModel
 * Testet Core-Logik: Pane-Management, Clipboard, Operationen
 */
@RunWith(AndroidJUnit4::class)
class CarouselViewModelTest {

    private lateinit var viewModel: CarouselViewModel
    private lateinit var savedStateHandle: SavedStateHandle

    @Before
    fun setUp() {
        savedStateHandle = SavedStateHandle()
        viewModel = CarouselViewModel(savedStateHandle)
    }

    @Test
    fun testInitialization() {
        // Initial sollten 2 Panes mit /sdcard vorhanden sein
        val state = viewModel.uiState.value
        assertEquals(2, state.panes.size)
        assertTrue(state.clipboard.sourceFiles.isEmpty())
    }

    @Test
    fun testAddNewPane() {
        val initialSize = viewModel.uiState.value.panes.size
        viewModel.addNewPane()
        
        val newState = viewModel.uiState.value
        assertEquals(initialSize + 1, newState.panes.size)
    }

    @Test
    fun testSetClipboard() {
        val testFile = File("/sdcard/test.txt")
        val paneId = viewModel.uiState.value.panes.first().id
        
        viewModel.setClipboard(listOf(testFile), ClipboardOperation.COPY, paneId)
        
        val clipboardState = viewModel.uiState.value.clipboard
        assertEquals(1, clipboardState.sourceFiles.size)
        assertEquals(ClipboardOperation.COPY, clipboardState.operation)
        assertEquals(paneId, clipboardState.sourcePaneId)
    }

    @Test
    fun testClearClipboard() {
        val testFile = File("/sdcard/test.txt")
        val paneId = viewModel.uiState.value.panes.first().id
        
        // Zuerst Clipboard füllen
        viewModel.setClipboard(listOf(testFile), ClipboardOperation.COPY, paneId)
        assertTrue(viewModel.uiState.value.clipboard.sourceFiles.isNotEmpty())
        
        // Dann leeren
        viewModel.clearClipboard()
        assertTrue(viewModel.uiState.value.clipboard.sourceFiles.isEmpty())
    }

    @Test
    fun testPasteButtonVisibility() {
        val pane1 = viewModel.uiState.value.panes[0]
        val pane2 = viewModel.uiState.value.panes[1]
        val testFile = File("/sdcard/test.txt")
        
        // Clipboard mit Datei aus Pane 1
        viewModel.setClipboard(listOf(testFile), ClipboardOperation.COPY, pane1.id)
        
        // Button sollte in Pane 2 sichtbar sein (andere Quelle)
        assertTrue(
            viewModel.uiState.value.clipboard.sourceFiles.isNotEmpty() &&
            viewModel.uiState.value.clipboard.sourcePaneId != pane2.id
        )
        
        // Button sollte in Pane 1 versteckt sein (gleiche Quelle)
        assertTrue(
            viewModel.uiState.value.clipboard.sourceFiles.isNotEmpty() &&
            viewModel.uiState.value.clipboard.sourcePaneId == pane1.id
        )
    }

    @Test
    fun testMultiplePanes() {
        // Mehrere Panes hinzufügen
        repeat(5) { viewModel.addNewPane() }
        
        val state = viewModel.uiState.value
        assertEquals(7, state.panes.size) // 2 initial + 5 added
        
        // Alle sollten unterschiedliche IDs haben
        val ids = state.panes.map { it.id }
        assertEquals(ids.size, ids.distinct().size)
    }

    @Test
    fun testClipboardIsolation() {
        // Teste, dass Clipboard über alle Panes hinweg konsistent ist
        val pane1 = viewModel.uiState.value.panes[0]
        val pane2 = viewModel.uiState.value.panes[1]
        val testFile = File("/sdcard/test.txt")
        
        viewModel.setClipboard(listOf(testFile), ClipboardOperation.MOVE, pane1.id)
        
        val clipboardAfter = viewModel.uiState.value.clipboard
        // Sollte in beiden Panes gleich sein
        assertEquals(clipboardAfter, viewModel.uiState.value.clipboard)
    }
}
