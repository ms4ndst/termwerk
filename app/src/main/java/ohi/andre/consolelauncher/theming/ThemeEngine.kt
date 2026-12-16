package ohi.andre.consolelauncher.theming

import android.content.Context
import android.content.res.Configuration
import android.graphics.Typeface
import android.os.FileObserver
import android.os.Handler
import android.os.Looper
import ohi.andre.consolelauncher.managers.xml.Settings
import ohi.andre.consolelauncher.managers.xml.XMLPrefsManager
import ohi.andre.consolelauncher.managers.xml.XMLPrefsRoot
import ohi.andre.consolelauncher.managers.xml.classes.XMLPrefsSave
import ohi.andre.consolelauncher.managers.xml.options.Theme
import ohi.andre.consolelauncher.terminal.Ansi
import java.io.File

/**
 * The current theme: which palette, its colours, and its font. Colour options read through XMLPrefsManager get their
 * value from here, so every part of the app follows the palette. The palette "custom" is a list of single
 * colours, as it was before there were palettes.
 *
 * This also holds the rest of config.json, as it's one file; see [Settings].
 *
 * The theme can change while the launcher runs. Most of the app reads its colours once, though, and puts them into the
 * text it prints. So that code gets the colours of the *session*, which stay the same until the launcher restarts, and
 * the screen swaps them for the current ones when it draws: see [recolor].
 */
object ThemeEngine {
    private const val CONFIG_FILE = "config.json"
    private const val PALETTES_DIR = "palettes"
    private const val FONTS_DIR = "fonts"
    private const val RED = 0xFFFF0000.toInt()

    /** Everything there is to pick from. */
    private class Library(val palettes: List<NamedPalette>, val fonts: List<FontOption>, val errors: List<String>)

    /** One loaded theme. [colors] and [palette] are null for "custom". */
    private class State(
        val config: LauncherConfig,
        val library: Library,
        val palette: String?,
        val colors: TerminalColors?,
        val font: FontOption?,
        val systemFont: Boolean,
        val errors: List<String>,
    ) {
        /** What's on screen; if two states agree on this, there's nothing to redraw. */
        val look get() = listOf(palette, colors, font, systemFont, config.theme.colors, config.theme.custom, config.settings)
    }

    @Volatile private var state: State? = null
    /** The saved theme while [state] is only a preview, else null. */
    private var saved: State? = null
    private var folder: File? = null
    private var context: Context? = null
    @Volatile private var session: LookColors? = null

    /** The XML files whose settings [load] took over, for telling people about it once. */
    @Volatile private var imported: List<String> = emptyList()

    @JvmStatic fun takeImported(): List<String> = imported.also { imported = emptyList() }

    /**
     * Reads config.json, palettes/ and fonts/ in [folder], and takes over the settings from before there was a
     * config.json. Someone with a theme.xml is updating, and keeps the colours they have until they pick a palette.
     */
    @JvmStatic
    @Synchronized
    fun load(context: Context, folder: File) {
        this.folder = folder
        val updating = File(folder, XMLPrefsRoot.THEME.file).exists()
        val defaults = LauncherConfig(LauncherConfig.Theme(palette = if (updating) LauncherConfig.CUSTOM else LauncherConfig.DEFAULT_PALETTE))
        val store = ConfigStore(File(folder, CONFIG_FILE))
        val loaded = store.load(state?.config, defaults)
        val errors = listOfNotNull(loaded.error).toMutableList()
        var config = loaded.config
        // With a mistake in config.json there's nothing to add to; it can wait.
        if (loaded.error == null) Settings.importXml(folder, config)?.let {
            errors += it.errors
            if (it.config == config || store.save(it.config)) {
                config = it.config
                it.finish()
                imported = imported + it.files
            }
        }
        saved = null
        state = resolve(context, readLibrary(folder), config, errors)
        this.context = context
    }

    /** Takes over settings from XML files that were just put into the folder. Returns the files. */
    fun importXml(): List<String> {
        val context = context ?: return emptyList()
        val folder = folder ?: return emptyList()
        showing { load(context, folder) }
        return takeImported()
    }

    private fun readLibrary(folder: File): Library {
        val (userPalettes, paletteErrors) = PaletteImport.loadFolder(File(folder, PALETTES_DIR).apply { mkdirs() })
        // Fonts used to go straight into the folder; still look there.
        val userFonts = TerminalFonts.loadFolder(File(folder, FONTS_DIR).apply { mkdirs() }) + TerminalFonts.loadFolder(folder)

        return Library(merge(BuiltInPalettes.all, userPalettes) { it.name }, merge(TerminalFonts.bundled, userFonts) { it.label }, paletteErrors)
    }

