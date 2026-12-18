package com.binus.marketplace.data

import android.content.Context

class SessionManager(context: Context) {
    private val prefs = context.getSharedPreferences("bmart_prefs", Context.MODE_PRIVATE)

    var token: String?
        get() = prefs.getString(KEY_TOKEN, null)
        set(value) = prefs.edit().putString(KEY_TOKEN, value).apply()

    var userId: Int
        get() = prefs.getInt(KEY_USER_ID, -1)
        set(value) = prefs.edit().putInt(KEY_USER_ID, value).apply()

    var username: String
        get() = prefs.getString(KEY_USERNAME, "") ?: ""
        set(value) = prefs.edit().putString(KEY_USERNAME, value).apply()

    var firstName: String
        get() = prefs.getString(KEY_FIRST_NAME, "") ?: ""
        set(value) = prefs.edit().putString(KEY_FIRST_NAME, value).apply()

    var lastName: String
        get() = prefs.getString(KEY_LAST_NAME, "") ?: ""
        set(value) = prefs.edit().putString(KEY_LAST_NAME, value).apply()

    var profileImage: String?
        get() = prefs.getString(KEY_PROFILE_IMAGE, null)
        set(value) = prefs.edit().putString(KEY_PROFILE_IMAGE, value).apply()

    var useRemoteApi: Boolean
        get() = prefs.getBoolean(KEY_USE_REMOTE_API, false)
        set(value) = prefs.edit().putBoolean(KEY_USE_REMOTE_API, value).apply()

    var apiBaseUrl: String
        get() = prefs.getString(KEY_API_BASE_URL, DEFAULT_API_URL) ?: DEFAULT_API_URL
        set(value) {
            val normalized = value.trim().let { if (it.endsWith("/")) it else "$it/" }
            prefs.edit().putString(KEY_API_BASE_URL, normalized).apply()
        }

    fun isLoggedIn(): Boolean = userId > 0 && !token.isNullOrBlank()

    fun saveLogin(
        token: String,
        userId: Int,
        username: String,
        firstName: String,
        lastName: String,
        profileImage: String?,
    ) {
        prefs.edit()
            .putString(KEY_TOKEN, token)
            .putInt(KEY_USER_ID, userId)
            .putString(KEY_USERNAME, username)
            .putString(KEY_FIRST_NAME, firstName)
            .putString(KEY_LAST_NAME, lastName)
            .putString(KEY_PROFILE_IMAGE, profileImage)
            .apply()
    }

    fun clearAuth() {
        prefs.edit()
            .remove(KEY_TOKEN)
            .remove(KEY_USER_ID)
            .remove(KEY_USERNAME)
            .remove(KEY_FIRST_NAME)
            .remove(KEY_LAST_NAME)
            .remove(KEY_PROFILE_IMAGE)
            .apply()
    }

    companion object {
        const val DEFAULT_API_URL = "http://10.0.2.2:5082/api/v1/"
        private const val KEY_TOKEN = "token"
        private const val KEY_USER_ID = "user_id"
        private const val KEY_USERNAME = "username"
        private const val KEY_FIRST_NAME = "first_name"
        private const val KEY_LAST_NAME = "last_name"
        private const val KEY_PROFILE_IMAGE = "profile_image"
        private const val KEY_USE_REMOTE_API = "use_remote_api"
        private const val KEY_API_BASE_URL = "api_base_url"
    }
}
