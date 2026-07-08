package com.honneybuu.tool.data.parsers

import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * DEX Parser - Parst Android DEX (Dalvik Executable) Dateien
 * DEX ist das Kompilierformat von Android APKs
 *
 * DEX Struktur:
 * - Header (0x70 bytes)
 * - String IDs (variabel)
 * - Type IDs (variabel)
 * - Proto IDs (variabel)
 * - Method IDs (variabel)
 * - Class Defs (variabel)
 * - Data Section (Code, Meta, etc.)
 */

data class DexClass(
    val className: String,
    val superClass: String?,
    val methods: List<DexMethod>,
    val fields: List<DexField>,
    val annotations: List<String>,
    val accessFlags: Int
)

data class DexMethod(
    val name: String,
    val returnType: String,
    val parameters: List<String>,
    val accessFlags: Int,
    val isNative: Boolean,
    val isAbstract: Boolean
)

data class DexField(
    val name: String,
    val type: String,
    val accessFlags: Int
)

data class DexAnalysis(
    val version: String,
    val classCount: Int,
    val methodCount: Int,
    val fieldCount: Int,
    val stringCount: Int,
    val classes: List<DexClass>,
    val minClass: Int = 20,  // API Level
    val targetClass: Int = 35
)

/**
 * DEX Parser - Extrahiert Struktur aus DEX-Dateien
 */
class DexParser(private val dexData: ByteArray) {

    private val buffer = ByteBuffer.wrap(dexData).apply { order(ByteOrder.LITTLE_ENDIAN) }

    fun parse(): DexAnalysis {
        // DEX Header auslesen
        buffer.position(0)
        val magic = ByteArray(8)
        buffer.get(magic)
        val version = String(magic)

        // Wichtige Offsets aus Header
        buffer.position(0x20)
        val stringIdsOff = buffer.int
        val stringIdsSize = buffer.int
        buffer.position(0x28)
        val typeIdsOff = buffer.int
        val typeIdsSize = buffer.int
        buffer.position(0x30)
        val protoIdsOff = buffer.int
        val protoIdsSize = buffer.int
        buffer.position(0x38)
        val methodIdsOff = buffer.int
        val methodIdsSize = buffer.int
        buffer.position(0x40)
        val classDefsOff = buffer.int
        val classDefsSize = buffer.int

        // Strings auslesen
        val strings = readStrings(stringIdsOff, stringIdsSize)
        val types = readTypes(typeIdsOff, typeIdsSize, strings)
        val prototypes = readProtos(protoIdsOff, protoIdsSize, types)
        val methods = readMethods(methodIdsOff, methodIdsSize, types, prototypes, strings)
        val classes = readClasses(classDefsOff, classDefsSize, types, methods, strings)

        return DexAnalysis(
            version = version.trim(),
            classCount = classDefsSize,
            methodCount = methodIdsSize,
            fieldCount = 0, // Würde auch ausgelesen werden
            stringCount = stringIdsSize,
            classes = classes.take(100) // Limit für Performance
        )
    }

    private fun readStrings(offset: Int, count: Int): List<String> {
        val strings = mutableListOf<String>()
        for (i in 0 until count.coerceAtMost(1000)) {
            try {
                buffer.position(offset + i * 4)
                val stringOff = buffer.int
                val str = readUtf8String(stringOff)
                strings.add(str)
            } catch (e: Exception) {
                strings.add("???")
            }
        }
        return strings
    }

    private fun readTypes(offset: Int, count: Int, strings: List<String>): List<String> {
        val types = mutableListOf<String>()
        for (i in 0 until count.coerceAtMost(1000)) {
            try {
                buffer.position(offset + i * 4)
                val typeIdx = buffer.int
                if (typeIdx < strings.size) {
                    types.add(strings[typeIdx])
                }
            } catch (e: Exception) {
                types.add("???")
            }
        }
        return types
    }

    private fun readProtos(offset: Int, count: Int, types: List<String>): List<Pair<String, List<String>>> {
        val protos = mutableListOf<Pair<String, List<String>>>()
        for (i in 0 until count.coerceAtMost(500)) {
            try {
                buffer.position(offset + i * 12)
                val returnTypeIdx = buffer.int
                val parametersOff = buffer.int
                
                val returnType = if (returnTypeIdx < types.size) types[returnTypeIdx] else "void"
                protos.add(returnType to emptyList())
            } catch (e: Exception) {
                protos.add("void" to emptyList())
            }
        }
        return protos
    }

    private fun readMethods(
        offset: Int,
        count: Int,
        types: List<String>,
        prototypes: List<Pair<String, List<String>>>,
        strings: List<String>
    ): List<DexMethod> {
        val methods = mutableListOf<DexMethod>()
        for (i in 0 until count.coerceAtMost(1000)) {
            try {
                buffer.position(offset + i * 8)
                val classIdx = buffer.short
                val protoIdx = buffer.short
                val nameIdx = buffer.int

                val name = if (nameIdx < strings.size) strings[nameIdx] else "unknown"
                val proto = if (protoIdx < prototypes.size) prototypes[protoIdx] else ("void" to emptyList())

                methods.add(
                    DexMethod(
                        name = name,
                        returnType = proto.first,
                        parameters = proto.second,
                        accessFlags = 0,
                        isNative = false,
                        isAbstract = false
                    )
                )
            } catch (e: Exception) {
                // Skip invalid
            }
        }
        return methods
    }

    private fun readClasses(
        offset: Int,
        count: Int,
        types: List<String>,
        methods: List<DexMethod>,
        strings: List<String>
    ): List<DexClass> {
        val classes = mutableListOf<DexClass>()
        for (i in 0 until count.coerceAtMost(500)) {
            try {
                buffer.position(offset + i * 32)
                val classIdx = buffer.int
                val accessFlags = buffer.int
                val superclassIdx = buffer.int

                val className = if (classIdx < types.size) types[classIdx] else "UnknownClass"
                val superClass = if (superclassIdx >= 0 && superclassIdx < types.size) types[superclassIdx] else null

                classes.add(
                    DexClass(
                        className = className,
                        superClass = superClass,
                        methods = methods.take(10), // Sample
                        fields = emptyList(),
                        annotations = emptyList(),
                        accessFlags = accessFlags
                    )
                )
            } catch (e: Exception) {
                // Skip
            }
        }
        return classes
    }

    private fun readUtf8String(offset: Int): String {
        buffer.position(offset)
        val length = buffer.short.toInt() and 0xFFFF
        val bytes = ByteArray(length)
        buffer.get(bytes)
        return String(bytes, Charsets.UTF_8)
    }
}