    private fun isDark(context: Context, mode: LauncherConfig.Mode) = when (mode) {
        LauncherConfig.Mode.Dark -> true
        LauncherConfig.Mode.Light -> false
        LauncherConfig.Mode.System ->
            context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
    }

    private fun resolve(context: Context, library: Library, config: LauncherConfig, configErrors: List<String> = emptyList()): State {
        val errors = (configErrors + library.errors).toMutableList()
        val palettes = library.palettes
        val fonts = library.fonts
        val theme = config.theme
        fun font(name: String?) = fonts.firstOrNull { it.label.equals(name?.trim(), ignoreCase = true) }

        val dark = isDark(context, theme.mode)
        val custom = theme.palette.equals(LauncherConfig.CUSTOM, ignoreCase = true)
        val wallpaper = theme.palette.equals(LauncherConfig.WALLPAPER, ignoreCase = true)
        val palette = if (custom || wallpaper) null else find(palettes, theme.palette) ?: run {
            errors += "$CONFIG_FILE: there's no theme called \"${theme.palette}\""
            find(palettes, LauncherConfig.DEFAULT_PALETTE)!!
        }
        theme.colors.forEach { (name, value) -> if (Argb.parse(value) == null) errors += "$CONFIG_FILE: $name: \"$value\" isn't a colour" }

        errors += Settings.problems(config).map { "$CONFIG_FILE: $it" }

        val systemFont = theme.font.equals(LauncherConfig.FONT_SYSTEM, ignoreCase = true)
        val themeFont = if (custom) null else font(palette?.font) ?: font(TerminalFonts.DEFAULT)
        val font = when {
            systemFont -> null
            theme.font.equals(LauncherConfig.FONT_THEME, ignoreCase = true) -> themeFont
            else -> font(theme.font) ?: themeFont.also { errors += "$CONFIG_FILE: there's no font called \"${theme.font}\"" }
        }
        return State(
            config, library,
            palette = if (wallpaper) LauncherConfig.WALLPAPER else palette?.name,
            colors = if (wallpaper) fromWallpaper(context, dark) else palette?.colors(dark),
            font, systemFont, errors,
        )
    }

    private fun <T> merge(bundled: List<T>, user: List<T>, name: (T) -> String): List<T> =
        (bundled.filter { b -> user.none { name(it).equals(name(b), ignoreCase = true) } } + user).sortedBy { name(it).lowercase() }

    private fun find(palettes: List<NamedPalette>, name: String): NamedPalette? {
        val wanted = simplify(name)
        return palettes.firstOrNull { it.name.equals(name.trim(), ignoreCase = true) } ?: palettes.firstOrNull { simplify(it.name) == wanted }
    }

    /** So "rose pine", "tokyo night" and "synthwave 84" work without the accent, dash and apostrophe. */
    internal fun simplify(name: String): String = java.text.Normalizer.normalize(name, java.text.Normalizer.Form.NFD)
        .filter { it.isLetterOrDigit() }.lowercase()

    /** Android's Material You colours. */
    private fun fromWallpaper(context: Context, dark: Boolean): TerminalColors {
        fun c(id: Int) = context.getColor(id)
        return if (dark) TerminalColors.of(
            background = c(android.R.color.system_neutral1_900), foreground = c(android.R.color.system_neutral1_100),
            surface = c(android.R.color.system_neutral1_800), muted = c(android.R.color.system_neutral2_300),
            outline = c(android.R.color.system_neutral2_700), primary = c(android.R.color.system_accent1_200),
            secondary = c(android.R.color.system_accent2_200), tertiary = c(android.R.color.system_accent3_200), error = Argb.opaque("F2B8B5"),
        ) else TerminalColors.of(
            background = c(android.R.color.system_neutral1_50), foreground = c(android.R.color.system_neutral1_900),
            surface = c(android.R.color.system_neutral2_100), muted = c(android.R.color.system_neutral2_600),
            outline = c(android.R.color.system_neutral2_300), primary = c(android.R.color.system_accent1_600),
            secondary = c(android.R.color.system_accent2_600), tertiary = c(android.R.color.system_accent3_600), error = Argb.opaque("B3261E"),
        )
    }

    // ------------------------------------------------------------ for the rest of the app

    /** False while the palette is "custom". */
    @JvmStatic val isActive: Boolean @JvmName("isActive") get() = state?.colors != null
    @JvmStatic val isDark: Boolean @JvmName("isDark") get() = state?.colors?.isDark ?: true

    /** For printed text, like [sessionColor]. */
    @JvmStatic fun errorColor(): Int = session?.error ?: currentErrorColor()
    fun currentErrorColor(): Int = state?.colors?.let { it.text(it.error) } ?: RED
    fun sessionAnsi(): List<Int> = session?.ansi ?: currentAnsi()
    private fun currentAnsi() = colors?.ansi ?: Ansi.XTERM

