package ohi.andre.consolelauncher.utils.interfaces;

import android.text.TextUtils;

import java.util.ArrayList;
import java.util.List;

import ohi.andre.consolelauncher.utils.Utils;

/**
 * Created by francescoandreuzzi on 05/03/2018.
 */

public interface Reloadable {

    String MESSAGE = "msg";

    void reload();
    void addMessage(String header, String message);

    class ReloadMessageCategory {

        public String header;
        public List<String> lines;

        public ReloadMessageCategory(String header) {
            this.header = header;

            lines = new ArrayList<>();
        }

        public CharSequence text() {
            CharSequence sequence = TextUtils.concat(header, Utils.NEWLINE);

            StringBuilder builder = new StringBuilder();
            final String dash = "-";
            for(int c = 0; c < lines.size(); c++) builder.append(Utils.SPACE).append(dash).append(Utils.SPACE).append(lines.get(c)).append(Utils.NEWLINE);

            return TextUtils.concat(sequence, builder.toString());
        }

        @Override
        public String toString() {
            return text().toString();
        }
    }
}
