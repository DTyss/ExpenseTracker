package com.tys.expensetracker.util;
import android.content.*;
public class Prefs {
    public static void saveToken(Context c, String token){
        c.getSharedPreferences("auth", Context.MODE_PRIVATE).edit().putString("token", token).apply();
    }
    public static String getToken(Context c){
        return c.getSharedPreferences("auth", Context.MODE_PRIVATE).getString("token", "");
    }
}