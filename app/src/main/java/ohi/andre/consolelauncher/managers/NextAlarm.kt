package ohi.andre.consolelauncher.managers

import java.text.SimpleDateFormat
import java.util.Locale

/** How the next alarm is shown in the status line. */
object NextAlarm {
    private const val DAY = 24 * 60 * 60 * 1000L

    /** "alarm 06:30" within a day, "alarm Fri 06:30" within a week, and empty if there's none or it's further away. */
    @JvmStatic
    @JvmOverloads
    fun text(at: Long?, now: Long, twentyFour: Boolean, locale: Locale = Locale.getDefault()): String {
        if (at == null || at < now || at - now >= 7 * DAY) return ""
        val clock = if (twentyFour) "HH:mm" else "h:mm a"
        return "alarm " + SimpleDateFormat(if (at - now < DAY) clock else "EEE $clock", locale).format(at)
    }
}
