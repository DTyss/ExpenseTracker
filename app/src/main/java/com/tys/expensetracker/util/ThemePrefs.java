package com.tys.expensetracker.util;

import android.content.Context;
import androidx.appcompat.app.AppCompatDelegate;

public class ThemePrefs {
    private static final String K = "theme";
    private static final String DARK = "dark";

    public static boolean isDark(Context c){
        return c.getSharedPreferences(K, Context.MODE_PRIVATE).getBoolean(DARK, false);
    }

    public static void setDark(Context c, boolean dark){
        c.getSharedPreferences(K, Context.MODE_PRIVATE).edit().putBoolean(DARK, dark).apply();
        AppCompatDelegate.setDefaultNightMode(dark
                ? AppCompatDelegate.MODE_NIGHT_YES
                : AppCompatDelegate.MODE_NIGHT_NO);
    }

    public static void apply(Context c){
        AppCompatDelegate.setDefaultNightMode(isDark(c)
                ? AppCompatDelegate.MODE_NIGHT_YES
                : AppCompatDelegate.MODE_NIGHT_NO);
    }
}
