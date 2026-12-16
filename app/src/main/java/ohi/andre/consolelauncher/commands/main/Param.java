package ohi.andre.consolelauncher.commands.main;

import ohi.andre.consolelauncher.commands.ExecutePack;

/**
 * Created by francescoandreuzzi on 10/06/2017.
 */

public interface Param {

    int[] args();
    String exec(ExecutePack pack);
    String label();

    /** What can follow, if it's a fixed set of names (with spaces, maybe) and not one of the argument types. */
    default java.util.List<String> completions() {
        return null;
    }

    String onNotArgEnough(ExecutePack pack, int n);
    String onArgNotFound(ExecutePack pack, int index);
}
