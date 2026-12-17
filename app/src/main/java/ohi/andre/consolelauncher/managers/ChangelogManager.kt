package ohi.andre.consolelauncher.managers

import android.content.Context
import androidx.core.content.edit
import ohi.andre.consolelauncher.BuildConfig
import ohi.andre.consolelauncher.R
import ohi.andre.consolelauncher.utils.Utils

/** What's new, from assets/changelog.txt. */
object ChangelogManager {

    @JvmStatic
    fun text(context: Context): String =
        "termwerk ${BuildConfig.VERSION_NAME}\n" + context.assets.open("changelog.txt").bufferedReader().use { it.readText() }.trim()

    /** One line the first time an update starts; nothing after a fresh install. */
    @JvmStatic
    fun tellOnce(context: Context) {
        val preferences = context.getSharedPreferences("changelogPrefs", Context.MODE_PRIVATE)
        val text = text(context).hashCode()
        if (preferences.getInt("told", 0) == text) return
        preferences.edit { putInt("told", text) }

        val info = context.packageManager.getPackageInfo(context.packageName, 0)
        if (info.firstInstallTime != info.lastUpdateTime) Utils.sendOutput(context, R.string.changelog_updated)
    }
}
