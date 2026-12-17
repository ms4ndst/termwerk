package ohi.andre.consolelauncher.managers.xml;

import android.content.Context;
import android.graphics.Color;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import java.io.File;
import java.io.FileOutputStream;
import java.io.StringWriter;
import java.util.regex.Pattern;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;

import ohi.andre.consolelauncher.R;
import ohi.andre.consolelauncher.managers.xml.classes.XMLPrefsSave;
import ohi.andre.consolelauncher.theming.ThemeEngine;
import ohi.andre.consolelauncher.utils.Utils;

/**
 * Reads settings, whose values are in {@link Settings}, and reads and writes the XML files that still hold data: notes,
 * feeds, rules for notifications and so on.
 */
public class XMLPrefsManager {

    public static final String XML_DEFAULT = "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n";
    public static final String VALUE_ATTRIBUTE = "value";

    private static DocumentBuilderFactory factory;
    private static DocumentBuilder builder;

    static {
        factory = DocumentBuilderFactory.newInstance();
        try {
            builder = factory.newDocumentBuilder();
        } catch (ParserConfigurationException e) {}
    }

    private XMLPrefsManager() {}

    public static void dispose() {
        commonsLoaded = false;
    }

    static boolean commonsLoaded = false;
    public static void loadCommons(Context context) {
        if(commonsLoaded) return;
        commonsLoaded = true;

        File folder = Utils.getFolder();
        if(folder == null) {
            Utils.sendOutput(ThemeEngine.errorColor(), context, R.string.foldernotfound_xmlprefs);
            return;
        }

        ThemeEngine.load(context.getApplicationContext(), folder);
    }

    public static Object transform(String s, Class<?> c) throws Exception {
        if(s == null) throw new UnsupportedOperationException();

        if(c == int.class) return Integer.parseInt(s);
        if(c == Color.class) return Color.parseColor(s);
        if(c == boolean.class) return Boolean.parseBoolean(s);
        if(c == String.class) return s;
        if(c == float.class) return Float.parseFloat(s);
        if(c == double.class) return Double.parseDouble(s);
        if(c == File.class) {
            if(s.length() == 0) return null;

            File file = new File(s);
            if(!file.exists()) throw new UnsupportedOperationException();

            return file;
        }

        return Utils.getDefaultValue(c);
    }

    public static float getFloat(XMLPrefsSave prefsSave) {
        return get(float.class, prefsSave);
    }

    public static int getInt(XMLPrefsSave prefsSave) {
        return get(int.class, prefsSave);
    }

    public static boolean getBoolean(XMLPrefsSave prefsSave) {
        return get(boolean.class, prefsSave);
    }

//    for text that's printed: the screen turns it into the current theme's colour when it draws
    public static int getColor(XMLPrefsSave prefsSave) {
        Integer session = ThemeEngine.sessionColor(prefsSave);
        return session != null ? session : getCurrentColor(prefsSave);
    }

//    for what's drawn right now, and again when the theme changes
    public static int getCurrentColor(XMLPrefsSave prefsSave) {
        for(String value : new String[] {Settings.get(prefsSave), prefsSave.defaultValue()}) {
            try {
                return Color.parseColor(value);
            } catch (Exception e) {}
        }
        return Integer.MAX_VALUE;
    }

    public static String getString(XMLPrefsSave prefsSave) {
        return get(prefsSave);
    }

    public static <T> T get(Class<T> c, XMLPrefsSave prefsSave) {
        for(String value : new String[] {Settings.get(prefsSave), prefsSave.defaultValue()}) {
            try {
                return (T) transform(value, c);
            } catch (Exception e) {}
        }
        return Utils.getDefaultValue(c);
    }

    public static String get(XMLPrefsSave prefsSave) {
        String v = get(String.class, prefsSave);
        return v == null ? "" : v;
    }

    static final Pattern p1 = Pattern.compile(">");
    static final Pattern p3 = Pattern.compile("\n\n");
    static final String p1s = ">" + Utils.NEWLINE;
    static final String p3s = Utils.NEWLINE;

    public static String fixNewlines(String s) {
        s = p1.matcher(s).replaceAll(p1s);
        s = p3.matcher(s).replaceAll(p3s);
        return s;
    }

//    rootName is needed in order to rebuild the file if it's corrupted
//    [0] = document
//    [1] = root
    public static Object[] buildDocument(File file, String rootName) throws Exception {
        if(!file.exists()) {
            resetFile(file, rootName);
        }

        Document d;
        try {
            d = builder.parse(file);
        } catch (Exception e) {
            Utils.log(e);

            int nOfBytes = Utils.nOfBytes(file);
            if(nOfBytes == 0 && rootName != null) {
                XMLPrefsManager.resetFile(file, rootName);
                d = builder.parse(file);
            } else return null;
        }

        Element r = d.getDocumentElement();
        return new Object[] {d, r};
    }

