package com.honneybuu.tool.ui.screens

import android.graphics.Color as AndroidColor
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.CreateDocument
import androidx.activity.result.contract.ActivityResultContracts.OpenDocument
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.honneybuu.tool.ui.components.BuuBrandHeader
import com.honneybuu.tool.ui.components.PulsingPanel
import com.honneybuu.tool.ui.state.BuuToolSession
import com.honneybuu.tool.ui.state.ThemePreset
import com.honneybuu.tool.ui.storage.persistAccentColor
import com.honneybuu.tool.ui.storage.persistBaseColor
import com.honneybuu.tool.ui.storage.persistCompactMode
import com.honneybuu.tool.ui.storage.persistDarkMode
import com.honneybuu.tool.ui.storage.persistFastScroll
import com.honneybuu.tool.ui.storage.persistLanguage
import com.honneybuu.tool.ui.storage.persistRememberHistory
import com.honneybuu.tool.ui.storage.persistShowHidden
import com.honneybuu.tool.ui.storage.persistThemePresets
import com.honneybuu.tool.ui.tr
import com.honneybuu.tool.ui.utils.KeystoreSummary
import com.honneybuu.tool.ui.utils.loadKeystoreSummary
import com.honneybuu.tool.ui.utils.parseThemePresetJson
import com.honneybuu.tool.ui.utils.themePresetToJson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import kotlin.random.Random

private enum class SettingsMode(val label: String) {
    SETTINGS("Settings"),
    UTILITIES("Utilities")
}

