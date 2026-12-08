package com.autowipe.app;

import android.app.admin.DeviceAdminReceiver;
import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.UserHandle;
import android.util.Log;
import android.widget.Toast;

/**
 * Receives device-admin events from Android.
 *
 * The actual wipe is done by Android itself: once
 * setMaximumFailedPasswordsForWipe() is set, the system counts wrong
 * PIN/pattern/password attempts on the lock screen and factory-resets
 * the phone when the limit is reached, even if this app is not running.
 */
public class WipeAdminReceiver extends DeviceAdminReceiver {

    private static final String TAG = "AutoWipe";

    public static ComponentName component(Context context) {
        return new ComponentName(context.getApplicationContext(), WipeAdminReceiver.class);
    }

    @Override
    public void onEnabled(Context context, Intent intent) {
        // Apply the saved limit (default 5) as soon as admin is switched on.
        int limit = Prefs.getLimit(context);
        DevicePolicyManager dpm = context.getSystemService(DevicePolicyManager.class);
        dpm.setMaximumFailedPasswordsForWipe(component(context), limit);
        Log.i(TAG, "Admin enabled. Wipe after " + limit + " failed attempts.");
        Toast.makeText(context, "AutoWipe armed: " + limit + " attempts", Toast.LENGTH_LONG).show();
    }

    @Override
    public void onDisabled(Context context, Intent intent) {
        Log.i(TAG, "Admin disabled. Auto-wipe is OFF.");
        Toast.makeText(context, "AutoWipe disarmed", Toast.LENGTH_LONG).show();
    }

    @Override
    public void onPasswordFailed(Context context, Intent intent, UserHandle user) {
        DevicePolicyManager dpm = context.getSystemService(DevicePolicyManager.class);
        int failed = dpm.getCurrentFailedPasswordAttempts();
        int limit = dpm.getMaximumFailedPasswordsForWipe(component(context));
        Log.w(TAG, "Wrong unlock attempt " + failed + " of " + limit);
    }

    @Override
    public void onPasswordSucceeded(Context context, Intent intent, UserHandle user) {
        Log.i(TAG, "Unlocked successfully. Counter reset.");
    }

    @Override
    public CharSequence onDisableRequested(Context context, Intent intent) {
        return "Turning this off removes auto-wipe protection from this phone.";
    }
}
