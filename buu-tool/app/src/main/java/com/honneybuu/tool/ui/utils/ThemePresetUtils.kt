package com.honneybuu.tool.ui.utils

import com.honneybuu.tool.ui.state.ThemePreset
import org.json.JSONArray
import org.json.JSONObject

fun themePresetToJson(preset: ThemePreset): String {
    return JSONObject().apply {
        put("name", preset.name)
        put("baseColorHex", preset.baseColorHex)
        put("accentColorHex", preset.accentColorHex)
        put("darkModeEnabled", preset.darkModeEnabled)
    }.toString(2)
}

fun parseThemePresetJson(raw: String): ThemePreset {
    val obj = JSONObject(raw)
    return ThemePreset(
        name = obj.optString("name", "Imported Theme"),
        baseColorHex = obj.optString("baseColorHex", "#7C3AED"),
        accentColorHex = obj.optString("accentColorHex", "#22C55E"),
        darkModeEnabled = obj.optBoolean("darkModeEnabled", true)
    )
}

fun themePresetListToJson(presets: List<ThemePreset>): String {
    val array = JSONArray()
    presets.forEach { preset ->
        array.put(JSONObject(themePresetToJson(preset)))
    }
    return array.toString(2)
}