    public static void writeTo(Document d, File f) {
        try {
            TransformerFactory transformerFactory = TransformerFactory.newInstance();
            Transformer transformer = transformerFactory.newTransformer();

            DOMSource source = new DOMSource(d);
            StringWriter writer = new StringWriter();
            StreamResult result = new StreamResult(writer);
            transformer.transform(source, result);

            String s = fixNewlines(writer.toString());

            FileOutputStream stream = new FileOutputStream(f);
            stream.write(s.getBytes());

            stream.flush();
            stream.close();
        } catch (Exception e) {
            Utils.log(e);
        }
    }

//    this will only add, it won't check if there's already one
    public static String add(File file, String elementName, String[] attributeNames, String[] attributeValues) {
        try {
            Object[] o;
            try {
                o = buildDocument(file, null);
                if(o == null) return Utils.EMPTYSTRING;
            } catch (Exception e) {
                Utils.log(e);
                return e.toString();
            }

            Document d = (Document) o[0];
            Element root = (Element) o[1];

            Element element = d.createElement(elementName);
            for(int c = 0; c < attributeNames.length; c++) {
                if(attributeValues[c] == null) continue;
                element.setAttribute(attributeNames[c], attributeValues[c]);
            }
            root.appendChild(element);

            writeTo(d, file);
        } catch (Exception e) {
            Utils.log(e);
            return e.toString();
        }
        return null;
    }

    public static String set(File file, String elementName, String[] attributeNames, String[] attributeValues) {
        return set(file, elementName, null, null, attributeNames, attributeValues, true);
    }

    public static String set(File file, String elementName, String[] thatHasThose, String[] forValues, String[] attributeNames, String[] attributeValues, boolean addIfNotFound) {
        String[][] values = new String[1][attributeValues.length];
        values[0] = attributeValues;

        return setMany(file, new String[] {elementName}, thatHasThose, forValues, attributeNames, values, addIfNotFound);
    }

    public static String setMany(File file, String elementNames[], String[] attributeNames, String[][] attributeValues) {
        return setMany(file, elementNames, null, null, attributeNames, attributeValues, true);
    }

    public static String setMany(File file, String elementNames[], String[] thatHasThose, String[] forValues, String[] attributeNames, String[][] attributeValues, boolean addIfNotFound) {
        try {
            Object[] o;
            try {
                o = buildDocument(file, null);
                if(o == null) return Utils.EMPTYSTRING;
            } catch (Exception e) {
                Utils.log(e);
                return e.toString();
            }

            Document d = (Document) o[0];
            Element root = (Element) o[1];

            if(d == null || root == null) {
                return Utils.EMPTYSTRING;
            }

            int nFound = 0;

            Main:
            for(int c = 0; c < elementNames.length; c++) {
                NodeList nodes = root.getElementsByTagName(elementNames[c]);

                Nodes:
                for(int j = 0; j < nodes.getLength(); j++) {
                    Node n = nodes.item(j);
                    if(n.getNodeType() == Node.ELEMENT_NODE) {
                        Element e = (Element) n;

                        if(!checkAttributes(e, thatHasThose, forValues, false)) {
                            continue Nodes;
                        }

                        nFound++;

                        for(int a = 0; a < attributeNames.length; a++) {
                            e.setAttribute(attributeNames[a], attributeValues[c][a]);
                        }

                        elementNames[c] = null;

                        continue Main;
                    }
                }
            }

            if(nFound < elementNames.length) {
                for (int count = 0; count < elementNames.length; count++) {
                    if (elementNames[count] == null || elementNames[count].length() == 0) continue;

                    if (!addIfNotFound) continue;

                    Element element = d.createElement(elementNames[count]);
                    for (int c = 0; c < attributeNames.length; c++) {
                        if (attributeValues[count][c] == null) continue;
                        element.setAttribute(attributeNames[c], attributeValues[count][c]);
                    }
                    root.appendChild(element);
                }
            }

            writeTo(d, file);

            if(nFound == 0) return Utils.EMPTYSTRING;
            return null;
        } catch (Exception e) {
            Utils.log(e);
            Utils.toFile(e);
            return e.toString();
        }
    }

//    return "" if node not found, null if all good
    public static String removeNode(File file, String nodeName) {
        return removeNode(file, nodeName, null, null);
    }

