package com.honneybuu.tool.ui.storage

import android.content.Context
import com.honneybuu.tool.ui.state.BuuToolSession
import com.honneybuu.tool.ui.state.ThemePreset
import org.json.JSONArray
import org.json.JSONObject

private const val PREFS_NAME = "buu_tool_settings"
private const val KEY_SHOW_HIDDEN = "show_hidden"
private const val KEY_COMPACT_MODE = "compact_mode"
private const val KEY_REMEMBER_HISTORY = "remember_history"
private const val KEY_FAST_SCROLL = "fast_scroll"
private const val KEY_USE_GERMAN = "use_german"
private const val KEY_DARK_MODE = "dark_mode"
private const val KEY_BASE_COLOR = "base_color"
private const val KEY_ACCENT_COLOR = "accent_color"
private const val KEY_THEME_PRESETS = "theme_presets"

fun loadSessionSettings(context: Context) {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    BuuToolSession.showHiddenFiles = prefs.getBoolean(KEY_SHOW_HIDDEN, false)
    BuuToolSession.compactExplorerMode = prefs.getBoolean(KEY_COMPACT_MODE, false)
    BuuToolSession.rememberHistoryEnabled = prefs.getBoolean(KEY_REMEMBER_HISTORY, true)
    BuuToolSession.preferFastScroll = prefs.getBoolean(KEY_FAST_SCROLL, true)
    BuuToolSession.useGerman = prefs.getBoolean(KEY_USE_GERMAN, false)
    BuuToolSession.darkModeEnabled = prefs.getBoolean(KEY_DARK_MODE, true)
    BuuToolSession.baseColorHex = prefs.getString(KEY_BASE_COLOR, "#7C3AED") ?: "#7C3AED"
    BuuToolSession.accentColorHex = prefs.getString(KEY_ACCENT_COLOR, "#22C55E") ?: "#22C55E"
    BuuToolSession.themePresets = parseThemePresets(prefs.getString(KEY_THEME_PRESETS, null))
}

fun persistShowHidden(context: Context, value: Boolean) = putBoolean(context, KEY_SHOW_HIDDEN, value)
fun persistCompactMode(context: Context, value: Boolean) = putBoolean(context, KEY_COMPACT_MODE, value)
fun persistRememberHistory(context: Context, value: Boolean) = putBoolean(context, KEY_REMEMBER_HISTORY, value)
fun persistFastScroll(context: Context, value: Boolean) = putBoolean(context, KEY_FAST_SCROLL, value)
fun persistLanguage(context: Context, useGerman: Boolean) = putBoolean(context, KEY_USE_GERMAN, useGerman)
fun persistDarkMode(context: Context, value: Boolean) = putBoolean(context, KEY_DARK_MODE, value)
fun persistBaseColor(context: Context, value: String) = putString(context, KEY_BASE_COLOR, value)
fun persistAccentColor(context: Context, value: String) = putString(context, KEY_ACCENT_COLOR, value)

fun persistThemePresets(context: Context, presets: List<ThemePreset>) {
    val json = JSONArray()
    presets.forEach { preset ->
        json.put(
            JSONObject().apply {
                put("name", preset.name)
                put("baseColorHex", preset.baseColorHex)
                put("accentColorHex", preset.accentColorHex)
                put("darkModeEnabled", preset.darkModeEnabled)
            }
        )
    }
    putString(context, KEY_THEME_PRESETS, json.toString())
}

private fun parseThemePresets(raw: String?): List<ThemePreset> {
    if (raw.isNullOrBlank()) return emptyList()
    return runCatching {
        val array = JSONArray(raw)
        buildList {
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                add(
                    ThemePreset(
                        name = obj.optString("name", "Preset ${i + 1}"),
                        baseColorHex = obj.optString("baseColorHex", "#7C3AED"),
                        accentColorHex = obj.optString("accentColorHex", "#22C55E"),
                        darkModeEnabled = obj.optBoolean("darkModeEnabled", true)
                    )
                )
            }
        }
    }.getOrDefault(emptyList())
}

private fun putBoolean(context: Context, key: String, value: Boolean) {
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putBoolean(key, value).apply()
}

private fun putString(context: Context, key: String, value: String) {
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putString(key, value).apply()
}
