package ohi.andre.consolelauncher.managers

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar
import java.util.Locale

class NextAlarmTest {
    private fun at(day: Int, hour: Int, minute: Int) = Calendar.getInstance().apply { clear(); set(2026, Calendar.DECEMBER, day, hour, minute) }.timeInMillis
    private val now = at(17, 22, 0) // a Thursday

    @Test
    fun `tomorrow morning is just the time`() {
        assertEquals("alarm 06:30", NextAlarm.text(at(18, 6, 30), now, true, Locale.UK))
        assertEquals("alarm 6:30 am", NextAlarm.text(at(18, 6, 30), now, false, Locale.UK).lowercase())
    }

    @Test
    fun `later this week has the day`() {
        assertEquals("alarm Mon 06:30", NextAlarm.text(at(21, 6, 30), now, true, Locale.UK))
    }

    @Test
    fun `nothing when there's none or it's far away`() {
        assertEquals("", NextAlarm.text(null, now, true, Locale.UK))
        assertEquals("", NextAlarm.text(at(25, 6, 30), now, true, Locale.UK))
        assertEquals("", NextAlarm.text(at(17, 21, 0), now, true, Locale.UK))
    }
}
