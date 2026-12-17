package ohi.andre.consolelauncher.terminal

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.sp
import ohi.andre.consolelauncher.managers.AppsManager
import ohi.andre.consolelauncher.managers.LaunchInfo
import ohi.andre.consolelauncher.managers.suggestions.SuggestionsManager.Suggestion
import ohi.andre.consolelauncher.managers.xml.XMLPrefsManager
import ohi.andre.consolelauncher.managers.xml.options.Behavior
import ohi.andre.consolelauncher.managers.xml.options.Suggestions
import ohi.andre.consolelauncher.managers.xml.options.Theme
import ohi.andre.consolelauncher.managers.xml.options.Toolbar
import ohi.andre.consolelauncher.managers.xml.options.Ui
import ohi.andre.consolelauncher.managers.xml.classes.XMLPrefsSave
import ohi.andre.consolelauncher.theming.Argb
import ohi.andre.consolelauncher.theming.TerminalColors
import ohi.andre.consolelauncher.theming.ThemeEngine
import ohi.andre.consolelauncher.utils.Utils

/** The settings the terminal screen draws with, read once. Changing the theme or one of [options] makes a new one. */
class TerminalStyle(context: Context, private val groups: List<AppsManager.Group>) {
    private fun color(option: XMLPrefsSave) = XMLPrefsManager.getCurrentColor(option)
    private val palette: TerminalColors? = ThemeEngine.colors

    private val backgroundInt = color(Theme.bg_color)
    private val foregroundInt = color(Theme.output_color)
    private val surfaceInt = palette?.surface ?: Argb.mix(backgroundInt, foregroundInt, 0.12f)

    private val seeThrough = XMLPrefsManager.getBoolean(Ui.system_wallpaper)

    val background = Color(backgroundInt)
    val foreground = Color(foregroundInt)
    val surface = Color(surfaceInt).copy(alpha = if (seeThrough) 0.7f else 1f)
    val outline = Color(palette?.outline ?: Argb.mix(backgroundInt, foregroundInt, 0.25f))
    val selection = Color(palette?.selection ?: Argb.mix(backgroundInt, foregroundInt, 0.3f))
    val input = Color(color(Theme.input_color))
    val muted = Color(color(Theme.session_info_color))
    val cursor = Color(color(Theme.cursor_color))
    private val cursorStyle = XMLPrefsManager.get(Ui.cursor_style)
    val thinCursor = cursorStyle.startsWith("thin")
    val blinkingCursor = !cursorStyle.endsWith("still")
    val error = Color(ThemeEngine.currentErrorColor())
    val session = Color(color(Theme.device_color))
    val keys = Color(color(Theme.toolbar_color))
    val enter = Color(color(Theme.enter_color))

    /** For the colours in printed text, which may be from the theme before. */
    val recolor: (Int) -> Int = ThemeEngine.recolor()

    /** Text on a filled block of [color]: whichever of the terminal's own two colours stands out more. */
    fun on(color: Color): Color {
        val c = color.toArgbInt()
        return if (Argb.contrast(c, backgroundInt) >= Argb.contrast(c, foregroundInt)) background else foreground
    }

    private val font = FontFamily(Utils.getTypeface(context))
    val text = TextStyle(color = foreground, fontFamily = font, fontSize = XMLPrefsManager.getInt(Ui.input_output_size).sp)
    val suggestion = text.copy(fontSize = XMLPrefsManager.getInt(Suggestions.suggestions_size).sp)
    val statusText = text.copy(fontSize = XMLPrefsManager.getInt(Ui.device_size).sp)

    val promptAtBottom = XMLPrefsManager.getBoolean(Ui.input_bottom)
    val showEnter = XMLPrefsManager.getBoolean(Ui.show_enter_button)
    val showKeys = XMLPrefsManager.getBoolean(Toolbar.show_toolbar)
    val hideKeysWithoutInput = XMLPrefsManager.getBoolean(Toolbar.hide_toolbar_no_input)
    val showSuggestions = XMLPrefsManager.getBoolean(Suggestions.show_suggestions)
    val notesMaxLines = XMLPrefsManager.getInt(Ui.notes_max_lines)
    val autoShowKeyboard = XMLPrefsManager.getBoolean(Behavior.auto_show_keyboard)
    val autoScroll = XMLPrefsManager.getBoolean(Behavior.auto_scroll)
    val longPressMs = XMLPrefsManager.getInt(Behavior.long_click_duration).toLong()

    private val plainSuggestions = XMLPrefsManager.getBoolean(Suggestions.transparent_suggestions)

    /** Text colour and background of a suggestion; no background if it's the same for all of them anyway. */
    fun colors(s: Suggestion): Pair<Color, Color?> {
        val group = s.`object` as? AppsManager.Group ?: (s.`object` as? LaunchInfo)?.let { app -> groups.firstOrNull { it.contains(app) } }
        val (textOption, backOption) = when (s.type) {
            Suggestion.TYPE_APP, Suggestion.TYPE_APPGP -> Suggestions.apps_text_color to Suggestions.apps_bg_color
            Suggestion.TYPE_ALIAS -> Suggestions.alias_text_color to Suggestions.alias_bg_color
            Suggestion.TYPE_COMMAND -> Suggestions.cmd_text_color to Suggestions.cmd_bg_color
            Suggestion.TYPE_CONTACT -> Suggestions.contact_text_color to Suggestions.contact_bg_color
            Suggestion.TYPE_FILE, Suggestion.TYPE_CONFIGFILE -> Suggestions.file_text_color to Suggestions.file_bg_color
            Suggestion.TYPE_SONG -> Suggestions.song_text_color to Suggestions.song_bg_color
            else -> Suggestions.default_text_color to Suggestions.default_bg_color
        }
        val back = group?.getBgColor()?.takeIf { it != 0 } ?: color(backOption)
        val front = group?.getForeColor()?.takeIf { it != 0 } ?: color(textOption).takeIf { it != UNSET } ?: color(Suggestions.default_text_color)
        return Color(front) to Color(back).takeUnless { plainSuggestions || back == palette?.surface }
    }

    companion object {
        /** The settings read here, which show as soon as they're changed. */
        val options: Set<XMLPrefsSave> = setOf(
            Ui.cursor_style, Ui.input_output_size, Ui.input_bottom, Ui.show_enter_button, Ui.notes_max_lines, Ui.system_font,
            Toolbar.show_toolbar, Toolbar.hide_toolbar_no_input, Suggestions.suggestions_size, Suggestions.transparent_suggestions,
            Behavior.auto_show_keyboard, Behavior.auto_scroll, Behavior.long_click_duration,
        )

        private const val UNSET = Int.MAX_VALUE
        private fun Color.toArgbInt() = android.graphics.Color.argb(alpha, red, green, blue)
    }
}
