package ohi.andre.consolelauncher.managers

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.CancellationSignal
import android.os.OperationCanceledException
import ohi.andre.consolelauncher.LauncherActivity
import ohi.andre.consolelauncher.R
import java.lang.ref.WeakReference
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

/** Finds out where the phone is, when something needs to know. */
object Whereabouts {
    fun interface Found {
        /** Called once, not on the main thread. Without a [place], [problem] is the text that says why. */
        fun on(place: Position?, problem: Int)
    }

    private val PERMISSIONS = arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION)
    private val executor = Executors.newCachedThreadPool { Thread(it, "whereabouts").apply { isDaemon = true } }

    /** Those waiting for an answer to the permission request, and where it's shown. */
    private val waiting = mutableListOf<Pair<Context, Found>>()
    private var asking = WeakReference<Activity>(null)

    private fun allowed(context: Context) = PERMISSIONS.any { context.checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED }

    /** Asks for the permission first, if needed. */
    @JvmStatic
    fun find(activity: Activity, found: Found) {
        if (allowed(activity)) return locate(activity.applicationContext, found)
        val ask = synchronized(waiting) {
            val first = waiting.isEmpty() || asking.get() !== activity
            waiting += activity.applicationContext to found
            asking = WeakReference(activity)
            first
        }
        if (ask) activity.runOnUiThread { activity.requestPermissions(PERMISSIONS, LauncherActivity.LOCATION_REQUEST_PERMISSION) }
    }

    /** The permission request was answered. */
    @JvmStatic
    fun answered() {
        val all = synchronized(waiting) { waiting.toList().also { waiting.clear() } }
        executor.execute {
            all.forEach { (context, found) -> if (allowed(context)) locate(context, found) else found.on(null, R.string.location_not_allowed) }
        }
    }

    @SuppressLint("MissingPermission") // find() and answered() checked
    private fun locate(context: Context, found: Found) {
        val manager = context.getSystemService(LocationManager::class.java)
        val providers = listOf(LocationManager.FUSED_PROVIDER, LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER)
            .filter { manager.hasProvider(it) && manager.isProviderEnabled(it) }
        if (!manager.isLocationEnabled || providers.isEmpty()) return executor.execute { found.on(null, R.string.location_off) }

        // The first one that knows wins. They give up by themselves after half a minute.
        val done = AtomicBoolean()
        val left = AtomicInteger(providers.size)
        val cancel = CancellationSignal()
        fun answer(location: Location?) {
            val last = left.decrementAndGet() == 0
            val best = location ?: if (last) providers.mapNotNull(manager::getLastKnownLocation).maxByOrNull { it.time } else null
            if (best == null && !last || !done.compareAndSet(false, true)) return
            cancel.cancel()
            if (best == null) found.on(null, R.string.location_error) else found.on(Position(best.latitude, best.longitude), 0)
        }
        try {
            for (provider in providers) manager.getCurrentLocation(provider, cancel, executor, ::answer)
        } catch (_: OperationCanceledException) {
            // one of them knew before the others were asked
        }
    }
}
