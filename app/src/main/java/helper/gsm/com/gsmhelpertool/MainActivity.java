package helper.gsm.com.gsmhelpertool;

import android.Manifest;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.PowerManager;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

/**
 * Status screen. Sending and receiving don't need it (receivers in the manifest, version 2):
 * it only shows what is missing (permission, GSM Modem, battery restriction), a test SMS and
 * the activity log.
 */
public class MainActivity extends AppCompatActivity {

    private static final int REQUEST_SMS = 1;
    private static final String[] SMS_PERMISSIONS = {
            Manifest.permission.SEND_SMS, Manifest.permission.RECEIVE_SMS};

    private TextView logView;
    private boolean askedPermission;
    private final SharedPreferences.OnSharedPreferenceChangeListener logListener =
            (prefs, key) -> runOnUiThread(this::showLog);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        View scroll = findViewById(R.id.scroll);
        ViewCompat.setOnApplyWindowInsetsListener(scroll, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout() | WindowInsetsCompat.Type.ime());
            v.setPadding(bars.left, 0, bars.right, bars.bottom);
            return insets;
        });

        logView = findViewById(R.id.editTextLog);
        findViewById(R.id.clearLog).setOnClickListener(v -> ActivityLog.clear(this));

        EditText phoneField = findViewById(R.id.editText);
        findViewById(R.id.button).setOnClickListener(v -> {
            String phone = phoneField.getText() == null ? "" : phoneField.getText().toString().trim();
            if (phone.isEmpty()) {
                Toast.makeText(this, R.string.test_no_phone, Toast.LENGTH_SHORT).show();
            } else if (!hasSmsPermission()) {
                requestSms();
            } else {
                SMSSender.send(this, phone, getString(R.string.test_message));
            }
        });

        if (savedInstanceState == null && !hasSmsPermission()) {
            requestSms();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
        showLog();
        ActivityLog.prefs(this).registerOnSharedPreferenceChangeListener(logListener);
    }

    @Override
    protected void onPause() {
        ActivityLog.prefs(this).unregisterOnSharedPreferenceChangeListener(logListener);
        super.onPause();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        refresh();
    }

    private void refresh() {
        boolean sms = hasSmsPermission();
        boolean permanentlyDenied = !sms && askedPermission
                && !ActivityCompat.shouldShowRequestPermissionRationale(this, Manifest.permission.SEND_SMS);
        bind("perm", sms, R.string.perm_ok, R.string.perm_missing,
                permanentlyDenied ? R.string.perm_settings : R.string.perm_allow,
                permanentlyDenied ? v -> openAppSettings() : v -> requestSms());

        boolean modemOutdated = GsmModemLink.isGsmModemOutdated(this);
        bind("modem", GsmModemLink.isGsmModemInstalled(this) && !modemOutdated, R.string.modem_ok,
                modemOutdated ? R.string.modem_outdated : R.string.modem_missing,
                modemOutdated ? R.string.modem_update : R.string.modem_get, v -> open("market://details?id=" + GsmModemLink.GSM_MODEM_PACKAGE,
                        "https://play.google.com/store/apps/details?id=" + GsmModemLink.GSM_MODEM_PACKAGE));

        bind("battery", !batteryRestricted(), R.string.battery_ok, R.string.battery_missing,
                R.string.battery_allow, v -> askBatteryExemption());
    }

    /** One status card: title with a check (ok) or warning, text, and a fix button when not ok. */
    private void bind(String prefix, boolean ok, int okText, int missingText, int buttonText,
                      View.OnClickListener fix) {
        TextView title = findViewById(id(prefix + "Title"));
        TextView text = findViewById(id(prefix + "Text"));
        Button button = findViewById(id(prefix + "Button"));
        title.setCompoundDrawablesRelativeWithIntrinsicBounds(
                title.getCompoundDrawablesRelative()[0], null,
                ContextCompat.getDrawable(this, ok ? R.drawable.ic_check_circle : R.drawable.ic_warning), null);
        text.setText(ok ? okText : missingText);
        button.setVisibility(ok ? View.GONE : View.VISIBLE);
        button.setText(buttonText);
        button.setOnClickListener(fix);
    }

    private int id(String name) {
        return getResources().getIdentifier(name, "id", getPackageName());
    }

    private void showLog() {
        String log = ActivityLog.read(this);
        logView.setText(TextUtils.isEmpty(log) ? getString(R.string.log_empty) : log.trim());
    }

    private boolean hasSmsPermission() {
        for (String permission : SMS_PERMISSIONS) {
            if (ContextCompat.checkSelfPermission(this, permission) != PackageManager.PERMISSION_GRANTED) {
                return false;
            }
        }
        return true;
    }

    private void requestSms() {
        askedPermission = true;
        ActivityCompat.requestPermissions(this, SMS_PERMISSIONS, REQUEST_SMS);
    }

    private boolean batteryRestricted() {
        PowerManager power = (PowerManager) getSystemService(POWER_SERVICE);
        return power != null && !power.isIgnoringBatteryOptimizations(getPackageName());
    }

    @SuppressWarnings("BatteryLife") // sideloaded tool that must react to SMS at any time
    private void askBatteryExemption() {
        try {
            startActivity(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                    Uri.parse("package:" + getPackageName())));
        } catch (ActivityNotFoundException e) {
            startActivity(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS));
        }
    }

    private void openAppSettings() {
        startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:" + getPackageName())));
    }

    private void open(String url, String fallback) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (ActivityNotFoundException e) {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(fallback)));
        }
    }
}
