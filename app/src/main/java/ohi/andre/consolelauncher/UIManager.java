package ohi.andre.consolelauncher;

import ohi.andre.consolelauncher.theming.ThemeEngine;
import android.app.Activity;
import android.app.ActivityManager;
import android.app.AlarmManager;
import android.app.KeyguardManager;
import android.app.admin.DevicePolicyManager;
import android.bluetooth.BluetoothAdapter;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkInfo;
import android.net.wifi.WifiInfo;
import android.net.wifi.WifiManager;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Handler;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;
import android.text.TextUtils;
import android.util.DisplayMetrics;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;

import java.io.File;
import java.io.FileOutputStream;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import ohi.andre.consolelauncher.commands.main.MainPack;
import ohi.andre.consolelauncher.commands.main.specific.RedirectCommand;
import ohi.andre.consolelauncher.managers.HTMLExtractManager;
import ohi.andre.consolelauncher.managers.MobileNetwork;
import ohi.andre.consolelauncher.managers.NextAlarm;
import ohi.andre.consolelauncher.managers.NotesManager;
import ohi.andre.consolelauncher.managers.Position;
import ohi.andre.consolelauncher.managers.Places;
import ohi.andre.consolelauncher.managers.Whereabouts;
import ohi.andre.consolelauncher.managers.TerminalManager;
import ohi.andre.consolelauncher.managers.TimeManager;
import ohi.andre.consolelauncher.managers.suggestions.SuggestionsManager;
import ohi.andre.consolelauncher.managers.xml.XMLPrefsManager;
import ohi.andre.consolelauncher.managers.xml.options.Behavior;
import ohi.andre.consolelauncher.managers.xml.options.Suggestions;
import ohi.andre.consolelauncher.managers.xml.options.Theme;
import ohi.andre.consolelauncher.managers.xml.options.Ui;
import ohi.andre.consolelauncher.utils.NetworkUtils;
import ohi.andre.consolelauncher.utils.Utils;
import ohi.andre.consolelauncher.utils.interfaces.CommandExecuter;
import ohi.andre.consolelauncher.utils.interfaces.OnBatteryUpdate;
import ohi.andre.consolelauncher.utils.interfaces.OnRedirectionListener;
import ohi.andre.consolelauncher.utils.stuff.PolicyReceiver;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.text.style.ClickableSpan;
import android.widget.Toast;
import ohi.andre.consolelauncher.managers.xml.classes.XMLPrefsSave;
import ohi.andre.consolelauncher.utils.LongClickableSpan;
import ohi.andre.consolelauncher.terminal.Entry;
import ohi.andre.consolelauncher.terminal.Place;
import ohi.andre.consolelauncher.terminal.TerminalActions;
import ohi.andre.consolelauncher.terminal.TerminalState;
import ohi.andre.consolelauncher.terminal.TerminalStyle;
import ohi.andre.consolelauncher.terminal.TerminalText;
import ohi.andre.consolelauncher.terminal.Picker;
import ohi.andre.consolelauncher.terminal.TerminalUi;

public class UIManager {

    public static String ACTION_UPDATE_SUGGESTIONS = BuildConfig.APPLICATION_ID + ".ui_update_suggestions";
    public static String ACTION_UPDATE_HINT = BuildConfig.APPLICATION_ID + ".ui_update_hint";
    public static String ACTION_ROOT = BuildConfig.APPLICATION_ID + ".ui_root";
    public static String ACTION_NOROOT = BuildConfig.APPLICATION_ID + ".ui_noroot";
    public static String ACTION_LOGTOFILE = BuildConfig.APPLICATION_ID + ".ui_log";
    public static String ACTION_CLEAR = BuildConfig.APPLICATION_ID + "ui_clear";
    public static String ACTION_WEATHER = BuildConfig.APPLICATION_ID + "ui_weather";
    public static final String WEATHER_SHORT = "short";
    public static String ACTION_WEATHER_MANUAL_UPDATE = BuildConfig.APPLICATION_ID + "ui_weather_update";

    public static String FILE_NAME = "fileName";
    public static String PREFS_NAME = "ui";

    private enum Label {
        ram,
        device,
        time,
        battery,
        storage,
        network,
        notes,
        weather,
        unlock,
        alarm
    }

    private final int RAM_DELAY = 3000;
    private final int TIME_DELAY = 1000;
    private final int STORAGE_DELAY = 60 * 1000;

    protected Context mContext;

    private Handler handler;

    private DevicePolicyManager policy;
    private ComponentName component;

    SharedPreferences preferences;

    private InputMethodManager imm;
    private TerminalManager mTerminalAdapter;

    int mediumPercentage, lowPercentage;
    String batteryFormat;

    private final TerminalState state = new TerminalState();

    private final float[] labelIndexes = new float[Label.values().length];
    private final int[] labelSizes = new int[Label.values().length];

    /** The format in the settings, or a short one if that's still the default: those were written for a line each. */
    private static String statusFormat(XMLPrefsSave option, String compact) {
        String format = XMLPrefsManager.get(option);
        return format.equals(option.defaultValue()) ? compact : format;
    }

    private NotesManager notesManager;
    private NotesRunnable notesRunnable;
    private class NotesRunnable implements Runnable {

        int updateTime = 2000;

        @Override
        public void run() {
            if(notesManager != null) {
                if(notesManager.hasChanged) {
                    CharSequence text = notesManager.getNotes();
//                    no room for "No notes", unless someone wrote their own text for it
                    if(notesManager.isEmpty() && XMLPrefsManager.get(Ui.notes_header).equals(Ui.notes_header.defaultValue())) text = Utils.EMPTYSTRING;
                    UIManager.this.updateText(Label.notes, Utils.span(mContext, labelSizes[Label.notes.ordinal()], text));
                }

                handler.postDelayed(this, updateTime);
            }
        }
    };

    private BatteryUpdate batteryUpdate;
    private class BatteryUpdate implements OnBatteryUpdate {

//        %(charging:not charging)

        Pattern optionalCharging;
        final Pattern value = Pattern.compile("%v", Pattern.LITERAL | Pattern.CASE_INSENSITIVE);

        boolean manyStatus, loaded;
        int colorHigh, colorMedium, colorLow;

        boolean charging;
        float last = -1;

        @Override
        public void update(float p) {
            if(batteryFormat == null) {
                batteryFormat = statusFormat(Behavior.battery_format, "bat %v%%(+/)");

                Intent intent = mContext.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
                if(intent == null) charging = false;
                else {
                    int plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, -1);
                    charging = plugged == BatteryManager.BATTERY_PLUGGED_AC || plugged == BatteryManager.BATTERY_PLUGGED_USB;
                }

                String optionalSeparator = "\\" + XMLPrefsManager.get(Behavior.optional_values_separator);
                String optional = "%\\(([^" + optionalSeparator + "]*)" + optionalSeparator + "([^)]*)\\)";
                optionalCharging = Pattern.compile(optional, Pattern.CASE_INSENSITIVE);
            }

            if(p == -1) p = last;
            last = p;

            if(!loaded) {
                loaded = true;

                manyStatus = XMLPrefsManager.getBoolean(Ui.enable_battery_status);
                colorHigh = XMLPrefsManager.getColor(Theme.battery_color_high);
                colorMedium = XMLPrefsManager.getColor(Theme.battery_color_medium);
                colorLow = XMLPrefsManager.getColor(Theme.battery_color_low);
            }

            int percentage = (int) p;

            int color;

            if(manyStatus) {
                if(percentage > mediumPercentage) color = colorHigh;
                else if(percentage > lowPercentage) color = colorMedium;
                else color = colorLow;
            } else {
                color = colorHigh;
            }

            String cp = batteryFormat;

            Matcher m = optionalCharging.matcher(cp);
            while (m.find()) {
                cp = cp.replace(m.group(0), m.groupCount() == 2 ? m.group(charging ? 1 : 2) : Utils.EMPTYSTRING);
            }

            cp = value.matcher(cp).replaceAll(String.valueOf(percentage));
            cp = Utils.patternNewline.matcher(cp).replaceAll(Utils.NEWLINE);
            
            UIManager.this.updateText(Label.battery, Utils.span(mContext, cp, color, labelSizes[Label.battery.ordinal()]));
        }

