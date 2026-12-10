package helper.gsm.com.gsmhelpertool;

import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.core.content.IntentCompat;
import androidx.core.content.pm.PackageInfoCompat;

/**
 * How the Helper Tool and GSM Modem talk to each other (broadcasts; must match GSM Modem's
 * sms/HelperToolSmsSender and MySMSReceiver).
 *
 * GSM Modem -> Helper: action {@link #ACTION_SEND}, extras "phone", "message" and "sender"
 * (a PendingIntent made by GSM Modem). Android fills in a PendingIntent's creator itself, so
 * it can't be faked: only GSM Modem can make the Helper send SMS. Before version 2 any app on
 * the phone could (e.g. to premium numbers).
 *
 * Helper -> GSM Modem: action {@link #ACTION_RECEIVED}, sent to the package com.gsmmodem,
 * extras "phone", "message", "source" and "sender" (made by the Helper).
 */
public final class GsmModemLink {

    public static final String GSM_MODEM_PACKAGE = "com.gsmmodem";
    public static final String ACTION_SEND = "helper.gsm.com.gsmhelpertool";
    public static final String ACTION_RECEIVED = "com.gsmmodem";
    public static final String EXTRA_PHONE = "phone";
    public static final String EXTRA_MESSAGE = "message";
    public static final String EXTRA_SENDER = "sender";
    public static final String EXTRA_SOURCE = "source";
    /** GSM Modem 8.8: first version that sends the "sender" PendingIntent with each request. */
    public static final long MIN_GSM_MODEM_VERSION_CODE = 88;

    private GsmModemLink() {
    }

    /** Only GSM Modem may ask the Helper to send SMS. */
    static boolean isTrustedCreator(String creatorPackage) {
        return GSM_MODEM_PACKAGE.equals(creatorPackage);
    }

    /** Package that created the "sender" PendingIntent of a send request, or null. */
    static String requestCreator(Intent intent) {
        PendingIntent token;
        try {
            token = IntentCompat.getParcelableExtra(intent, EXTRA_SENDER, PendingIntent.class);
        } catch (RuntimeException e) {
            return null; // bad extras
        }
        return token == null ? null : token.getCreatorPackage();
    }

    static boolean isGsmModemInstalled(Context context) {
        return gsmModemVersionCode(context) >= 0;
    }

    /** Installed GSM Modem's versionCode, or -1 when it is not installed. */
    static long gsmModemVersionCode(Context context) {
        try {
            return PackageInfoCompat.getLongVersionCode(
                    context.getPackageManager().getPackageInfo(GSM_MODEM_PACKAGE, 0));
        } catch (PackageManager.NameNotFoundException e) {
            return -1;
        }
    }

    /** Installed, but too old to send requests this Helper accepts (no "sender"). */
    static boolean isGsmModemOutdated(Context context) {
        long version = gsmModemVersionCode(context);
        return version >= 0 && version < MIN_GSM_MODEM_VERSION_CODE;
    }

    /** Incoming SMS -> GSM Modem, which forwards it to the user's URL. */
    static void forwardToGsmModem(Context context, String phone, String message) {
        Intent intent = new Intent(ACTION_RECEIVED)
                .setPackage(GSM_MODEM_PACKAGE)
                .addFlags(Intent.FLAG_INCLUDE_STOPPED_PACKAGES)
                .putExtra(EXTRA_PHONE, phone)
                .putExtra(EXTRA_MESSAGE, message)
                .putExtra(EXTRA_SOURCE, "GSM Helper Tool")
                .putExtra(EXTRA_SENDER, PendingIntent.getBroadcast(context, 0,
                        new Intent(context, SmsStatusReceiver.class).setAction("identity"),
                        PendingIntent.FLAG_IMMUTABLE));
        context.sendBroadcast(intent);
    }

    static boolean atLeast(int sdk) {
        return Build.VERSION.SDK_INT >= sdk;
    }
}
