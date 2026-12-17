package ohi.andre.consolelauncher.managers;

import java.util.Map;
import java.util.LinkedHashMap;
import android.Manifest;
import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.provider.ContactsContract;
import androidx.annotation.NonNull;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import it.andreuzzi.comparestring2.StringableObject;
import ohi.andre.consolelauncher.BuildConfig;
import ohi.andre.consolelauncher.LauncherActivity;
import ohi.andre.consolelauncher.utils.StoppableThread;
import ohi.andre.consolelauncher.utils.Utils;

public class ContactManager {

    public static String ACTION_REFRESH = BuildConfig.APPLICATION_ID + ".refresh_contacts";

    private Context context;
    private volatile List<Contact> contacts = new ArrayList<>();

    private BroadcastReceiver receiver;

    public ContactManager(Context context) {
        this.context = context;

        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED) {
            refreshContacts(context);
        }

        IntentFilter filter = new IntentFilter();
        filter.addAction(ACTION_REFRESH);

        receiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                if(intent.getAction().equals(ACTION_REFRESH)) {
                    refreshContacts(context);
                }
            }
        };

        LocalBroadcastManager.getInstance(context.getApplicationContext()).registerReceiver(receiver, filter);
    }

    public void destroy(Context context) {
        LocalBroadcastManager.getInstance(context.getApplicationContext()).unregisterReceiver(receiver);
    }

    public void refreshContacts(final Context context) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions((Activity) context, new String[]{Manifest.permission.READ_CONTACTS}, LauncherActivity.COMMAND_SUGGESTION_REQUEST_PERMISSION);
            return;
        }

        new StoppableThread() {
            @Override
            public void run() {
                super.run();
                load();
            }
        }.start();
    }

//    reads them all, then replaces the list in one go, so nobody sees half of it or the same one twice
    private void load() {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) return;

        List<Row> rows = new ArrayList<>();
        try (Cursor phones = context.getContentResolver().query(ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                new String[] {ContactsContract.Data.CONTACT_ID, ContactsContract.Contacts.DISPLAY_NAME, ContactsContract.CommonDataKinds.Phone.NUMBER, ContactsContract.Data.IS_SUPER_PRIMARY},
                null, null, null)) {
            while (phones != null && phones.moveToNext()) {
                rows.add(new Row(phones.getLong(0), phones.getString(1), phones.getString(2), phones.getInt(3) > 0));
            }
        }
        contacts = group(rows);
    }

    static class Row {
        final long id;
        final String name, number;
        final boolean isDefault;

        Row(long id, String name, String number, boolean isDefault) {
            this.id = id;
            this.name = name;
            this.number = number;
            this.isDefault = isDefault;
        }
    }