        @Override
        public void onCharging() {
            charging = true;
            update(-1);
        }

        @Override
        public void onNotCharging() {
            charging = false;
            update(-1);
        }
    };

    private StorageRunnable storageRunnable;
    private class StorageRunnable implements Runnable {

        private final String INT_AV = "%iav";
        private final String INT_TOT = "%itot";
        private final String EXT_AV = "%eav";
        private final String EXT_TOT = "%etot";

        private List<Pattern> storagePatterns;
        private String storageFormat;

        int color;

        @Override
        public void run() {
            if(storageFormat == null) {
                storageFormat = statusFormat(Behavior.storage_format, "disk %iavgbG free");
                color = XMLPrefsManager.getColor(Theme.storage_color);
            }

            if(storagePatterns == null) {
                storagePatterns = new ArrayList<>();

                storagePatterns.add(Pattern.compile(INT_AV + "tb", Pattern.CASE_INSENSITIVE | Pattern.LITERAL));
                storagePatterns.add(Pattern.compile(INT_AV + "gb", Pattern.CASE_INSENSITIVE | Pattern.LITERAL));
                storagePatterns.add(Pattern.compile(INT_AV + "mb", Pattern.CASE_INSENSITIVE | Pattern.LITERAL));
                storagePatterns.add(Pattern.compile(INT_AV + "kb", Pattern.CASE_INSENSITIVE | Pattern.LITERAL));
                storagePatterns.add(Pattern.compile(INT_AV + "b", Pattern.CASE_INSENSITIVE | Pattern.LITERAL));
                storagePatterns.add(Pattern.compile(INT_AV + "%", Pattern.CASE_INSENSITIVE | Pattern.LITERAL));

                storagePatterns.add(Pattern.compile(INT_TOT + "tb", Pattern.CASE_INSENSITIVE | Pattern.LITERAL));
                storagePatterns.add(Pattern.compile(INT_TOT + "gb", Pattern.CASE_INSENSITIVE | Pattern.LITERAL));
                storagePatterns.add(Pattern.compile(INT_TOT + "mb", Pattern.CASE_INSENSITIVE | Pattern.LITERAL));
                storagePatterns.add(Pattern.compile(INT_TOT + "kb", Pattern.CASE_INSENSITIVE | Pattern.LITERAL));
                storagePatterns.add(Pattern.compile(INT_TOT + "b", Pattern.CASE_INSENSITIVE | Pattern.LITERAL));

                storagePatterns.add(Pattern.compile(EXT_AV + "tb", Pattern.CASE_INSENSITIVE | Pattern.LITERAL));
                storagePatterns.add(Pattern.compile(EXT_AV + "gb", Pattern.CASE_INSENSITIVE | Pattern.LITERAL));
                storagePatterns.add(Pattern.compile(EXT_AV + "mb", Pattern.CASE_INSENSITIVE | Pattern.LITERAL));
                storagePatterns.add(Pattern.compile(EXT_AV + "kb", Pattern.CASE_INSENSITIVE | Pattern.LITERAL));
                storagePatterns.add(Pattern.compile(EXT_AV + "b", Pattern.CASE_INSENSITIVE | Pattern.LITERAL));
                storagePatterns.add(Pattern.compile(EXT_AV + "%", Pattern.CASE_INSENSITIVE | Pattern.LITERAL));

                storagePatterns.add(Pattern.compile(EXT_TOT + "tb", Pattern.CASE_INSENSITIVE | Pattern.LITERAL));
                storagePatterns.add(Pattern.compile(EXT_TOT + "gb", Pattern.CASE_INSENSITIVE | Pattern.LITERAL));
                storagePatterns.add(Pattern.compile(EXT_TOT + "mb", Pattern.CASE_INSENSITIVE | Pattern.LITERAL));
                storagePatterns.add(Pattern.compile(EXT_TOT + "kb", Pattern.CASE_INSENSITIVE | Pattern.LITERAL));
                storagePatterns.add(Pattern.compile(EXT_TOT + "b", Pattern.CASE_INSENSITIVE | Pattern.LITERAL));

                storagePatterns.add(Utils.patternNewline);

                storagePatterns.add(Pattern.compile(INT_AV, Pattern.CASE_INSENSITIVE | Pattern.LITERAL));
                storagePatterns.add(Pattern.compile(INT_TOT, Pattern.CASE_INSENSITIVE | Pattern.LITERAL));
                storagePatterns.add(Pattern.compile(EXT_AV, Pattern.CASE_INSENSITIVE | Pattern.LITERAL));
                storagePatterns.add(Pattern.compile(EXT_TOT, Pattern.CASE_INSENSITIVE | Pattern.LITERAL));
            }

            double iav = Utils.getAvailableInternalMemorySize(Utils.BYTE);
            double itot = Utils.getTotalInternalMemorySize(Utils.BYTE);
            double eav = Utils.getAvailableExternalMemorySize(Utils.BYTE);
            double etot = Utils.getTotalExternalMemorySize(Utils.BYTE);

            String copy = storageFormat;

            copy = storagePatterns.get(0).matcher(copy).replaceAll(Matcher.quoteReplacement(String.valueOf(Utils.formatSize((long) iav, Utils.TERA))));
            copy = storagePatterns.get(1).matcher(copy).replaceAll(Matcher.quoteReplacement(String.valueOf(Utils.formatSize((long) iav, Utils.GIGA))));
            copy = storagePatterns.get(2).matcher(copy).replaceAll(Matcher.quoteReplacement(String.valueOf(Utils.formatSize((long) iav, Utils.MEGA))));
            copy = storagePatterns.get(3).matcher(copy).replaceAll(Matcher.quoteReplacement(String.valueOf(Utils.formatSize((long) iav, Utils.KILO))));
            copy = storagePatterns.get(4).matcher(copy).replaceAll(Matcher.quoteReplacement(String.valueOf(Utils.formatSize((long) iav, Utils.BYTE))));
            copy = storagePatterns.get(5).matcher(copy).replaceAll(Matcher.quoteReplacement(String.valueOf(Utils.percentage(iav, itot))));

            copy = storagePatterns.get(6).matcher(copy).replaceAll(Matcher.quoteReplacement(String.valueOf(Utils.formatSize((long) itot, Utils.TERA))));
            copy = storagePatterns.get(7).matcher(copy).replaceAll(Matcher.quoteReplacement(String.valueOf(Utils.formatSize((long) itot, Utils.GIGA))));
            copy = storagePatterns.get(8).matcher(copy).replaceAll(Matcher.quoteReplacement(String.valueOf(Utils.formatSize((long) itot, Utils.MEGA))));
            copy = storagePatterns.get(9).matcher(copy).replaceAll(Matcher.quoteReplacement(String.valueOf(Utils.formatSize((long) itot, Utils.KILO))));
            copy = storagePatterns.get(10).matcher(copy).replaceAll(Matcher.quoteReplacement(String.valueOf(Utils.formatSize((long) itot, Utils.BYTE))));

            copy = storagePatterns.get(11).matcher(copy).replaceAll(Matcher.quoteReplacement(String.valueOf(Utils.formatSize((long) eav, Utils.TERA))));
            copy = storagePatterns.get(12).matcher(copy).replaceAll(Matcher.quoteReplacement(String.valueOf(Utils.formatSize((long) eav, Utils.GIGA))));
            copy = storagePatterns.get(13).matcher(copy).replaceAll(Matcher.quoteReplacement(String.valueOf(Utils.formatSize((long) eav, Utils.MEGA))));
            copy = storagePatterns.get(14).matcher(copy).replaceAll(Matcher.quoteReplacement(String.valueOf(Utils.formatSize((long) eav, Utils.KILO))));
            copy = storagePatterns.get(15).matcher(copy).replaceAll(Matcher.quoteReplacement(String.valueOf(Utils.formatSize((long) eav, Utils.BYTE))));
            copy = storagePatterns.get(16).matcher(copy).replaceAll(Matcher.quoteReplacement(String.valueOf(Utils.percentage(eav, etot))));

            copy = storagePatterns.get(17).matcher(copy).replaceAll(Matcher.quoteReplacement(String.valueOf(Utils.formatSize((long) etot, Utils.TERA))));
            copy = storagePatterns.get(18).matcher(copy).replaceAll(Matcher.quoteReplacement(String.valueOf(Utils.formatSize((long) etot, Utils.GIGA))));
            copy = storagePatterns.get(19).matcher(copy).replaceAll(Matcher.quoteReplacement(String.valueOf(Utils.formatSize((long) etot, Utils.MEGA))));
            copy = storagePatterns.get(20).matcher(copy).replaceAll(Matcher.quoteReplacement(String.valueOf(Utils.formatSize((long) etot, Utils.KILO))));
            copy = storagePatterns.get(21).matcher(copy).replaceAll(Matcher.quoteReplacement(String.valueOf(Utils.formatSize((long) etot, Utils.BYTE))));

            copy = storagePatterns.get(22).matcher(copy).replaceAll(Matcher.quoteReplacement(Utils.NEWLINE));

            copy = storagePatterns.get(23).matcher(copy).replaceAll(Matcher.quoteReplacement(String.valueOf(Utils.formatSize((long) iav, Utils.GIGA))));
            copy = storagePatterns.get(24).matcher(copy).replaceAll(Matcher.quoteReplacement(String.valueOf(Utils.formatSize((long) itot, Utils.GIGA))));
            copy = storagePatterns.get(25).matcher(copy).replaceAll(Matcher.quoteReplacement(String.valueOf(Utils.formatSize((long) eav, Utils.GIGA))));
            copy = storagePatterns.get(26).matcher(copy).replaceAll(Matcher.quoteReplacement(String.valueOf(Utils.formatSize((long) etot, Utils.GIGA))));

            updateText(Label.storage, Utils.span(mContext, copy, color, labelSizes[Label.storage.ordinal()]));

            handler.postDelayed(this, STORAGE_DELAY);
        }
    };

    private final SimpleDateFormat STATUS_TIME = new SimpleDateFormat("d MMM HH:mm");

    private AlarmRunnable alarmRunnable;
    private BroadcastReceiver alarmReceiver;
