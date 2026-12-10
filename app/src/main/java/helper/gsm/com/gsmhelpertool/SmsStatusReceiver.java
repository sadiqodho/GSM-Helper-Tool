package helper.gsm.com.gsmhelpertool;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.telephony.SmsManager;

/** "Sent" / "delivered" results of SMS sent by the Helper Tool, written to the activity log. */
public class SmsStatusReceiver extends BroadcastReceiver {

    static final String ACTION_SENT = "helper.gsm.com.gsmhelpertool.SMS_SENT";
    static final String ACTION_DELIVERED = "helper.gsm.com.gsmhelpertool.SMS_DELIVERED";
    static final String EXTRA_LAST_PART = "last_part";

    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent.getAction();
        if (!intent.getBooleanExtra(EXTRA_LAST_PART, true)) {
            return;
        }
        String phone = intent.getStringExtra(GsmModemLink.EXTRA_PHONE);
        int code = getResultCode();
        if (ACTION_SENT.equals(action)) {
            ActivityLog.add(context, code == Activity.RESULT_OK
                    ? context.getString(R.string.log_sent, phone)
                    : context.getString(R.string.log_send_failed, phone, reason(code)));
        } else if (ACTION_DELIVERED.equals(action) && code == Activity.RESULT_OK) {
            ActivityLog.add(context, context.getString(R.string.log_delivered, phone));
        }
    }

    private static String reason(int code) {
        switch (code) {
            case SmsManager.RESULT_ERROR_NO_SERVICE:
                return "no mobile service";
            case SmsManager.RESULT_ERROR_RADIO_OFF:
                return "airplane mode / radio off";
            case SmsManager.RESULT_ERROR_NULL_PDU:
                return "empty message";
            case SmsManager.RESULT_ERROR_LIMIT_EXCEEDED:
                return "Android's SMS limit reached";
            case SmsManager.RESULT_ERROR_GENERIC_FAILURE:
                return "generic failure (no credit or SIM blocked?)";
            default:
                return "error " + code;
        }
    }
}
