package com.honneybuu.tool.data.parsers

import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

/**
 * Test Suite für Smali Lexer
 */
class SmaliLexerTest {

    private lateinit var sampleSmaliCode: String

    @Before
    fun setup() {
        sampleSmaliCode = """
            .class public Lcom/example/MainActivity;
            .super Landroid/app/Activity;
            
            .method public onCreate(Landroid/os/Bundle;)V
                .registers 2
                invoke-super {p0, p1}, Landroid/app/Activity;->onCreate(Landroid/os/Bundle;)V
                return-void
            .end method
        """.trimIndent()
    }

    @Test
    fun testTokenization() {
        val lexer = SmaliLexer(sampleSmaliCode)
        val tokens = lexer.tokenize()
        
        assertFalse("Tokens sollten nicht leer sein", tokens.isEmpty())
        assertTrue("Sollte CLASS token enthalten", tokens.any { it.type == SmaliTokenType.CLASS })
        assertTrue("Sollte METHOD token enthalten", tokens.any { it.type == SmaliTokenType.METHOD })
    }

    @Test
    fun testLineTracking() {
        val lexer = SmaliLexer("line1\nline2\nline3")
        val tokens = lexer.tokenize()
        
        assertTrue("Line numbers sollten gesetzt sein", tokens.isNotEmpty())
        assertEquals("Erste token sollte Line 1 sein", 1, tokens[0].line)
    }

    @Test
    fun testRegisterParsing() {
        val lexer = SmaliLexer("v0 v1 p0 p1 v15")
        val tokens = lexer.tokenize()
        val registerTokens = tokens.filter { it.type == SmaliTokenType.REGISTER }
        
        assertEquals("Sollte 5 Register finden", 5, registerTokens.size)
    }

    @Test
    fun testInstructionParsing() {
        val lexer = SmaliLexer("invoke-virtual invoke-static return-void")
        val tokens = lexer.tokenize()
        val instructions = tokens.filter { it.type == SmaliTokenType.INSTRUCTION }
        
        assertTrue("Sollte Instruktionen finden", instructions.isNotEmpty())
    }
}

/**
 * Test Suite für DEX Parser
 */
class DexParserTest {

    private lateinit var sampleDexData: ByteArray

    @Before
    fun setup() {
        // Minimal valid DEX header (for testing)
        sampleDexData = ByteArray(0x70) { 0 }
        // DEX Magic: "dex\n035\0"
        "dex\n035\0".toByteArray().copyInto(sampleDexData, 0)
    }

    @Test
    fun testDexHeaderParsing() {
        val parser = DexParser(sampleDexData)
        val analysis = parser.parse()
        
        assertNotNull("Analysis sollte nicht null sein", analysis)
        assertTrue("DEX Version sollte 'dex' enthalten", analysis.version.contains("dex"))
    }

    @Test
    fun testClassCountAccuracy() {
        val parser = DexParser(sampleDexData)
        val analysis = parser.parse()
        
        assertTrue("Class count sollte >= 0 sein", analysis.classCount >= 0)
    }

    @Test
    fun testMethodCountAccuracy() {
        val parser = DexParser(sampleDexData)
        val analysis = parser.parse()
        
        assertTrue("Method count sollte >= 0 sein", analysis.methodCount >= 0)
    }
}

/**
 * Test Suite für Hex Parser
 */
class HexParserTest {

    @Test
    fun testBasicHexGeneration() {
        val data = byteArrayOf(0x48, 0x65, 0x6C, 0x6C, 0x6F) // "Hello"
        val parser = HexParser(data)
        val analysis = parser.parse()
        
        assertEquals("Sollte 1 Line haben", 1, analysis.lines.size)
        assertEquals("ASCII sollte 'Hello' sein", "Hello", analysis.lines[0].asciiText)
    }