//    the next alarm, which is told when it changes, but "Fri 06:30" also has to become "06:30"
    private class AlarmRunnable implements Runnable {
        @Override
        public void run() {
            AlarmManager.AlarmClockInfo next = ((AlarmManager) mContext.getSystemService(Context.ALARM_SERVICE)).getNextAlarmClock();
            String text = NextAlarm.text(next == null ? null : next.getTriggerTime(), System.currentTimeMillis(), android.text.format.DateFormat.is24HourFormat(mContext));
            updateText(Label.alarm, Utils.span(mContext, text, XMLPrefsManager.getColor(Theme.time_color), labelSizes[Label.alarm.ordinal()]));
            if(handler == null) return;
            handler.removeCallbacks(this);
            handler.postDelayed(this, 60 * 1000);
        }
    }

    private TimeRunnable timeRunnable;
    private class TimeRunnable implements Runnable {

        boolean active;

        @Override
        public void run() {
            if(!active) {
                active = true;
            }

//            the year and the seconds don't fit beside everything else
            CharSequence time = XMLPrefsManager.get(Behavior.time_format).equals(Behavior.time_format.defaultValue())
                    ? Utils.span(mContext, STATUS_TIME.format(new java.util.Date()), XMLPrefsManager.getColor(Theme.time_color), labelSizes[Label.time.ordinal()])
                    : TimeManager.instance.getCharSequence(mContext, labelSizes[Label.time.ordinal()], "%t0");
            updateText(Label.time, time);
            handler.postDelayed(this, TIME_DELAY);
        }
    };

    private ActivityManager.MemoryInfo memory;
    private ActivityManager activityManager;

    private RamRunnable ramRunnable;
    private class RamRunnable implements Runnable {
        private final String AV = "%av";
        private final String TOT = "%tot";

        List<Pattern> ramPatterns;
        String ramFormat;

        int color;

        @Override
        public void run() {
            if(ramFormat == null) {
                ramFormat = statusFormat(Behavior.ram_format, "ram %avgbG free");

                color = XMLPrefsManager.getColor(Theme.ram_color);
            }

            if(ramPatterns == null) {
                ramPatterns = new ArrayList<>();

                ramPatterns.add(Pattern.compile(AV + "tb", Pattern.CASE_INSENSITIVE | Pattern.LITERAL));
                ramPatterns.add(Pattern.compile(AV + "gb", Pattern.CASE_INSENSITIVE | Pattern.LITERAL));
                ramPatterns.add(Pattern.compile(AV + "mb", Pattern.CASE_INSENSITIVE | Pattern.LITERAL));
                ramPatterns.add(Pattern.compile(AV + "kb", Pattern.CASE_INSENSITIVE | Pattern.LITERAL));
                ramPatterns.add(Pattern.compile(AV + "b", Pattern.CASE_INSENSITIVE | Pattern.LITERAL));
                ramPatterns.add(Pattern.compile(AV + "%", Pattern.CASE_INSENSITIVE | Pattern.LITERAL));

                ramPatterns.add(Pattern.compile(TOT + "tb", Pattern.CASE_INSENSITIVE | Pattern.LITERAL));
                ramPatterns.add(Pattern.compile(TOT + "gb", Pattern.CASE_INSENSITIVE | Pattern.LITERAL));
                ramPatterns.add(Pattern.compile(TOT + "mb", Pattern.CASE_INSENSITIVE | Pattern.LITERAL));
                ramPatterns.add(Pattern.compile(TOT + "kb", Pattern.CASE_INSENSITIVE | Pattern.LITERAL));
                ramPatterns.add(Pattern.compile(TOT + "b", Pattern.CASE_INSENSITIVE | Pattern.LITERAL));

                ramPatterns.add(Utils.patternNewline);
            }

            String copy = ramFormat;

            double av = Utils.freeRam(activityManager, memory);
            double tot = Utils.totalRam() * 1024L;

            copy = ramPatterns.get(0).matcher(copy).replaceAll(Matcher.quoteReplacement(String.valueOf(Utils.formatSize((long) av, Utils.TERA))));
            copy = ramPatterns.get(1).matcher(copy).replaceAll(Matcher.quoteReplacement(String.valueOf(Utils.formatSize((long) av, Utils.GIGA))));
            copy = ramPatterns.get(2).matcher(copy).replaceAll(Matcher.quoteReplacement(String.valueOf(Utils.formatSize((long) av, Utils.MEGA))));
            copy = ramPatterns.get(3).matcher(copy).replaceAll(Matcher.quoteReplacement(String.valueOf(Utils.formatSize((long) av, Utils.KILO))));
            copy = ramPatterns.get(4).matcher(copy).replaceAll(Matcher.quoteReplacement(String.valueOf(Utils.formatSize((long) av, Utils.BYTE))));
            copy = ramPatterns.get(5).matcher(copy).replaceAll(Matcher.quoteReplacement(String.valueOf(Utils.percentage(av, tot))));

            copy = ramPatterns.get(6).matcher(copy).replaceAll(Matcher.quoteReplacement(String.valueOf(Utils.formatSize((long) tot, Utils.TERA))));
            copy = ramPatterns.get(7).matcher(copy).replaceAll(Matcher.quoteReplacement(String.valueOf(Utils.formatSize((long) tot, Utils.GIGA))));
            copy = ramPatterns.get(8).matcher(copy).replaceAll(Matcher.quoteReplacement(String.valueOf(Utils.formatSize((long) tot, Utils.MEGA))));
            copy = ramPatterns.get(9).matcher(copy).replaceAll(Matcher.quoteReplacement(String.valueOf(Utils.formatSize((long) tot, Utils.KILO))));
            copy = ramPatterns.get(10).matcher(copy).replaceAll(Matcher.quoteReplacement(String.valueOf(Utils.formatSize((long) tot, Utils.BYTE))));

            copy = ramPatterns.get(11).matcher(copy).replaceAll(Matcher.quoteReplacement(Utils.NEWLINE));

            updateText(Label.ram, Utils.span(mContext, copy, color, labelSizes[Label.ram.ordinal()]));

            handler.postDelayed(this, RAM_DELAY);
        }
    };

    private NetworkRunnable networkRunnable;
    private MobileNetwork mobileNetwork;
    private class NetworkRunnable implements Runnable {
//        %() -> wifi
//        %[] -> data
//        %{} -> bluetooth

        final String zero = "0";
        final String one = "1";
        final String on = "on";
        final String off = "off";
        final String ON = on.toUpperCase();
        final String OFF = off.toUpperCase();
        final String _true = "true";
        final String _false = "false";
        final String TRUE = _true.toUpperCase();
        final String FALSE = _false.toUpperCase();

        final Pattern w0 = Pattern.compile("%w0", Pattern.CASE_INSENSITIVE | Pattern.LITERAL);
        final Pattern w1 = Pattern.compile("%w1", Pattern.CASE_INSENSITIVE | Pattern.LITERAL);
        final Pattern w2 = Pattern.compile("%w2", Pattern.CASE_INSENSITIVE | Pattern.LITERAL);
        final Pattern w3 = Pattern.compile("%w3", Pattern.CASE_INSENSITIVE | Pattern.LITERAL);
        final Pattern w4 = Pattern.compile("%w4", Pattern.CASE_INSENSITIVE | Pattern.LITERAL);
        final Pattern wn = Pattern.compile("%wn", Pattern.CASE_INSENSITIVE | Pattern.LITERAL);
        final Pattern d0 = Pattern.compile("%d0", Pattern.CASE_INSENSITIVE | Pattern.LITERAL);
        final Pattern d1 = Pattern.compile("%d1", Pattern.CASE_INSENSITIVE | Pattern.LITERAL);
        final Pattern d2 = Pattern.compile("%d2", Pattern.CASE_INSENSITIVE | Pattern.LITERAL);
        final Pattern d3 = Pattern.compile("%d3", Pattern.CASE_INSENSITIVE | Pattern.LITERAL);
        final Pattern d4 = Pattern.compile("%d4", Pattern.CASE_INSENSITIVE | Pattern.LITERAL);
        final Pattern b0 = Pattern.compile("%b0", Pattern.CASE_INSENSITIVE | Pattern.LITERAL);
        final Pattern b1 = Pattern.compile("%b1", Pattern.CASE_INSENSITIVE | Pattern.LITERAL);
        final Pattern b2 = Pattern.compile("%b2", Pattern.CASE_INSENSITIVE | Pattern.LITERAL);
        final Pattern b3 = Pattern.compile("%b3", Pattern.CASE_INSENSITIVE | Pattern.LITERAL);
        final Pattern b4 = Pattern.compile("%b4", Pattern.CASE_INSENSITIVE | Pattern.LITERAL);
        final Pattern ip4 = Pattern.compile("%ip4", Pattern.CASE_INSENSITIVE | Pattern.LITERAL);
        final Pattern ip6 = Pattern.compile("%ip6", Pattern.CASE_INSENSITIVE | Pattern.LITERAL);
        final Pattern dt = Pattern.compile("%dt", Pattern.CASE_INSENSITIVE | Pattern.LITERAL);
        final Pattern op = Pattern.compile("%op", Pattern.CASE_INSENSITIVE | Pattern.LITERAL);

        Pattern optionalWifi, optionalData, optionalBluetooth;

        String format, optionalValueSeparator;
        int color;

        WifiManager wifiManager;
        BluetoothAdapter mBluetoothAdapter;

        ConnectivityManager connectivityManager;

        Class cmClass;
        Method method;

        int maxDepth;
        int updateTime;

        @Override
        public void run() {
            if (format == null) {
                format = statusFormat(Behavior.network_info_format, "%(wifi %wn/%[%op %dt/offline])");
                color = XMLPrefsManager.getColor(Theme.network_info_color);
                maxDepth = XMLPrefsManager.getInt(Behavior.max_optional_depth);

                updateTime = XMLPrefsManager.getInt(Behavior.network_info_update_ms);
                if (updateTime < 1000)
                    updateTime = Integer.parseInt(Behavior.network_info_update_ms.defaultValue());

                connectivityManager = (ConnectivityManager) mContext.getSystemService(Context.CONNECTIVITY_SERVICE);
                wifiManager = (WifiManager) mContext.getApplicationContext().getSystemService(Context.WIFI_SERVICE);
                mBluetoothAdapter = BluetoothAdapter.getDefaultAdapter();

                optionalValueSeparator = "\\" + XMLPrefsManager.get(Behavior.optional_values_separator);

                String wifiRegex = "%\\(([^" + optionalValueSeparator + "]*)" + optionalValueSeparator + "([^)]*)\\)";
                String dataRegex = "%\\[([^" + optionalValueSeparator + "]*)" + optionalValueSeparator + "([^\\]]*)\\]";
                String bluetoothRegex = "%\\{([^" + optionalValueSeparator + "]*)" + optionalValueSeparator + "([^}]*)\\}";

                optionalWifi = Pattern.compile(wifiRegex, Pattern.CASE_INSENSITIVE);
                optionalBluetooth = Pattern.compile(bluetoothRegex, Pattern.CASE_INSENSITIVE);
                optionalData = Pattern.compile(dataRegex, Pattern.CASE_INSENSITIVE);

                try {
                    cmClass = Class.forName(connectivityManager.getClass().getName());
                    method = cmClass.getDeclaredMethod("getMobileDataEnabled");
                    method.setAccessible(true);
                } catch (Exception e) {
                    cmClass = null;
                    method = null;
                }
            }

//            wifi
            boolean wifiOn = false;
            String wifiName = null;

            if (connectivityManager != null) {
                NetworkCapabilities capabilities = null;
                Network activeNetwork = connectivityManager.getActiveNetwork();
                if (activeNetwork != null) {
                    capabilities = connectivityManager.getNetworkCapabilities(activeNetwork);
                }

                if (capabilities != null && capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
                    wifiOn = capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                            || capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
                            || capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_CAPTIVE_PORTAL);
                } else {
                    NetworkInfo wifiInfo = connectivityManager.getNetworkInfo(ConnectivityManager.TYPE_WIFI);
                    wifiOn = wifiInfo != null && wifiInfo.isConnected();
                }
            }

            if (wifiOn && wifiManager != null) {
                WifiInfo connectionInfo = wifiManager.getConnectionInfo();
                if (connectionInfo != null) {
                    wifiName = connectionInfo.getSSID();
                }
            }

//            mobile data
            boolean mobileOn = false;
            try {
                mobileOn = method != null && connectivityManager != null && (Boolean) method.invoke(connectivityManager);
            } catch (Exception e) {
            }

//            it can be switched on without a connection, as in flight mode
            if (connectivityManager != null && connectivityManager.getActiveNetwork() == null) mobileOn = false;

            mobileNetwork.refresh();

//            bluetooth
            boolean bluetoothOn = mBluetoothAdapter != null && mBluetoothAdapter.isEnabled();

            String copy = format;

            if (maxDepth > 0) {
                copy = apply(1, copy, new boolean[]{wifiOn, mobileOn, bluetoothOn}, optionalWifi, optionalData, optionalBluetooth);
                copy = apply(1, copy, new boolean[]{mobileOn, wifiOn, bluetoothOn}, optionalData, optionalWifi, optionalBluetooth);
                copy = apply(1, copy, new boolean[]{bluetoothOn, wifiOn, mobileOn}, optionalBluetooth, optionalWifi, optionalData);
            }

            copy = w0.matcher(copy).replaceAll(wifiOn ? one : zero);
            copy = w1.matcher(copy).replaceAll(wifiOn ? on : off);
            copy = w2.matcher(copy).replaceAll(wifiOn ? ON : OFF);
            copy = w3.matcher(copy).replaceAll(wifiOn ? _true : _false);
            copy = w4.matcher(copy).replaceAll(wifiOn ? TRUE : FALSE);
            //            Android only tells the name to apps that may know the location
            boolean nameKnown = wifiName != null && !wifiName.equals(WifiManager.UNKNOWN_SSID);
            copy = wn.matcher(copy).replaceAll(nameKnown ? Matcher.quoteReplacement(wifiName.replaceAll("\"", Utils.EMPTYSTRING)) : Utils.EMPTYSTRING);
            copy = d0.matcher(copy).replaceAll(mobileOn ? one : zero);
            copy = d1.matcher(copy).replaceAll(mobileOn ? on : off);
            copy = d2.matcher(copy).replaceAll(mobileOn ? ON : OFF);
            copy = d3.matcher(copy).replaceAll(mobileOn ? _true : _false);
            copy = d4.matcher(copy).replaceAll(mobileOn ? TRUE : FALSE);
            copy = b0.matcher(copy).replaceAll(bluetoothOn ? one : zero);
            copy = b1.matcher(copy).replaceAll(bluetoothOn ? on : off);
            copy = b2.matcher(copy).replaceAll(bluetoothOn ? ON : OFF);
            copy = b3.matcher(copy).replaceAll(bluetoothOn ? _true : _false);
            copy = b4.matcher(copy).replaceAll(bluetoothOn ? TRUE : FALSE);
            copy = ip4.matcher(copy).replaceAll(NetworkUtils.getIPAddress(true));
            copy = ip6.matcher(copy).replaceAll(NetworkUtils.getIPAddress(false));
            copy = dt.matcher(copy).replaceAll(mobileOn ? mobileNetwork.getGeneration() : Utils.EMPTYSTRING);
            copy = op.matcher(copy).replaceAll(mobileOn ? Matcher.quoteReplacement(mobileNetwork.getOperator()) : Utils.EMPTYSTRING);
            copy = Utils.patternNewline.matcher(copy).replaceAll(Utils.NEWLINE);

            updateText(Label.network, Utils.span(mContext, copy.trim(), color, labelSizes[Label.network.ordinal()]));
            if(handler == null) return;
            handler.removeCallbacks(this);
            handler.postDelayed(this, updateTime);
        }

        private String apply(int depth, String s, boolean[] on, Pattern... ps) {

            if(ps.length == 0) return s;

            Matcher m = ps[0].matcher(s);
            while (m.find()) {
                if(m.groupCount() < 2) {
                    s = s.replace(m.group(0), Utils.EMPTYSTRING);
                    continue;
                }

                String g1 = m.group(1);
                String g2 = m.group(2);

                if(depth < maxDepth) {
                    for(int c = 0; c < ps.length - 1; c++) {

                        boolean[] subOn = new boolean[on.length - 1];
                        subOn[0] = on[c+1];

                        Pattern[] subPs = new Pattern[ps.length - 1];
                        subPs[0] = ps[c+1];

                        for(int j = 1, k = 1; j < subOn.length; j++, k++) {
                            if(k == c+1) {
                                j--;
                                continue;
                            }

                            subOn[j] = on[k];
                            subPs[j] = ps[k];
                        }

                        g1 = apply(depth + 1, g1, subOn, subPs);
                        g2 = apply(depth + 1, g2, subOn, subPs);
                    }
                }

                s = s.replace(m.group(0), on[0] ? g1 : g2);
            }

            return s;
        }
    }

    private WeatherRunnable weatherRunnable;
    private int weatherColor;
    boolean showWeatherUpdate;

