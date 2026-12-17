package ohi.andre.consolelauncher.commands.main.raw;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.net.Uri;

import java.io.File;

import ohi.andre.consolelauncher.R;
import ohi.andre.consolelauncher.commands.CommandAbstraction;
import ohi.andre.consolelauncher.commands.ExecutePack;
import ohi.andre.consolelauncher.commands.main.MainPack;
import ohi.andre.consolelauncher.commands.main.specific.ParamCommand;
import ohi.andre.consolelauncher.managers.AppsManager;
import ohi.andre.consolelauncher.managers.LaunchInfo;
import ohi.andre.consolelauncher.managers.AppUtils;
import ohi.andre.consolelauncher.managers.xml.options.Apps;
import ohi.andre.consolelauncher.utils.Links;
import ohi.andre.consolelauncher.utils.Utils;

public class apps extends ParamCommand {

    private enum Param implements ohi.andre.consolelauncher.commands.main.Param {

        ls {
            @Override
            public int[] args() {
                return new int[] {CommandAbstraction.PLAIN_TEXT};
            }

            @Override
            public String exec(ExecutePack pack) {
                return ((MainPack) pack).appsManager.printApps(AppsManager.SHOWN_APPS, pack.getString());
            }

            @Override
            public String onNotArgEnough(ExecutePack pack, int n) {
                return ((MainPack) pack).appsManager.printApps(AppsManager.SHOWN_APPS);
            }
        },
        lsh {
            @Override
            public int[] args() {
                return new int[] {CommandAbstraction.PLAIN_TEXT};
            }

            @Override
            public String exec(ExecutePack pack) {
                return ((MainPack) pack).appsManager.printApps(AppsManager.HIDDEN_APPS, pack.getString());
            }

            @Override
            public String onNotArgEnough(ExecutePack pack, int n) {
                return ((MainPack) pack).appsManager.printApps(AppsManager.HIDDEN_APPS);
            }
        },
        show {
            @Override
            public int[] args() {
                return new int[] {CommandAbstraction.HIDDEN_PACKAGE};
            }

            @Override
            public String exec(ExecutePack pack) {
                LaunchInfo i = pack.getLaunchInfo();
                if (i == null) return pack.context.getString(R.string.output_appnotfound);
                ((MainPack) pack).appsManager.showActivity(i);
                return null;
            }
        },
        hide {
            @Override
            public int[] args() {
                return new int[] {CommandAbstraction.VISIBLE_PACKAGE};
            }

            @Override
            public String exec(ExecutePack pack) {
                LaunchInfo i = pack.getLaunchInfo();
                if (i == null) return pack.context.getString(R.string.output_appnotfound);
                ((MainPack) pack).appsManager.hideActivity(i);
                return null;
            }
        },
        l {
            @Override
            public int[] args() {
                return new int[] {CommandAbstraction.VISIBLE_PACKAGE};
            }

            @Override
            public String exec(ExecutePack pack) {
                try {
                    LaunchInfo i = pack.getLaunchInfo();
                    if (i == null) return pack.context.getString(R.string.output_appnotfound);

                    PackageInfo info = pack.context.getPackageManager().getPackageInfo(i.componentName.getPackageName(), PackageManager.GET_PERMISSIONS | PackageManager.GET_ACTIVITIES | PackageManager.GET_SERVICES | PackageManager.GET_RECEIVERS);
                    return AppUtils.format(i, info);
                } catch (PackageManager.NameNotFoundException e) {
                    return e.toString();
                }
            }
        },
        ps {
            @Override
            public int[] args() {
                return new int[] {CommandAbstraction.VISIBLE_PACKAGE};
            }

            @Override
            public String exec(ExecutePack pack) {
                LaunchInfo i = pack.getLaunchInfo();
                if (i == null) return pack.context.getString(R.string.output_appnotfound);
                openPlaystore(pack.context, i.componentName.getPackageName());
                return null;
            }
        },
        st {
            @Override
            public int[] args() {
                return new int[] {CommandAbstraction.VISIBLE_PACKAGE};
            }

            @Override
            public String exec(ExecutePack pack) {
                LaunchInfo i = pack.getLaunchInfo();
                if (i == null) return pack.context.getString(R.string.output_appnotfound);
                openSettings(pack.context, i.componentName.getPackageName());
                return null;
            }
        },
        frc {
            @Override
            public int[] args() {
                return new int[] {CommandAbstraction.ALL_PACKAGES};
            }

            @Override
            public String exec(ExecutePack pack) {
                LaunchInfo i = pack.getLaunchInfo();
                if (i == null) return pack.context.getString(R.string.output_appnotfound);
                Intent intent = ((MainPack) pack).appsManager.getIntent(i);
                pack.context.startActivity(intent);

                return null;
            }
        },
        export {
            @Override
            public int[] args() {
                return new int[] {CommandAbstraction.PLAIN_TEXT};
            }

            @Override
            public String exec(ExecutePack pack) {
                String filename;
                try {
                    filename = pack.getString();
                    if (filename == null || filename.trim().isEmpty()) {
                        filename = "installed_apps.txt";
                    }
                } catch (Exception e) {
                    filename = "installed_apps.txt";
                }
                
                return exportAppList(pack, filename);
            }

            @Override
            public String onNotArgEnough(ExecutePack pack, int n) {
                // Use default filename if no argument provided
                return exportAppList(pack, "installed_apps.txt");
            }
            
            private String exportAppList(ExecutePack pack, String filename) {
                try {
                    File outputFile = new File(Utils.getFolder(), filename);
                    java.io.FileWriter writer = new java.io.FileWriter(outputFile);
                    java.io.BufferedWriter bufferedWriter = new java.io.BufferedWriter(writer);
                    
                    AppsManager appsManager = ((MainPack) pack).appsManager;
                    java.util.List<LaunchInfo> apps = appsManager.getAllAppsNow();
                    
                    bufferedWriter.write("# Installed Apps List - " + new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new java.util.Date()));
                    bufferedWriter.newLine();
                    bufferedWriter.write("# Total apps: " + apps.size());
                    bufferedWriter.newLine();
                    bufferedWriter.newLine();
                    
                    for (LaunchInfo app : apps) {
                        bufferedWriter.write(app.publicLabel + " (" + app.componentName.getPackageName() + ")");
                        bufferedWriter.newLine();
                    }
                    
                    bufferedWriter.close();
                    writer.close();
                    
                    return "App list exported to " + outputFile.getAbsolutePath();
                } catch (java.io.IOException e) {
                    return "Error exporting app list: " + e.getMessage();
                }
            }
        },
        viewexport {
            @Override
            public int[] args() {
                return new int[] {CommandAbstraction.PLAIN_TEXT};
            }

            @Override
            public String exec(ExecutePack pack) {
                String filename;
                try {
                    filename = pack.getString();
                    if (filename == null || filename.trim().isEmpty()) {
                        filename = "installed_apps.txt";
                    }
                } catch (Exception e) {
                    filename = "installed_apps.txt";
                }
                
                return readExportedFile(pack, filename);
            }

            @Override
            public String onNotArgEnough(ExecutePack pack, int n) {
                return readExportedFile(pack, "installed_apps.txt");
            }
            
            private String readExportedFile(ExecutePack pack, String filename) {
                try {
                    File inputFile = new File(Utils.getFolder(), filename);
                    
                    if (!inputFile.exists()) {
                        return "File not found: " + filename + "\nUse 'apps -export' to create it first.";
                    }
                    
                    java.io.FileReader reader = new java.io.FileReader(inputFile);
                    java.io.BufferedReader bufferedReader = new java.io.BufferedReader(reader);
                    
                    StringBuilder content = new StringBuilder();
                    String line;
                    while ((line = bufferedReader.readLine()) != null) {
                        content.append(line).append(Utils.NEWLINE);
                    }
                    
                    bufferedReader.close();
                    reader.close();
                    
                    return content.toString();
                } catch (java.io.IOException e) {
                    return "Error reading app list: " + e.getMessage();
                }
            }
        },
        reset {
            @Override
            public int[] args() {
                return new int[] {CommandAbstraction.VISIBLE_PACKAGE};
            }

            @Override
            public String exec(ExecutePack pack) {
                LaunchInfo app = pack.getLaunchInfo();
                if (app == null) return pack.context.getString(R.string.output_appnotfound);
                app.launchedTimes = 0;
                ((MainPack) pack).appsManager.writeLaunchTimes(app);

                return null;
            }
        },
        mkgp {
            @Override
            public int[] args() {
                return new int[] {CommandAbstraction.NO_SPACE_STRING};
            }

            @Override
            public String exec(ExecutePack pack) {
                String name = pack.getString();
                return ((MainPack) pack).appsManager.createGroup(name);
            }
        },
        rmgp {
            @Override
            public int[] args() {
                return new int[] {CommandAbstraction.APP_GROUP};
            }

            @Override
            public String exec(ExecutePack pack) {
                String name = pack.getString();
                return ((MainPack) pack).appsManager.removeGroup(name);
            }
        },
        gp_bg_color {
            @Override
            public int[] args() {
                return new int[] {CommandAbstraction.APP_GROUP, CommandAbstraction.COLOR};
            }

            @Override
            public String exec(ExecutePack pack) {
                String name = pack.getString();
                String color = pack.getString();
                return ((MainPack) pack).appsManager.groupBgColor(name, color);
            }

            @Override
            public String onNotArgEnough(ExecutePack pack, int n) {
                if(n == 2) {
                    String name = pack.getString();
                    return ((MainPack) pack).appsManager.groupBgColor(name, Utils.EMPTYSTRING);
                }
                return super.onNotArgEnough(pack, n);
            }

            @Override
            public String onArgNotFound(ExecutePack pack, int index) {
                return pack.context.getString(R.string.output_invalidcolor);
            }
        },
        gp_fore_color {
            @Override
            public int[] args() {
                return new int[] {CommandAbstraction.APP_GROUP, CommandAbstraction.COLOR};
            }

            @Override
            public String exec(ExecutePack pack) {
                String name = pack.getString();
                String color = pack.getString();
                return ((MainPack) pack).appsManager.groupForeColor(name, color);
            }

            @Override
            public String onNotArgEnough(ExecutePack pack, int n) {
                if(n == 2) {
                    String name = pack.getString();
                    return ((MainPack) pack).appsManager.groupForeColor(name, Utils.EMPTYSTRING);
                }
                return super.onNotArgEnough(pack, n);
            }

            @Override
            public String onArgNotFound(ExecutePack pack, int index) {
                return pack.context.getString(R.string.output_invalidcolor);
            }
        },
        lsgp {
            @Override
            public int[] args() {
                return new int[] {CommandAbstraction.APP_GROUP};
            }

            @Override
            public String exec(ExecutePack pack) {
                String name = pack.getString();
                return ((MainPack) pack).appsManager.listGroup(name);
            }

            @Override
            public String onNotArgEnough(ExecutePack pack, int n) {
                return ((MainPack) pack).appsManager.listGroups();
            }
        },
        addtogp {
            @Override
            public int[] args() {
                return new int[] {CommandAbstraction.APP_GROUP, CommandAbstraction.NO_SPACE_STRING};
            }

            @Override
            public String exec(ExecutePack pack) {
                String groupName = pack.getString();
                if (groupName == null) return pack.context.getString(R.string.output_groupnotfound);
                
                String appName = pack.getString();
                if (appName == null) return pack.context.getString(R.string.output_appnotfound);
                
                AppsManager appsManager = ((MainPack) pack).appsManager;
                
                // Search in ALL apps (third parameter = ALL_APPS constant which is -1)
                LaunchInfo app = appsManager.findLaunchInfoWithLabel(appName, -1);
                
                if (app == null) return pack.context.getString(R.string.output_appnotfound);
                return appsManager.addAppToGroup(groupName, app);
            }
        },
        rmfromgp {
            @Override
            public int[] args() {
                return new int[] {CommandAbstraction.APP_GROUP, CommandAbstraction.APP_INSIDE_GROUP};
            }

            @Override
            public String exec(ExecutePack pack) {
                String name = pack.getString();
                if (name == null) return pack.context.getString(R.string.output_groupnotfound);
                LaunchInfo app = pack.getLaunchInfo();
                if (app == null) return pack.context.getString(R.string.output_appnotfound);
                return ((MainPack) pack).appsManager.removeAppFromGroup(name, app);
            }
        },
        tutorial {
            @Override
            public int[] args() {
                return new int[0];
            }

            @Override
            public String exec(ExecutePack pack) {
                pack.context.startActivity(Utils.webPage(Links.WIKI + "Apps"));
                return null;
            }
        };