    /** Call when the launcher starts, once the settings are loaded and before anything reads a colour. */
    @JvmStatic
    fun startSession() {
        session = null
        session = lookColors().distinct()
    }

    private fun lookColors() = LookColors(
        OptionColors.printed.associateWith { XMLPrefsManager.getCurrentColor(it) },
        background = XMLPrefsManager.getCurrentColor(Theme.bg_color),
        foreground = XMLPrefsManager.getCurrentColor(Theme.output_color),
        error = currentErrorColor(),
        ansi = currentAnsi(),
    )

    /** The colour to print text in; null if it isn't one a theme decides, or the launcher isn't running. */
    @JvmStatic
    fun sessionColor(option: XMLPrefsSave): Int? = session?.let {
        when (option) {
            Theme.bg_color -> it.background
            Theme.output_color -> it.foreground
            else -> it.options[option]
        }
    }

    /** Turns a colour in printed text into the current theme's. Make a new one when the theme changes. */
    fun recolor(): (Int) -> Int {
        val swaps = session?.swapsTo(lookColors()).orEmpty()
        return { swaps[it] ?: it }
    }

    /** The current theme's value for a colour option, or null if it's the option's default. */
    @JvmStatic
    fun valueOf(option: XMLPrefsSave): String? {
        val s = state ?: return null
        if (!OptionColors.covers(option)) return null
        val own = (if (s.colors == null) s.config.theme.custom else s.config.theme.colors)[option.label()]?.let(Argb::parse)
        return (own ?: s.colors?.let { OptionColors.of(option, it) })?.let(Argb::hex)
    }

    /**
     * `config set input_color …`: keeps the colour on top of the palette. Setting the option's default (or nothing)
     * goes back to the palette's.
     */
    fun write(option: XMLPrefsSave, value: String): Boolean {
        val color = Settings.color(value)?.takeIf { value != option.defaultValue() }?.let(Argb::hex)
        fun change(all: Map<String, String>) = if (color == null) all - option.label() else all + (option.label() to color)
        return update { if (it.palette.equals(LauncherConfig.CUSTOM, ignoreCase = true)) it.copy(custom = change(it.custom)) else it.copy(colors = change(it.colors)) }
    }

    /** The theme's font, or null for the font settings that came before themes. */
    @JvmStatic
    fun typeface(context: Context): Typeface? {
        val s = state ?: return null
        return if (s.systemFont) Typeface.MONOSPACE else s.font?.typeface(context)
    }

    @JvmStatic val errors: List<String> @JvmName("errors") get() = state?.errors.orEmpty()

    // ------------------------------------------------------------ for the theme and font commands

    val config: LauncherConfig get() = state?.config ?: LauncherConfig()
    val theme: LauncherConfig.Theme get() = config.theme
    val paletteNames: List<String> get() = state?.library?.palettes.orEmpty().map { it.name } + LauncherConfig.WALLPAPER
    val fonts: List<FontOption> get() = state?.library?.fonts.orEmpty()
    val fontNames: List<String> get() = fonts.map { it.label }
    val currentFont: String? get() = state?.let { if (it.systemFont) LauncherConfig.FONT_SYSTEM else it.font?.label }
    val currentPalette: String get() = state?.palette ?: LauncherConfig.CUSTOM
    val colors: TerminalColors? get() = state?.colors

    /** What the theme called [palette] looks like; null for "custom". */
    fun colorsOf(context: Context, palette: String, dark: Boolean): TerminalColors? =
        if (palette == LauncherConfig.WALLPAPER) fromWallpaper(context, dark)
        else state?.library?.palettes?.firstOrNull { it.name == palette }?.colors(dark)

    /** A theme by name or by its number in `theme list`; null if there's none. */
    fun paletteNamed(text: String): String? = pick(text, paletteNames) ?: text.trim().lowercase().takeIf { it == LauncherConfig.CUSTOM }
    fun fontNamed(text: String): String? =
        text.trim().lowercase().takeIf { it == LauncherConfig.FONT_THEME || it == LauncherConfig.FONT_SYSTEM } ?: pick(text, fontNames)

    internal fun pick(text: String, names: List<String>): String? {
        text.trim().toIntOrNull()?.let { return names.getOrNull(it - 1) }
        return names.firstOrNull { it.equals(text.trim(), ignoreCase = true) }
            ?: simplify(text).takeIf { it.isNotEmpty() }?.let { wanted -> names.firstOrNull { simplify(it) == wanted } }
    }

    /** Switches palette, remembering the one before. Single-colour overrides were for the old palette, so they go. */
    @JvmStatic
    fun setPalette(name: String): Boolean = update { withPalette(it, name) }

