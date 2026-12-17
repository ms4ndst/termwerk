package ohi.andre.consolelauncher.commands.main.raw

import android.content.Context
import android.content.pm.LauncherApps
import android.content.pm.ShortcutInfo
import android.os.Process
import ohi.andre.consolelauncher.R
import ohi.andre.consolelauncher.commands.CommandAbstraction
import ohi.andre.consolelauncher.commands.ExecutePack
import ohi.andre.consolelauncher.commands.main.MainPack
import ohi.andre.consolelauncher.commands.main.Param
import ohi.andre.consolelauncher.commands.main.specific.ParamCommand

/** The shortcuts apps offer, the ones other launchers show when you hold an icon. Android only gives them to the home app. */
class shortcut : ParamCommand() {

    private enum class P(private vararg val types: Int) : Param {
        ls(CommandAbstraction.VISIBLE_PACKAGE) {
            override fun exec(pack: ExecutePack): String {
                val launcher = launcher(pack) ?: return pack.context.getString(R.string.shortcut_not_home)
                val found = find(launcher, pack.launchInfo?.componentName?.packageName)
                return if (found.isEmpty()) pack.context.getString(R.string.shortcut_none) else show(found)
            }

            override fun onNotArgEnough(pack: ExecutePack, n: Int): String {
                val launcher = launcher(pack) ?: return pack.context.getString(R.string.shortcut_not_home)
                val all = find(launcher, null).groupBy { it.`package` }
                val shown = (pack as MainPack).appsManager.shownApps().distinctBy { it.componentName.packageName }
                    .mapNotNull { app -> all[app.componentName.packageName]?.let { "${app.publicLabel}\n${show(it)}" } }
                return if (shown.isEmpty()) pack.context.getString(R.string.shortcut_none) else shown.joinToString("\n")
            }
        },
        use(CommandAbstraction.NO_SPACE_STRING, CommandAbstraction.VISIBLE_PACKAGE) {
            override fun exec(pack: ExecutePack): String? {
                val which = pack.string.orEmpty()
                val launcher = launcher(pack) ?: return pack.context.getString(R.string.shortcut_not_home)
                val found = find(launcher, pack.launchInfo?.componentName?.packageName)
                val one = found.find { it.id == which } ?: which.toIntOrNull()?.let { found.getOrNull(it) }
                return start(pack, launcher, one)
            }

            // without an app only an id will do
            override fun onNotArgEnough(pack: ExecutePack, n: Int): String? {
                if (n < 2) return pack.context.getString(R.string.help_shortcut)
                pack.get()
                val id = pack.string
                val launcher = launcher(pack) ?: return pack.context.getString(R.string.shortcut_not_home)
                return start(pack, launcher, find(launcher, null).find { it.id == id })
            }
        };

        override fun args() = types
        override fun label() = "-$name"
        override fun onNotArgEnough(pack: ExecutePack, n: Int): String? = pack.context.getString(R.string.help_shortcut)
        override fun onArgNotFound(pack: ExecutePack, index: Int): String? = pack.context.getString(R.string.output_appnotfound)

        protected fun launcher(pack: ExecutePack) =
            (pack.context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as LauncherApps).takeIf { it.hasShortcutHostPermission() }

        /** Every app's if [app] is null. */
        protected fun find(launcher: LauncherApps, app: String?): List<ShortcutInfo> {
            val query = LauncherApps.ShortcutQuery()
                .setPackage(app)
                .setQueryFlags(
                    LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST or LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                        LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED
                )
            return launcher.getShortcuts(query, Process.myUserHandle()).orEmpty().filter { it.isEnabled }
        }

        protected fun show(shortcuts: List<ShortcutInfo>) =
            shortcuts.withIndex().joinToString("\n") { (index, it) -> "  $index ${it.shortLabel ?: it.longLabel ?: ""} (ID: ${it.id})" }

        protected fun start(pack: ExecutePack, launcher: LauncherApps, which: ShortcutInfo?): String? {
            if (which == null) return pack.context.getString(R.string.app_shortcut_not_found)
            launcher.startShortcut(which, null, null)
            return null
        }
    }

    override fun paramForString(pack: MainPack?, param: String): Param? = P.entries.find { param.lowercase().endsWith(it.label()) }
    override fun params() = P.entries.map { it.label() }.toTypedArray()
    override fun doThings(pack: ExecutePack?): String? = null
    override fun priority() = 3
    override fun helpRes() = R.string.help_shortcut
}
