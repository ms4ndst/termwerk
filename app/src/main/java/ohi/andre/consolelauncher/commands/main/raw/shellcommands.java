package ohi.andre.consolelauncher.commands.main.raw;

import ohi.andre.consolelauncher.utils.libsuperuser.Shell;
import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import ohi.andre.consolelauncher.R;
import ohi.andre.consolelauncher.commands.CommandAbstraction;
import ohi.andre.consolelauncher.commands.ExecutePack;
import ohi.andre.consolelauncher.utils.Utils;

/**
 * Created by francescoandreuzzi on 19/04/16.
 */
public class shellcommands implements CommandAbstraction {

    @Override
    public String exec(ExecutePack pack) {
        Collection<String> cmds = getOSCommands();
        List<String> commands = new ArrayList<>(cmds);

        Collections.sort(commands, Utils::alphabeticCompare);

        Utils.addPrefix(commands, Utils.DOUBLE_SPACE);
        Utils.addSeparator(commands, Utils.SPACE);
        Utils.insertHeaders(commands, true);

        return Utils.toPlanString(commands, Utils.EMPTYSTRING);
    }

//    the ones that aren't part of toybox
    private static final String[] KNOWN = {
            "am", "appops", "awk", "bc", "bugreport", "bzip2", "cmd", "content", "curl", "dumpsys", "getprop", "gzip",
            "ime", "input", "iptables", "linker64", "logcat", "monkey", "ping", "ping6", "pm", "run-as", "screencap",
            "screenrecord", "service", "settings", "sh", "simpleperf", "sm", "sqlite3", "strace", "svc", "tcpdump",
            "toolbox", "toybox", "uiautomator", "unzip", "wm", "ziptool"
    };

    private final String[] path = {
            "/system/bin",
            "/system/xbin"
    };

    private Set<String> getOSCommands() {
        Set<String> commands = new HashSet<>();

        for (String s : path) {
            String[] f = new File(s).list();
            if(f != null) commands.addAll(Arrays.asList(f));
        }

//        apps may run what's in there, but Android doesn't let them list it
        if(commands.isEmpty()) {
            for(String name : KNOWN) {
                for(String s : path) {
                    if(new File(s, name).canExecute()) commands.add(name);
                }
            }
            for(String line : Shell.SH.run("toybox")) commands.addAll(Arrays.asList(line.trim().split("\\s+")));
            commands.remove(Utils.EMPTYSTRING);
        }

        return commands;
    }

    @Override
    public int[] argType() {
        return new int[0];
    }

    @Override
    public int priority() {
        return 0;
    }

    @Override
    public int helpRes() {
        return R.string.help_shellcommands;
    }

    @Override
    public String onArgNotFound(ExecutePack info, int index) {
        return null;
    }

    @Override
    public String onNotArgEnough(ExecutePack info, int nArgs) {
        return null;
    }
}