    public static String removeNode(File file, String nodeName, String[] thatHasThose, String[] forValues) {
        try {
            Object[] o;
            try {
                o = buildDocument(file, null);
                if(o == null) return Utils.EMPTYSTRING;
            } catch (Exception e) {
                return e.toString();
            }

            Document d = (Document) o[0];
            Element root = (Element) o[1];

            Node n = findNode(root, nodeName, thatHasThose, forValues);
            if(n == null) return Utils.EMPTYSTRING;

            root.removeChild(n);
            writeTo(d, file);

            return null;
        } catch (Exception e) {
            return e.toString();
        }
    }

    public static String removeNode(File file, String[] thatHasThose, String[] forValues) {
        return removeNode(file, thatHasThose, forValues, false,false);
    }

    public static String removeNode(File file, String[] thatHasThose, String[] forValues, boolean alsoNotFound, boolean all) {
        try {
            Object[] o;
            try {
                o = buildDocument(file, null);
                if(o == null) return Utils.EMPTYSTRING;
            } catch (Exception e) {
                return e.toString();
            }

            Document d = (Document) o[0];
            Element root = (Element) o[1];

            NodeList list = root.getElementsByTagName("*");

            boolean check = false;

            for(int c = 0; c < list.getLength(); c++) {
                Node n = list.item(c);

                if(!(n instanceof Element)) continue;
                Element e = (Element) n;

                if(checkAttributes(e, thatHasThose, forValues, alsoNotFound)) {
                    check = true;
                    root.removeChild(n);
                    if(!all) break;
                }
            }

            writeTo(d, file);

            return check ? null : Utils.EMPTYSTRING;
        } catch (Exception e) {
            return e.toString();
        }
    }

    public static Node findNode(File file, String nodeName) {
        return findNode(file, nodeName, null, null);
    }

    public static Node findNode(File file, String nodeName, String[] thatHasThose, String[] forValues) {
        try {
            Object[] o;
            try {
                o = buildDocument(file, null);
                if(o == null) return null;
            } catch (Exception e) {
                return null;
            }

            Element root = (Element) o[1];

            return findNode(root, nodeName, thatHasThose, forValues);
        } catch (Exception e) {
            return null;
        }
    }

//    useful only if you're looking for a single node
    public static Node findNode(Element root, String nodeName, String[] thatHasThose, String[] forValues) {
        NodeList nodes = root.getElementsByTagName(nodeName);
        for(int j = 0; j < nodes.getLength(); j++) if(checkAttributes((Element) nodes.item(j), thatHasThose, forValues, false)) return nodes.item(j);
        return null;
    }

    public static Node findNode(Element root, String nodeName) {
        return findNode(root, nodeName, null, null);
    }

    private static boolean checkAttributes(Element e, String[] thatHasThose, String[] forValues, boolean alsoIfAttributeNotFound) {
        if(thatHasThose != null && forValues != null && thatHasThose.length == forValues.length) {
            for(int a = 0; a < thatHasThose.length; a++) {
                if(!e.hasAttribute(thatHasThose[a])) return alsoIfAttributeNotFound;
                if(!forValues[a].equals(e.getAttribute(thatHasThose[a]))) return false;
            }
        }
        return true;
    }

    public static boolean resetFile(File f, String name) {
        try {
            if(f.exists()) f.delete();

            File parent = f.getParentFile();
            if(parent != null && !parent.exists()) {
                // Ensure parent directories exist
                if(!parent.mkdirs()) {
                    return false;
                }
            }

            FileOutputStream stream = new FileOutputStream(f);
            stream.write(XML_DEFAULT.getBytes());
            stream.write(("<" + name + ">\n").getBytes());
            stream.write(("</" + name + ">\n").getBytes());
            stream.flush();
            stream.close();
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public static String getStringAttribute(Element e, String attribute) {
        return e.hasAttribute(attribute) ? e.getAttribute(attribute) : null;
    }

    public static long getLongAttribute(Element e, String attribute) {
        String value = getStringAttribute(e, attribute);
        try {
            return Long.parseLong(value);
        } catch (Exception ex) {
            return -1;
        }
    }

    public static boolean getBooleanAttribute(Element e, String attribute) {
        String s = getStringAttribute(e, attribute);
        return s != null && Boolean.parseBoolean(s);

    }

    public static int getIntAttribute(Element e, String attribute) {
        try {
            return Integer.parseInt(getStringAttribute(e, attribute));
        } catch (Exception ex) {
            return -1;
        }
    }

    public static class IdValue {
        public String value;
        public int id;

        public IdValue(String value, int id) {
            this.value = value;
            this.id = id;
        }
    }
}
