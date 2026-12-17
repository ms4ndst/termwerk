package ohi.andre.consolelauncher.managers

import android.telephony.TelephonyDisplayInfo
import android.telephony.TelephonyManager
import org.junit.Assert.assertEquals
import org.junit.Test

class MobileNetworkTest {
    private val none = TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_NONE

    @Test
    fun `5G on top of 4G is 5G`() {
        assertEquals("5G", MobileNetwork.generation(TelephonyManager.NETWORK_TYPE_LTE, TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_NR_NSA))
        assertEquals("4G", MobileNetwork.generation(TelephonyManager.NETWORK_TYPE_LTE, TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_LTE_CA))
    }

    @Test
    fun `knows the others, and says nothing when Android doesn't know`() {
        assertEquals("5G", MobileNetwork.generation(TelephonyManager.NETWORK_TYPE_NR, none))
        assertEquals("3G", MobileNetwork.generation(TelephonyManager.NETWORK_TYPE_HSPAP, none))
        assertEquals("2G", MobileNetwork.generation(TelephonyManager.NETWORK_TYPE_EDGE, none))
        assertEquals("", MobileNetwork.generation(TelephonyManager.NETWORK_TYPE_UNKNOWN, none))
    }
}