    fun withPalette(theme: LauncherConfig.Theme, name: String): LauncherConfig.Theme =
        if (theme.palette.equals(name, ignoreCase = true)) theme else theme.copy(palette = name, previous = theme.palette, colors = emptyMap())

    /** Saves a change to the theme and shows it. Changes the saved theme, not what's being previewed. */
    fun update(change: (LauncherConfig.Theme) -> LauncherConfig.Theme): Boolean = updateConfig { it.copy(theme = change(it.theme)) }

    /** Saves a change to config.json and shows it. */
    fun updateConfig(change: (LauncherConfig) -> LauncherConfig): Boolean = showing {
        val dir = folder ?: return@showing false
        val context = context ?: return@showing false
        val old = saved ?: state ?: return@showing false
        val config = change(old.config)
        if (!ConfigStore(File(dir, CONFIG_FILE)).save(config, keepBroken = true)) return@showing false
        saved = null
        state = resolve(context, old.library, config)
        true
    }

    /** Shows a change to the saved theme without saving it, until [cancelPreview] or [update]. */
    fun preview(context: Context, change: (LauncherConfig.Theme) -> LauncherConfig.Theme) = showing {
        val old = saved ?: state ?: return@showing
        saved = old
        state = resolve(context, old.library, old.config.copy(theme = change(old.config.theme)))
    }

    @JvmStatic
    fun cancelPreview() {
        showing { saved?.let { state = it }; saved = null }
        recheck?.run() // edits to the files had to wait
    }

    /** The phone switched between dark and light, which "mode": "system" follows. */
    @JvmStatic
    fun phoneModeChanged(context: Context) = showing {
        this.context = context.applicationContext ?: context
        fun again(s: State) = resolve(context, s.library, s.config)
        saved = saved?.let(::again)
        state = state?.let(::again)
    }

    // ------------------------------------------------------------ showing changes

    private val main by lazy { Handler(Looper.getMainLooper()) }
    @Volatile private var onLookChanged: Runnable? = null
    private var recheck: Runnable? = null

    /** Runs [change], then tells the screen if things look different now. */
    private fun <T> showing(change: () -> T): T {
        val (result, changed) = synchronized(this) {
            val before = state?.look
            val result = change()
            result to (before != state?.look)
        }
        if (changed) onLookChanged?.let { if (Looper.myLooper() == Looper.getMainLooper()) it.run() else main.post(it) }
        return result
    }

    /** Sets wallpapers in the current palette's colours. Blocks; null if it worked, else why not. */
    fun applyWallpaper(context: Context, home: Boolean, lock: Boolean): String? {
        val s = state ?: return "no theme"
        val colors = s.colors ?: return "pick a theme first"
        if (s.palette == LauncherConfig.WALLPAPER) return "this theme takes its colours from the wallpaper"
        return Wallpapers.apply(context, s.palette ?: "", colors, home, lock).exceptionOrNull()?.let { it.message ?: it.toString() }
    }

    // ------------------------------------------------------------ live reload

    /**
     * Calls [onChange] on the main thread when things look different: after a command, for a preview, or because of an
     * edit to config.json, palettes/ or fonts/. Calls [onError] when a file can't be used. Close the result to stop.
     */
    @JvmStatic
    fun watch(context: Context, onChange: Runnable, onError: (String) -> Unit): AutoCloseable {
        val dir = folder ?: return AutoCloseable { }
        var waiting = false
        val check = Runnable {
            if (saved != null) { waiting = true; return@Runnable }
            waiting = false
            val before = errors
            showing { load(this.context ?: context, dir) }
            errors.filter { it !in before }.forEach(onError)
        }
        val afterPreview = Runnable { if (waiting) check.run() }
        onLookChanged = onChange
        recheck = afterPreview
        // Editors and adb write in bursts; settle first.
        val changed = { main.removeCallbacks(check); main.postDelayed(check, 200L); Unit }
        val observers = listOf(
            observer(dir) { if (it == CONFIG_FILE) changed() },
            observer(File(dir, PALETTES_DIR)) { if (PaletteImport.accepts(it)) changed() },
            observer(File(dir, FONTS_DIR)) { if (TerminalFonts.accepts(it)) changed() },
        )
        observers.forEach { it.startWatching() }
        return AutoCloseable {
            observers.forEach { it.stopWatching() }
            main.removeCallbacks(check)
            if (onLookChanged === onChange) onLookChanged = null
            if (recheck === afterPreview) recheck = null
        }
    }

    private fun observer(dir: File, onFile: (String) -> Unit): FileObserver {
        val mask = FileObserver.CLOSE_WRITE or FileObserver.MOVED_TO or FileObserver.MOVED_FROM or FileObserver.DELETE
        return object : FileObserver(dir, mask) {
            override fun onEvent(event: Int, path: String?) { path?.let(onFile) }
        }
    }
}
