package ohi.andre.consolelauncher.managers.xml.classes;

import it.andreuzzi.comparestring2.StringableObject;

import ohi.andre.consolelauncher.managers.xml.XMLPrefsRoot;

/**
 * Created by francescoandreuzzi on 06/03/2018.
 */

public interface XMLPrefsSave extends StringableObject {
    String APP = "app", INTEGER = "int", BOOLEAN = "boolean", TEXT = "text", COLOR = "color";

    String defaultValue();
    String type();
    String info();
    XMLPrefsRoot parent();
    String label();

    /** The only values it can have, or null if there's no such list. */
    default java.util.List<String> choices() {
        return null;
    }
}