        static Param get(String p) {
            p = p.toLowerCase();
            Param[] ps = values();
            for (Param p1 : ps)
                if (p.endsWith(p1.label()))
                    return p1;
            return null;
        }

        static String[] labels() {
            Param[] ps = values();
            String[] ss = new String[ps.length];

            for (int count = 0; count < ps.length; count++) {
                ss[count] = ps[count].label();
            }

            return ss;
        }

        @Override
        public String label() {
            return Utils.MINUS + name();
        }

        @Override
        public String onNotArgEnough(ExecutePack pack, int n) {
            return pack.context.getString(R.string.help_apps);
        }

        @Override
        public String onArgNotFound(ExecutePack pack, int index) {
            return pack.context.getString(R.string.output_appnotfound);
        }
    }

    @Override
    protected ohi.andre.consolelauncher.commands.main.Param paramForString(MainPack pack, String param) {
        return Param.get(param);
    }

    @Override
    protected String doThings(ExecutePack pack) {
        return null;
    }

    private static void openSettings(Context context, String packageName) {
        Utils.openSettingsPage(context, packageName);
    }

    private static void openPlaystore(Context context, String packageName) {
        try {
            context.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=" + packageName)));
        } catch (Exception e) {
            context.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=" + packageName)));
        }
    }

    @Override
    public int helpRes() {
        return R.string.help_apps;
    }

    @Override
    public int priority() {
        return 4;
    }

    @Override
    public String[] params() {
        return Param.labels();
    }
}
