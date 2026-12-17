-keep public class ohi.andre.consolelauncher.commands.main.raw.* { *; }
-keep public abstract class ohi.andre.consolelauncher.commands.main.generals.* { public *; }
-keep public class ohi.andre.consolelauncher.commands.editor.raw.* { public *; }
-keep public class ohi.andre.consolelauncher.managers.notifications.NotificationService { void <init>(); }
-keep public class ohi.andre.consolelauncher.managers.notifications.KeeperService { void <init>(); }
-keep public class ohi.andre.consolelauncher.managers.options.** { void <init>(); }
-keep class ohi.andre.consolelauncher.utils.libsuperuser.** { void <init>(); }
-keep public class it.andreuzzi.comparestring2.** { void <init>(); }

# Keep LaunchInfo and all its subclasses (including inner classes)
-keep class ohi.andre.consolelauncher.managers.LaunchInfo { *; }
-keep class ohi.andre.consolelauncher.managers.AppsManager { *; }
-keep class ohi.andre.consolelauncher.managers.AppsManager$** { *; }

# Keep ALL command execution classes - NO obfuscation allowed
-keep class ohi.andre.consolelauncher.commands.** { *; }
-keep class ohi.andre.consolelauncher.commands.main.MainPack { *; }
-keep class ohi.andre.consolelauncher.commands.ExecutePack { *; }
-keep class ohi.andre.consolelauncher.commands.CommandUtils { *; }
-keep class ohi.andre.consolelauncher.commands.CommandUtils$** { *; }

-dontwarn ohi.andre.consolelauncher.commands.main.raw.**

-dontwarn javax.annotation.**
-dontwarn javax.inject.**
-dontwarn sun.misc.Unsafe

-dontwarn okhttp3.**
-dontwarn okio.**
-keepnames class okhttp3.internal.publicsuffix.PublicSuffixDatabase { void <init>(); }

-dontwarn org.htmlcleaner.**
-dontwarn com.jayway.jsonpath.**
-dontwarn org.slf4j.**

-dontwarn org.jdom2.**