@Composable
fun ToolsScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var mode by remember { mutableStateOf(SettingsMode.SETTINGS) }
    var layoutInput by remember { mutableStateOf("") }
    var urlInput by remember { mutableStateOf("") }
    var arrayInput by remember { mutableStateOf("") }
    var colorInput by remember { mutableStateOf("#6D3BFF") }
    var nickname by remember { mutableStateOf(BuuToolSession.lastGeneratedNickname ?: "") }

    var baseColorInput by remember { mutableStateOf(BuuToolSession.baseColorHex) }
    var accentColorInput by remember { mutableStateOf(BuuToolSession.accentColorHex) }
    var presetName by remember { mutableStateOf("") }
    var themeMessage by remember { mutableStateOf<String?>(null) }

    var keystorePassword by remember { mutableStateOf("") }
    var keystoreSummary by remember { mutableStateOf<KeystoreSummary?>(null) }
    var keystoreError by remember { mutableStateOf<String?>(null) }

    val convertedToRu = remember(layoutInput) { convertKeyboardLayout(layoutInput, toRussian = true) }
    val convertedToEn = remember(layoutInput) { convertKeyboardLayout(layoutInput, toRussian = false) }
    val encodedUrl = remember(urlInput) { safeUrlEncode(urlInput) }
    val decodedUrl = remember(urlInput) { safeUrlDecode(urlInput) }
    val urlLooksEncoded = remember(urlInput) { looksUrlEncoded(urlInput) }
    val kotlinArray = remember(arrayInput) { toKotlinStringArray(arrayInput) }
    val javaArray = remember(arrayInput) { toJavaStringArray(arrayInput) }
    val previewColor = remember(colorInput) { parseHexColor(colorInput) }

    val keystorePicker = rememberLauncherForActivityResult(OpenDocument()) { uri ->
        if (uri != null) {
            keystoreError = null
            scope.launch {
                val result = withContext(Dispatchers.IO) {
                    runCatching {
                        loadKeystoreSummary(
                            context = context,
                            uriString = uri.toString(),
                            password = keystorePassword.toCharArray()
                        )
                    }
                }
                result.onSuccess {
                    keystoreSummary = it
                    BuuToolSession.addEvent(tr("Signing key loaded", "Signing-Key geladen") + ": ${it.type}")
                }.onFailure {
                    keystoreError = it.message ?: tr("Keystore could not be loaded", "Keystore konnte nicht geladen werden")
                }
            }
        }
    }

    val exportThemeLauncher = rememberLauncherForActivityResult(CreateDocument("application/json")) { uri ->
        if (uri != null) {
            val preset = ThemePreset(
                name = presetName.ifBlank { "BUU Theme" },
                baseColorHex = BuuToolSession.baseColorHex,
                accentColorHex = BuuToolSession.accentColorHex,
                darkModeEnabled = BuuToolSession.darkModeEnabled
            )
            runCatching {
                context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { writer ->
                    writer.write(themePresetToJson(preset))
                }
            }.onSuccess {
                themeMessage = tr("Theme exported", "Theme exportiert")
            }.onFailure {
                themeMessage = it.message
            }
        }
    }

    val importThemeLauncher = rememberLauncherForActivityResult(OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    ?: error("Theme file could not be read")
                parseThemePresetJson(raw)
            }.onSuccess { preset ->
                BuuToolSession.themePresets = (listOf(preset) + BuuToolSession.themePresets).distinctBy { it.name }
                persistThemePresets(context, BuuToolSession.themePresets)
                BuuToolSession.baseColorHex = preset.baseColorHex
                BuuToolSession.accentColorHex = preset.accentColorHex
                BuuToolSession.darkModeEnabled = preset.darkModeEnabled
                baseColorInput = preset.baseColorHex
                accentColorInput = preset.accentColorHex
                persistBaseColor(context, preset.baseColorHex)
                persistAccentColor(context, preset.accentColorHex)
                persistDarkMode(context, preset.darkModeEnabled)
                themeMessage = tr("Theme imported and applied", "Theme importiert und angewendet")
            }.onFailure {
                themeMessage = it.message
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            BuuBrandHeader(
                title = tr("Settings & Utilities", "Einstellungen & Utilities"),
                subtitle = tr(
                    "Purple base, green accents, pulsing borders, theme sharing and workspace controls.",
                    "Lila Basis, grüne Akzente, pulsierende Ränder, Theme-Sharing und Workspace-Steuerung."
                ),
                badge = "BUU SETTINGS"
            )
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SettingsMode.entries.forEach { entry ->
                    OutlinedButton(onClick = { mode = entry }) {
                        Text(if (mode == entry) "✓ ${entry.label}" else entry.label)
                    }
                }
            }
        }

        if (mode == SettingsMode.SETTINGS) {
            item {
                SettingsPanel(title = tr("Language", "Sprache")) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(onClick = {
                            BuuToolSession.useGerman = false
                            persistLanguage(context, false)
                        }) { Text("English") }
                        OutlinedButton(onClick = {
                            BuuToolSession.useGerman = true
                            persistLanguage(context, true)
                        }) { Text("Deutsch") }
                    }
                    Text(
                        text = tr("Default language is English.", "Standardsprache ist Englisch."),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                SettingsPanel(title = tr("Workspace", "Workspace")) {
                    PreferenceSwitchRow(
                        title = tr("Show hidden files", "Versteckte Dateien anzeigen"),
                        subtitle = tr("Toggle hidden entries in file lists.", "Blendet versteckte Einträge in Dateilisten ein oder aus."),
                        checked = BuuToolSession.showHiddenFiles,
                        onCheckedChange = {
                            BuuToolSession.showHiddenFiles = it
                            persistShowHidden(context, it)
                        }
                    )
                    PreferenceSwitchRow(
                        title = tr("Compact explorer mode", "Kompakter Explorer-Modus"),
                        subtitle = tr("Use denser pane lists.", "Verwendet dichtere Pane-Listen."),
                        checked = BuuToolSession.compactExplorerMode,
                        onCheckedChange = {
                            BuuToolSession.compactExplorerMode = it
                            persistCompactMode(context, it)
                        }
                    )
                    PreferenceSwitchRow(
                        title = tr("Remember history", "Verlauf merken"),
                        subtitle = tr("Save file and folder history.", "Speichert Datei- und Ordnerverlauf."),
                        checked = BuuToolSession.rememberHistoryEnabled,
                        onCheckedChange = {
                            BuuToolSession.rememberHistoryEnabled = it
                            persistRememberHistory(context, it)
                        }
                    )
                    PreferenceSwitchRow(
                        title = tr("Prefer fast scroll", "Fast-Scroll bevorzugen"),
                        subtitle = tr("Prepare larger lists for faster navigation.", "Bereitet größere Listen für schnellere Navigation vor."),
                        checked = BuuToolSession.preferFastScroll,
                        onCheckedChange = {
                            BuuToolSession.preferFastScroll = it
                            persistFastScroll(context, it)
                        }
                    )
                }
            }

            item {
                SettingsPanel(title = tr("Theme & Appearance", "Theme & Erscheinungsbild")) {
                    PreferenceSwitchRow(
                        title = tr("Dark mode", "Dark Mode"),
                        subtitle = tr("Switch between dark and light mode.", "Zwischen Dark- und Light-Mode wechseln."),
                        checked = BuuToolSession.darkModeEnabled,
                        onCheckedChange = {
                            BuuToolSession.darkModeEnabled = it
                            persistDarkMode(context, it)
                        }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = baseColorInput,
                        onValueChange = { baseColorInput = it },
                        label = { Text(tr("Base color hex", "Basisfarbe Hex")) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = accentColorInput,
                        onValueChange = { accentColorInput = it },
                        label = { Text(tr("Accent color hex", "Akzentfarbe Hex")) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(onClick = {
                            BuuToolSession.baseColorHex = baseColorInput
                            BuuToolSession.accentColorHex = accentColorInput
                            persistBaseColor(context, baseColorInput)
                            persistAccentColor(context, accentColorInput)
                            themeMessage = tr("Theme applied", "Theme angewendet")
                        }) {
                            Text(tr("Apply theme", "Theme anwenden"))
                        }
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .background(parseHexColor(baseColorInput) ?: MaterialTheme.colorScheme.primary, RoundedCornerShape(12.dp))
                        )
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .background(parseHexColor(accentColorInput) ?: MaterialTheme.colorScheme.tertiary, RoundedCornerShape(12.dp))
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = presetName,
                        onValueChange = { presetName = it },
                        label = { Text(tr("Theme preset name", "Theme-Preset-Name")) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(onClick = {
                            val preset = ThemePreset(
                                name = presetName.ifBlank { tr("My Theme", "Mein Theme") },
                                baseColorHex = baseColorInput,
                                accentColorHex = accentColorInput,
                                darkModeEnabled = BuuToolSession.darkModeEnabled
                            )
                            BuuToolSession.themePresets = (listOf(preset) + BuuToolSession.themePresets).distinctBy { it.name }
                            persistThemePresets(context, BuuToolSession.themePresets)
                            themeMessage = tr("Preset saved", "Preset gespeichert")
                        }) { Text(tr("Save preset", "Preset speichern")) }
                        OutlinedButton(onClick = {
                            exportThemeLauncher.launch((presetName.ifBlank { "buu_theme" }) + ".json")
                        }) { Text(tr("Export", "Exportieren")) }
                        OutlinedButton(onClick = { importThemeLauncher.launch(arrayOf("application/json", "*/*")) }) {
                            Text(tr("Import", "Importieren"))
                        }
                    }
                    themeMessage?.let {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (BuuToolSession.themePresets.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(tr("Saved themes", "Gespeicherte Themes"), fontWeight = FontWeight.SemiBold)
                        BuuToolSession.themePresets.forEach { preset ->
                            PulsingPanel(modifier = Modifier.padding(top = 8.dp)) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(preset.name, fontWeight = FontWeight.Bold)
                                    Text("${preset.baseColorHex} · ${preset.accentColorHex} · ${if (preset.darkModeEnabled) "Dark" else "Light"}")
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(onClick = {
                                            BuuToolSession.baseColorHex = preset.baseColorHex
                                            BuuToolSession.accentColorHex = preset.accentColorHex
                                            BuuToolSession.darkModeEnabled = preset.darkModeEnabled
                                            baseColorInput = preset.baseColorHex
                                            accentColorInput = preset.accentColorHex
                                            persistBaseColor(context, preset.baseColorHex)
                                            persistAccentColor(context, preset.accentColorHex)
                                            persistDarkMode(context, preset.darkModeEnabled)
                                        }) { Text(tr("Load", "Laden")) }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                SettingsPanel(title = tr("Signing Center", "Signing Center")) {
                    Text(
                        text = tr(
                            "Load your own keystore files and inspect certificates.",
                            "Lade deine eigenen Keystore-Dateien und prüfe Zertifikate."
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = keystorePassword,
                        onValueChange = { keystorePassword = it },
                        label = { Text(tr("Keystore password", "Keystore-Passwort")) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(onClick = { keystorePicker.launch(arrayOf("*/*")) }) {
                        Text(tr("Load signing key", "Signing-Key laden"))
                    }
                    keystoreError?.let {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(it, color = MaterialTheme.colorScheme.error)
                    }
                    keystoreSummary?.let { summary ->
                        Spacer(modifier = Modifier.height(12.dp))
                        ResultBlock(tr("Keystore type", "Keystore-Typ"), summary.type)
                        Spacer(modifier = Modifier.height(8.dp))
                        ResultBlock(tr("Alias count", "Alias-Anzahl"), summary.aliasCount.toString())
                        summary.certificates.take(3).forEach { cert ->
                            Spacer(modifier = Modifier.height(8.dp))
                            SettingsPanel(title = "Alias: ${cert.alias}") {
                                Text("Subject: ${cert.subject}")
                                Text("Issuer: ${cert.issuer}")
                                Text("Valid from: ${cert.validFrom}")
                                Text("Valid to: ${cert.validTo}")
                                Text("Alg: ${cert.signatureAlgorithm}")
                                Text("SHA-1: ${cert.sha1}")
                                Text("SHA-256: ${cert.sha256}")
                            }
                        }
                    }
                }
            }
        } else {
            item {
                UtilityPanel(title = tr("Nickname Generator", "Nickname-Generator")) {
                    Text(tr("Simple generator for project, profile or test names.", "Einfacher Generator für Projekt-, Profil- oder Testnamen."), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(onClick = {
                        nickname = generateNickname()
                        BuuToolSession.lastGeneratedNickname = nickname
                        BuuToolSession.addEvent(tr("Nickname generated", "Nickname generiert") + ": $nickname")
                    }) {
                        Text(tr("Generate nickname", "Nickname erzeugen"))
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    ResultBlock(label = tr("Suggestion", "Vorschlag"), value = nickname)
                }
            }

            item {
                UtilityPanel(title = tr("Keyboard Layout Converter", "Tastaturlayout-Konverter")) {
                    Text(tr("Convert text typed with the wrong keyboard layout between EN and RU.", "Konvertiert versehentlich mit falschem Layout getippte Texte zwischen EN und RU."), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(value = layoutInput, onValueChange = { layoutInput = it }, label = { Text(tr("Input text", "Eingabetext")) }, modifier = Modifier.fillMaxWidth(), minLines = 3)
                    Spacer(modifier = Modifier.height(10.dp))
                    ResultBlock(label = "EN → RU", value = convertedToRu)
                    Spacer(modifier = Modifier.height(8.dp))
                    ResultBlock(label = "RU → EN", value = convertedToEn)
                }
            }

            item {
                UtilityPanel(title = tr("URL Encoding Helper", "URL-Encoding-Helfer")) {
                    Text(tr("Detect percent-encoding and preview encoded/decoded output.", "Erkennt Prozent-Encoding und zeigt Encoded/Decoded-Ausgabe."), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(value = urlInput, onValueChange = { urlInput = it }, label = { Text("URL / String") }, modifier = Modifier.fillMaxWidth(), minLines = 3)
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(text = if (urlLooksEncoded) tr("Looks URL-encoded", "Sieht URL-encodiert aus") else tr("No clear URL-encoding detected", "Kein klares URL-Encoding erkannt"), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                    Spacer(modifier = Modifier.height(8.dp))
                    ResultBlock(label = "Encoded", value = encodedUrl)
                    Spacer(modifier = Modifier.height(8.dp))
                    ResultBlock(label = "Decoded", value = decodedUrl)
                }
            }

            item {
                UtilityPanel(title = tr("String Array Builder", "String-Array-Builder")) {
                    Text(tr("Generate Kotlin and Java arrays from lines or comma-separated values.", "Erstellt Kotlin- und Java-Arrays aus Zeilen oder kommagetrennten Werten."), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(value = arrayInput, onValueChange = { arrayInput = it }, label = { Text(tr("Values", "Werte")) }, modifier = Modifier.fillMaxWidth(), minLines = 4)
                    Spacer(modifier = Modifier.height(10.dp))
                    ResultBlock(label = "Kotlin", value = kotlinArray)
                    Spacer(modifier = Modifier.height(8.dp))
                    ResultBlock(label = "Java", value = javaArray)
                }
            }

            item {
                UtilityPanel(title = tr("Hex Color Preview", "Hex-Farbvorschau")) {
                    Text(tr("Quick branding helper for color values such as #RRGGBB or #AARRGGBB.", "Schnelle Branding-Hilfe für Farbwerte wie #RRGGBB oder #AARRGGBB."), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = colorInput,
                        onValueChange = { colorInput = it },
                        label = { Text(tr("Hex color", "Hex-Farbe")) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Box(modifier = Modifier.size(52.dp).background(color = previewColor ?: MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(14.dp)))
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(text = previewColor?.let { tr("Valid color", "Gültige Farbe") } ?: tr("Invalid color value", "Ungültiger Farbwert"), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}

@Composable
private fun SettingsPanel(title: String, content: @Composable () -> Unit) {
    PulsingPanel(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            content()
        }
    }
}

@Composable
private fun UtilityPanel(title: String, content: @Composable () -> Unit) = SettingsPanel(title, content)

@Composable
private fun ResultBlock(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(text = label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f), shape = RoundedCornerShape(14.dp))
                .padding(12.dp)
        ) {
            Text(text = if (value.isBlank()) "—" else value, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun PreferenceSwitchRow(title: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

private fun generateNickname(): String {
    val adjectives = listOf("Buu", "Honey", "Shadow", "Pixel", "Nova", "Hex", "Ghost", "Turbo")
    val nouns = listOf("Forge", "Crafter", "Hunter", "Wizard", "Scope", "Lab", "Core", "Shift")
    val number = Random.nextInt(10, 999)
    return "${adjectives.random()}${nouns.random()}$number"
}

private fun convertKeyboardLayout(input: String, toRussian: Boolean): String {
    val english = "qwertyuiop[]asdfghjkl;'zxcvbnm,./QWERTYUIOP{}ASDFGHJKL:\"ZXCVBNM<>?@#$^&"
    val russian = "йцукенгшщзхъфывапролджэячсмитьбю.ЙЦУКЕНГШЩЗХЪФЫВАПРОЛДЖЭЯЧСМИТЬБЮ,\"№;?"
    val from = if (toRussian) english else russian
    val to = if (toRussian) russian else english
    val map = from.zip(to).toMap()
    return input.map { char -> map[char] ?: char }.joinToString(separator = "")
}

private fun looksUrlEncoded(input: String): Boolean = Regex("%[0-9a-fA-F]{2}").containsMatchIn(input) || "+" in input

private fun safeUrlEncode(input: String): String {
    if (input.isBlank()) return ""
    return runCatching { URLEncoder.encode(input, StandardCharsets.UTF_8.toString()) }.getOrElse { "Encode error: ${it.message}" }
}

private fun safeUrlDecode(input: String): String {
    if (input.isBlank()) return ""
    return runCatching { URLDecoder.decode(input, StandardCharsets.UTF_8.toString()) }.getOrElse { "Decode error: ${it.message}" }
}

private fun splitValues(input: String): List<String> = input.split('\n', ',').map { it.trim() }.filter { it.isNotEmpty() }

private fun escapeForCode(value: String): String = value.replace("\\", "\\\\").replace("\"", "\\\"")

private fun toKotlinStringArray(input: String): String {
    val values = splitValues(input)
    if (values.isEmpty()) return "arrayOf()"
    return values.joinToString(prefix = "arrayOf(", postfix = ")") { "\"${escapeForCode(it)}\"" }
}

private fun toJavaStringArray(input: String): String {
    val values = splitValues(input)
    if (values.isEmpty()) return "new String[]{}"
    return values.joinToString(prefix = "new String[]{", postfix = "}") { "\"${escapeForCode(it)}\"" }
}

private fun parseHexColor(input: String): Color? = runCatching { Color(AndroidColor.parseColor(input.trim())) }.getOrNull()
