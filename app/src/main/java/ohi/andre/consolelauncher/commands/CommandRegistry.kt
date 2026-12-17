package ohi.andre.consolelauncher.commands

/**
 * Every command the app knows, by name: the class name is what people type. Adding a command means
 * adding its class here; `CommandRegistryTest` fails if one is forgotten.
 *
 * This replaces scanning the installed APK for classes with DexFile, which Android has deprecated.
 */
object CommandRegistry {

    /** The launcher's own commands. */
    @JvmStatic
    fun main(): List<CommandAbstraction> = listOf(
        ohi.andre.consolelauncher.commands.main.raw.alias(),
        ohi.andre.consolelauncher.commands.main.raw.apps(),
        ohi.andre.consolelauncher.commands.main.raw.beep(),
        ohi.andre.consolelauncher.commands.main.raw.bluetooth(),
        ohi.andre.consolelauncher.commands.main.raw.brightness(),
        ohi.andre.consolelauncher.commands.main.raw.calc(),
        ohi.andre.consolelauncher.commands.main.raw.call(),
        ohi.andre.consolelauncher.commands.main.raw.changelog(),
        ohi.andre.consolelauncher.commands.main.raw.clear(),
        ohi.andre.consolelauncher.commands.main.raw.cntcts(),
        ohi.andre.consolelauncher.commands.main.raw.config(),
        ohi.andre.consolelauncher.commands.main.raw.ctrlc(),
        ohi.andre.consolelauncher.commands.main.raw.devutils(),
        ohi.andre.consolelauncher.commands.main.raw.donate(),
        ohi.andre.consolelauncher.commands.main.raw.edit(),
        ohi.andre.consolelauncher.commands.main.raw.exit(),
        ohi.andre.consolelauncher.commands.main.raw.fastfetch(),
        ohi.andre.consolelauncher.commands.main.raw.flash(),
        ohi.andre.consolelauncher.commands.main.raw.font(),
        ohi.andre.consolelauncher.commands.main.raw.help(),
        ohi.andre.consolelauncher.commands.main.raw.htmlextract(),
        ohi.andre.consolelauncher.commands.main.raw.location(),
        ohi.andre.consolelauncher.commands.main.raw.music(),
        ohi.andre.consolelauncher.commands.main.raw.notes(),
        ohi.andre.consolelauncher.commands.main.raw.notifications(),
        ohi.andre.consolelauncher.commands.main.raw.open(),
        ohi.andre.consolelauncher.commands.main.raw.refresh(),
        ohi.andre.consolelauncher.commands.main.raw.regex(),
        ohi.andre.consolelauncher.commands.main.raw.reply(),
        ohi.andre.consolelauncher.commands.main.raw.restart(),
        ohi.andre.consolelauncher.commands.main.raw.rss(),
        ohi.andre.consolelauncher.commands.main.raw.search(),
        ohi.andre.consolelauncher.commands.main.raw.share(),
        ohi.andre.consolelauncher.commands.main.raw.shellcommands(),
        ohi.andre.consolelauncher.commands.main.raw.shortcut(),
        ohi.andre.consolelauncher.commands.main.raw.status(),
        ohi.andre.consolelauncher.commands.main.raw.termwerk(),
        ohi.andre.consolelauncher.commands.main.raw.theme(),
        ohi.andre.consolelauncher.commands.main.raw.time(),
        ohi.andre.consolelauncher.commands.main.raw.tutorial(),
        ohi.andre.consolelauncher.commands.main.raw.uninstall(),
        ohi.andre.consolelauncher.commands.main.raw.vibrate(),
        ohi.andre.consolelauncher.commands.main.raw.volume(),
        ohi.andre.consolelauncher.commands.main.raw.weather(),
        ohi.andre.consolelauncher.commands.main.raw.wifi(),
    )

    /** The text editor's commands. */
    @JvmStatic
    fun editor(): List<CommandAbstraction> = listOf(
        ohi.andre.consolelauncher.commands.editor.raw.exit(),
        ohi.andre.consolelauncher.commands.editor.raw.help(),
        ohi.andre.consolelauncher.commands.editor.raw.save(),
    )
}
