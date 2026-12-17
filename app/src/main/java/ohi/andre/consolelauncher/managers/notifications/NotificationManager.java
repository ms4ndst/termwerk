package ohi.andre.consolelauncher.managers.notifications;

import ohi.andre.consolelauncher.theming.ThemeEngine;
import android.annotation.TargetApi;
import android.content.Context;
import android.os.Build;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.SAXParseException;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import ohi.andre.consolelauncher.R;
import ohi.andre.consolelauncher.managers.RegexManager;
import ohi.andre.consolelauncher.managers.xml.XMLPrefsManager;
import ohi.andre.consolelauncher.managers.xml.options.Notifications;
import ohi.andre.consolelauncher.utils.Utils;

import static ohi.andre.consolelauncher.managers.xml.XMLPrefsManager.VALUE_ATTRIBUTE;
import static ohi.andre.consolelauncher.managers.xml.XMLPrefsManager.resetFile;
import static ohi.andre.consolelauncher.managers.xml.XMLPrefsManager.set;

/**
 * Created by francescoandreuzzi on 29/04/2017.
 */

@TargetApi(Build.VERSION_CODES.JELLY_BEAN_MR2)
public class NotificationManager {

    private static String COLOR_ATTRIBUTE = "color";
    public static String ENABLED_ATTRIBUTE = "enabled";
    public static String ID_ATTRIBUTE = "id";
    public static String FORMAT_ATTRIBUTE = "format";
    public static String FILTER_ATTRIBUTE = "filter";

    public static final String PATH = "notifications.xml";
    private static final String NAME = "NOTIFICATIONS";

    public boolean default_app_state;
    public String default_color;

    private List<NotificatedApp> apps;
    private List<Pattern> filters;
    private List<XMLPrefsManager.IdValue> formats;

    public static NotificationManager instance = null;
    public static NotificationManager create(Context context) {
        if(instance == null) return new NotificationManager(context);
        else return instance;
    }

    private NotificationManager(Context context) {
        instance = this;

        apps = new ArrayList<>();
        filters = new ArrayList<>();
        formats = new ArrayList<>();

        try {
            File r = Utils.getFolder();
            if(r == null) {
                Utils.sendOutput(ThemeEngine.errorColor(), context, R.string.foldernotfound_notifications);
                return;
            }

            File file = new File(r, PATH);
            if(!file.exists()) {
                resetFile(file, NAME);
            }

            Object[] o;
            try {
                o = XMLPrefsManager.buildDocument(file, NAME);
                if(o == null) {
                    Utils.sendXMLParseError(context, PATH);
                    return;
                }
            } catch (SAXParseException e) {
                Utils.sendXMLParseError(context, PATH, e);
                return;
            } catch (Exception e) {
                Utils.log(e);
                return;
            }

            Document d = (Document) o[0];
            Element root = (Element) o[1];

            NodeList nodes = root.getElementsByTagName("*");

            for(int count = 0; count < nodes.getLength(); count++) {
                Node node = nodes.item(count);

                String nn = node.getNodeName();
                if (nn.equals(FILTER_ATTRIBUTE)) {
                    if (node.getNodeType() == Node.ELEMENT_NODE) {
                        Element e = (Element) node;

                        Pattern pattern;

                        String regex = XMLPrefsManager.getStringAttribute(e, VALUE_ATTRIBUTE);
                        if (regex == null) continue;
                        try {
                            int id = Integer.parseInt(regex);
                            pattern = RegexManager.instance.get(id).regex;
                        } catch (Exception exc) {
                            try {
                                pattern = Pattern.compile(regex);
                            } catch (Exception exc2) {
                                pattern = Pattern.compile(regex, Pattern.LITERAL);
                            }
                        }

                        filters.add(pattern);
                    }
                } else if(nn.equals(FORMAT_ATTRIBUTE)) {
                    if (node.getNodeType() == Node.ELEMENT_NODE) {
                        Element e = (Element) node;

                        String format = XMLPrefsManager.getStringAttribute(e, VALUE_ATTRIBUTE);
                        if(format == null) continue;

                        int id;
                        try {
                            id = e.hasAttribute(ID_ATTRIBUTE) ? Integer.parseInt(e.getAttribute(ID_ATTRIBUTE)) : -1;
                        } catch (NumberFormatException f) {
                            continue;
                        }

                        formats.add(new XMLPrefsManager.IdValue(format, id));
                    }
                } else {
                    if (node.getNodeType() == Node.ELEMENT_NODE) {
                        Element e = (Element) node;

                        NotificatedApp app;

                        boolean enabled = XMLPrefsManager.getBooleanAttribute(e, ENABLED_ATTRIBUTE);
                        String color = XMLPrefsManager.getStringAttribute(e, COLOR_ATTRIBUTE);
                        String format = XMLPrefsManager.getStringAttribute(e, FORMAT_ATTRIBUTE);

                        app = new NotificatedApp(nn, color, format, enabled);
                        apps.add(app);
                    }
                }
            }

        } catch (Exception e) {
            Utils.log(e);
            Utils.toFile(e);
        }

        for(NotificatedApp app : apps) {
            try {
                int formatID = Integer.parseInt(app.format);

                for(XMLPrefsManager.IdValue idValue : formats) {
                    if(idValue.id == formatID) {
                        app.format = idValue.value;
                        break;
                    }
                }
            } catch (Exception e) {}
        }

        default_app_state = XMLPrefsManager.getBoolean(Notifications.app_notification_enabled_default);
        default_color = XMLPrefsManager.get(Notifications.default_notification_color);
    }