//    where the phone was last; it can't be asked while something else is on screen
    private static Position lastPlace;

    private class WeatherRunnable implements Runnable {
        private static final int RETRY = 5 * 60;

        @Override
        public void run() {
            again(XMLPrefsManager.getInt(Behavior.weather_update_time));

            Position chosen = Places.INSTANCE.getChosen();
            if(chosen != null) new Thread(() -> ask(chosen)).start();
            else Whereabouts.find((Activity) mContext, (place, problem) -> {
                if(place != null) lastPlace = place;

                if(lastPlace != null) ask(lastPlace);
                else {
                    LocalBroadcastManager.getInstance(mContext.getApplicationContext())
                            .sendBroadcast(new Intent(ACTION_WEATHER).putExtra(XMLPrefsManager.VALUE_ATTRIBUTE, mContext.getString(problem)));
                    again(RETRY);
                }
            });
        }

        private void again(int seconds) {
            Handler h = handler;
            if(h == null) return;

            h.removeCallbacks(this);
            if(XMLPrefsManager.getBoolean(Behavior.weather_auto_update)) h.postDelayed(this, Math.max(seconds, 60) * 1000L);
        }

        private void ask(Position place) {
            place = Places.named(mContext, place);

            Intent i = new Intent(HTMLExtractManager.ACTION_WEATHER);
            i.putExtra(XMLPrefsManager.VALUE_ATTRIBUTE, place.toString());
            i.putExtra(HTMLExtractManager.BROADCAST_COUNT, HTMLExtractManager.broadcastCount);
            LocalBroadcastManager.getInstance(mContext.getApplicationContext()).sendBroadcast(i);
        }
    }

    private void updateText(Label l, CharSequence s) {
        Place place;
        switch (l) {
            case device: place = Place.Session; break;
            case network: place = Place.Start; break;
            case alarm: case battery: case time: place = Place.Main; break;
            case notes: place = Place.Notes; break;
            default: place = Place.More;
        }

//        a status line is one line
        while(place != Place.Notes && TextUtils.indexOf(s, Utils.NEWLINE) != -1) s = TextUtils.replace(s, new String[] {Utils.NEWLINE}, new CharSequence[] {"  "});

        state.setStatus(l.name(), place, labelIndexes[l.ordinal()], s);
    }

    private SuggestionsManager suggestionsManager;

    private String doubleTapCmd;
    private boolean lockOnDbTap;

    private BroadcastReceiver receiver;

    public MainPack pack;

    private boolean clearOnLock;

    protected UIManager(final Context context, final ViewGroup rootView, MainPack mainPack, boolean canApplyTheme, CommandExecuter executer) {

        IntentFilter filter = new IntentFilter();
        filter.addAction(ACTION_UPDATE_SUGGESTIONS);
        filter.addAction(ACTION_UPDATE_HINT);
        filter.addAction(ACTION_ROOT);
        filter.addAction(ACTION_NOROOT);
        filter.addAction(ACTION_LOGTOFILE);
        filter.addAction(ACTION_CLEAR);
        filter.addAction(ACTION_WEATHER);
        filter.addAction(ACTION_WEATHER_MANUAL_UPDATE);

        receiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                String action = intent.getAction();

                if(action.equals(ACTION_UPDATE_SUGGESTIONS)) {
                    if(suggestionsManager != null) suggestionsManager.requestSuggestion(mTerminalAdapter.getInput());
                } else if(action.equals(ACTION_UPDATE_HINT)) {
                    mTerminalAdapter.setDefaultHint();
                } else if(action.equals(ACTION_ROOT)) {
                    mTerminalAdapter.onRoot();
                } else if(action.equals(ACTION_NOROOT)) {
                    mTerminalAdapter.onStandard();
                } else if(action.equals(ACTION_LOGTOFILE)) {
                    String fileName = intent.getStringExtra(FILE_NAME);
                    if(fileName == null || fileName.contains(File.separator)) return;

                    File file = new File(Utils.getFolder(), fileName);
                    if(file.exists()) file.delete();

                    try {
                        file.createNewFile();

                        FileOutputStream fos = new FileOutputStream(file);
                        fos.write(mTerminalAdapter.getTerminalText().getBytes());

                        Utils.sendOutput(context, "Logged to " + file.getAbsolutePath());
                    } catch (Exception e) {
                        Utils.sendOutput(ThemeEngine.errorColor(), context, e.toString());
                    }
                } else if(action.equals(ACTION_CLEAR)) {
                    mTerminalAdapter.clear();
                    if (suggestionsManager != null)
                        suggestionsManager.requestSuggestion(mTerminalAdapter.getInput());
                } else if(action.equals(ACTION_WEATHER)) {
                    Calendar c = Calendar.getInstance();

                    CharSequence s = intent.getCharSequenceExtra(XMLPrefsManager.VALUE_ATTRIBUTE);
                    if(s == null) s = intent.getStringExtra(XMLPrefsManager.VALUE_ATTRIBUTE);
                    if(s == null) return;

                    s = Utils.span(context, s, weatherColor, labelSizes[Label.weather.ordinal()]);

                    String compact = intent.getStringExtra(WEATHER_SHORT);
                    updateText(Label.weather, compact == null ? s : Utils.span(context, compact, weatherColor, labelSizes[Label.weather.ordinal()]));

                    if(showWeatherUpdate) {
                        // Output only the formatted weather line (location + condition + temperature)
                        Utils.sendOutput(context, s.toString(), TerminalManager.CATEGORY_OUTPUT);
                    }
                } else if(action.equals(ACTION_WEATHER_MANUAL_UPDATE)) {
                    if(weatherRunnable != null) handler.post(weatherRunnable);
                }
            }
        };

        LocalBroadcastManager.getInstance(context.getApplicationContext()).registerReceiver(receiver, filter);

        policy = (DevicePolicyManager) context.getSystemService(Context.DEVICE_POLICY_SERVICE);
        component = new ComponentName(context, PolicyReceiver.class);

        mContext = context;

        preferences = mContext.getSharedPreferences(PREFS_NAME, 0);

        handler = new Handler();

        imm = (InputMethodManager) mContext.getSystemService(Context.INPUT_METHOD_SERVICE);

        this.rootView = rootView;
        backgroundOption = !XMLPrefsManager.getBoolean(Ui.system_wallpaper) || !canApplyTheme ? Theme.bg_color : Theme.overlay_color;
        rootView.setBackgroundColor(XMLPrefsManager.getCurrentColor(backgroundOption));

        clearOnLock = XMLPrefsManager.getBoolean(Behavior.clear_on_lock);

        lockOnDbTap = XMLPrefsManager.getBoolean(Behavior.double_tap_lock);
        doubleTapCmd = XMLPrefsManager.get(Behavior.double_tap_cmd);
        int[] displayMargins = getListOfIntValues(XMLPrefsManager.get(Ui.display_margin_mm), 4, 0);
        DisplayMetrics metrics = mContext.getResources().getDisplayMetrics();
        rootView.setPadding(Utils.mmToPx(metrics, displayMargins[0]), Utils.mmToPx(metrics, displayMargins[1]), Utils.mmToPx(metrics, displayMargins[2]), Utils.mmToPx(metrics, displayMargins[3]));

        labelSizes[Label.time.ordinal()] = XMLPrefsManager.getInt(Ui.time_size);
        labelSizes[Label.alarm.ordinal()] = labelSizes[Label.time.ordinal()];
        labelSizes[Label.ram.ordinal()] = XMLPrefsManager.getInt(Ui.ram_size);
        labelSizes[Label.battery.ordinal()] = XMLPrefsManager.getInt(Ui.battery_size);
        labelSizes[Label.storage.ordinal()] = XMLPrefsManager.getInt(Ui.storage_size);
        labelSizes[Label.network.ordinal()] = XMLPrefsManager.getInt(Ui.network_size);
        labelSizes[Label.notes.ordinal()] = XMLPrefsManager.getInt(Ui.notes_size);
        labelSizes[Label.device.ordinal()] = XMLPrefsManager.getInt(Ui.device_size);
        labelSizes[Label.weather.ordinal()] = XMLPrefsManager.getInt(Ui.weather_size);
        labelSizes[Label.unlock.ordinal()] = XMLPrefsManager.getInt(Ui.unlock_size);

        boolean[] show = new boolean[Label.values().length];
        show[Label.notes.ordinal()] = XMLPrefsManager.getBoolean(Ui.show_notes);
        show[Label.ram.ordinal()] = XMLPrefsManager.getBoolean(Ui.show_ram);
        show[Label.device.ordinal()] = XMLPrefsManager.getBoolean(Ui.show_device_name);
        show[Label.time.ordinal()] = XMLPrefsManager.getBoolean(Ui.show_time);
        show[Label.alarm.ordinal()] = XMLPrefsManager.getBoolean(Ui.show_alarm);
        show[Label.battery.ordinal()] = XMLPrefsManager.getBoolean(Ui.show_battery);
        show[Label.network.ordinal()] = XMLPrefsManager.getBoolean(Ui.show_network_info);
        show[Label.storage.ordinal()] = XMLPrefsManager.getBoolean(Ui.show_storage_info);
        show[Label.weather.ordinal()] = XMLPrefsManager.getBoolean(Ui.show_weather);
        show[Label.unlock.ordinal()] = XMLPrefsManager.getBoolean(Ui.show_unlock_counter);

        labelIndexes[Label.notes.ordinal()] = XMLPrefsManager.getFloat(Ui.notes_index);
        labelIndexes[Label.ram.ordinal()] = XMLPrefsManager.getFloat(Ui.ram_index);
        labelIndexes[Label.device.ordinal()] = XMLPrefsManager.getFloat(Ui.device_index);
        labelIndexes[Label.time.ordinal()] = XMLPrefsManager.getFloat(Ui.time_index);
        labelIndexes[Label.battery.ordinal()] = XMLPrefsManager.getFloat(Ui.battery_index);
        labelIndexes[Label.network.ordinal()] = XMLPrefsManager.getFloat(Ui.network_index);
        labelIndexes[Label.storage.ordinal()] = XMLPrefsManager.getFloat(Ui.storage_index);
        labelIndexes[Label.weather.ordinal()] = XMLPrefsManager.getFloat(Ui.weather_index);
        labelIndexes[Label.unlock.ordinal()] = XMLPrefsManager.getFloat(Ui.unlock_index);

        if (show[Label.ram.ordinal()]) {
            ramRunnable = new RamRunnable();

            memory = new ActivityManager.MemoryInfo();
            activityManager = (ActivityManager) context.getSystemService(Activity.ACTIVITY_SERVICE);
            handler.post(ramRunnable);
        }

        if(show[Label.storage.ordinal()]) {
            storageRunnable = new StorageRunnable();
            handler.post(storageRunnable);
        }

        if (show[Label.device.ordinal()]) {
            Pattern USERNAME = Pattern.compile("%u", Pattern.CASE_INSENSITIVE | Pattern.LITERAL);
            Pattern DV = Pattern.compile("%d", Pattern.CASE_INSENSITIVE | Pattern.LITERAL);

            String deviceFormat = statusFormat(Behavior.device_format, "%d");

            String username = XMLPrefsManager.get(Ui.username);
            String deviceName = XMLPrefsManager.get(Ui.deviceName);
            if (deviceName == null || deviceName.length() == 0) {
                deviceName = Build.DEVICE;
            }

            deviceFormat = USERNAME.matcher(deviceFormat).replaceAll(Matcher.quoteReplacement(username != null ? username : "null"));
            deviceFormat = DV.matcher(deviceFormat).replaceAll(Matcher.quoteReplacement(deviceName));
            deviceFormat = Utils.patternNewline.matcher(deviceFormat).replaceAll(Matcher.quoteReplacement(Utils.NEWLINE));

            updateText(Label.device, Utils.span(mContext, deviceFormat, XMLPrefsManager.getColor(Theme.device_color), labelSizes[Label.device.ordinal()]));
        }

