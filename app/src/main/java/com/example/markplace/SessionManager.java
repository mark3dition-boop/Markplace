package com.example.markplace;

import android.content.Context;
import android.content.SharedPreferences;

public class SessionManager {
    private static final String PREF_NAME = "bmart_prefs";
    private static final String KEY_TOKEN = "bmart_token";
    private static final String KEY_USERNAME = "bmart_username";
    private static final String KEY_FULLNAME = "bmart_fullname";

    private final SharedPreferences prefs;

    public SessionManager(Context context) {
        prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public void saveSession(String token, String username, String fullName) {
        prefs.edit()
                .putString(KEY_TOKEN, token)
                .putString(KEY_USERNAME, username)
                .putString(KEY_FULLNAME, fullName)
                .apply();
    }

    public boolean isLoggedIn() {
        return prefs.getString(KEY_TOKEN, null) != null;
    }

    public String getUsername() {
        return prefs.getString(KEY_USERNAME, "");
    }

    public String getFullName() {
        return prefs.getString(KEY_FULLNAME, "");
    }

    public void clearSession() {
        prefs.edit().clear().apply();
    }
}