    public void dispose() {

        if(apps != null) {
            apps.clear();
            apps = null;
        }

        if(filters != null) {
            filters.clear();
            filters = null;
        }

        if(formats != null) {
            formats.clear();
            formats = null;
        }

        instance = null;
    }

    public static String setState(String pkg, boolean state) {
        return XMLPrefsManager.set(new File(Utils.getFolder(), PATH), pkg, new String[] {ENABLED_ATTRIBUTE}, new String[] {String.valueOf(state)});
    }

    public static String setColor(String pkg, String color) {
        return XMLPrefsManager.set(new File(Utils.getFolder(), PATH), pkg, new String[] {ENABLED_ATTRIBUTE, COLOR_ATTRIBUTE}, new String[] {String.valueOf(true), color});
    }

    public static String setFormat(String pkg, String format) {
        return XMLPrefsManager.set(new File(Utils.getFolder(), PATH), pkg, new String[] {FORMAT_ATTRIBUTE}, new String[] {format});
    }

    public static String addFilter(String pattern, int id) {
        return XMLPrefsManager.add(new File(Utils.getFolder(), PATH), FILTER_ATTRIBUTE, new String[] {ID_ATTRIBUTE, VALUE_ATTRIBUTE}, new String[] {String.valueOf(id), pattern});
    }

    public static String addFormat(String format, int id) {
        return XMLPrefsManager.add(new File(Utils.getFolder(), PATH), FORMAT_ATTRIBUTE, new String[] {ID_ATTRIBUTE, VALUE_ATTRIBUTE}, new String[] {String.valueOf(id), format});
    }

    public static String rmFilter(int id) {
        return XMLPrefsManager.removeNode(new File(Utils.getFolder(), PATH), FILTER_ATTRIBUTE, new String[] {ID_ATTRIBUTE}, new String[] {String.valueOf(id)});
    }

    public static String rmFormat(int id) {
        return XMLPrefsManager.removeNode(new File(Utils.getFolder(), PATH), FORMAT_ATTRIBUTE, new String[] {ID_ATTRIBUTE}, new String[] {String.valueOf(id)});
    }

    public boolean match(String text) {

        for(Pattern f : filters) {

            Matcher m = f.matcher(text);
            if(m.matches() || m.find() || text.equals(f.pattern())) {
                return true;
            }
        }

        return false;
    }

    public int apps() {
        return apps.size();
    }

    public NotificatedApp getAppState(String pkg) {
        int index = Utils.find(pkg, apps);
        if(index == -1) return null;
        return apps.get(index);

    }

    public static class NotificatedApp {
        String pkg, color, format;
        boolean enabled;

        public NotificatedApp(String pkg, String color, String format, boolean enabled) {
            this.pkg = pkg;
            this.color = color;
            this.enabled = enabled;
            this.format = format;
        }

        @Override
        public boolean equals(Object obj) {
            return this.toString().equals(obj.toString());
        }

        @Override
        public String toString() {
            return pkg;
        }
    }
}