//        before the battery
        labelIndexes[Label.alarm.ordinal()] = labelIndexes[Label.battery.ordinal()] - 0.5f;
        if(show[Label.alarm.ordinal()]) {
            alarmRunnable = new AlarmRunnable();
            alarmReceiver = new BroadcastReceiver() {
                @Override
                public void onReceive(Context c, Intent intent) {
                    if(handler != null) handler.post(alarmRunnable);
                }
            };
            androidx.core.content.ContextCompat.registerReceiver(context, alarmReceiver, new IntentFilter(AlarmManager.ACTION_NEXT_ALARM_CLOCK_CHANGED), androidx.core.content.ContextCompat.RECEIVER_NOT_EXPORTED);
            handler.post(alarmRunnable);
        }

        if(show[Label.time.ordinal()]) {
            timeRunnable = new TimeRunnable();
            handler.post(timeRunnable);
        }

        if(show[Label.battery.ordinal()]) {
            batteryUpdate = new BatteryUpdate();

            mediumPercentage = XMLPrefsManager.getInt(Behavior.battery_medium);
            lowPercentage = XMLPrefsManager.getInt(Behavior.battery_low);

            batteryReceiver = Utils.registerBatteryReceiver(context, batteryUpdate);
        } else {
            batteryUpdate = null;
        }

        if(show[Label.network.ordinal()]) {
            networkRunnable = new NetworkRunnable();
            mobileNetwork = new MobileNetwork(context, () -> { if(handler != null) handler.post(networkRunnable); });
            handler.post(networkRunnable);
        }

        notesManager = new NotesManager(context);
        if(show[Label.notes.ordinal()]) {
            notesRunnable = new NotesRunnable();
            handler.post(notesRunnable);
        }

        if(show[Label.weather.ordinal()]) {
            weatherRunnable = new WeatherRunnable();

            weatherColor = XMLPrefsManager.getColor(Theme.weather_color);

            showWeatherUpdate = XMLPrefsManager.getBoolean(Behavior.show_weather_updates);
            handler.post(weatherRunnable);
        }

        if(show[Label.unlock.ordinal()]) {
            unlockTimes = preferences.getInt(UNLOCK_KEY, 0);

            unlockColor = XMLPrefsManager.getColor(Theme.unlock_counter_color);
            unlockFormat = statusFormat(Behavior.unlock_counter_format, "unlocked %cx");
            notAvailableText = XMLPrefsManager.get(Behavior.not_available_text);
            unlockTimeDivider = XMLPrefsManager.get(Behavior.unlock_time_divider);
            unlockTimeDivider = Utils.patternNewline.matcher(unlockTimeDivider).replaceAll(Utils.NEWLINE);

            String start = XMLPrefsManager.get(Behavior.unlock_counter_cycle_start);
            Pattern p = Pattern.compile("(\\d{1,2}).(\\d{1,2})");
            Matcher m = p.matcher(start);
            if(!m.find()) {
                m = p.matcher(Behavior.unlock_counter_cycle_start.defaultValue());
                m.find();
            }

            unlockHour = Integer.parseInt(m.group(1));
            unlockMinute = Integer.parseInt(m.group(2));

            unlockTimeOrder = XMLPrefsManager.getInt(Behavior.unlock_time_order);

            nextUnlockCycleRestart = preferences.getLong(NEXT_UNLOCK_CYCLE_RESTART, 0);

//            how many unlock times the format shows, if any
            m = timePattern.matcher(unlockFormat);
            int times = 1;
            if(m.find() && m.group(3) != null) times = Math.max(1, Integer.parseInt(m.group(3)));

            lastUnlocks = new long[times];
            Arrays.fill(lastUnlocks, -1);

            handler.post(unlockTimeRunnable);
        }
        if(show[Label.unlock.ordinal()] || clearOnLock) registerLockReceiver();

        mTerminalAdapter = new TerminalManager(context, state, mainPack, executer);
        if(XMLPrefsManager.getBoolean(Suggestions.show_suggestions)) {
            suggestionsManager = new SuggestionsManager(state, mainPack, mTerminalAdapter);
        }

