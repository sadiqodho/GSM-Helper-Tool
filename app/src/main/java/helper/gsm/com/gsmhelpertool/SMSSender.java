package helper.gsm.com.gsmhelpertool;

import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.telephony.SmsManager;
import android.util.Log;

import androidx.core.content.ContextCompat;

import java.util.ArrayList;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Sends the SMS GSM Modem asks for. Declared in the manifest (version 2), so it works while
 * the Helper Tool's screen is closed; before, it was registered by MainActivity and nothing was
 * sent once the app was closed or cleared from memory.
 */
public class SMSSender extends BroadcastReceiver {

    private static final String TAG = "SMSSender";
    private static final AtomicInteger REQUEST_CODES = new AtomicInteger((int) (System.currentTimeMillis() & 0xffff));

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || !GsmModemLink.ACTION_SEND.equals(intent.getAction())) {
            return;
        }
        String creator = GsmModemLink.requestCreator(intent);
        if (!GsmModemLink.isTrustedCreator(creator)) {
            Log.w(TAG, "Send request refused, not from GSM Modem: " + creator);
            if (creator == null && GsmModemLink.isGsmModemOutdated(context)) {
                // GSM Modem before 8.8 sends no "sender": most likely that, not another app.
                ActivityLog.add(context, context.getString(R.string.log_refused_old_modem));
            } else {
                ActivityLog.add(context, context.getString(R.string.log_refused,
                        creator == null ? context.getString(R.string.log_unknown_app) : creator));
            }
            return;
        }
        String phone = intent.getStringExtra(GsmModemLink.EXTRA_PHONE);
        String message = intent.getStringExtra(GsmModemLink.EXTRA_MESSAGE);
        if (phone == null || phone.trim().isEmpty() || message == null || message.isEmpty()) {
            ActivityLog.add(context, context.getString(R.string.log_bad_request));
            return;
        }
        send(context, phone.trim(), message);
    }

    /** Also used by the "Test SMS" button. */
    static void send(Context context, String phone, String message) {
        try {
            SmsManager smsManager = smsManager(context);
            ArrayList<String> parts = smsManager.divideMessage(message);
            ArrayList<PendingIntent> sent = new ArrayList<>();
            ArrayList<PendingIntent> delivered = new ArrayList<>();
            for (int i = 0; i < parts.size(); i++) {
                boolean last = i == parts.size() - 1;
                sent.add(status(context, SmsStatusReceiver.ACTION_SENT, phone, last));
                delivered.add(status(context, SmsStatusReceiver.ACTION_DELIVERED, phone, last));
            }
            smsManager.sendMultipartTextMessage(phone, null, parts, sent, delivered);
            Log.d(TAG, "SMS handed to the phone: " + parts.size() + " part(s)");
        } catch (SecurityException e) {
            Log.e(TAG, "Sending refused by the phone", e);
            // Some phones (e.g. Samsung without a SIM card) throw this although SEND_SMS is allowed.
            boolean allowed = ContextCompat.checkSelfPermission(context, Manifest.permission.SEND_SMS)
                    == PackageManager.PERMISSION_GRANTED;
            ActivityLog.add(context, allowed
                    ? context.getString(R.string.log_no_sim, phone)
                    : context.getString(R.string.log_no_permission, phone));
        } catch (RuntimeException e) {
            Log.e(TAG, "Sending failed", e);
            ActivityLog.add(context, context.getString(R.string.log_send_error, phone, e.getMessage()));
        }
    }

    @SuppressWarnings("deprecation")
    private static SmsManager smsManager(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            SmsManager manager = context.getSystemService(SmsManager.class);
            if (manager != null) {
                return manager;
            }
        }
        return SmsManager.getDefault();
    }

    /** Result of one part comes back to SmsStatusReceiver (only the last part is logged). */
    private static PendingIntent status(Context context, String action, String phone, boolean last) {
        Intent intent = new Intent(context, SmsStatusReceiver.class)
                .setAction(action)
                .putExtra(GsmModemLink.EXTRA_PHONE, phone)
                .putExtra(SmsStatusReceiver.EXTRA_LAST_PART, last);
        return PendingIntent.getBroadcast(context, REQUEST_CODES.incrementAndGet(), intent,
                PendingIntent.FLAG_IMMUTABLE);
    }
}
