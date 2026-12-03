package com.example.fitnest.data

import android.content.Context
import android.content.SharedPreferences
import com.example.fitnest.R
import com.example.fitnest.model.DailyMeal
import com.example.fitnest.model.FriendRequest
import com.example.fitnest.model.NotificationModel
import com.example.fitnest.model.UserProfile
import com.example.fitnest.model.WeightEntry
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
            gson.fromJson(json, UserProfile::class.java)?.let(::sanitizeProfile)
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
            gson.fromJson(json, UserProfile::class.java)?.let(::sanitizeProfile)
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
            val type = object : TypeToken<MutableList<DailyMeal?>>() {}.type
            gson.fromJson<MutableList<DailyMeal?>>(json, type)
                ?.filterNotNull()
                ?.map(::sanitizeMeal)
                ?.toMutableList()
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
            val type = object : TypeToken<MutableList<DailyMeal?>>() {}.type
            gson.fromJson<MutableList<DailyMeal?>>(json, type)
                ?.filterNotNull()
                ?.map(::sanitizeMeal)
                ?.toMutableList()
        } catch (_: Exception) {
            null
        }
    }

    fun getNotificationsForUid(uid: String): MutableList<NotificationModel> {
        if (uid.isBlank()) return mutableListOf()
        val json = prefs.getString("$KEY_USER_NOTIFS_PREFIX$uid", null) ?: return mutableListOf()
        return try {
            val type = object : TypeToken<MutableList<NotificationModel?>>() {}.type
            gson.fromJson<MutableList<NotificationModel?>>(json, type)
                ?.filterNotNull()
                ?.map(::sanitizeNotification)
                ?.toMutableList()
                ?: mutableListOf()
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
            val type = object : TypeToken<MutableList<FriendRequest?>>() {}.type
            gson.fromJson<MutableList<FriendRequest?>>(json, type)
                ?.filterNotNull()
                ?.map(::sanitizeFriendRequest)
                ?.toMutableList()
                ?: mutableListOf()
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
            val type = object : TypeToken<MutableList<NotificationModel?>>() {}.type
            gson.fromJson<MutableList<NotificationModel?>>(json, type)
                ?.filterNotNull()
                ?.map(::sanitizeNotification)
                ?.toMutableList()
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
            val type = object : TypeToken<Map<String, LocalRegisteredAccount?>>() {}.type
            val raw = gson.fromJson<Map<String, LocalRegisteredAccount?>>(json, type) ?: emptyMap()
            raw.mapNotNull { (k, v) ->
                if (v != null) safeString(k) to sanitizeLocalAccount(v) else null
            }.toMap()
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

        private fun safeString(value: Any?, fallback: String = ""): String =
            (value as? String) ?: fallback

        private fun safeStringList(value: Any?): List<String> =
            (value as? List<*>)?.filterIsInstance<String>() ?: emptyList()

        internal fun sanitizeProfile(profile: UserProfile): UserProfile {
            val rawHistory = (profile.weightHistory as? List<*>)?.filterIsInstance<WeightEntry>() ?: emptyList()
            return UserProfile(
                uid = safeString(profile.uid),
                name = safeString(profile.name, "FitNest User"),
                email = safeString(profile.email),
                mobileNumber = safeString(profile.mobileNumber),
                city = safeString(profile.city),
                address = safeString(profile.address),
                xp = profile.xp,
                dailyCalorieGoal = profile.dailyCalorieGoal,
                weightKg = profile.weightKg,
                heightCm = profile.heightCm,
                targetWeightKg = profile.targetWeightKg,
                age = profile.age,
                gender = safeString(profile.gender),
                fitnessGoal = safeString(profile.fitnessGoal),
                dietPreference = safeString(profile.dietPreference),
                workoutPreference = safeString(profile.workoutPreference),
                workoutFrequencyPerWeek = profile.workoutFrequencyPerWeek,
                activityLevel = safeString(profile.activityLevel),
                onboardingCompleted = profile.onboardingCompleted,
                weeklySteps = profile.weeklySteps,
                weeklyWorkouts = profile.weeklyWorkouts,
                hydrationMl = profile.hydrationMl,
                hydrationDate = safeString(profile.hydrationDate),
                weekStartDate = safeString(profile.weekStartDate),
                streakDays = profile.streakDays,
                lastActiveDate = safeString(profile.lastActiveDate),
                mealsScanned = profile.mealsScanned,
                joinedChallenges = safeStringList(profile.joinedChallenges),
                unlockedAchievements = safeStringList(profile.unlockedAchievements),
                isPremium = profile.isPremium,
                completedWorkoutsToday = safeStringList(profile.completedWorkoutsToday),
                completedWorkoutsDate = safeString(profile.completedWorkoutsDate),
                weightHistory = rawHistory.map { entry ->
                    WeightEntry(
                        dateKey = safeString(entry.dateKey),
                        dayLabel = safeString(entry.dayLabel),
                        weightKg = entry.weightKg
                    )
                },
                registrationDate = safeString(profile.registrationDate),
                friendUids = safeStringList(profile.friendUids),
                updatedAt = profile.updatedAt
            )
        }

        internal fun sanitizeMeal(meal: DailyMeal): DailyMeal {
            val safeCalories = safeString(meal.calories)
            return DailyMeal(
                id = safeString(meal.id),
                mealType = safeString(meal.mealType),
                description = safeString(meal.description),
                calories = safeCalories,
                isCompleted = meal.isCompleted,
                iconRes = R.drawable.ic_diet,
                caloriesKcal = if (meal.caloriesKcal != 0) meal.caloriesKcal else DailyMeal.parseCaloriesInt(safeCalories),
                proteinGrams = meal.proteinGrams,
                carbsGrams = meal.carbsGrams,
                fatGrams = meal.fatGrams,
                fiberGrams = meal.fiberGrams,
                sugarGrams = meal.sugarGrams,
                sodiumMg = meal.sodiumMg,
                potassiumMg = meal.potassiumMg,
                calciumMg = meal.calciumMg,
                ironMg = meal.ironMg,
                vitaminCMg = meal.vitaminCMg,
                dateKey = safeString(meal.dateKey),
                aiConfidence = meal.aiConfidence,
                aiAdvice = meal.aiAdvice,
                items = safeStringList(meal.items)
            )
        }

        internal fun sanitizeNotification(notif: NotificationModel): NotificationModel =
            NotificationModel(
                id = safeString(notif.id),
                title = safeString(notif.title),
                description = safeString(notif.description),
                time = safeString(notif.time),
                iconRes = notif.iconRes,
                type = safeString(notif.type, "general"),
                timestamp = notif.timestamp,
                relatedUid = safeString(notif.relatedUid),
                relatedName = safeString(notif.relatedName),
                requestId = safeString(notif.requestId),
                requestStatus = safeString(notif.requestStatus),
                isRead = notif.isRead
            )

        internal fun sanitizeFriendRequest(req: FriendRequest): FriendRequest =
            FriendRequest(
                id = safeString(req.id),
                fromUid = safeString(req.fromUid),
                fromName = safeString(req.fromName),
                toUid = safeString(req.toUid),
                toName = safeString(req.toName),
                status = safeString(req.status, "pending"),
                createdAt = req.createdAt
            )

        internal fun sanitizeLocalAccount(account: LocalRegisteredAccount): LocalRegisteredAccount =
            LocalRegisteredAccount(
                uid = safeString(account.uid),
                name = safeString(account.name),
                email = safeString(account.email),
                passwordHash = safeString(account.passwordHash)
            )
    }
}