//        popup menus need a view to open from; this one is moved to where the finger is
        anchor = new View(context);
        rootView.addView(anchor, new ViewGroup.LayoutParams(1, 1));
        ((Activity) context).registerForContextMenu(anchor);

        TerminalUi.show(rootView, state, () -> new TerminalStyle(context, mainPack.appsManager.groups), mTerminalAdapter::getPromptPrefix, new Actions());
    }

    private final ViewGroup rootView;
    private final Theme backgroundOption;

//    the theme changed
    public void restyle() {
        Utils.cancelFont();
        rootView.setBackgroundColor(XMLPrefsManager.getCurrentColor(backgroundOption));
        mTerminalAdapter.updatePrompt();
        state.restyle();
    }

    public void openPicker(Picker picker) {
        closePicker();
        state.setPicker(picker);
        closeKeyboard();
    }

//    without picking anything; false if it wasn't open
    public boolean closePicker() {
        Picker picker = state.getPicker();
        if(picker == null) return false;

        state.setPicker(null);
        picker.cancel();
        return true;
    }

    private final View anchor;

    private View anchorAt(float x, float y) {
        anchor.setX(x);
        anchor.setY(y);
        return anchor;
    }

    private class Actions implements TerminalActions {
        private final boolean doubleTapDoesSomething = lockOnDbTap || (doubleTapCmd != null && doubleTapCmd.length() > 0);

        @Override public void submit() { mTerminalAdapter.simulateEnter(); }
        @Override public void previousCommand() { mTerminalAdapter.onBackPressed(); }
        @Override public void nextCommand() { mTerminalAdapter.onNextPressed(); }
        @Override public void paste() { mTerminalAdapter.paste(); }
        @Override public void clearInput() { mTerminalAdapter.setInput(Utils.EMPTYSTRING); }
        @Override public void clearScreen() { mTerminalAdapter.clear(); }

        @Override
        public void inputChanged(String text) {
            if(suggestionsManager != null) suggestionsManager.requestSuggestion(text);
        }

        @Override
        public void complete() {
            if(suggestionsManager != null) suggestionsManager.completeFirst();
        }

        @Override
        public void use(SuggestionsManager.Suggestion suggestion) {
            suggestionsManager.clickSuggestion(suggestion);
        }

        @Override
        public void longPress(SuggestionsManager.Suggestion suggestion, float x, float y) {
            anchorAt(x, y).setTag(R.id.suggestion_id, suggestion);
            anchor.showContextMenu();
        }

        @Override
        public boolean tap(CharSequence text, int offset) {
            ClickableSpan span = TerminalText.clickableAt(text, offset);
            if(span == null) return false;
            span.onClick(anchor);
            return true;
        }

        @Override
        public boolean longPress(CharSequence text, int offset, float x, float y) {
            ClickableSpan span = TerminalText.clickableAt(text, offset);
            if(!(span instanceof LongClickableSpan)) return false;
            ((LongClickableSpan) span).onLongClick(anchorAt(x, y));
            return true;
        }

        @Override
        public void pick() {
            Picker picker = state.getPicker();
            if(picker == null) return;

            state.setPicker(null);
            picker.pick();
        }

        @Override
        public void closePicker() {
            UIManager.this.closePicker();
        }

        @Override
        public void copyOutput(Entry entry) {
            String output = entry.isCommand() ? state.outputOf(entry) : entry.getBlock() == 0 ? entry.getText().toString() : state.outputOf(entry);
            if(output.length() == 0) return;
            ClipboardManager clipboard = (ClipboardManager) mContext.getSystemService(Context.CLIPBOARD_SERVICE);
            clipboard.setPrimaryClip(ClipData.newPlainText("output", output));
//            newer versions say so themselves
            if(Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) Toast.makeText(mContext, R.string.copied, Toast.LENGTH_SHORT).show();
        }

        @Override
        public Runnable getDoubleTap() {
            return doubleTapDoesSomething ? UIManager.this::onDoubleTap : null;
        }
    }

    private void onDoubleTap() {
        if(doubleTapCmd != null && doubleTapCmd.length() > 0) {
            String input = mTerminalAdapter.getInput();
            mTerminalAdapter.setInput(doubleTapCmd);
            mTerminalAdapter.simulateEnter();
            mTerminalAdapter.setInput(input);
        }

        if(lockOnDbTap) {
            if(policy.isAdminActive(component)) policy.lockNow();
            else mContext.startActivity(Utils.requestAdmin(component, mContext.getString(R.string.admin_permission)));
        }
    }

    public static int[] getListOfIntValues(String values, int length, int defaultValue) {
        int[] is = new int[length];
        values = removeSquareBrackets(values);
        String[] split = values.split(",");
        int c = 0;
        for(; c < Math.min(split.length, length); c++) {
            try {
                is[c] = Integer.parseInt(split[c]);
            } catch (Exception e) {
                is[c] = defaultValue;
            }
        }
        while(c < length) is[c++] = defaultValue;

        return is;
    }

    private static Pattern sbPattern = Pattern.compile("[\\[\\]\\s]");
    private static String removeSquareBrackets(String s) {
        return sbPattern.matcher(s).replaceAll(Utils.EMPTYSTRING);
    }

    public void dispose() {
        if(handler != null) {
            handler.removeCallbacksAndMessages(null);
            handler = null;
        }

        if(suggestionsManager != null) suggestionsManager.dispose();
        mTerminalAdapter.dispose();
        if(notesManager != null) notesManager.dispose(mContext);
        LocalBroadcastManager.getInstance(mContext.getApplicationContext()).unregisterReceiver(receiver);
        if(batteryReceiver != null) mContext.unregisterReceiver(batteryReceiver);
        if(alarmReceiver != null) mContext.unregisterReceiver(alarmReceiver);

        if(mobileNetwork != null) mobileNetwork.stop();

        Utils.cancelFont();

        unregisterLockReceiver();
    }

    public void openKeyboard() {
        state.requestKeyboard();
    }

    public void closeKeyboard() {
        imm.hideSoftInputFromWindow(anchor.getWindowToken(), 0);
    }

    public void onStart(boolean openKeyboardOnStart) {
        if(openKeyboardOnStart) openKeyboard();
    }

    public void setInput(String s) {
        if (s == null)
            return;

        mTerminalAdapter.setInput(s);
    }

    public void setHint(String hint) {
        mTerminalAdapter.setHint(hint);
    }

    public void resetHint() {
        mTerminalAdapter.setDefaultHint();
    }

    public void setOutput(CharSequence s, int category) {
        mTerminalAdapter.setOutput(s, category);
    }

    public void setOutput(int color, CharSequence output) {
        mTerminalAdapter.setOutput(color, output);
    }

    public void disableSuggestions() {
        if(suggestionsManager != null) suggestionsManager.disable();
    }

    public void enableSuggestions() {
        if(suggestionsManager != null) suggestionsManager.enable();
    }

    public void onBackPressed() {
        mTerminalAdapter.onBackPressed();
    }

    public void focusTerminal() {
        mTerminalAdapter.requestInputFocus();
    }

    public void pause() {
        closeKeyboard();
    }

    public OnRedirectionListener buildRedirectionListener() {
        return new OnRedirectionListener() {
            @Override
            public void onRedirectionRequest(final RedirectCommand cmd) {
                ((Activity) mContext).runOnUiThread(() -> {
                    mTerminalAdapter.setHint(mContext.getString(cmd.getHint()));
                    disableSuggestions();
                });
            }

            @Override
            public void onRedirectionEnd(RedirectCommand cmd) {
                ((Activity) mContext).runOnUiThread(() -> {
                    mTerminalAdapter.setDefaultHint();
                    enableSuggestions();
                });
            }
        };
    }

    private BroadcastReceiver batteryReceiver = null;
    private BroadcastReceiver lockReceiver = null;
    private void registerLockReceiver() {
        if(lockReceiver != null) return;

        final IntentFilter theFilter = new IntentFilter();

        theFilter.addAction(Intent.ACTION_SCREEN_ON);
        theFilter.addAction(Intent.ACTION_SCREEN_OFF);
        theFilter.addAction(Intent.ACTION_USER_PRESENT);

        lockReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                String strAction = intent.getAction();

                KeyguardManager myKM = (KeyguardManager) context.getSystemService(Context.KEYGUARD_SERVICE);
                if(strAction.equals(Intent.ACTION_USER_PRESENT) || strAction.equals(Intent.ACTION_SCREEN_OFF) || strAction.equals(Intent.ACTION_SCREEN_ON)  )
                    if(myKM.inKeyguardRestrictedInputMode()) onLock();
                    else onUnlock();
            }
        };

        mContext.getApplicationContext().registerReceiver(lockReceiver, theFilter);
    }

    private void unregisterLockReceiver() {
        if(lockReceiver != null) mContext.getApplicationContext().unregisterReceiver(lockReceiver);
    }

    private void onLock() {
        if(clearOnLock) {
            mTerminalAdapter.clear();
        }
    }

    private final long A_DAY = (1000 * 60 * 60 * 24);

    private int unlockColor, unlockTimeOrder;

    private int unlockTimes, unlockHour, unlockMinute, cycleDuration = (int) A_DAY;
    private long lastUnlockTime = -1, nextUnlockCycleRestart;
    private String unlockFormat, notAvailableText, unlockTimeDivider;

    private final int UP_DOWN = 1;

    public static String UNLOCK_KEY = "unlockTimes", NEXT_UNLOCK_CYCLE_RESTART = "nextUnlockRestart";

