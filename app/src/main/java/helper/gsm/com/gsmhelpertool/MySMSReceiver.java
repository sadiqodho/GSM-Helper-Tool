package helper.gsm.com.gsmhelpertool;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.provider.Telephony;
import android.telephony.SmsMessage;
import android.util.Log;

/**
 * Incoming SMS -> GSM Modem. Declared in the manifest (version 2), so it also works while the
 * Helper Tool's screen is closed.
 */
public class MySMSReceiver extends BroadcastReceiver {

    private static final String TAG = "SmsReceiver";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (!Telephony.Sms.Intents.SMS_RECEIVED_ACTION.equals(intent.getAction())) {
            return;
        }
        SmsMessage[] parts;
        try {
            parts = Telephony.Sms.Intents.getMessagesFromIntent(intent);
        } catch (RuntimeException e) {
            Log.e(TAG, "Unreadable SMS", e);
            return;
        }
        if (parts == null || parts.length == 0) {
            return;
        }
        String phone = null;
        StringBuilder message = new StringBuilder();
        for (SmsMessage part : parts) {
            if (part == null) {
                continue;
            }
            if (phone == null) {
                phone = part.getDisplayOriginatingAddress();
            }
            if (part.getDisplayMessageBody() != null) {
                message.append(part.getDisplayMessageBody());
            }
        }
        if (phone == null || phone.isEmpty()) {
            return;
        }
        if (!GsmModemLink.isGsmModemInstalled(context)) {
            ActivityLog.add(context, context.getString(R.string.log_received_no_modem, phone));
            return;
        }
        GsmModemLink.forwardToGsmModem(context, phone, message.toString());
        ActivityLog.add(context, context.getString(R.string.log_received, phone));
    }
}