//    one contact per id, each number once
    static List<Contact> group(List<Row> rows) {
        Map<Long, Contact> found = new LinkedHashMap<>();

        for (Row row : rows) {
            if (row.number == null || row.number.isEmpty()) continue;

            Contact contact = found.get(row.id);
            if (contact == null) {
                contact = new Contact(row.name == null ? row.number : row.name, new ArrayList<>(), 0);
                found.put(row.id, contact);
            }

            int known = -1;
            for (int c = 0; c < contact.numbers.size(); c++) {
                if (bare(contact.numbers.get(c)).equals(bare(row.number))) known = c;
            }
            if (known == -1) {
                contact.numbers.add(row.number);
                known = contact.numbers.size() - 1;
            }
            if (row.isDefault) contact.setSelectedNumber(known);
        }

        List<Contact> list = new ArrayList<>(found.values());
        Collections.sort(list);
        return list;
    }

    private static String bare(String number) {
        return number.replaceAll(Utils.SPACE, Utils.EMPTYSTRING);
    }

    public List<Contact> getContacts() {
        if(contacts.isEmpty()) refreshContacts(context);

        return new ArrayList<>(contacts);
    }

    public List<String> listNamesAndNumbers() {
        if(contacts.isEmpty()) load();

        List<String> c = new ArrayList<>();

        for(Contact cnt : contacts) {
            StringBuilder b = new StringBuilder();
            b.append(cnt.name);

            for(String n : cnt.numbers) {
                b.append(Utils.NEWLINE);
                b.append("\t");
                b.append(n);
            }

            c.add(b.toString());
        }

        return c;
    }

    public static final int NAME = 0;
    public static final int NUMBERS = 1;
    public static final int TIME_CONTACTED = 2;
    public static final int LAST_CONTACTED = 3;
    public static final int CONTACT_ID = 4;
    public static final int SIZE = CONTACT_ID + 1;

    public String[] about(String phone) {
        Cursor mCursor = context.getContentResolver().query(ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                new String[] {ContactsContract.CommonDataKinds.Phone.CONTACT_ID},
                ContactsContract.CommonDataKinds.Phone.NUMBER + " = ?", new String[] {phone},
                null);

        if(mCursor == null || mCursor.getCount() == 0) return null;
        String[] about = new String[SIZE];

        mCursor.moveToNext();

        String id = mCursor.getString(mCursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.CONTACT_ID));
        about[CONTACT_ID] = id;

        mCursor.close();
        mCursor = context.getContentResolver().query(ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                new String[] {ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME, ContactsContract.CommonDataKinds.Phone.TIMES_CONTACTED, ContactsContract.CommonDataKinds.Phone.LAST_TIME_CONTACTED,
                        ContactsContract.CommonDataKinds.Phone.NUMBER},
                ContactsContract.CommonDataKinds.Phone.CONTACT_ID + " = ?", new String[] {id},
                null);

        if(mCursor == null || mCursor.getCount() == 0) return null;
        mCursor.moveToNext();

        about[NAME] = mCursor.getString(mCursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME));
        about[NUMBERS] = new String(Utils.EMPTYSTRING);

        int timesContacted = -1;
        long lastContacted = Long.MAX_VALUE;
        do {
            int tempT = mCursor.getInt(mCursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.TIMES_CONTACTED));
            long tempL = mCursor.getLong(mCursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.LAST_TIME_CONTACTED));

            timesContacted = tempT > timesContacted ? tempT : timesContacted;
            if(tempL > 0) lastContacted = tempL < lastContacted ? tempL : lastContacted;

            String n = mCursor.getString(mCursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER));
            about[NUMBERS] = (about[NUMBERS].length() > 0 ? about[NUMBERS] + Utils.NEWLINE : Utils.EMPTYSTRING) + n;
        } while (mCursor.moveToNext());

        about[TIME_CONTACTED] = String.valueOf(timesContacted);
        if(lastContacted != Long.MAX_VALUE) {
            long difference = System.currentTimeMillis() - lastContacted;
            long sc = difference / 1000;
            if(sc < 60) {
                about[LAST_CONTACTED] = "sec: " + String.valueOf(lastContacted);
            } else {
                int ms = (int) (sc / 60);
                sc = ms % 60;
                if(ms < 60) {
                    about[LAST_CONTACTED] = "min: " + ms + ", sec: " + sc;
                } else {
                    int h = ms / 60;
                    ms = h % 60;
                    if(h < 24) {
                        about[LAST_CONTACTED] = "h: " + h + ", min: " + ms + ", sec: " + sc;
                    } else {
                        int days = h / 24;
                        h = days % 24;
                        about[LAST_CONTACTED] = "d: " + days + ", h: " + h + ", min: " + ms + ", sec: " + sc;
                    }
                }
            }
        }

        return about;
    }

    public String findNumber(String name) {
        for(Contact c : contacts) {
            if(c.name.equalsIgnoreCase(name)) {
                if(c.numbers.size() > 0) return c.numbers.get(0);
            }
        }

        return null;
    }

    public boolean delete(String phone) {
        Uri contact = fromPhone(phone);
        if(contact == null || context.getContentResolver().delete(contact, null, null) == 0) return false;

        load();
        return true;
    }

//    null: nobody has this number
    public Uri fromPhone(String phone) {
        try (Cursor cursor = context.getContentResolver().query(ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                new String[] {ContactsContract.CommonDataKinds.Phone.CONTACT_ID, ContactsContract.CommonDataKinds.Phone.LOOKUP_KEY},
                ContactsContract.CommonDataKinds.Phone.NUMBER + " = ?", new String[] {phone},
                null)) {
            if(cursor == null || !cursor.moveToNext()) return null;
            return ContactsContract.Contacts.getLookupUri(cursor.getLong(0), cursor.getString(1));
        }
    }

    public static class Contact implements Comparable<Contact>, StringableObject {
        public String name, lowercaseName;
        public List<String> numbers;

        private int selectedNumber;

        public Contact(String name, List<String> numbers, int defNumber) {
            this.name = name;
            this.lowercaseName = name.toLowerCase();

            this.numbers = numbers;

            setSelectedNumber(defNumber);
        }

        public void setSelectedNumber(int s) {
            if(s >= numbers.size()) s = 0;
            this.selectedNumber = s;
        }

        public int getSelectedNumber() {
            return selectedNumber;
        }

        @Override
        public String getLowercaseString() {
            return lowercaseName;
        }

        @Override
        public String getString() {
            return name;
        }

        @Override
        public int compareTo(@NonNull Contact o) {
            return lowercaseName.compareTo(o.lowercaseName);
        }
    }
}
