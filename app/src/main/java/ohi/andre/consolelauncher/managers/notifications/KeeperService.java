package ohi.andre.consolelauncher.managers.notifications;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.os.Environment;
import android.os.IBinder;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.app.RemoteInput;
import android.text.SpannableString;
import android.text.TextUtils;

import ohi.andre.consolelauncher.BuildConfig;
import ohi.andre.consolelauncher.LauncherActivity;
import ohi.andre.consolelauncher.R;
import ohi.andre.consolelauncher.managers.TimeManager;
import ohi.andre.consolelauncher.managers.xml.XMLPrefsManager;
import ohi.andre.consolelauncher.managers.xml.options.Behavior;
import ohi.andre.consolelauncher.managers.xml.options.Ui;
import ohi.andre.consolelauncher.utils.PrivateIOReceiver;
import ohi.andre.consolelauncher.utils.PublicIOReceiver;
import ohi.andre.consolelauncher.utils.Utils;

import static ohi.andre.consolelauncher.managers.TerminalManager.FORMAT_INPUT;
import static ohi.andre.consolelauncher.managers.TerminalManager.FORMAT_NEWLINE;
import static ohi.andre.consolelauncher.managers.TerminalManager.FORMAT_PREFIX;

public class KeeperService extends Service {

    public static final int ONGOING_NOTIFICATION_ID = 1001;
    public static final String CMD_KEY = "cmd", PATH_KEY = "path";

    private String title, subtitle, clickCmd, inputFormat, prefix, suPrefix;
    private boolean showHome, upDown;
    private int inputColor, timeColor, priority;

    private CharSequence[] lastCommands = null;

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if(title == null) {

            title = XMLPrefsManager.get(Behavior.termwerk_notification_title);
            subtitle = XMLPrefsManager.get(Behavior.termwerk_notification_subtitle);
            clickCmd = XMLPrefsManager.get(Behavior.termwerk_notification_click_cmd);
            inputFormat = XMLPrefsManager.get(Behavior.input_format);
            showHome = XMLPrefsManager.getBoolean(Behavior.termwerk_notification_click_showhome);
            inputColor = XMLPrefsManager.getColor(Behavior.termwerk_notification_input_color);
            timeColor = XMLPrefsManager.getColor(Behavior.termwerk_notification_time_color);
            prefix = XMLPrefsManager.get(Ui.input_prefix);
            upDown = XMLPrefsManager.getBoolean(Behavior.termwerk_notification_lastcmds_updown);
            suPrefix = XMLPrefsManager.get(Ui.input_root_prefix);

            priority = XMLPrefsManager.getInt(Behavior.termwerk_notification_priority);
            if(priority > 2) priority = 2;
            if(priority < -2) priority = -2;

            String path = intent != null ? intent.getStringExtra(PATH_KEY) : Environment.getExternalStorageDirectory().getAbsolutePath();

            try {
                startForeground(ONGOING_NOTIFICATION_ID, buildNotification(getApplicationContext(), title, subtitle, Utils.getHint(path),
                        clickCmd, showHome, lastCommands, upDown, priority));
            } catch (RuntimeException e) {
//                Android can refuse. The launcher is worth more than its notification
                Utils.log(e);
                stopSelf();
                return START_NOT_STICKY;
            }

            int lastCmdSize = XMLPrefsManager.getInt(Behavior.termwerk_notification_lastcmds_size);
            if(lastCmdSize > 0) {
                lastCommands = new CharSequence[lastCmdSize];
            }

        } else {
//            new cmd
//            update the list

            String cmd = intent != null ? intent.getStringExtra(CMD_KEY) : null;
            if(lastCommands != null && cmd != null) updateCmds(cmd);

            String path = intent != null ? intent.getStringExtra(PATH_KEY) : Environment.getExternalStorageDirectory().getAbsolutePath();

            NotificationManagerCompat.from(getApplicationContext()).notify(KeeperService.ONGOING_NOTIFICATION_ID,
                    KeeperService.buildNotification(getApplicationContext(), title, subtitle, Utils.getHint(path),
                            clickCmd, showHome, lastCommands, upDown, priority));
        }

//        the launcher starts it again; alone it wouldn't know the settings
        return START_NOT_STICKY;
    }

    //    0 = most recent
//    4 = oldest

