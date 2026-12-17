package ohi.andre.consolelauncher.managers

import android.content.Context
import android.telephony.SubscriptionManager
import android.telephony.TelephonyCallback
import android.telephony.TelephonyDisplayInfo
import android.telephony.TelephonyManager

/** Who the phone gets its mobile data from, and how fast it is. Needs no permission, unlike asking TelephonyManager for the type. */
class MobileNetwork(private val context: Context, private val onChange: Runnable) {
    private var listeningTo: TelephonyManager? = null
    private var subscription = SubscriptionManager.INVALID_SUBSCRIPTION_ID

    /** "4G", or empty if Android hasn't said. */
    var generation = ""
        private set

    /** "Telia", or empty without a network. */
    val operator: String get() = listeningTo?.networkOperatorName.orEmpty().trim()

    private val callback = object : TelephonyCallback(), TelephonyCallback.DisplayInfoListener {
        override fun onDisplayInfoChanged(info: TelephonyDisplayInfo) {
            val now = generation(info.networkType, info.overrideNetworkType)
            if (now == generation) return
            generation = now
            onChange.run()
        }
    }

    /** Listens to the SIM that has the data now; on phones with two that can change. */
    fun refresh() {
        val current = SubscriptionManager.getActiveDataSubscriptionId()
        if (listeningTo != null && current == subscription) return
        stop()
        subscription = current
        val manager = context.getSystemService(TelephonyManager::class.java) ?: return
        listeningTo = if (current == SubscriptionManager.INVALID_SUBSCRIPTION_ID) manager else manager.createForSubscriptionId(current)
        // Tablets have no mobile network to listen to, and then it's just not shown.
        runCatching { listeningTo?.registerTelephonyCallback(context.mainExecutor, callback) }
    }

    fun stop() {
        runCatching { listeningTo?.unregisterTelephonyCallback(callback) }
        listeningTo = null
        generation = ""
    }

    companion object {
        /** Most 5G is an addition to a 4G network: the type is 4G then, and [override] says it's shown as 5G. */
        internal fun generation(type: Int, override: Int): String = when (override) {
            TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_NR_NSA, TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_NR_ADVANCED, NR_NSA_MMWAVE -> "5G"
            else -> when (type) {
                TelephonyManager.NETWORK_TYPE_NR -> "5G"
                TelephonyManager.NETWORK_TYPE_LTE -> "4G"
                TelephonyManager.NETWORK_TYPE_UMTS, TelephonyManager.NETWORK_TYPE_HSDPA, TelephonyManager.NETWORK_TYPE_HSUPA,
                TelephonyManager.NETWORK_TYPE_HSPA, TelephonyManager.NETWORK_TYPE_HSPAP, TelephonyManager.NETWORK_TYPE_TD_SCDMA -> "3G"
                TelephonyManager.NETWORK_TYPE_GPRS, TelephonyManager.NETWORK_TYPE_EDGE, TelephonyManager.NETWORK_TYPE_GSM -> "2G"
                else -> ""
            }
        }

        /** OVERRIDE_NETWORK_TYPE_NR_NSA_MMWAVE, which is deprecated but may still be sent. */
        private const val NR_NSA_MMWAVE = 4
    }
}