//    last unlocks are stored here in this way
//    0 - the first
//    1 - the second
//    2 - ...
    private long[] lastUnlocks;

    private void onUnlock() {
        if(System.currentTimeMillis() - lastUnlockTime < 1000 || lastUnlocks == null) return;
        lastUnlockTime = System.currentTimeMillis();

        unlockTimes++;

        System.arraycopy(lastUnlocks, 0, lastUnlocks, 1, lastUnlocks.length - 1);
        lastUnlocks[0] = lastUnlockTime;

        preferences.edit()
                .putInt(UNLOCK_KEY, unlockTimes)
                .apply();

        invalidateUnlockText();
    }

    final int UNLOCK_RUNNABLE_DELAY = cycleDuration / 24;
//    this invalidates the text and checks the time values
    Runnable unlockTimeRunnable = new Runnable() {
        @Override
        public void run() {
            long delay = nextUnlockCycleRestart - System.currentTimeMillis();
            if(delay <= 0) {
                unlockTimes = 0;

                if(lastUnlocks != null) {
                    for(int c = 0; c < lastUnlocks.length; c++) {
                        lastUnlocks[c] = -1;
                    }
                }

                Calendar now = Calendar.getInstance();

                int hour = now.get(Calendar.HOUR_OF_DAY), minute = now.get(Calendar.MINUTE);
                if(unlockHour < hour || (unlockHour == hour && unlockMinute <= minute)) {
                    now.set(Calendar.DAY_OF_YEAR, now.get(Calendar.DAY_OF_YEAR) + 1);
                }
                Calendar nextRestart = now;
                nextRestart.set(Calendar.HOUR_OF_DAY, unlockHour);
                nextRestart.set(Calendar.MINUTE, unlockMinute);
                nextRestart.set(Calendar.SECOND, 0);

                nextUnlockCycleRestart = nextRestart.getTimeInMillis();

                preferences.edit()
                        .putLong(NEXT_UNLOCK_CYCLE_RESTART, nextUnlockCycleRestart)
                        .putInt(UNLOCK_KEY, 0)
                        .apply();

                delay = nextUnlockCycleRestart - System.currentTimeMillis();
                if(delay < 0) delay = 0;
            }

            invalidateUnlockText();

            delay = Math.min(delay, UNLOCK_RUNNABLE_DELAY);
            handler.postDelayed(this, delay);
        }
    };

    Pattern unlockCount = Pattern.compile("%c", Pattern.CASE_INSENSITIVE);
    Pattern advancement = Pattern.compile("%a(\\d+)(.)");
    Pattern timePattern = Pattern.compile("(%t\\d*)(?:\\(([^\\)]*)\\))?(\\d+)?");
    Pattern indexPattern = Pattern.compile("%i", Pattern.CASE_INSENSITIVE);
    String whenPattern = "%w";

    private void invalidateUnlockText() {
        String cp = new String(unlockFormat);

        cp = unlockCount.matcher(cp).replaceAll(String.valueOf(unlockTimes));
        cp = Utils.patternNewline.matcher(cp).replaceAll(Utils.NEWLINE);

        Matcher m = advancement.matcher(cp);
        if(m.find()) {
            int denominator = Integer.parseInt(m.group(1));
            String divider = m.group(2);

            long lastCycleStart = nextUnlockCycleRestart - cycleDuration;

            int elapsed = (int) (System.currentTimeMillis() - lastCycleStart);
            int numerator = denominator * elapsed / cycleDuration;

            cp = m.replaceAll(numerator + divider + denominator);
        }

        CharSequence s = Utils.span(mContext, cp, unlockColor, labelSizes[Label.unlock.ordinal()]);

        Matcher timeMatcher = timePattern.matcher(cp);
        if(timeMatcher.find()) {
            String timeGroup = timeMatcher.group(1);
            String text = timeMatcher.group(2);
            if(text == null) text = whenPattern;

            CharSequence cs = Utils.EMPTYSTRING;

            int c, change;
            if(unlockTimeOrder == UP_DOWN) {
                c = 0;
                change = +1;
            } else {
                c = lastUnlocks.length - 1;
                change = -1;
            }

            for(int counter = 0; counter < lastUnlocks.length; counter++, c += change) {
                String t = text;
                t = indexPattern.matcher(t).replaceAll(String.valueOf(c + 1));

                cs = TextUtils.concat(cs, t);

                CharSequence time;
                if(lastUnlocks[c] > 0) time = TimeManager.instance.getCharSequence(timeGroup, lastUnlocks[c]);
                else time = notAvailableText;

                if(time == null) continue;

                cs = TextUtils.replace(cs, new String[] {whenPattern}, new CharSequence[] {time});

                if(counter != lastUnlocks.length - 1) cs = TextUtils.concat(cs, unlockTimeDivider);
            }

            s = TextUtils.replace(s, new String[] {timeMatcher.group(0)}, new CharSequence[] {cs});
        }

        updateText(Label.unlock, s);
    }
}

