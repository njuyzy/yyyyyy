package com.example.Japp.user.util;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

import com.example.Japp.MainActivity;
import com.example.Japp.RoleSelectionActivity;
import com.example.Japp.network.ApiClient;
import com.example.Japp.user.UserMainActivity;

public final class SessionHelper {

    public static final String EXTRA_ROLE_SWITCHED = "extra_role_switched";
    private static final String PREFS = "user_pref";

    private SessionHelper() {}

    public static int getAccountId(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getInt("account_id", -1);
    }

    public static boolean isLoggedIn(Context context) {
        int accountId = getAccountId(context);
        String token = ApiClient.getToken();
        return accountId > 0 && token != null && !token.trim().isEmpty();
    }

    public static boolean isLeaderMode(Context context) {
        String mode = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getString("Mode", "USER");
        return "LEADER".equalsIgnoreCase(mode);
    }

    public static boolean canSwitchRole(Context context) {
        String scope = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getString(RoleSelectionActivity.ROLE_SCOPE, "");
        return RoleSelectionActivity.ROLE_SCOPE_BOTH.equals(scope);
    }

    public static boolean switchMode(Activity activity, String mode,
                                     Class<? extends Activity> targetActivity) {
        SharedPreferences prefs = activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        if (!prefs.edit().putString("Mode", mode).commit()) {
            return false;
        }
        Intent intent = new Intent(activity, targetActivity);
        intent.putExtra(EXTRA_ROLE_SWITCHED, true);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        activity.startActivity(intent);
        activity.overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        return true;
    }

    public static boolean returnToUserMode(Activity activity) {
        return switchMode(activity, "USER", UserMainActivity.class);
    }

    public static void handleUnauthorized(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        prefs.edit()
                .putBoolean("is_logged_in", false)
                .remove("account_id")
                .apply();
        ApiClient.clearToken();

        Intent intent = new Intent(context, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        context.startActivity(intent);
    }
}
