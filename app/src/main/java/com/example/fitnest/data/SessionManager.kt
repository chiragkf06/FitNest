package com.example.fitnest.data

import android.content.Context
import android.content.SharedPreferences
import com.example.fitnest.model.DailyMeal
import com.example.fitnest.model.FriendRequest
import com.example.fitnest.model.NotificationModel
import com.example.fitnest.model.UserProfile
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.security.MessageDigest
import java.util.Locale

data class LocalRegisteredAccount(
    val uid: String,
    val name: String,
    val email: String,
    val passwordHash: String
)

class SessionManager(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val gson = Gson()

    fun isDarkMode(): Boolean = prefs.getBoolean(KEY_DARK_MODE, false)

    fun setDarkMode(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DARK_MODE, enabled).apply()
    }

    fun isImperialUnits(): Boolean = prefs.getBoolean(KEY_IMPERIAL_UNITS, false)

    fun setImperialUnits(imperial: Boolean) {
        prefs.edit().putBoolean(KEY_IMPERIAL_UNITS, imperial).apply()
    }

    fun isDemoLoggedIn(): Boolean = prefs.getBoolean(KEY_DEMO_LOGGED_IN, false)

    fun setDemoLoggedIn(loggedIn: Boolean) {
        prefs.edit().putBoolean(KEY_DEMO_LOGGED_IN, loggedIn).apply()
    }

    fun getUid(): String = prefs.getString(KEY_UID, "") ?: ""

    fun setUid(uid: String) {
        prefs.edit().putString(KEY_UID, uid).apply()
    }

    fun saveCachedProfile(profile: UserProfile) {
        val json = gson.toJson(profile)
        prefs.edit().apply {
            putString(KEY_CACHED_PROFILE, json)
            putString(KEY_UID, profile.uid)
            if (profile.uid.isNotBlank()) {
                putString("$KEY_USER_PROFILE_PREFIX${profile.uid}", json)
            }
            apply()
        }
    }

    fun getCachedProfile(): UserProfile? {
        val json = prefs.getString(KEY_CACHED_PROFILE, null) ?: return null
        return try {
            gson.fromJson(json, UserProfile::class.java)
        } catch (_: Exception) {
            null
        }
    }

    fun saveProfileForUidOnly(profile: UserProfile) {
        if (profile.uid.isBlank()) return
        val json = gson.toJson(profile)
        prefs.edit().putString("$KEY_USER_PROFILE_PREFIX${profile.uid}", json).apply()
    }

    fun getSavedProfileForUid(uid: String): UserProfile? {
        if (uid.isBlank()) return null
        val json = prefs.getString("$KEY_USER_PROFILE_PREFIX$uid", null) ?: return null
        return try {
            gson.fromJson(json, UserProfile::class.java)
        } catch (_: Exception) {
            null
        }
    }

    fun saveCachedMeals(dateKey: String, meals: List<DailyMeal>) {
        val json = gson.toJson(meals)
        val uid = getUid()
        prefs.edit().apply {
            putString("$KEY_MEALS_PREFIX$dateKey", json)
            if (uid.isNotBlank()) {
                putString("$KEY_USER_MEALS_PREFIX${uid}_$dateKey", json)
            }
            apply()
        }
    }

    fun getCachedMeals(dateKey: String): MutableList<DailyMeal>? {
        val uid = getUid()
        val json = prefs.getString("$KEY_MEALS_PREFIX$dateKey", null)
            ?: if (uid.isNotBlank()) prefs.getString("$KEY_USER_MEALS_PREFIX${uid}_$dateKey", null) else null
            ?: return null
        return try {
            val type = object : TypeToken<MutableList<DailyMeal>>() {}.type
            gson.fromJson<MutableList<DailyMeal>>(json, type)
        } catch (_: Exception) {
            null
        }
    }

    fun saveMealsForUidOnly(uid: String, dateKey: String, meals: List<DailyMeal>) {
        if (uid.isBlank()) return
        val json = gson.toJson(meals)
        prefs.edit().putString("$KEY_USER_MEALS_PREFIX${uid}_$dateKey", json).apply()
    }

    fun getMealsForUidOnly(uid: String, dateKey: String): MutableList<DailyMeal>? {
        if (uid.isBlank()) return null
        val json = prefs.getString("$KEY_USER_MEALS_PREFIX${uid}_$dateKey", null) ?: return null
        return try {
            val type = object : TypeToken<MutableList<DailyMeal>>() {}.type
            gson.fromJson<MutableList<DailyMeal>>(json, type)
        } catch (_: Exception) {
            null
        }
    }

    fun getNotificationsForUid(uid: String): MutableList<NotificationModel> {
        if (uid.isBlank()) return mutableListOf()
        val json = prefs.getString("$KEY_USER_NOTIFS_PREFIX$uid", null) ?: return mutableListOf()
        return try {
            val type = object : TypeToken<MutableList<NotificationModel>>() {}.type
            gson.fromJson<MutableList<NotificationModel>>(json, type) ?: mutableListOf()
        } catch (_: Exception) {
            mutableListOf()
        }
    }

    fun saveNotificationsForUid(uid: String, list: List<NotificationModel>) {
        if (uid.isBlank()) return
        val json = gson.toJson(list)
        prefs.edit().apply {
            putString("$KEY_USER_NOTIFS_PREFIX$uid", json)
            if (uid == getUid()) {
                putString(KEY_NOTIFICATIONS, json)
            }
            apply()
        }
    }

    fun getFriendRequests(uid: String = getUid()): MutableList<FriendRequest> {
        val scopedKey = if (uid.isNotBlank()) "friend_requests_$uid" else KEY_FRIEND_REQUESTS
        val json = prefs.getString(scopedKey, null)
            ?: prefs.getString(KEY_FRIEND_REQUESTS, null)
            ?: return mutableListOf()
        return try {
            val type = object : TypeToken<MutableList<FriendRequest>>() {}.type
            gson.fromJson<MutableList<FriendRequest>>(json, type) ?: mutableListOf()
        } catch (_: Exception) {
            mutableListOf()
        }
    }

    fun saveFriendRequests(list: List<FriendRequest>, uid: String = getUid()) {
        val scopedKey = if (uid.isNotBlank()) "friend_requests_$uid" else KEY_FRIEND_REQUESTS
        prefs.edit().putString(scopedKey, gson.toJson(list)).apply()
    }

    fun isDateSeeded(dateKey: String): Boolean =
        prefs.getBoolean("$KEY_SEEDED_PREFIX$dateKey", false)

    fun setDateSeeded(dateKey: String, seeded: Boolean = true) {
        prefs.edit().putBoolean("$KEY_SEEDED_PREFIX$dateKey", seeded).apply()
    }

    fun saveCachedNotifications(list: List<NotificationModel>) {
        val json = gson.toJson(list)
        val uid = getUid()
        prefs.edit().apply {
            putString(KEY_NOTIFICATIONS, json)
            if (uid.isNotBlank()) {
                putString("$KEY_USER_NOTIFS_PREFIX$uid", json)
            }
            apply()
        }
    }

    fun getCachedNotifications(): MutableList<NotificationModel>? {
        val uid = getUid()
        val json = prefs.getString(KEY_NOTIFICATIONS, null)
            ?: if (uid.isNotBlank()) prefs.getString("$KEY_USER_NOTIFS_PREFIX$uid", null) else null
            ?: return null
        return try {
            val type = object : TypeToken<MutableList<NotificationModel>>() {}.type
            gson.fromJson<MutableList<NotificationModel>>(json, type)
        } catch (_: Exception) {
            null
        }
    }

    fun saveLocalAccount(uid: String, name: String, email: String, password: String) {
        val normalizedEmail = email.trim().lowercase(Locale.US)
        val accounts = getLocalAccountsMap().toMutableMap()
        accounts[normalizedEmail] = LocalRegisteredAccount(
            uid = uid,
            name = name.trim(),
            email = normalizedEmail,
            passwordHash = hashPassword(password)
        )
        prefs.edit().putString(KEY_LOCAL_ACCOUNTS, gson.toJson(accounts)).apply()
    }

    fun updateLocalPassword(email: String, newPassword: String): Boolean {
        val normalizedEmail = email.trim().lowercase(Locale.US)
        val accounts = getLocalAccountsMap().toMutableMap()
        val existing = accounts[normalizedEmail] ?: return false
        accounts[normalizedEmail] = existing.copy(passwordHash = hashPassword(newPassword))
        prefs.edit().putString(KEY_LOCAL_ACCOUNTS, gson.toJson(accounts)).apply()
        return true
    }

    fun getLocalAccount(email: String): LocalRegisteredAccount? {
        val normalizedEmail = email.trim().lowercase(Locale.US)
        return getLocalAccountsMap()[normalizedEmail]
    }

    fun getAllLocalAccounts(): List<LocalRegisteredAccount> = getLocalAccountsMap().values.toList()

    fun verifyLocalPassword(account: LocalRegisteredAccount, password: String): Boolean {
        return if (account.passwordHash.contains(":")) {
            val parts = account.passwordHash.split(":", limit = 2)
            parts.size == 2 && hashPassword(password, parts[0]) == account.passwordHash
        } else {
            account.passwordHash == legacySha256(password)
        }
    }

    private fun getLocalAccountsMap(): Map<String, LocalRegisteredAccount> {
        val json = prefs.getString(KEY_LOCAL_ACCOUNTS, null) ?: return emptyMap()
        return try {
            val type = object : TypeToken<Map<String, LocalRegisteredAccount>>() {}.type
            gson.fromJson<Map<String, LocalRegisteredAccount>>(json, type) ?: emptyMap()
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun hashPassword(
        password: String,
        salt: String = java.util.UUID.randomUUID().toString().replace("-", "").take(16)
    ): String {
        val digest = legacySha256("$salt:$password")
        return "$salt:$digest"
    }

    private fun legacySha256(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun clearSession() {
        val preserved = prefs.all.filterKeys { key ->
            key == KEY_DARK_MODE ||
                key == KEY_IMPERIAL_UNITS ||
                key == KEY_LOCAL_ACCOUNTS ||
                key.startsWith("friend_requests_") ||
                key.startsWith(KEY_USER_PROFILE_PREFIX) ||
                key.startsWith(KEY_USER_MEALS_PREFIX) ||
                key.startsWith(KEY_USER_NOTIFS_PREFIX)
        }
        prefs.edit().clear().apply()
        prefs.edit().apply {
            preserved.forEach { (k, v) ->
                when (v) {
                    is Boolean -> putBoolean(k, v)
                    is String -> putString(k, v)
                    is Int -> putInt(k, v)
                    is Long -> putLong(k, v)
                    is Float -> putFloat(k, v)
                }
            }
            apply()
        }
    }

    companion object {
        private const val PREFS_NAME = "fitnest_prefs"
        private const val KEY_DARK_MODE = "dark_mode"
        private const val KEY_IMPERIAL_UNITS = "imperial_units"
        private const val KEY_DEMO_LOGGED_IN = "demo_logged_in"
        private const val KEY_UID = "user_uid"
        private const val KEY_CACHED_PROFILE = "cached_profile"
        private const val KEY_MEALS_PREFIX = "meals_"
        private const val KEY_SEEDED_PREFIX = "meals_seeded_"
        private const val KEY_NOTIFICATIONS = "cached_notifications"
        private const val KEY_LOCAL_ACCOUNTS = "local_registered_accounts"
        private const val KEY_FRIEND_REQUESTS = "friend_requests"
        private const val KEY_USER_PROFILE_PREFIX = "user_profile_"
        private const val KEY_USER_MEALS_PREFIX = "user_meals_"
        private const val KEY_USER_NOTIFS_PREFIX = "user_notifs_"
    }
}
