package helper.gsm.com.gsmhelpertool;

import android.content.Context;
import android.content.SharedPreferences;

import java.text.DateFormat;
import java.util.Date;

/** Last {@link #MAX_LINES} events (sent, failed, received), newest first. No message texts. */
final class ActivityLog {

    static final String PREFS = "activity_log";
    static final String KEY = "lines";
    private static final int MAX_LINES = 50;

    private ActivityLog() {
    }

    static synchronized void add(Context context, String line) {
        SharedPreferences prefs = prefs(context);
        String stamp = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.MEDIUM).format(new Date());
        String text = stamp + "  " + line + "\n" + prefs.getString(KEY, "");
        String[] lines = text.split("\n");
        if (lines.length > MAX_LINES) {
            StringBuilder kept = new StringBuilder();
            for (int i = 0; i < MAX_LINES; i++) {
                kept.append(lines[i]).append('\n');
            }
            text = kept.toString();
        }
        prefs.edit().putString(KEY, text).apply();
    }

    static String read(Context context) {
        return prefs(context).getString(KEY, "");
    }

    static void clear(Context context) {
        prefs(context).edit().remove(KEY).apply();
    }

    static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}
