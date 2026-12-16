package ohi.andre.consolelauncher.theming

import ohi.andre.consolelauncher.managers.xml.classes.XMLPrefsSave
import ohi.andre.consolelauncher.managers.xml.options.Suggestions
import ohi.andre.consolelauncher.managers.xml.options.Theme

/**
 * Which palette colour each colour option gets.
 */
object OptionColors {
    fun covers(option: XMLPrefsSave): Boolean = option in table

    fun of(option: XMLPrefsSave, c: TerminalColors): Int? = table[option]?.invoke(c)

    /** The ones that get into printed text; the rest the screen looks up as it draws. */
    val printed: List<XMLPrefsSave> get() = table.keys.filter { it is Theme && it != Theme.bg_color && it != Theme.output_color }

    private fun text(pick: TerminalColors.() -> Int): (TerminalColors) -> Int = { it.text(it.pick()) }
    private fun chip(pick: TerminalColors.() -> Int): (TerminalColors) -> Int = { it.text(it.pick(), on = it.surface) }
    private fun plain(pick: TerminalColors.() -> Int): (TerminalColors) -> Int = { it.pick() }

    private val table: Map<XMLPrefsSave, (TerminalColors) -> Int> = mapOf(
        Theme.bg_color to plain { background },
        Theme.overlay_color to plain { Argb.withAlpha(background, 0.8f) },
        Theme.statusbar_color to plain { background },
        Theme.navigationbar_color to plain { background },

        Theme.input_color to text { primary },
        Theme.output_color to plain { foreground },
        Theme.cursor_color to plain { cursor },
        Theme.enter_color to text { primary },
        Theme.toolbar_color to text { muted },
        Theme.session_info_color to text { muted },
        Theme.restart_message_color to text { muted },
        Theme.hint_color to text { green },
        Theme.alias_content_color to text { cyan },
        Theme.link_color to text { blue },
        Theme.mark_color to plain { selection },
        Theme.app_installed_color to text { green },
        Theme.app_uninstalled_color to text { red },

        Theme.device_color to text { primary },
        Theme.time_color to text { blue },
        Theme.battery_color_high to text { green },
        Theme.battery_color_medium to text { yellow },
        Theme.battery_color_low to text { red },
        Theme.storage_color to text { magenta },
        Theme.ram_color to text { red },
        Theme.network_info_color to text { cyan },
        Theme.weather_color to text { cyan },
        Theme.unlock_counter_color to text { yellow },
        Theme.notes_color to text { green },
        Theme.notes_locked_color to text { magenta },

        Suggestions.default_bg_color to plain { surface },
        Suggestions.apps_bg_color to plain { surface },
        Suggestions.alias_bg_color to plain { surface },
        Suggestions.cmd_bg_color to plain { surface },
        Suggestions.song_bg_color to plain { surface },
        Suggestions.contact_bg_color to plain { surface },
        Suggestions.file_bg_color to plain { surface },
        Suggestions.default_text_color to chip { foreground },
        Suggestions.apps_text_color to chip { foreground },
        Suggestions.alias_text_color to chip { yellow },
        Suggestions.cmd_text_color to chip { green },
        Suggestions.song_text_color to chip { magenta },
        Suggestions.contact_text_color to chip { cyan },
        Suggestions.file_text_color to chip { blue },
    )
}
