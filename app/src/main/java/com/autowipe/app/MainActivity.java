package com.autowipe.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.KeyguardManager;
import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

/** Simple control screen: arm, change limit, test lock, disarm. */
public class MainActivity extends Activity {

    private static final int REQ_ENABLE_ADMIN = 1;

    private DevicePolicyManager dpm;
    private ComponentName admin;

    private TextView status;
    private EditText limitInput;
    private Button armButton, applyButton, lockButton, disarmButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        dpm = getSystemService(DevicePolicyManager.class);
        admin = WipeAdminReceiver.component(this);
        setContentView(buildUi());
        limitInput.setText(String.valueOf(Prefs.getLimit(this)));
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    // ---------------------------------------------------------------- actions

    private void arm() {
        if (!saveLimitFromInput()) return;
        if (!hasScreenLock()) {
            new AlertDialog.Builder(this)
                    .setTitle("Set a screen lock first")
                    .setMessage("Auto-wipe only counts PIN, pattern or password attempts. "
                            + "Set one in Settings > Security, then come back.")
                    .setPositiveButton("OK", null)
                    .show();
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("Arm auto-wipe?")
                .setMessage("After " + Prefs.getLimit(this) + " wrong PIN, pattern or password "
                        + "attempts in a row, this phone will be FACTORY RESET. Everything on it "
                        + "will be erased and cannot be recovered.\n\nOnly continue on a test phone.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("I understand, arm it", (d, w) -> requestAdmin())
                .show();
    }

    private void requestAdmin() {
        Intent i = new Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN);
        i.putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, admin);
        i.putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                "After " + Prefs.getLimit(this) + " wrong PIN/password attempts, this phone "
                        + "will be FACTORY RESET and all data erased.");
        startActivityForResult(i, REQ_ENABLE_ADMIN);
    }

    private void applyLimit() {
        if (!saveLimitFromInput()) return;
        if (isActive()) {
            dpm.setMaximumFailedPasswordsForWipe(admin, Prefs.getLimit(this));
            Toast.makeText(this, "Limit updated", Toast.LENGTH_SHORT).show();
        }
        refresh();
    }

    private void lockNow() {
        if (isActive()) dpm.lockNow();
    }

    private void disarm() {
        if (isActive()) {
            dpm.setMaximumFailedPasswordsForWipe(admin, 0); // 0 = off
            dpm.removeActiveAdmin(admin);
        }
        // removeActiveAdmin is asynchronous; refresh shortly after.
        status.postDelayed(this::refresh, 500);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_ENABLE_ADMIN && isActive()) {
            dpm.setMaximumFailedPasswordsForWipe(admin, Prefs.getLimit(this));
        }
        refresh();
    }

    // ---------------------------------------------------------------- helpers

    private boolean isActive() {
        return dpm.isAdminActive(admin);
    }

    private boolean hasScreenLock() {
        KeyguardManager km = getSystemService(KeyguardManager.class);
        return km != null && km.isDeviceSecure();
    }

    private boolean saveLimitFromInput() {
        int value;
        try {
            value = Integer.parseInt(limitInput.getText().toString().trim());
        } catch (NumberFormatException e) {
            value = -1;
        }
        if (value < Prefs.MIN_LIMIT || value > Prefs.MAX_LIMIT) {
            limitInput.setError("Enter " + Prefs.MIN_LIMIT + " to " + Prefs.MAX_LIMIT);
            return false;
        }
        Prefs.setLimit(this, value);
        return true;
    }

    private void refresh() {
        boolean active = isActive();
        StringBuilder s = new StringBuilder();
        if (active) {
            int limit = dpm.getMaximumFailedPasswordsForWipe(admin);
            int failed = dpm.getCurrentFailedPasswordAttempts();
            if (limit <= 0) {
                s.append("ADMIN ON, BUT NO LIMIT SET\n\nTap \"Update limit\" to arm it.");
                status.setTextColor(Color.rgb(230, 81, 0));
            } else {
                s.append("ARMED\n\nPhone wipes after ").append(limit)
                 .append(" wrong attempts in a row.\nFailed attempts right now: ").append(failed);
                status.setTextColor(Color.rgb(183, 28, 28));
            }
        } else {
            s.append("NOT ARMED\n\nAuto-wipe is off.");
            status.setTextColor(Color.rgb(46, 125, 50));
        }
        if (!hasScreenLock()) s.append("\n\nNo screen lock set on this phone.");
        status.setText(s);

        armButton.setEnabled(!active);
        applyButton.setEnabled(active);
        lockButton.setEnabled(active);
        disarmButton.setEnabled(active);
    }

    // ---------------------------------------------------------------- UI

    private ScrollView buildUi() {
        int pad = dp(20);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(pad, pad, pad, pad);

        TextView title = new TextView(this);
        title.setText("AutoWipe");
        title.setTextSize(28);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        col.addView(title);

        TextView warn = new TextView(this);
        warn.setText("TEST ON A SPARE PHONE ONLY. When armed, too many wrong PIN, pattern "
                + "or password attempts will factory-reset this phone and erase everything.");
        warn.setPadding(0, dp(8), 0, dp(16));
        col.addView(warn);

        status = new TextView(this);
        status.setTextSize(18);
        status.setPadding(0, 0, 0, dp(16));
        col.addView(status);

        TextView label = new TextView(this);
        label.setText("Wrong attempts before wipe (" + Prefs.MIN_LIMIT + "–" + Prefs.MAX_LIMIT + "):");
        col.addView(label);

        limitInput = new EditText(this);
        limitInput.setInputType(InputType.TYPE_CLASS_NUMBER);
        limitInput.setGravity(Gravity.CENTER);
        col.addView(limitInput);

        armButton = button("Arm auto-wipe", v -> arm());
        applyButton = button("Update limit", v -> applyLimit());
        lockButton = button("Lock screen now (to test)", v -> lockNow());
        disarmButton = button("Disarm", v -> disarm());
        col.addView(armButton);
        col.addView(applyButton);
        col.addView(lockButton);
        col.addView(disarmButton);

        ScrollView sv = new ScrollView(this);
        sv.addView(col);
        return sv;
    }

    private Button button(String text, android.view.View.OnClickListener l) {
        Button b = new Button(this);
        b.setText(text);
        b.setOnClickListener(l);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(8);
        b.setLayoutParams(lp);
        return b;
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
