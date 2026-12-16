package ohi.andre.consolelauncher.commands;

import android.os.Build;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import ohi.andre.consolelauncher.commands.main.specific.APICommand;

/** The commands available in one place (the launcher or the text editor), from {@link CommandRegistry}. */
public class CommandGroup {

    private final CommandAbstraction[] commands;
    private final String[] commandNames;

    public CommandGroup(List<CommandAbstraction> all) {
        this(all, Build.VERSION.SDK_INT);
    }

    CommandGroup(List<CommandAbstraction> all, int api) {
        List<CommandAbstraction> usable = new ArrayList<>();
        List<String> names = new ArrayList<>();
        for (CommandAbstraction c : all) {
            if (c instanceof APICommand && !((APICommand) c).willWorkOn(api)) continue;
            usable.add(c);
            names.add(nameOf(c));
        }

        Collections.sort(names);
        commandNames = names.toArray(new String[0]);

        Collections.sort(usable, (o1, o2) -> o2.priority() - o1.priority());
        commands = usable.toArray(new CommandAbstraction[0]);
    }

    private static String nameOf(CommandAbstraction c) {
        return c.getClass().getSimpleName();
    }

    public CommandAbstraction getCommandByName(String name) {
        for (CommandAbstraction c : commands) {
            if (nameOf(c).equals(name)) return c;
        }
        return null;
    }

    public CommandAbstraction[] getCommands() {
        return commands;
    }

    public String[] getCommandNames() {
        return commandNames;
    }
}