//    * = null
//    3 cases
//    1: |*|*|*|*|*| -> lastNull = 0
//    2: |a|b|c|*|*| -> lastNull = n < length
//    3: |a|b|c|d|e| -> lastNull = -1
    private void updateCmds(String cmd) {
        try {
            int lastNull = lastNull();
            int toCopy = lastNull == -1 ? lastCommands.length - 1 : lastNull;
            System.arraycopy(lastCommands, 0, lastCommands, 1, toCopy);
            lastCommands[0] = formatInput(cmd, inputFormat, prefix, suPrefix, inputColor, timeColor);
        } catch (Exception e) {
            Utils.log(e);
        }
    }

    private static CharSequence formatInput(String cmd, String inputFormat, String prefix, String suPrefix, int inputColor, int timeColor) {
        if(cmd == null) return null;
        boolean su = cmd.startsWith("su ");

        SpannableString si = Utils.span(inputFormat, inputColor);

        CharSequence s = TimeManager.instance.replace(si, timeColor);
        s = TextUtils.replace(s,
                new String[] {FORMAT_INPUT, FORMAT_PREFIX, FORMAT_NEWLINE, FORMAT_INPUT.toUpperCase(), FORMAT_PREFIX.toUpperCase(), FORMAT_NEWLINE.toUpperCase()},
                new CharSequence[] {cmd, su ? suPrefix : prefix, Utils.NEWLINE, cmd, su ? suPrefix : prefix, Utils.NEWLINE});

        return s;
    }

    private int lastNull() {
        for(int c = 0; c < lastCommands.length; c++) if(lastCommands[c] == null) return c;
        return -1;
    }

    @Override
    public boolean onUnbind(Intent intent) {
        lastCommands = null;
        return true;
    }

    public static Notification buildNotification(Context c, String title, String subtitle, String cmdLabel, String clickCmd, boolean showHome, CharSequence[] lastCommands, boolean upDown, int priority) {
        if(priority < -2 || priority > 2) priority = NotificationCompat.PRIORITY_DEFAULT;

        PendingIntent pendingIntent = null;
        if(showHome) {
            Intent startMain = new Intent(Intent.ACTION_MAIN);
            startMain.addCategory(Intent.CATEGORY_HOME);
            startMain.setClass(c, LauncherActivity.class); // also when another app is the home screen
            startMain.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            if(clickCmd != null && clickCmd.length() > 0) {
                startMain.putExtra(PrivateIOReceiver.TEXT, clickCmd);
                startMain.putExtra(LauncherActivity.OWN_INTENT, LauncherActivity.OWN_INTENT_KEY);
            }

            pendingIntent = PendingIntent.getActivity(c, 0, startMain, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        } else if(clickCmd != null && clickCmd.length() > 0) {
            Intent cmdIntent = new Intent(PublicIOReceiver.ACTION_CMD).setPackage(c.getPackageName());
            cmdIntent.putExtra(PrivateIOReceiver.TEXT, clickCmd);

            pendingIntent = PendingIntent.getBroadcast(c, 0, cmdIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        }

        int oPriority = Utils.scale(new int[] {0, 4}, new int[] {2,4}, priority + 2);
        if(oPriority < 2 || oPriority > 4) oPriority = NotificationManager.IMPORTANCE_DEFAULT;

        NotificationChannel notificationChannel = new NotificationChannel(BuildConfig.APPLICATION_ID, c.getString(R.string.app_name), oPriority);
        c.getSystemService(NotificationManager.class).createNotificationChannel(notificationChannel);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(c, BuildConfig.APPLICATION_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setTicker(c.getString(R.string.start_notification))
                .setWhen(System.currentTimeMillis())
                .setPriority(priority)
                .setOngoing(true)
                .setOnlyAlertOnce(true) // it's renewed after every command
                .setContentTitle(title)
                .setContentText(subtitle)
                .setContentIntent(pendingIntent);

        if(lastCommands != null && lastCommands[0] != null) {
            NotificationCompat.InboxStyle inboxStyle = new NotificationCompat.InboxStyle();

            if(upDown) {
                for (CharSequence lastCommand : lastCommands) {
                    if (lastCommand == null) break;
                    inboxStyle.addLine(lastCommand);
                }
            } else {
                for(int j = lastCommands.length - 1; j >= 0; j--) {
                    if(lastCommands[j] == null) continue;
                    inboxStyle.addLine(lastCommands[j]);
                }
            }

            builder.setStyle(inboxStyle);
        }

        RemoteInput remoteInput = new RemoteInput.Builder(PrivateIOReceiver.TEXT)
                .setLabel(cmdLabel)
                .build();

        // Mutable, because Android puts what's typed in it. That needs a receiver that can't be someone else's.
        Intent i = new Intent(PublicIOReceiver.ACTION_CMD).setPackage(c.getPackageName());
        PendingIntent typed = PendingIntent.getBroadcast(c.getApplicationContext(), 40, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_MUTABLE);

        return builder
                .addAction(new NotificationCompat.Action.Builder(R.drawable.ic_notification, cmdLabel, typed).addRemoteInput(remoteInput).build())
                .build();
    }
}