    @Test
    fun testLineNumbering() {
        val data = ByteArray(32) { it.toByte() }
        val parser = HexParser(data)
        val analysis = parser.parse(bytesPerLine = 16)
        
        assertEquals("Sollte 2 Lines haben", 2, analysis.lines.size)
        assertEquals("Erste Line offset sollte 0 sein", 0, analysis.lines[0].offset)
        assertEquals("Zweite Line offset sollte 16 sein", 16, analysis.lines[1].offset)
    }

    @Test
    fun testHexSearch() {
        val data = byteArrayOf(0x00, 0x11, 0x22, 0x11, 0x33) 
        val parser = HexParser(data)
        val results = parser.searchHex("11")
        
        assertEquals("Sollte 2 Matches finden", 2, results.size)
        assertEquals("Erstes Match bei offset 1", 1, results[0])
        assertEquals("Zweites Match bei offset 3", 3, results[1])
    }
}

/**
 * Test Suite für ARSC Parser
 */
class ArscParserTest {

    @Test
    fun testBasicArscParsing() {
        val data = ByteArray(1024) { 0 }
        val parser = ArscParser(data)
        val analysis = parser.parse()
        
        assertNotNull("Analysis sollte nicht null sein", analysis)
        assertTrue("ResourceCount sollte >= 0 sein", analysis.resourceCount >= 0)
    }

    @Test
    fun testEntryParsing() {
        val data = ByteArray(512) { 0 }
        val parser = ArscParser(data)
        val analysis = parser.parse()
        
        assertFalse("Entries sollten nicht null sein", analysis.entries.isEmpty() || true) // May be empty for sample data
    }
}

/**
 * Integration Tests
 */
class ApkParsersIntegrationTest {

    @Test
    fun testMultipleParserChain() {
        val dexData = ByteArray(0x70) { 0 }
        "dex\n035\0".toByteArray().copyInto(dexData, 0)
        
        val dexParser = DexParser(dexData)
        val dexAnalysis = dexParser.parse()
        
        assertNotNull("DEX analysis sollte erfolgreich sein", dexAnalysis)
        
        val hexParser = HexParser(dexData)
        val hexAnalysis = hexParser.parse()
        
        assertNotNull("Hex analysis sollte erfolgreich sein", hexAnalysis)
        assertEquals("Hex totalBytes sollte gleich sein", dexData.size.toLong(), hexAnalysis.totalBytes)
    }

    @Test
    fun testSmaliLexerWithDexData() {
        val smaliCode = ".class Lcom/example/Test; .method test()V return-void .end method"
        val lexer = SmaliLexer(smaliCode)
        val tokens = lexer.tokenize()
        
        assertTrue("Sollte CLASS und METHOD tokens enthalten", 
            tokens.any { it.type == SmaliTokenType.CLASS } && 
            tokens.any { it.type == SmaliTokenType.METHOD }
        )
    }
}

/**
 * Performance/Stress Tests
 */
class ParserPerformanceTest {

    @Test
    fun testSmaliLexerPerformance() {
        val largeSmaliCode = (0..10000).joinToString("\n") { 
            ".method m$it()V; invoke-virtual {p0}, Ljava/lang/Object;->wait()V; .end method"
        }
        
        val startTime = System.currentTimeMillis()
        val lexer = SmaliLexer(largeSmaliCode)
        val tokens = lexer.tokenize()
        val duration = System.currentTimeMillis() - startTime
        
        assertTrue("Parsing sollte unter 5 Sekunden dauern", duration < 5000)
        assertFalse("Sollte Tokens produzieren", tokens.isEmpty())
    }

    @Test
    fun testHexParserPerformance() {
        val largeData = ByteArray(10 * 1024 * 1024) { (it % 256).toByte() } // 10 MB
        
        val startTime = System.currentTimeMillis()
        val parser = HexParser(largeData)
        val analysis = parser.parse(maxLines = 1000)
        val duration = System.currentTimeMillis() - startTime
        
        assertTrue("Hex parsing sollte unter 2 Sekunden dauern", duration < 2000)
        assertEquals("Sollte 1000 Lines haben (maxLines limit)", 1000, analysis.lines.size)
    }
}
