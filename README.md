# GSM Helper Tool

Free, open-source companion app for **GSM Modem (SMS)**. GSM Modem turns an Android phone into an
SMS gateway you can use from your own projects over Wi-Fi. Google Play does not allow GSM Modem to
send or read SMS itself, so this small app does that part:

- **Send:** GSM Modem asks the Helper Tool to send an SMS, and it sends it with the phone's SIM.
- **Receive:** incoming SMS are passed to GSM Modem, which can forward them to your server URL.

It works in the background. Open it once to allow SMS; after that you can close it.

## Download

**[Download the latest APK](https://github.com/sadiqodho/GSM-Helper-Tool/raw/master/download-app/latest-helper-tool-app.apk)**
(Android 6.0 or newer)

1. Download the APK on the phone.
2. Open it. If Android asks, allow your browser (or file manager) to install apps.
3. Install, open the Helper Tool, and allow SMS.
4. Optional: tap **Don't restrict** so battery saving doesn't stop it.

**Upgrading from version 1.x:** uninstall the old Helper Tool first. The old builds were signed
with a different key, so Android can't install the new one over them.

Get GSM Modem from [Google Play](https://play.google.com/store/apps/details?id=com.gsmmodem).
Guide: http://sindhitutorials.com/blog/gsm-modem-free-sms-android-app/

## What's new in 2.0

- Works with its screen closed. Before, SMS were only sent and received while the app was open.
- Only GSM Modem can make it send SMS. Before, any app on the phone could.
- Shows sent, delivered, failed and received SMS in an activity log.
- New status screen: SMS permission, GSM Modem installed, battery restriction, test SMS.
- Built for current Android (target Android 16, AndroidX, Material 3).

## For developers

GSM Modem and the Helper Tool talk through broadcasts:

| Direction | Action | Package | Extras |
|---|---|---|---|
| GSM Modem → Helper (send) | `helper.gsm.com.gsmhelpertool` | `helper.gsm.com.gsmhelpertool` | `phone`, `message`, `sender` |
| Helper → GSM Modem (received) | `com.gsmmodem` | `com.gsmmodem` | `phone`, `message`, `source`, `sender` |

`sender` is a `PendingIntent` created by the sending app. Android sets its creator package
itself, so the Helper Tool accepts send requests only when the creator is `com.gsmmodem`.

Build the APK that GSM Modem links to:

```
./gradlew publishApk    # -> download-app/latest-helper-tool-app.apk
```

Release signing reads `keystore.properties` in the project root (not in git), with `storeFile`,
`storePassword`, `keyAlias` and `keyPassword`. Keep that keystore safe: every future version must
be signed with the same key, or users can't update.
