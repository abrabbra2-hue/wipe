package com.autowipe.app;

import android.content.Context;
import android.content.SharedPreferences;

/** Stores the chosen attempt limit. */
final class Prefs {
    static final int DEFAULT_LIMIT = 5;
    static final int MIN_LIMIT = 3;   // below 3 a single typo-pair could wipe the phone
    static final int MAX_LIMIT = 30;

    private static SharedPreferences sp(Context c) {
        return c.getSharedPreferences("autowipe", Context.MODE_PRIVATE);
    }

    static int getLimit(Context c) {
        return sp(c).getInt("limit", DEFAULT_LIMIT);
    }

    static void setLimit(Context c, int limit) {
        sp(c).edit().putInt("limit", limit).apply();
    }

    private Prefs() {}
}
