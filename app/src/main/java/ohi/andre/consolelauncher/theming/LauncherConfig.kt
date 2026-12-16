package ohi.andre.consolelauncher.theming

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File

/**
 * `config.json`, next to the XML files. For now it only holds the theme; the other settings still live in the XML files.
 * Comments and trailing commas are fine, and unknown keys are ignored.
 */
@Serializable
data class LauncherConfig(val theme: Theme = Theme()) {
    @Serializable
    data class Theme(
        /** A palette's name, "wallpaper" for colours from the wallpaper, or "custom" for the colours in theme.xml. */
        val palette: String = DEFAULT_PALETTE,
        val mode: Mode = Mode.Dark,
        /** "theme" = the palette's own font, "system" = the phone's monospace, or a font's name. */
        val font: String = FONT_THEME,
        /** Set a wallpaper in the palette's colours when the theme changes. */
        val matchingWallpaper: Boolean = false,
        /** Do the same for the lock screen. */
        val matchingLockScreen: Boolean = false,
        /** Single colours that override the palette's, by their name in theme.xml or suggestions.xml. */
        val colors: Map<String, String> = emptyMap(),
        /** The palette before this one, for `theme old`. */
        val previous: String? = null,
    )

    @Serializable
    enum class Mode {
        @SerialName("dark") Dark,
        @SerialName("light") Light,
        @SerialName("system") System,
    }

    companion object {
        const val DEFAULT_PALETTE = "Catppuccin"
        const val CUSTOM = "custom"
        const val WALLPAPER = "wallpaper"
        const val FONT_THEME = "theme"
        const val FONT_SYSTEM = "system"

        @OptIn(ExperimentalSerializationApi::class)
        private val json = Json {
            prettyPrint = true
            encodeDefaults = true
            explicitNulls = false
            ignoreUnknownKeys = true
            allowComments = true
            allowTrailingComma = true
        }

        fun parse(text: String): Result<LauncherConfig> = runCatching { json.decodeFromString(serializer(), text) }
        fun encode(config: LauncherConfig): String = json.encodeToString(serializer(), config) + "\n"
    }
}

data class LoadedConfig(val config: LauncherConfig, val error: String? = null)

/** Reads and writes `config.json`. A broken edit never replaces the last good config. */
class ConfigStore(private val file: File) {
    fun load(lastGood: LauncherConfig?, defaults: LauncherConfig): LoadedConfig {
        if (!file.exists()) {
            save(defaults)
            return LoadedConfig(defaults)
        }
        return runCatching { LauncherConfig.parse(file.readText()).getOrThrow() }.fold(
            onSuccess = { LoadedConfig(it) },
            onFailure = { LoadedConfig(lastGood ?: defaults, "${file.name}: ${it.message?.lineSequence()?.firstOrNull()}") },
        )
    }

    /**
     * Written to a temporary file first, so a crash can't leave half a config. [keepBroken]: a file with a mistake in
     * it is someone's unfinished edit, so it's kept as config.json.broken rather than overwritten.
     */
    fun save(config: LauncherConfig, keepBroken: Boolean = false): Boolean = runCatching {
        file.parentFile?.mkdirs()
        if (keepBroken && file.exists() && LauncherConfig.parse(file.readText()).isFailure) file.copyTo(File(file.path + ".broken"), overwrite = true)
        val tmp = File(file.path + ".tmp")
        tmp.writeText(LauncherConfig.encode(config))
        check(tmp.renameTo(file)) { "rename failed" }
    }.isSuccess
}
