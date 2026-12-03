package com.example.fitnest.data

import android.content.Context
import android.os.Bundle
import com.example.fitnest.BuildConfig
import com.example.fitnest.R
import com.example.fitnest.model.DailyMeal
import com.example.fitnest.model.ExerciseDetail
import com.example.fitnest.model.FoodAnalysisResult
import com.example.fitnest.model.FriendRequest
import com.example.fitnest.model.LeaderboardUser
import com.example.fitnest.model.NotificationModel
import com.example.fitnest.model.UserProfile
import com.example.fitnest.model.WeightEntry
import com.example.fitnest.network.SmtpOtpMailer
import com.example.fitnest.utils.EmailValidator
import com.google.firebase.FirebaseApp
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FieldPath
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

sealed class AuthResultState {
    data class Success(val profile: UserProfile, val isDemoFallback: Boolean = false) : AuthResultState()
    data class Error(val message: String, val canFallbackToDemo: Boolean = false) : AuthResultState()
}

sealed class PasswordResetState {
    data class EmailSent(val message: String) : PasswordResetState()
    data class OtpSent(
        val email: String,
        val verificationCode: String,
        val expiresAtMillis: Long
    ) : PasswordResetState()
    data class Error(val message: String) : PasswordResetState()
}

data class CalorieProgressData(
    val weekly: List<Pair<String, Int>>,
    val monthly: List<Pair<String, Int>>,
    val yearly: List<Pair<String, Int>>
)

class FitNestRepository private constructor(context: Context) {

    private val appContext = context.applicationContext
    val session = SessionManager(appContext)

    init {
        seedDummyAccountsIfNeeded()
    }

    fun seedDummyAccountsIfNeeded() {
        if (!BuildConfig.DEBUG && !isFirebaseTemplatePlaceholder()) return
        val demoRegDate = dateKeyForOffset(-6)
        DummyAccountSeed.accounts.forEach { dummy ->
            if (session.getLocalAccount(dummy.email) == null) {
                session.saveLocalAccount(
                    uid = dummy.uid,
                    name = dummy.name,
                    email = dummy.email,
                    password = DummyAccountSeed.COMMON_PASSWORD
                )
            }
            val existingSaved = session.getSavedProfileForUid(dummy.uid)
            if (existingSaved == null) {
                session.saveProfileForUidOnly(DummyAccountSeed.toUserProfile(dummy, demoRegDate))
            } else if (dayOffsetFromDateKey(existingSaved.registrationDate) > -6) {
                val upgraded = existingSaved.copy(registrationDate = demoRegDate)
                session.saveProfileForUidOnly(upgraded)
                if (session.getUid() == dummy.uid) {
                    session.saveCachedProfile(upgraded)
                }
            }

            // Seed already-scanned meals for previous days (-6..-1) for demo accounts
            for (offset in -6..-1) {
                val dk = dateKeyForOffset(offset)
                if (session.getMealsForUidOnly(dummy.uid, dk) == null) {
                    session.saveMealsForUidOnly(
                        dummy.uid,
                        dk,
                        DummyAccountSeed.sampleScannedMealsForDay(dummy, dk, offset)
                    )
                }
            }
        }
    }

    private val _profileFlow = MutableStateFlow<UserProfile?>(null)
    val profileFlow: StateFlow<UserProfile?> = _profileFlow.asStateFlow()

    private val _todayMealsFlow = MutableStateFlow<List<DailyMeal>>(emptyList())
    val todayMealsFlow: StateFlow<List<DailyMeal>> = _todayMealsFlow.asStateFlow()

    private val _unreadNotificationsFlow = MutableStateFlow(false)
    val unreadNotificationsFlow: StateFlow<Boolean> = _unreadNotificationsFlow.asStateFlow()

    private var profileListener: ListenerRegistration? = null
    private var todayMealsListener: ListenerRegistration? = null
    private var notificationsListener: ListenerRegistration? = null
    private var listeningUid: String? = null
    private var listeningDateKey: String? = null

    private val firebaseAuth: FirebaseAuth? by lazy {
        try {
            if (FirebaseApp.getApps(appContext).isEmpty()) {
                FirebaseApp.initializeApp(appContext)
            }
            FirebaseAuth.getInstance()
        } catch (_: Exception) {
            null
        }
    }

    private val firestore: FirebaseFirestore? by lazy {
        try {
            if (FirebaseApp.getApps(appContext).isEmpty()) {
                FirebaseApp.initializeApp(appContext)
            }
            FirebaseFirestore.getInstance()
        } catch (_: Exception) {
            null
        }
    }

    private val analytics: FirebaseAnalytics? by lazy {
        try {
            if (FirebaseApp.getApps(appContext).isEmpty()) {
                FirebaseApp.initializeApp(appContext)
            }
            FirebaseAnalytics.getInstance(appContext)
        } catch (_: Exception) {
            null
        }
    }

    private fun logAnalyticsEvent(eventName: String, params: Bundle? = null) {
        if (isFirebaseTemplatePlaceholder()) return
        try {
            analytics?.logEvent(eventName, params)
        } catch (_: Exception) {
        }
    }

    fun isFirebaseTemplatePlaceholder(): Boolean {
        return try {
            val apiKey = FirebaseApp.getInstance().options.apiKey
            apiKey.isBlank() ||
                apiKey.contains("DemoKey", ignoreCase = true) ||
                apiKey.contains("ReplaceWithYours", ignoreCase = true)
        } catch (_: Exception) {
            true
        }
    }

    fun isUserLoggedIn(): Boolean {
        val firebaseUser = try {
            firebaseAuth?.currentUser
        } catch (_: Exception) {
            null
        }
        return firebaseUser != null || session.isDemoLoggedIn()
    }

    fun currentUid(): String {
        val fbUid = try {
            firebaseAuth?.currentUser?.uid
        } catch (_: Exception) {
            null
        }
        return fbUid ?: session.getUid().ifEmpty { "demo_user" }
    }

    suspend fun signUp(fullName: String, email: String, password: String): AuthResultState {
        val emailCheck = EmailValidator.validate(email)
        if (!emailCheck.isValid) {
            return AuthResultState.Error(emailCheck.errorMessage ?: "Please enter a valid email address.")
        }
        val normalizedEmail = email.trim().lowercase(Locale.US)
        val auth = firebaseAuth
        if (auth == null || isFirebaseTemplatePlaceholder()) {
            if (session.getLocalAccount(normalizedEmail) != null) {
                return AuthResultState.Error("An account already exists with this email.")
            }
            val uid = "local_${normalizedEmail.hashCode().toUInt()}"
            stopRealtimeSync()
            session.clearSession()
            session.saveLocalAccount(uid, fullName, normalizedEmail, password)
            session.setDemoLoggedIn(true)
            val profile = UserProfile(
                uid = uid,
                name = fullName.trim(),
                email = normalizedEmail,
                onboardingCompleted = false,
                completedWorkoutsDate = todayDateKey(),
                registrationDate = todayDateKey()
            )
            session.saveCachedProfile(profile)
            _profileFlow.value = profile
            _todayMealsFlow.value = emptyList()
            return AuthResultState.Success(profile, isDemoFallback = true)
        }

        return try {
            val result = auth.createUserWithEmailAndPassword(normalizedEmail, password).await()
            val user = result.user ?: return AuthResultState.Error("Failed to create account.")
            try {
                val profileUpdate = UserProfileChangeRequest.Builder()
                    .setDisplayName(fullName.trim())
                    .build()
                user.updateProfile(profileUpdate).await()
            } catch (_: Exception) {
                // Non-fatal if displayName update fails
            }
            try {
                user.sendEmailVerification()
            } catch (_: Exception) {
            }

            stopRealtimeSync()
            session.clearSession()
            session.setDemoLoggedIn(false)

            val profile = UserProfile(
                uid = user.uid,
                name = fullName.trim(),
                email = normalizedEmail,
                onboardingCompleted = false,
                completedWorkoutsDate = todayDateKey(),
                registrationDate = todayDateKey()
            )
            saveUserProfile(profile)
            markEmailRegisteredInFirestore(normalizedEmail, user.uid)
            _todayMealsFlow.value = emptyList()
            startRealtimeSync()
            logAnalyticsEvent(FirebaseAnalytics.Event.SIGN_UP)
            AuthResultState.Success(profile)
        } catch (e: Exception) {
            val msg = e.localizedMessage ?: "Sign up failed"
            AuthResultState.Error(mapFirebaseAuthError(e, msg), canFallbackToDemo = false)
        }
    }

    suspend fun signIn(email: String, password: String): AuthResultState {
        seedDummyAccountsIfNeeded()
        val normalizedEmail = email.trim().lowercase(Locale.US)
        val auth = firebaseAuth
        if (auth == null || isFirebaseTemplatePlaceholder()) {
            val localAccount = session.getLocalAccount(normalizedEmail)
                ?: return AuthResultState.Error("No account found with this email. Please Sign Up first.")
            if (!session.verifyLocalPassword(localAccount, password)) {
                return AuthResultState.Error("Incorrect email or password.")
            }
            val existingProfile = session.getSavedProfileForUid(localAccount.uid)
                ?: session.getCachedProfile()?.takeIf { it.uid == localAccount.uid }
            stopRealtimeSync()
            session.clearSession()
            session.setDemoLoggedIn(true)
            val profile = (existingProfile ?: UserProfile(
                uid = localAccount.uid,
                name = localAccount.name,
                email = localAccount.email,
                onboardingCompleted = false,
                completedWorkoutsDate = todayDateKey()
            )).let { normalizeDailyWorkouts(it) }
            session.saveCachedProfile(profile)
            _profileFlow.value = profile
            _todayMealsFlow.value = session.getCachedMeals(todayDateKey()) ?: emptyList()
            return AuthResultState.Success(profile, isDemoFallback = true)
        }

        return try {
            val result = auth.signInWithEmailAndPassword(normalizedEmail, password).await()
            val user = result.user ?: return AuthResultState.Error("Authentication failed.")
            stopRealtimeSync()
            session.clearSession()
            session.setDemoLoggedIn(false)
            val fetched = fetchUserProfile(user.uid, user.displayName ?: normalizedEmail.substringBefore("@"), normalizedEmail)
            markEmailRegisteredInFirestore(normalizedEmail, user.uid)
            _profileFlow.value = fetched
            _todayMealsFlow.value = getMealsForDate(todayDateKey())
            startRealtimeSync()
            logAnalyticsEvent(FirebaseAnalytics.Event.LOGIN)
            AuthResultState.Success(fetched)
        } catch (e: Exception) {
            val msg = e.localizedMessage ?: "Sign in failed"
            val mapped = mapFirebaseAuthError(e, msg)
            val isMissingAccount = if (e is FirebaseAuthException &&
                (e.errorCode == "ERROR_INVALID_CREDENTIAL" || e.errorCode == "ERROR_USER_NOT_FOUND")
            ) {
                checkEmailRegisteredInFirestore(normalizedEmail) == false
            } else {
                false
            }
            val finalMsg = if (isMissingAccount) {
                "No account found with this email. Please Sign Up first."
            } else {
                mapped
            }
            AuthResultState.Error(finalMsg, canFallbackToDemo = false)
        }
    }

    suspend fun sendPasswordReset(email: String): PasswordResetState {
        val emailCheck = EmailValidator.validate(email)
        if (!emailCheck.isValid) {
            return PasswordResetState.Error(emailCheck.errorMessage ?: "Please enter a valid email address.")
        }
        val normalizedEmail = email.trim().lowercase(Locale.US)
        val auth = firebaseAuth
        if (auth == null || isFirebaseTemplatePlaceholder()) {
            session.getLocalAccount(normalizedEmail)
                ?: return PasswordResetState.Error("No account found with this email. Please Sign Up first.")
            val otp = SmtpOtpMailer.generateOtp()
            val sendResult = SmtpOtpMailer.sendPasswordResetOtp(
                recipientEmail = normalizedEmail,
                otpCode = otp
            )
            return sendResult.fold(
                onSuccess = {
                    PasswordResetState.OtpSent(
                        email = normalizedEmail,
                        verificationCode = otp,
                        expiresAtMillis = System.currentTimeMillis() + SmtpOtpMailer.OTP_VALIDITY_MS
                    )
                },
                onFailure = { error ->
                    PasswordResetState.Error(
                        error.message ?: "Unable to send OTP email. Please try again."
                    )
                }
            )
        }

        if (checkEmailRegisteredInFirestore(normalizedEmail) == false) {
            return PasswordResetState.Error("No account found with this email. Please Sign Up first.")
        }

        return try {
            auth.sendPasswordResetEmail(normalizedEmail).await()
            PasswordResetState.EmailSent(
                "Password reset link sent to $normalizedEmail. Please check your inbox and spam folder."
            )
        } catch (e: Exception) {
            PasswordResetState.Error(
                mapFirebaseAuthError(e, e.localizedMessage ?: "Unable to send reset link")
            )
        }
    }

    fun resetLocalPassword(email: String, newPassword: String): Boolean {
        return session.updateLocalPassword(email, newPassword)
    }

    suspend fun completePasswordReset(email: String, newPassword: String): Result<String> {
        val normalizedEmail = email.trim().lowercase(Locale.US)
        val localUpdated = session.updateLocalPassword(normalizedEmail, newPassword)

        val auth = firebaseAuth
        if (auth == null || isFirebaseTemplatePlaceholder()) {
            return if (localUpdated) {
                Result.success("Your password for $normalizedEmail has been updated. You can now sign in with your new password.")
            } else {
                Result.failure(IllegalStateException("Could not update password for $normalizedEmail. Please try again."))
            }
        }

        val currentUser = auth.currentUser
        if (currentUser != null && currentUser.email.equals(normalizedEmail, ignoreCase = true)) {
            return try {
                currentUser.updatePassword(newPassword).await()
                Result.success("Your password for $normalizedEmail has been updated. You can now sign in with your new password.")
            } catch (e: Exception) {
                Result.failure(
                    IllegalStateException(
                        mapFirebaseAuthError(e, e.localizedMessage ?: "Failed to update Firebase password.")
                    )
                )
            }
        }

        return Result.failure(
            IllegalStateException(
                "Your 6-digit OTP was verified, but Firebase Authentication does not allow an unauthenticated app to overwrite a user's Firebase password without a backend Cloud Function (Firebase Admin SDK)."
            )
        )
    }

    private suspend fun markEmailRegisteredInFirestore(normalizedEmail: String, uid: String) {
        val db = firestore ?: return
        if (isFirebaseTemplatePlaceholder() || normalizedEmail.isBlank() || uid.isBlank()) return
        try {
            val data = hashMapOf(
                "registered" to true,
                "uid" to uid,
                "updatedAt" to System.currentTimeMillis()
            )
            db.collection("registered_emails")
                .document(normalizedEmail)
                .set(data, SetOptions.merge())
                .await()
        } catch (_: Exception) {
        }
    }

    private suspend fun checkEmailRegisteredInFirestore(normalizedEmail: String): Boolean? {
        val db = firestore ?: return null
        if (isFirebaseTemplatePlaceholder() || normalizedEmail.isBlank()) return null
        return try {
            val doc = db.collection("registered_emails")
                .document(normalizedEmail)
                .get()
                .await()
            doc.exists()
        } catch (_: Exception) {
            // Return null if rules forbid unauthenticated reads or device is offline
            null
        }
    }

    fun signOut() {
        stopRealtimeSync()
        try {
            firebaseAuth?.signOut()
        } catch (_: Exception) {
        }
        session.clearSession()
        _profileFlow.value = null
        _todayMealsFlow.value = emptyList()
        _unreadNotificationsFlow.value = false
    }

    fun startRealtimeSync() {
        val cached = session.getCachedProfile()?.let { normalizeDailyWorkouts(it) }
        if (cached != null && _profileFlow.value == null) {
            _profileFlow.value = cached
        }
        val todayKey = todayDateKey()
        val cachedMeals = session.getCachedMeals(todayKey)
        if (cachedMeals != null && _todayMealsFlow.value.isEmpty()) {
            _todayMealsFlow.value = cachedMeals
        }

        val uid = currentUid()
        val db = firestore ?: return
        if (isFirebaseTemplatePlaceholder() || uid.isBlank() || uid == "demo_user") return
        if (listeningUid == uid && listeningDateKey == todayKey && profileListener != null && todayMealsListener != null) {
            return
        }

        stopRealtimeSync()
        listeningUid = uid
        listeningDateKey = todayKey

        val fbUser = try {
            firebaseAuth?.currentUser
        } catch (_: Exception) {
            null
        }
        val fallbackName = fbUser?.displayName ?: cached?.name ?: "Athlete"
        val fallbackEmail = fbUser?.email ?: cached?.email ?: ""

        profileListener = db.collection("users").document(uid)
            .addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null || !snapshot.exists()) return@addSnapshotListener
                val liveProfile = normalizeDailyWorkouts(
                    docToUserProfile(uid, snapshot.data, fallbackName, fallbackEmail)
                )
                session.saveCachedProfile(liveProfile)
                _profileFlow.value = liveProfile
            }

        todayMealsListener = db.collection("users").document(uid)
            .collection("meals").document(todayKey)
            .collection("items")
            .addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null) return@addSnapshotListener
                val liveMeals = snapshot.documents.map { doc ->
                    val kcal = (doc.getLong("caloriesKcal") ?: 0L).toInt()
                    @Suppress("UNCHECKED_CAST")
                    val items = (doc.get("items") as? List<String>) ?: emptyList()
                    DailyMeal(
                        id = doc.id,
                        mealType = doc.getString("mealType") ?: "Meal",
                        description = doc.getString("description") ?: "",
                        calories = "$kcal kcal",
                        isCompleted = doc.getBoolean("isCompleted") ?: false,
                        iconRes = R.drawable.ic_diet,
                        caloriesKcal = kcal,
                        proteinGrams = (doc.getLong("proteinGrams") ?: 0L).toInt(),
                        carbsGrams = (doc.getLong("carbsGrams") ?: 0L).toInt(),
                        fatGrams = (doc.getLong("fatGrams") ?: 0L).toInt(),
                        fiberGrams = (doc.getLong("fiberGrams") ?: 0L).toInt(),
                        sugarGrams = (doc.getLong("sugarGrams") ?: 0L).toInt(),
                        sodiumMg = (doc.getLong("sodiumMg") ?: 0L).toInt(),
                        potassiumMg = (doc.getLong("potassiumMg") ?: 0L).toInt(),
                        calciumMg = (doc.getLong("calciumMg") ?: 0L).toInt(),
                        ironMg = doc.getDouble("ironMg") ?: 0.0,
                        vitaminCMg = (doc.getLong("vitaminCMg") ?: 0L).toInt(),
                        dateKey = todayKey,
                        aiConfidence = doc.getLong("aiConfidence")?.toInt(),
                        aiAdvice = doc.getString("aiAdvice"),
                        items = items
                    )
                }
                session.saveCachedMeals(todayKey, liveMeals)
                _todayMealsFlow.value = liveMeals
            }

        notificationsListener = db.collection("users").document(uid)
            .collection("notifications")
            .addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null) return@addSnapshotListener
                val hasUnread = snapshot.documents.any { !(it.getBoolean("isRead") ?: false) }
                _unreadNotificationsFlow.value = hasUnread
            }
    }

    fun stopRealtimeSync() {
        profileListener?.remove()
        profileListener = null
        todayMealsListener?.remove()
        todayMealsListener = null
        notificationsListener?.remove()
        notificationsListener = null
        listeningUid = null
        listeningDateKey = null
    }

    suspend fun getUserProfile(forceRefresh: Boolean = false): UserProfile {
        val cached = session.getCachedProfile()?.let { normalizeDailyWorkouts(it) }
        if (!forceRefresh && cached != null && (session.isDemoLoggedIn() || isFirebaseTemplatePlaceholder())) {
            _profileFlow.value = cached
            return cached
        }

        val fbUser = try {
            firebaseAuth?.currentUser
        } catch (_: Exception) {
            null
        }
        if (fbUser != null && !isFirebaseTemplatePlaceholder()) {
            val fetched = fetchUserProfile(
                fbUser.uid,
                fbUser.displayName ?: cached?.name ?: "Athlete",
                fbUser.email ?: cached?.email ?: ""
            )
            _profileFlow.value = fetched
            return fetched
        }

        return (cached ?: UserProfile(
            uid = currentUid(),
            name = "Athlete",
            email = "",
            completedWorkoutsDate = todayDateKey()
        ).also {
            session.saveCachedProfile(it)
        }).also {
            _profileFlow.value = it
        }
    }

    private fun normalizeDailyWorkouts(profile: UserProfile): UserProfile {
        val today = todayDateKey()
        val weekStart = currentWeekStartKey()
        val resolvedRegDate = profile.registrationDate.ifBlank {
            resolveFallbackRegistrationDate(profile)
        }
        var result = profile
        if (result.completedWorkoutsDate.isNotEmpty() && result.completedWorkoutsDate != today) {
            result = result.copy(completedWorkoutsToday = emptyList(), completedWorkoutsDate = today)
        }
        if (result.hydrationDate.isNotEmpty() && result.hydrationDate != today) {
            result = result.copy(hydrationMl = 0, hydrationDate = today)
        } else if (result.hydrationDate.isBlank()) {
            result = result.copy(hydrationDate = today)
        }
        if (result.weekStartDate.isNotEmpty() && result.weekStartDate != weekStart) {
            result = result.copy(weeklySteps = 0, weeklyWorkouts = 0, weekStartDate = weekStart)
        } else if (result.weekStartDate.isBlank()) {
            result = result.copy(weekStartDate = weekStart)
        }
        if (result.registrationDate != resolvedRegDate) {
            result = result.copy(registrationDate = resolvedRegDate)
        }
        return result
    }

    private fun currentWeekStartKey(): String {
        val cal = Calendar.getInstance()
        cal.firstDayOfWeek = Calendar.MONDAY
        cal.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
    }

    private fun resolveFallbackRegistrationDate(profile: UserProfile): String {
        val fbCreationMs = try {
            firebaseAuth?.currentUser?.metadata?.creationTimestamp ?: 0L
        } catch (_: Exception) {
            0L
        }
        if (fbCreationMs > 0L) {
            return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(fbCreationMs))
        }
        val earliestWeight = profile.weightHistory.map { it.dateKey }.filter { it.isNotBlank() }.minOrNull()
        return earliestWeight ?: todayDateKey()
    }

    private suspend fun fetchUserProfile(uid: String, fallbackName: String, email: String): UserProfile {
        val db = firestore
        if (db != null) {
            try {
                val doc = db.collection("users").document(uid).get().await()
                if (doc.exists()) {
                    val profile = docToUserProfile(uid, doc.data, fallbackName, email)
                    session.saveCachedProfile(profile)
                    return profile
                } else {
                    val newProfile = UserProfile(
                        uid = uid,
                        name = fallbackName.ifBlank { "Athlete" },
                        email = email,
                        onboardingCompleted = false,
                        completedWorkoutsDate = todayDateKey(),
                        hydrationDate = todayDateKey(),
                        weekStartDate = currentWeekStartKey(),
                        registrationDate = todayDateKey()
                    )
                    saveUserProfile(newProfile)
                    return newProfile
                }
            } catch (_: Exception) {
                // Fall back to cache when offline
            }
        }
        return session.getCachedProfile() ?: UserProfile(
            uid = uid,
            name = fallbackName.ifBlank { "Athlete" },
            email = email,
            onboardingCompleted = false,
            completedWorkoutsDate = todayDateKey()
        ).also {
            session.saveCachedProfile(it)
        }
    }

    suspend fun saveUserProfile(profile: UserProfile) {
        val updated = profile.copy(updatedAt = System.currentTimeMillis())
        session.saveCachedProfile(updated)
        _profileFlow.value = updated

        val db = firestore ?: return
        if (updated.uid.isBlank() || isFirebaseTemplatePlaceholder()) return

        try {
            val map = hashMapOf(
                "uid" to updated.uid,
                "name" to updated.name,
                "email" to updated.email,
                "mobileNumber" to updated.mobileNumber,
                "city" to updated.city,
                "address" to updated.address,
                "xp" to updated.xp,
                "level" to updated.calculateLevel(),
                "dailyCalorieGoal" to updated.dailyCalorieGoal,
                "weightKg" to updated.weightKg,
                "heightCm" to updated.heightCm,
                "targetWeightKg" to updated.targetWeightKg,
                "age" to updated.age,
                "gender" to updated.gender,
                "fitnessGoal" to updated.fitnessGoal,
                "dietPreference" to updated.dietPreference,
                "workoutPreference" to updated.workoutPreference,
                "workoutFrequencyPerWeek" to updated.workoutFrequencyPerWeek,
                "activityLevel" to updated.activityLevel,
                "onboardingCompleted" to updated.onboardingCompleted,
                "weeklySteps" to updated.weeklySteps,
                "weeklyWorkouts" to updated.weeklyWorkouts,
                "hydrationMl" to updated.hydrationMl,
                "hydrationDate" to updated.hydrationDate,
                "weekStartDate" to updated.weekStartDate,
                "streakDays" to updated.streakDays,
                "lastActiveDate" to updated.lastActiveDate,
                "mealsScanned" to updated.mealsScanned,
                "joinedChallenges" to updated.joinedChallenges,
                "unlockedAchievements" to updated.unlockedAchievements,
                "isPremium" to updated.isPremium,
                "completedWorkoutsToday" to updated.completedWorkoutsToday,
                "completedWorkoutsDate" to updated.completedWorkoutsDate,
                "weightHistory" to updated.weightHistory.map {
                    mapOf("dateKey" to it.dateKey, "dayLabel" to it.dayLabel, "weightKg" to it.weightKg)
                },
                "registrationDate" to updated.registrationDate,
                "friendUids" to updated.friendUids,
                "updatedAt" to updated.updatedAt
            )
            db.collection("users").document(updated.uid).set(map, SetOptions.merge()).await()
        } catch (_: Exception) {
            // Cached locally; Firestore offline queue or next sync handles it
        }
    }

    suspend fun completeProfileSetup(
        fitnessGoal: String,
        dietPreference: String,
        workoutPreference: String,
        workoutFrequencyPerWeek: Int,
        activityLevel: String,
        gender: String,
        age: Int,
        weightKg: Double,
        heightCm: Double,
        targetWeightKg: Double,
        dailyCalorieGoal: Int
    ): UserProfile {
        val current = getUserProfile()
        val wasFirstSetup = !current.onboardingCompleted
        val todayKey = todayDateKey()
        val todayLabel = SimpleDateFormat("EEE", Locale.getDefault()).format(Date())
        val newHistory = current.weightHistory.toMutableList()
        val existingIdx = newHistory.indexOfFirst { it.dateKey == todayKey }
        if (existingIdx >= 0) {
            newHistory[existingIdx] = WeightEntry(todayKey, todayLabel, weightKg)
        } else {
            if (newHistory.size >= 7) newHistory.removeAt(0)
            newHistory.add(WeightEntry(todayKey, todayLabel, weightKg))
        }

        val updated = current.copy(
            fitnessGoal = fitnessGoal,
            dietPreference = dietPreference,
            workoutPreference = workoutPreference,
            workoutFrequencyPerWeek = workoutFrequencyPerWeek.coerceIn(1, 7),
            activityLevel = activityLevel,
            gender = gender,
            age = age,
            weightKg = weightKg,
            heightCm = heightCm,
            targetWeightKg = targetWeightKg,
            dailyCalorieGoal = dailyCalorieGoal.coerceIn(1200, 6000),
            onboardingCompleted = true,
            weightHistory = newHistory
        )
        saveUserProfile(updated)

        if (wasFirstSetup) {
            val firstName = updated.name.substringBefore(" ").ifBlank { updated.name }
            addNotification(
                title = "Welcome, $firstName!",
                description = "Your $fitnessGoal plan ($dietPreference • $workoutPreference, ${updated.workoutFrequencyPerWeek}d/wk) is ready. Daily target: ${updated.dailyCalorieGoal} kcal.",
                type = "general"
            )
        }
        return updated
    }

    suspend fun updateBodyMetrics(weightKg: Double, heightCm: Double): UserProfile {
        val current = getUserProfile()
        val todayLabel = SimpleDateFormat("EEE", Locale.getDefault()).format(Date())
        val todayKey = todayDateKey()
        val newHistory = current.weightHistory.toMutableList()
        val existingIdx = newHistory.indexOfFirst { it.dateKey == todayKey }
        if (existingIdx >= 0) {
            newHistory[existingIdx] = WeightEntry(todayKey, todayLabel, weightKg)
        } else {
            if (newHistory.size >= 7) newHistory.removeAt(0)
            newHistory.add(WeightEntry(todayKey, todayLabel, weightKg))
        }
        val updatedCalorieGoal = if (current.onboardingCompleted && current.age > 0) {
            UserProfile.calculateRecommendedCalories(
                age = current.age,
                gender = current.gender,
                weightKg = weightKg,
                heightCm = heightCm,
                activityLevel = current.activityLevel,
                fitnessGoal = current.fitnessGoal
            )
        } else {
            current.dailyCalorieGoal
        }
        val updated = current.copy(
            weightKg = weightKg,
            heightCm = heightCm,
            dailyCalorieGoal = updatedCalorieGoal,
            weightHistory = newHistory
        )
        saveUserProfile(updated)
        return updated
    }

    suspend fun updatePreferences(
        fitnessGoal: String? = null,
        dietPreference: String? = null,
        workoutPreference: String? = null,
        workoutFrequencyPerWeek: Int? = null,
        activityLevel: String? = null
    ): UserProfile {
        val current = getUserProfile()
        val newGoal = fitnessGoal ?: current.fitnessGoal
        val newDiet = dietPreference ?: current.dietPreference
        val newWorkout = workoutPreference ?: current.workoutPreference
        val newFreq = workoutFrequencyPerWeek?.coerceIn(1, 7) ?: current.workoutFrequencyPerWeek
        val newActivity = activityLevel ?: current.activityLevel

        val updatedCalorieGoal = if (current.age > 0 && current.weightKg > 0.0 && current.heightCm > 0.0) {
            UserProfile.calculateRecommendedCalories(
                age = current.age,
                gender = current.gender,
                weightKg = current.weightKg,
                heightCm = current.heightCm,
                activityLevel = newActivity,
                fitnessGoal = newGoal
            )
        } else {
            current.dailyCalorieGoal
        }

        val updated = current.copy(
            fitnessGoal = newGoal,
            dietPreference = newDiet,
            workoutPreference = newWorkout,
            workoutFrequencyPerWeek = newFreq,
            activityLevel = newActivity,
            dailyCalorieGoal = updatedCalorieGoal.coerceIn(1200, 6000)
        )
        saveUserProfile(updated)
        return updated
    }

    suspend fun updateProfileName(name: String): UserProfile {
        val current = getUserProfile()
        val cleanName = name.trim().ifEmpty { current.name }

        try {
            val fbUser = firebaseAuth?.currentUser
            if (fbUser != null && !isFirebaseTemplatePlaceholder() && cleanName != fbUser.displayName) {
                val req = UserProfileChangeRequest.Builder()
                    .setDisplayName(cleanName)
                    .build()
                fbUser.updateProfile(req).await()
            }
        } catch (_: Exception) {
        }

        val updated = current.copy(name = cleanName)
        saveUserProfile(updated)
        return updated
    }

    suspend fun updateFullProfile(
        name: String,
        mobileNumber: String,
        city: String,
        address: String,
        age: Int,
        gender: String,
        weightKg: Double,
        heightCm: Double,
        targetWeightKg: Double,
        fitnessGoal: String,
        dietPreference: String,
        workoutPreference: String,
        activityLevel: String
    ): UserProfile {
        val current = getUserProfile()
        val cleanName = name.trim().ifEmpty { current.name }
        val cleanMobile = mobileNumber.trim()
        val cleanCity = city.trim()
        val cleanAddress = address.trim()

        try {
            val fbUser = firebaseAuth?.currentUser
            if (fbUser != null && !isFirebaseTemplatePlaceholder() && cleanName != fbUser.displayName) {
                val req = UserProfileChangeRequest.Builder()
                    .setDisplayName(cleanName)
                    .build()
                fbUser.updateProfile(req).await()
            }
        } catch (_: Exception) {
        }

        val resolvedWeight = if (weightKg > 0.0) weightKg else current.weightKg
        val resolvedHeight = if (heightCm > 0.0) heightCm else current.heightCm
        val resolvedTargetWeight = if (targetWeightKg > 0.0) targetWeightKg else current.targetWeightKg
        val resolvedAge = if (age > 0) age else current.age
        val resolvedGender = gender.trim().ifEmpty { current.gender }
        val resolvedGoal = fitnessGoal.trim().ifEmpty { current.fitnessGoal }
        val resolvedDiet = dietPreference.trim().ifEmpty { current.dietPreference }
        val resolvedWorkout = workoutPreference.trim().ifEmpty { current.workoutPreference }
        val resolvedActivity = activityLevel.trim().ifEmpty { current.activityLevel }

        val updatedHistory = if (weightKg > 0.0 && weightKg != current.weightKg) {
            val todayLabel = SimpleDateFormat("EEE", Locale.getDefault()).format(Date())
            val todayKey = todayDateKey()
            val list = current.weightHistory.toMutableList()
            val existingIdx = list.indexOfFirst { it.dateKey == todayKey }
            if (existingIdx >= 0) {
                list[existingIdx] = WeightEntry(todayKey, todayLabel, weightKg)
            } else {
                if (list.size >= 7) list.removeAt(0)
                list.add(WeightEntry(todayKey, todayLabel, weightKg))
            }
            list
        } else {
            current.weightHistory
        }

        val updatedCalorieGoal = if (resolvedAge > 0 && resolvedWeight > 0.0 && resolvedHeight > 0.0) {
            UserProfile.calculateRecommendedCalories(
                age = resolvedAge,
                gender = resolvedGender,
                weightKg = resolvedWeight,
                heightCm = resolvedHeight,
                activityLevel = resolvedActivity,
                fitnessGoal = resolvedGoal
            ).coerceIn(1200, 6000)
        } else {
            current.dailyCalorieGoal
        }

        val updated = current.copy(
            name = cleanName,
            mobileNumber = cleanMobile,
            city = cleanCity,
            address = cleanAddress,
            age = resolvedAge,
            gender = resolvedGender,
            weightKg = resolvedWeight,
            heightCm = resolvedHeight,
            targetWeightKg = resolvedTargetWeight,
            fitnessGoal = resolvedGoal,
            dietPreference = resolvedDiet,
            workoutPreference = resolvedWorkout,
            activityLevel = resolvedActivity,
            dailyCalorieGoal = updatedCalorieGoal,
            weightHistory = updatedHistory
        )
        saveUserProfile(updated)
        return updated
    }

    fun getCachedWeeklyCaloriesHistory(): List<Pair<String, Int>> {
        val dayFmt = SimpleDateFormat("EEE", Locale.getDefault())
        return (-6..0).map { offset ->
            val dateKey = dateKeyForOffset(offset)
            val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, offset) }
            val label = dayFmt.format(cal.time)
            val meals = session.getCachedMeals(dateKey).orEmpty()
            val kcal = meals.filter { it.isCompleted }.sumOf { it.caloriesKcal }
            label to kcal
        }
    }

    suspend fun getWeeklyCaloriesHistory(): List<Pair<String, Int>> = coroutineScope {
        val dayFmt = SimpleDateFormat("EEE", Locale.getDefault())
        (-6..0).map { offset ->
            async {
                val dateKey = dateKeyForOffset(offset)
                val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, offset) }
                val label = dayFmt.format(cal.time)
                val meals = getMealsForDate(dateKey)
                val kcal = meals.filter { it.isCompleted }.sumOf { it.caloriesKcal }
                label to kcal
            }
        }.awaitAll()
    }

    suspend fun getMonthlyCaloriesHistory(): List<Pair<String, Int>> = coroutineScope {
        val totalsByOffset = (-27..0).map { offset ->
            async {
                val meals = getMealsForDate(dateKeyForOffset(offset))
                offset to meals.filter { it.isCompleted }.sumOf { it.caloriesKcal }
            }
        }.awaitAll().toMap()
        buildMonthlySeries(totalsByOffset)
    }

    suspend fun getCalorieProgressData(): CalorieProgressData = coroutineScope {
        val dayFmt = SimpleDateFormat("EEE", Locale.getDefault())
        val totalsByOffset = (-27..0).map { offset ->
            async {
                val meals = getMealsForDate(dateKeyForOffset(offset))
                offset to meals.filter { it.isCompleted }.sumOf { it.caloriesKcal }
            }
        }.awaitAll().toMap()

        val weekly = (-6..0).map { offset ->
            val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, offset) }
            dayFmt.format(cal.time) to (totalsByOffset[offset] ?: 0)
        }
        val monthly = buildMonthlySeries(totalsByOffset)
        val yearly = buildYearlySeries(totalsByOffset)
        CalorieProgressData(weekly = weekly, monthly = monthly, yearly = yearly)
    }

    private fun buildMonthlySeries(totalsByOffset: Map<Int, Int>): List<Pair<String, Int>> {
        return (0 until 4).map { weekIdx ->
            val startOffset = -27 + (weekIdx * 7)
            val endOffset = startOffset + 6
            val dailyTotals = (startOffset..endOffset).mapNotNull { offset ->
                val kcal = totalsByOffset[offset] ?: 0
                if (kcal > 0) kcal else null
            }
            val avg = if (dailyTotals.isNotEmpty()) dailyTotals.average().toInt() else 0
            "Wk ${weekIdx + 1}" to avg
        }
    }

    private fun buildYearlySeries(recentTotalsByOffset: Map<Int, Int>): List<Pair<String, Int>> {
        val monthFmt = SimpleDateFormat("MMM", Locale.getDefault())
        val keyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val today = Calendar.getInstance()
        val recentDateMap = recentTotalsByOffset.mapKeys { (offset, _) -> dateKeyForOffset(offset) }

        return (-5..0).map { monthOffset ->
            val cal = (today.clone() as Calendar).apply {
                set(Calendar.DAY_OF_MONTH, 1)
                add(Calendar.MONTH, monthOffset)
            }
            val label = monthFmt.format(cal.time)
            val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
            val dailyTotals = mutableListOf<Int>()
            for (day in 1..daysInMonth) {
                val dayCal = (cal.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, day) }
                if (dayCal.after(today)) break
                val dateKey = keyFmt.format(dayCal.time)
                val kcal = recentDateMap[dateKey] ?: run {
                    val cached = session.getCachedMeals(dateKey).orEmpty()
                    cached.filter { it.isCompleted }.sumOf { it.caloriesKcal }
                }
                if (kcal > 0) dailyTotals.add(kcal)
            }
            val avg = if (dailyTotals.isNotEmpty()) dailyTotals.average().toInt() else 0
            label to avg
        }
    }

    // ==================== MEALS & AI FOOD SCANNING ====================

    suspend fun getMealsForDate(dateKey: String): MutableList<DailyMeal> {
        val uid = currentUid()
        val db = firestore
        if (db != null && !isFirebaseTemplatePlaceholder() && uid.isNotBlank()) {
            try {
                val snapshot = withTimeoutOrNull(3500L) {
                    db.collection("users")
                        .document(uid)
                        .collection("meals")
                        .document(dateKey)
                        .collection("items")
                        .get()
                        .await()
                }
                if (snapshot != null) {
                    val list = snapshot.documents.mapNotNull { doc ->
                    val mealType = doc.getString("mealType") ?: "Meal"
                    val desc = doc.getString("description") ?: ""
                    val kcal = (doc.getLong("caloriesKcal") ?: 0L).toInt()
                    val protein = (doc.getLong("proteinGrams") ?: 0L).toInt()
                    val carbs = (doc.getLong("carbsGrams") ?: 0L).toInt()
                    val fat = (doc.getLong("fatGrams") ?: 0L).toInt()
                    val fiber = (doc.getLong("fiberGrams") ?: 0L).toInt()
                    val sugar = (doc.getLong("sugarGrams") ?: 0L).toInt()
                    val sodium = (doc.getLong("sodiumMg") ?: 0L).toInt()
                    val potassium = (doc.getLong("potassiumMg") ?: 0L).toInt()
                    val calcium = (doc.getLong("calciumMg") ?: 0L).toInt()
                    val iron = doc.getDouble("ironMg") ?: 0.0
                    val vitaminC = (doc.getLong("vitaminCMg") ?: 0L).toInt()
                    val isCompleted = doc.getBoolean("isCompleted") ?: false
                    val aiConfidence = doc.getLong("aiConfidence")?.toInt()
                    val aiAdvice = doc.getString("aiAdvice")
                    @Suppress("UNCHECKED_CAST")
                    val items = (doc.get("items") as? List<String>) ?: emptyList()

                    DailyMeal(
                        id = doc.id,
                        mealType = mealType,
                        description = desc,
                        calories = "$kcal kcal",
                        isCompleted = isCompleted,
                        iconRes = R.drawable.ic_diet,
                        caloriesKcal = kcal,
                        proteinGrams = protein,
                        carbsGrams = carbs,
                        fatGrams = fat,
                        fiberGrams = fiber,
                        sugarGrams = sugar,
                        sodiumMg = sodium,
                        potassiumMg = potassium,
                        calciumMg = calcium,
                        ironMg = iron,
                        vitaminCMg = vitaminC,
                        dateKey = dateKey,
                        aiConfidence = aiConfidence,
                        aiAdvice = aiAdvice,
                        items = items
                    )
                }.toMutableList()
                session.saveCachedMeals(dateKey, list)
                    if (dateKey == todayDateKey()) {
                        _todayMealsFlow.value = list
                    }
                    return list
                }
            } catch (_: Exception) {
            }
        }

        val cached = session.getCachedMeals(dateKey) ?: mutableListOf()
        if (dateKey == todayDateKey()) {
            _todayMealsFlow.value = cached
        }
        return cached
    }

    suspend fun saveScannedMeal(
        mealType: String,
        analysis: FoodAnalysisResult,
        dateKey: String = todayDateKey()
    ): DailyMeal? {
        if (!analysis.isFoodFound || analysis.items.isEmpty()) {
            return null
        }
        val meal = DailyMeal(
            id = "meal_${UUID.randomUUID().toString().take(8)}",
            mealType = mealType,
            description = analysis.mealName,
            calories = "${analysis.totalCalories} kcal",
            isCompleted = true,
            iconRes = R.drawable.ic_diet,
            caloriesKcal = analysis.totalCalories,
            proteinGrams = analysis.proteinGrams,
            carbsGrams = analysis.carbsGrams,
            fatGrams = analysis.fatGrams,
            fiberGrams = analysis.fiberGrams,
            sugarGrams = analysis.sugarGrams,
            sodiumMg = analysis.sodiumMg,
            potassiumMg = analysis.potassiumMg,
            calciumMg = analysis.calciumMg,
            ironMg = analysis.ironMg,
            vitaminCMg = analysis.vitaminCMg,
            dateKey = dateKey,
            aiConfidence = analysis.confidencePercent,
            aiAdvice = analysis.aiAdvice,
            items = analysis.items.map { it.name }
        )

        val currentMeals = getMealsForDate(dateKey).toMutableList()
        currentMeals.add(meal)
        session.saveCachedMeals(dateKey, currentMeals)
        if (dateKey == todayDateKey()) {
            _todayMealsFlow.value = currentMeals
        }
        saveMealToFirestore(dateKey, meal)

        val profile = applyDailyStreak(getUserProfile())
        val newMealsScanned = profile.mealsScanned + 1
        val newAchievements = profile.unlockedAchievements.toMutableSet()
        if (newMealsScanned >= 1) newAchievements.add("ai_scanner_pro")
        val updatedProfile = profile.copy(
            xp = profile.xp + 25,
            mealsScanned = newMealsScanned,
            unlockedAchievements = newAchievements.toList()
        )
        saveUserProfile(updatedProfile)
        addNotification(
            title = "AI Meal Logged (+25 XP)",
            description = "${analysis.mealName} (${analysis.totalCalories} kcal) added to $mealType.",
            type = "meal"
        )
        logAnalyticsEvent("meal_scanned", Bundle().apply {
            putString("meal_type", mealType)
            putInt("calories", analysis.totalCalories)
        })
        return meal
    }

    suspend fun toggleMealCompletion(dateKey: String, meal: DailyMeal) {
        val meals = getMealsForDate(dateKey)
        val idx = meals.indexOfFirst { it.id == meal.id }
        if (idx >= 0) {
            meals[idx] = meal
        } else {
            meals.add(meal)
        }
        session.saveCachedMeals(dateKey, meals)
        if (dateKey == todayDateKey()) {
            _todayMealsFlow.value = meals
        }
        saveMealToFirestore(dateKey, meal)
    }

    suspend fun deleteMeal(dateKey: String, mealId: String) {
        val meals = getMealsForDate(dateKey).filterNot { it.id == mealId }.toMutableList()
        session.saveCachedMeals(dateKey, meals)
        if (dateKey == todayDateKey()) {
            _todayMealsFlow.value = meals
        }
        val uid = currentUid()
        val db = firestore ?: return
        if (isFirebaseTemplatePlaceholder() || uid.isBlank()) return
        try {
            db.collection("users").document(uid)
                .collection("meals").document(dateKey)
                .collection("items").document(mealId)
                .delete().await()
        } catch (_: Exception) {
        }
    }

    private suspend fun saveMealToFirestore(dateKey: String, meal: DailyMeal) {
        val uid = currentUid()
        val db = firestore ?: return
        if (isFirebaseTemplatePlaceholder() || uid.isBlank()) return

        try {
            val map = hashMapOf(
                "mealType" to meal.mealType,
                "description" to meal.description,
                "caloriesKcal" to meal.caloriesKcal,
                "proteinGrams" to meal.proteinGrams,
                "carbsGrams" to meal.carbsGrams,
                "fatGrams" to meal.fatGrams,
                "fiberGrams" to meal.fiberGrams,
                "sugarGrams" to meal.sugarGrams,
                "sodiumMg" to meal.sodiumMg,
                "potassiumMg" to meal.potassiumMg,
                "calciumMg" to meal.calciumMg,
                "ironMg" to meal.ironMg,
                "vitaminCMg" to meal.vitaminCMg,
                "isCompleted" to meal.isCompleted,
                "aiConfidence" to meal.aiConfidence,
                "aiAdvice" to meal.aiAdvice,
                "items" to meal.items,
                "updatedAt" to System.currentTimeMillis()
            )
            db.collection("users").document(uid)
                .collection("meals").document(dateKey)
                .collection("items").document(meal.id)
                .set(map, SetOptions.merge())
                .await()
        } catch (_: Exception) {
        }
    }

    // ==================== WORKOUTS, CHALLENGES & HYDRATION ====================

    suspend fun completeExerciseInCategory(
        exercise: ExerciseDetail,
        categoryDetail: ExerciseDetail,
        categoryExercises: List<ExerciseDetail>
    ): UserProfile {
        val profile = applyDailyStreak(getUserProfile())
        val today = todayDateKey()
        val normalized = normalizeDailyWorkouts(profile)
        val completedList = normalized.completedWorkoutsToday.toMutableSet()
        val alreadyCompletedExercise = completedList.contains(exercise.id)
        completedList.add(exercise.id)

        val allExercisesNowDone = categoryExercises.isNotEmpty() &&
            categoryExercises.all { completedList.contains(it.id) }
        val newlyFinishedWholeCategory = allExercisesNowDone && !completedList.contains(categoryDetail.id)
        if (allExercisesNowDone) {
            completedList.add(categoryDetail.id)
        }

        val xpBonus = if (alreadyCompletedExercise) 0 else exercise.xpReward
        val workoutIncrement = if (newlyFinishedWholeCategory) 1 else 0

        val achievements = normalized.unlockedAchievements.toMutableSet()
        val newWorkouts = normalized.weeklyWorkouts + workoutIncrement
        if (newWorkouts >= 5) achievements.add("consistency_king")
        if (newWorkouts >= 7) achievements.add("heavy_lifter")
        if (Calendar.getInstance().get(Calendar.HOUR_OF_DAY) < 9) {
            achievements.add("early_bird")
        }

        val updated = normalized.copy(
            xp = normalized.xp + xpBonus,
            weeklyWorkouts = newWorkouts,
            completedWorkoutsToday = completedList.toList(),
            completedWorkoutsDate = today,
            unlockedAchievements = achievements.toList()
        )
        saveUserProfile(updated)

        if (newlyFinishedWholeCategory) {
            recordCategoryCompletionEffects(categoryDetail)
        }
        return updated
    }

    suspend fun completeFullCategoryWorkout(
        categoryDetail: ExerciseDetail,
        categoryExercises: List<ExerciseDetail>
    ): UserProfile {
        val profile = applyDailyStreak(getUserProfile())
        val today = todayDateKey()
        val normalized = normalizeDailyWorkouts(profile)
        val completedList = normalized.completedWorkoutsToday.toMutableSet()
        val alreadyCompletedToday = completedList.contains(categoryDetail.id)

        val remainingExerciseXp = categoryExercises
            .filter { !completedList.contains(it.id) }
            .sumOf { it.xpReward }

        categoryExercises.forEach { completedList.add(it.id) }
        completedList.add(categoryDetail.id)

        val xpBonus = if (alreadyCompletedToday) 0 else remainingExerciseXp.coerceAtLeast(categoryDetail.xpReward)
        val workoutIncrement = if (alreadyCompletedToday) 0 else 1

        val achievements = normalized.unlockedAchievements.toMutableSet()
        val newWorkouts = normalized.weeklyWorkouts + workoutIncrement
        if (newWorkouts >= 5) achievements.add("consistency_king")
        if (newWorkouts >= 7) achievements.add("heavy_lifter")
        if (Calendar.getInstance().get(Calendar.HOUR_OF_DAY) < 9) {
            achievements.add("early_bird")
        }

        val updated = normalized.copy(
            xp = normalized.xp + xpBonus,
            weeklyWorkouts = newWorkouts,
            completedWorkoutsToday = completedList.toList(),
            completedWorkoutsDate = today,
            unlockedAchievements = achievements.toList()
        )
        saveUserProfile(updated)

        if (!alreadyCompletedToday) {
            recordCategoryCompletionEffects(categoryDetail)
        }
        return updated
    }

    private suspend fun recordCategoryCompletionEffects(categoryDetail: ExerciseDetail) {
        logAnalyticsEvent("workout_completed", Bundle().apply {
            putString("exercise_id", categoryDetail.id)
            putInt("calories_burned", categoryDetail.caloriesBurned)
        })
        val uid = currentUid()
        val db = firestore
        if (db != null && !isFirebaseTemplatePlaceholder() && uid.isNotBlank()) {
            try {
                val log = hashMapOf(
                    "exerciseId" to categoryDetail.id,
                    "title" to categoryDetail.title,
                    "categoryName" to categoryDetail.categoryName,
                    "caloriesBurned" to categoryDetail.caloriesBurned,
                    "xpReward" to categoryDetail.xpReward,
                    "dateKey" to todayDateKey(),
                    "timestamp" to System.currentTimeMillis()
                )
                db.collection("users").document(uid)
                    .collection("workouts")
                    .add(log)
                    .await()
            } catch (_: Exception) {
            }
        }
        addNotification(
            title = "Workout Completed! (+${categoryDetail.xpReward} XP)",
            description = "Finished ${categoryDetail.title} (${categoryDetail.caloriesBurned} kcal burned).",
            type = "workout"
        )
    }

    suspend fun completeWorkout(exercise: ExerciseDetail): UserProfile {
        val profile = applyDailyStreak(getUserProfile())
        val today = todayDateKey()
        val normalized = normalizeDailyWorkouts(profile)
        val completedList = normalized.completedWorkoutsToday.toMutableSet()
        val alreadyCompletedToday = completedList.contains(exercise.id)
        completedList.add(exercise.id)

        val xpBonus = if (alreadyCompletedToday) 0 else exercise.xpReward
        val workoutIncrement = if (alreadyCompletedToday) 0 else 1

        val achievements = normalized.unlockedAchievements.toMutableSet()
        val newWorkouts = normalized.weeklyWorkouts + workoutIncrement
        if (newWorkouts >= 5) achievements.add("consistency_king")
        if (newWorkouts >= 7) achievements.add("heavy_lifter")
        if (Calendar.getInstance().get(Calendar.HOUR_OF_DAY) < 9) {
            achievements.add("early_bird")
        }

        val updated = normalized.copy(
            xp = normalized.xp + xpBonus,
            weeklyWorkouts = newWorkouts,
            completedWorkoutsToday = completedList.toList(),
            completedWorkoutsDate = today,
            unlockedAchievements = achievements.toList()
        )
        saveUserProfile(updated)

        if (!alreadyCompletedToday) {
            logAnalyticsEvent("workout_completed", Bundle().apply {
                putString("exercise_id", exercise.id)
                putInt("calories_burned", exercise.caloriesBurned)
            })
            val uid = currentUid()
            val db = firestore
            if (db != null && !isFirebaseTemplatePlaceholder() && uid.isNotBlank()) {
                try {
                    val log = hashMapOf(
                        "exerciseId" to exercise.id,
                        "title" to exercise.title,
                        "categoryName" to exercise.categoryName,
                        "caloriesBurned" to exercise.caloriesBurned,
                        "xpReward" to exercise.xpReward,
                        "dateKey" to todayDateKey(),
                        "timestamp" to System.currentTimeMillis()
                    )
                    db.collection("users").document(uid)
                        .collection("workouts")
                        .add(log)
                        .await()
                } catch (_: Exception) {
                }
            }
            addNotification(
                title = "Workout Completed! (+${exercise.xpReward} XP)",
                description = "Finished ${exercise.title} (${exercise.caloriesBurned} kcal burned).",
                type = "workout"
            )
        }
        return updated
    }

    suspend fun logSteps(addedSteps: Int): UserProfile {
        val profile = applyDailyStreak(getUserProfile())
        val newSteps = profile.weeklySteps + addedSteps
        val achievements = profile.unlockedAchievements.toMutableSet()
        if (newSteps >= 60000) achievements.add("marathon_prep")

        val updated = profile.copy(
            weeklySteps = newSteps,
            xp = profile.xp + 15,
            unlockedAchievements = achievements.toList()
        )
        saveUserProfile(updated)
        return updated
    }

    suspend fun joinChallenge(challengeId: String): UserProfile {
        val profile = getUserProfile()
        val joined = profile.joinedChallenges.toMutableSet()
        val addedNew = joined.add(challengeId)
        val updated = profile.copy(
            joinedChallenges = joined.toList(),
            xp = profile.xp + if (addedNew) 20 else 0
        )
        saveUserProfile(updated)
        if (addedNew) {
            addNotification(
                title = "Challenge Joined!",
                description = "You joined a new FitNest challenge. +20 XP bonus!",
                type = "achievement"
            )
        }
        return updated
    }

    suspend fun logHydration(ml: Int): UserProfile {
        val profile = applyDailyStreak(getUserProfile())
        val updated = profile.copy(
            hydrationMl = profile.hydrationMl + ml,
            xp = profile.xp + 10
        )
        saveUserProfile(updated)
        return updated
    }

    suspend fun upgradeToPremium(): UserProfile {
        val profile = getUserProfile()
        val updated = profile.copy(isPremium = true, xp = profile.xp + 100)
        saveUserProfile(updated)
        return updated
    }

    private fun applyDailyStreak(profile: UserProfile): UserProfile {
        val today = todayDateKey()
        if (profile.lastActiveDate == today) {
            return if (profile.streakDays == 0) profile.copy(streakDays = 1) else profile
        }
        val yesterday = dateKeyForOffset(-1)
        val newStreak = if (profile.lastActiveDate == yesterday) {
            profile.streakDays + 1
        } else {
            1
        }
        val achievements = profile.unlockedAchievements.toMutableSet()
        if (newStreak >= 7) achievements.add("streak_7")
        return profile.copy(
            streakDays = newStreak,
            lastActiveDate = today,
            unlockedAchievements = achievements.toList()
        )
    }

    // ==================== LEADERBOARD & FRIENDS ====================

    suspend fun sendFriendRequest(targetUid: String, targetName: String): Boolean {
        val current = getUserProfile()
        if (targetUid.isBlank() || targetUid == current.uid) return false
        if (targetUid in current.friendUids) return false

        val allRequests = session.getFriendRequests().toMutableList()
        val alreadyPending = allRequests.any {
            it.fromUid == current.uid && it.toUid == targetUid && it.status == "pending"
        }
        if (alreadyPending) return false

        val requestId = "freq_${current.uid}_$targetUid"
        allRequests.removeAll { it.fromUid == current.uid && it.toUid == targetUid }
        val request = FriendRequest(
            id = requestId,
            fromUid = current.uid,
            fromName = current.name,
            toUid = targetUid,
            toName = targetName.ifBlank { "Athlete" },
            status = "pending"
        )
        allRequests.add(request)
        session.saveFriendRequests(allRequests)

        val now = System.currentTimeMillis()
        val notifId = "notif_freq_${current.uid}_$targetUid"
        val targetNotif = NotificationModel(
            id = notifId,
            title = "Friend Request",
            description = "${current.name} wants to add you as a friend.",
            time = "Just now",
            iconRes = R.drawable.ic_leaderboard,
            type = "friend_request",
            timestamp = now,
            relatedUid = current.uid,
            relatedName = current.name,
            requestId = requestId,
            requestStatus = "pending"
        )
        val targetList = session.getNotificationsForUid(targetUid)
            .filterNot { it.id == notifId || (it.type == "friend_request" && it.requestId == requestId) }
            .toMutableList()
        targetList.add(0, targetNotif)
        session.saveNotificationsForUid(targetUid, targetList.take(25))

        val db = firestore
        if (db != null && !isFirebaseTemplatePlaceholder()) {
            try {
                val reqMap = hashMapOf(
                    "id" to request.id,
                    "fromUid" to request.fromUid,
                    "fromName" to request.fromName,
                    "toUid" to request.toUid,
                    "toName" to request.toName,
                    "status" to "pending",
                    "createdAt" to now
                )
                db.collection("friend_requests").document(requestId).set(reqMap).await()

                val notifMap = hashMapOf(
                    "title" to targetNotif.title,
                    "description" to targetNotif.description,
                    "type" to "friend_request",
                    "timestamp" to now,
                    "relatedUid" to current.uid,
                    "relatedName" to current.name,
                    "requestId" to requestId,
                    "requestStatus" to "pending",
                    "isRead" to false
                )
                db.collection("users").document(targetUid)
                    .collection("notifications").document(notifId)
                    .set(notifMap)
                    .await()
            } catch (_: Exception) {
            }
        }
        return true
    }

    suspend fun cancelFriendRequest(targetUid: String): Boolean {
        val current = getUserProfile()
        if (targetUid.isBlank()) return false
        val requestId = "freq_${current.uid}_$targetUid"

        val updated = session.getFriendRequests()
            .filterNot { it.fromUid == current.uid && it.toUid == targetUid && it.status == "pending" }
        session.saveFriendRequests(updated)

        val targetNotifs = session.getNotificationsForUid(targetUid)
            .filterNot { it.requestId == requestId }
        session.saveNotificationsForUid(targetUid, targetNotifs)

        val db = firestore
        if (db != null && !isFirebaseTemplatePlaceholder()) {
            try {
                db.collection("friend_requests").document(requestId).delete().await()
                db.collection("users").document(targetUid)
                    .collection("notifications").document("notif_freq_${current.uid}_$targetUid")
                    .delete().await()
            } catch (_: Exception) {
            }
        }
        return true
    }

    suspend fun respondToFriendRequest(
        requestId: String,
        senderUid: String,
        senderName: String,
        accept: Boolean
    ): UserProfile {
        val current = getUserProfile()
        val newStatus = if (accept) "accepted" else "rejected"

        val requests = session.getFriendRequests().toMutableList()
        val idx = requests.indexOfFirst {
            it.id == requestId || (it.fromUid == senderUid && it.toUid == current.uid)
        }
        if (idx >= 0) {
            requests[idx] = requests[idx].copy(status = newStatus)
        } else {
            requests.add(
                FriendRequest(
                    id = requestId.ifBlank { "freq_${senderUid}_${current.uid}" },
                    fromUid = senderUid,
                    fromName = senderName,
                    toUid = current.uid,
                    toName = current.name,
                    status = newStatus
                )
            )
        }
        session.saveFriendRequests(requests)

        // Update recipient's notification status & text
        val myNotifs = session.getNotificationsForUid(current.uid).map { notif ->
            if (notif.requestId == requestId ||
                (notif.type == "friend_request" && notif.relatedUid == senderUid)
            ) {
                notif.copy(
                    requestStatus = newStatus,
                    description = if (accept) {
                        "You accepted $senderName's friend request."
                    } else {
                        "You declined $senderName's friend request."
                    }
                )
            } else {
                notif
            }
        }
        session.saveNotificationsForUid(current.uid, myNotifs)

        var updatedCurrent = current
        if (accept && senderUid.isNotBlank() && senderUid != current.uid) {
            val myFriends = (current.friendUids + senderUid).distinct()
            updatedCurrent = current.copy(friendUids = myFriends)
            saveUserProfile(updatedCurrent)

            // Also make friendship symmetric for the sender locally
            val senderProfile = session.getSavedProfileForUid(senderUid)
            if (senderProfile != null) {
                val senderFriends = (senderProfile.friendUids + current.uid).distinct()
                session.saveProfileForUidOnly(senderProfile.copy(friendUids = senderFriends))
            }

            // Notify sender that request was accepted
            val now = System.currentTimeMillis()
            val acceptNotifId = "notif_acc_${current.uid}_$senderUid"
            val acceptNotif = NotificationModel(
                id = acceptNotifId,
                title = "Friend Request Accepted",
                description = "${current.name} accepted your friend request!",
                time = "Just now",
                iconRes = R.drawable.ic_leaderboard,
                type = "leaderboard",
                timestamp = now,
                relatedUid = current.uid,
                relatedName = current.name
            )
            val senderNotifs = session.getNotificationsForUid(senderUid).toMutableList()
            senderNotifs.add(0, acceptNotif)
            session.saveNotificationsForUid(senderUid, senderNotifs.take(25))

            val dbAccept = firestore
            if (dbAccept != null && !isFirebaseTemplatePlaceholder() && senderUid.isNotBlank()) {
                try {
                    val acceptMap = hashMapOf(
                        "title" to acceptNotif.title,
                        "description" to acceptNotif.description,
                        "type" to "leaderboard",
                        "timestamp" to now,
                        "relatedUid" to current.uid,
                        "relatedName" to current.name,
                        "isRead" to false
                    )
                    dbAccept.collection("users").document(senderUid)
                        .collection("notifications").document(acceptNotifId)
                        .set(acceptMap)
                        .await()
                } catch (_: Exception) {
                }
            }
        }

        val db = firestore
        if (db != null && !isFirebaseTemplatePlaceholder()) {
            try {
                if (requestId.isNotBlank()) {
                    db.collection("friend_requests").document(requestId)
                        .set(mapOf("status" to newStatus), SetOptions.merge()).await()
                }
                val notifId = "notif_freq_${senderUid}_${current.uid}"
                db.collection("users").document(current.uid)
                    .collection("notifications").document(notifId)
                    .set(
                        mapOf(
                            "requestStatus" to newStatus,
                            "description" to if (accept) {
                                "You accepted $senderName's friend request."
                            } else {
                                "You declined $senderName's friend request."
                            }
                        ),
                        SetOptions.merge()
                    ).await()
            } catch (_: Exception) {
            }
        }

        return updatedCurrent
    }

    suspend fun removeFriend(friendUid: String): UserProfile {
        val current = getUserProfile()
        val updatedFriends = current.friendUids.filterNot { it == friendUid }
        val updated = current.copy(friendUids = updatedFriends)
        saveUserProfile(updated)

        val cleanedRequests = session.getFriendRequests().filterNot {
            (it.fromUid == current.uid && it.toUid == friendUid) ||
                (it.fromUid == friendUid && it.toUid == current.uid)
        }
        session.saveFriendRequests(cleanedRequests)

        val other = session.getSavedProfileForUid(friendUid)
        if (other != null && current.uid in other.friendUids) {
            session.saveProfileForUidOnly(
                other.copy(friendUids = other.friendUids.filterNot { it == current.uid })
            )
        }

        val db = firestore
        if (db != null && !isFirebaseTemplatePlaceholder() && friendUid.isNotBlank()) {
            try {
                val idsToDelete = listOf(
                    "freq_${current.uid}_$friendUid",
                    "freq_${friendUid}_${current.uid}"
                )
                idsToDelete.forEach { reqId ->
                    db.collection("friend_requests").document(reqId).delete().await()
                }
            } catch (_: Exception) {
            }
        }
        return updated
    }

    suspend fun getLeaderboard(friendsOnly: Boolean): List<LeaderboardUser> {
        seedDummyAccountsIfNeeded()
        val current = getUserProfile()
        val localRequests = session.getFriendRequests()
        val acceptedLocalUids = localRequests
            .filter { it.fromUid == current.uid && it.status == "accepted" }
            .map { it.toUid }
        val friendSet = (current.friendUids + acceptedLocalUids).toMutableSet()

        val pendingToUids = localRequests
            .filter { it.fromUid == current.uid && it.status == "pending" }
            .map { it.toUid }
            .toMutableSet()

        val remoteUsers = mutableListOf<LeaderboardUser>()

        val db = firestore
        if (db != null && !isFirebaseTemplatePlaceholder()) {
            try {
                val outgoingSnap = db.collection("friend_requests")
                    .whereEqualTo("fromUid", current.uid)
                    .get()
                    .await()
                outgoingSnap.documents.forEach { doc ->
                    val toUid = doc.getString("toUid").orEmpty()
                    val status = doc.getString("status").orEmpty()
                    if (toUid.isNotBlank()) {
                        when (status) {
                            "pending" -> pendingToUids.add(toUid)
                            "accepted" -> friendSet.add(toUid)
                        }
                    }
                }

                if (friendSet.size > current.friendUids.size || friendSet != current.friendUids.toSet()) {
                    saveUserProfile(current.copy(friendUids = friendSet.toList()))
                }

                val docs = if (friendsOnly) {
                    val targetUids = (friendSet + current.uid).filter { it.isNotBlank() }.distinct()
                    if (targetUids.isEmpty()) {
                        emptyList()
                    } else {
                        targetUids.chunked(10).flatMap { chunk ->
                            db.collection("users")
                                .whereIn(FieldPath.documentId(), chunk)
                                .get()
                                .await()
                                .documents
                        }
                    }
                } else {
                    db.collection("users")
                        .orderBy("xp", Query.Direction.DESCENDING)
                        .limit(20)
                        .get()
                        .await()
                        .documents
                }

                docs.forEach { doc ->
                    val uid = doc.id
                    val name = doc.getString("name") ?: "Athlete"
                    val xpVal = (doc.getLong("xp") ?: 0L).toInt()
                    val isMe = uid == current.uid
                    val isFriend = !isMe && (uid in friendSet)
                    val isPending = !isMe && !isFriend && (uid in pendingToUids)
                    if (!friendsOnly || isMe || isFriend) {
                        remoteUsers.add(
                            LeaderboardUser(
                                rank = 0,
                                name = if (isMe) "You ($name)" else name,
                                xp = "$xpVal XP",
                                isCurrentUser = isMe,
                                uid = uid,
                                xpValue = xpVal,
                                isFriend = isFriend,
                                isPendingRequest = isPending
                            )
                        )
                    }
                }
            } catch (_: Exception) {
            }
        } else if (acceptedLocalUids.any { it !in current.friendUids }) {
            saveUserProfile(current.copy(friendUids = friendSet.toList()))
        }

        val combined = mutableListOf<LeaderboardUser>()
        if (remoteUsers.isNotEmpty()) {
            combined.addAll(remoteUsers)
        } else {
            val localAccounts = session.getAllLocalAccounts()
            localAccounts.forEach { acc ->
                val isMe = acc.uid == current.uid
                val isFriend = !isMe && (acc.uid in friendSet)
                val isPending = !isMe && !isFriend && (acc.uid in pendingToUids)
                if (!friendsOnly || isMe || isFriend) {
                    val accProfile = session.getSavedProfileForUid(acc.uid)
                    val xpVal = if (isMe) current.xp else (accProfile?.xp ?: 0)
                    val displayName = if (isMe) "You (${current.name})" else (accProfile?.name ?: acc.name)
                    combined.add(
                        LeaderboardUser(
                            rank = 0,
                            name = displayName,
                            xp = "$xpVal XP",
                            isCurrentUser = isMe,
                            uid = acc.uid,
                            xpValue = xpVal,
                            isFriend = isFriend,
                            isPendingRequest = isPending
                        )
                    )
                }
            }
        }

        if (combined.none { it.isCurrentUser }) {
            combined.add(
                LeaderboardUser(
                    rank = 0,
                    name = "You (${current.name})",
                    xp = "${current.xp} XP",
                    isCurrentUser = true,
                    uid = current.uid,
                    xpValue = current.xp,
                    isFriend = false,
                    isPendingRequest = false
                )
            )
        }

        return combined
            .sortedByDescending { it.xpValue }
            .mapIndexed { index, user -> user.copy(rank = index + 1) }
    }

    // ==================== NOTIFICATIONS ====================

    suspend fun getNotifications(): List<NotificationModel> {
        val uid = currentUid()
        val db = firestore
        if (db != null && !isFirebaseTemplatePlaceholder() && uid.isNotBlank()) {
            try {
                val snapshot = db.collection("users")
                    .document(uid)
                    .collection("notifications")
                    .orderBy("timestamp", Query.Direction.DESCENDING)
                    .limit(20)
                    .get()
                    .await()

                val list = snapshot.documents.map { doc ->
                    val type = doc.getString("type") ?: "general"
                    NotificationModel(
                        id = doc.id,
                        title = doc.getString("title") ?: "FitNest",
                        description = doc.getString("description") ?: "",
                        time = formatRelativeTime(doc.getLong("timestamp") ?: System.currentTimeMillis()),
                        iconRes = iconForNotificationType(type),
                        type = type,
                        timestamp = doc.getLong("timestamp") ?: System.currentTimeMillis(),
                        relatedUid = doc.getString("relatedUid").orEmpty(),
                        relatedName = doc.getString("relatedName").orEmpty(),
                        requestId = doc.getString("requestId").orEmpty(),
                        requestStatus = doc.getString("requestStatus").orEmpty(),
                        isRead = doc.getBoolean("isRead") ?: false
                    )
                }
                session.saveNotificationsForUid(uid, list)
                _unreadNotificationsFlow.value = list.any { !it.isRead }
                return list
            } catch (_: Exception) {
            }
        }

        val stored = session.getNotificationsForUid(uid)
            .ifEmpty { session.getCachedNotifications() ?: mutableListOf() }
        return stored.map { notif ->
            val safeType = notif.type.ifBlank { "general" }
            notif.copy(
                time = formatRelativeTime(notif.timestamp),
                type = safeType,
                iconRes = iconForNotificationType(safeType)
            )
        }
    }

    suspend fun addNotification(title: String, description: String, type: String) {
        val now = System.currentTimeMillis()
        val uid = currentUid()
        val notif = NotificationModel(
            id = "notif_${UUID.randomUUID().toString().take(8)}",
            title = title,
            description = description,
            time = "Just now",
            iconRes = iconForNotificationType(type),
            type = type,
            timestamp = now
        )
        val current = session.getNotificationsForUid(uid)
            .ifEmpty { session.getCachedNotifications() ?: mutableListOf() }
            .toMutableList()
        current.add(0, notif)
        val trimmed = if (current.size > 25) current.take(25) else current
        session.saveNotificationsForUid(uid, trimmed)
        _unreadNotificationsFlow.value = true

        val db = firestore ?: return
        if (isFirebaseTemplatePlaceholder() || uid.isBlank()) return
        try {
            val map = hashMapOf(
                "title" to title,
                "description" to description,
                "type" to type,
                "timestamp" to now,
                "isRead" to false
            )
            db.collection("users").document(uid)
                .collection("notifications").document(notif.id)
                .set(map)
                .await()
        } catch (_: Exception) {
        }
    }

    suspend fun hasUnreadNotifications(): Boolean {
        return getNotifications().any { !it.isRead }
    }

    suspend fun markAllNotificationsRead() {
        val uid = currentUid()
        val current = getNotifications()
        val unread = current.filter { !it.isRead }
        if (unread.isEmpty()) return

        val updated = current.map { if (it.isRead) it else it.copy(isRead = true) }
        session.saveNotificationsForUid(uid, updated)
        _unreadNotificationsFlow.value = false

        val db = firestore ?: return
        if (isFirebaseTemplatePlaceholder() || uid.isBlank()) return
        try {
            val batch = db.batch()
            unread.forEach { notif ->
                val ref = db.collection("users").document(uid)
                    .collection("notifications").document(notif.id)
                batch.set(ref, mapOf("isRead" to true), SetOptions.merge())
            }
            batch.commit().await()
        } catch (_: Exception) {
        }
    }

    private fun iconForNotificationType(type: String): Int = when (type) {
        "workout" -> R.drawable.ic_workout
        "achievement" -> R.drawable.ic_emoji_events
        "leaderboard", "friend_request" -> R.drawable.ic_leaderboard
        "meal" -> R.drawable.ic_diet
        "hydration" -> R.drawable.ic_water_drop
        else -> R.drawable.ic_notifications
    }

    private fun formatRelativeTime(ts: Long): String {
        val diff = System.currentTimeMillis() - ts
        return when {
            diff < 60_000L -> "Just now"
            diff < 3_600_000L -> "${(diff / 60_000L)}m ago"
            diff < 86_400_000L -> "${(diff / 3_600_000L)}h ago"
            diff < 172_800_000L -> "Yesterday"
            diff < 604_800_000L -> "${(diff / 86_400_000L)}d ago"
            else -> SimpleDateFormat("MMM dd", Locale.getDefault()).format(Date(ts))
        }
    }

    private fun docToUserProfile(
        uid: String,
        data: Map<String, Any>?,
        fallbackName: String,
        email: String
    ): UserProfile {
        if (data == null) return UserProfile(uid = uid, name = fallbackName, email = email)

        @Suppress("UNCHECKED_CAST")
        val challenges = (data["joinedChallenges"] as? List<String>) ?: emptyList()
        @Suppress("UNCHECKED_CAST")
        val achievements = (data["unlockedAchievements"] as? List<String>) ?: emptyList()
        @Suppress("UNCHECKED_CAST")
        val completedTodayRaw = (data["completedWorkoutsToday"] as? List<String>) ?: emptyList()
        val completedDate = (data["completedWorkoutsDate"] as? String) ?: todayDateKey()
        val completedToday = if (completedDate == todayDateKey()) completedTodayRaw else emptyList()

        @Suppress("UNCHECKED_CAST")
        val rawHistory = (data["weightHistory"] as? List<Map<String, Any>>)
        val history = rawHistory?.mapNotNull { entry ->
            val dk = entry["dateKey"] as? String ?: return@mapNotNull null
            val dl = entry["dayLabel"] as? String ?: return@mapNotNull null
            val w = (entry["weightKg"] as? Number)?.toDouble() ?: return@mapNotNull null
            WeightEntry(dk, dl, w)
        } ?: emptyList()

        return UserProfile(
            uid = uid,
            name = (data["name"] as? String)?.ifBlank { fallbackName } ?: fallbackName,
            email = (data["email"] as? String)?.ifBlank { email } ?: email,
            mobileNumber = (data["mobileNumber"] as? String).orEmpty(),
            city = (data["city"] as? String).orEmpty(),
            address = (data["address"] as? String).orEmpty(),
            xp = (data["xp"] as? Number)?.toInt() ?: 0,
            dailyCalorieGoal = (data["dailyCalorieGoal"] as? Number)?.toInt() ?: 2000,
            weightKg = (data["weightKg"] as? Number)?.toDouble() ?: 0.0,
            heightCm = (data["heightCm"] as? Number)?.toDouble() ?: 0.0,
            targetWeightKg = (data["targetWeightKg"] as? Number)?.toDouble() ?: 0.0,
            age = (data["age"] as? Number)?.toInt() ?: 0,
            gender = (data["gender"] as? String).orEmpty(),
            fitnessGoal = (data["fitnessGoal"] as? String).orEmpty(),
            dietPreference = (data["dietPreference"] as? String).orEmpty(),
            workoutPreference = (data["workoutPreference"] as? String).orEmpty(),
            workoutFrequencyPerWeek = (data["workoutFrequencyPerWeek"] as? Number)?.toInt() ?: 0,
            activityLevel = (data["activityLevel"] as? String).orEmpty(),
            onboardingCompleted = (data["onboardingCompleted"] as? Boolean) ?: false,
            weeklySteps = (data["weeklySteps"] as? Number)?.toInt() ?: 0,
            weeklyWorkouts = (data["weeklyWorkouts"] as? Number)?.toInt() ?: 0,
            hydrationMl = (data["hydrationMl"] as? Number)?.toInt() ?: 0,
            hydrationDate = (data["hydrationDate"] as? String).orEmpty(),
            weekStartDate = (data["weekStartDate"] as? String).orEmpty(),
            streakDays = (data["streakDays"] as? Number)?.toInt() ?: 0,
            lastActiveDate = (data["lastActiveDate"] as? String).orEmpty(),
            mealsScanned = (data["mealsScanned"] as? Number)?.toInt() ?: 0,
            joinedChallenges = challenges,
            unlockedAchievements = achievements,
            isPremium = (data["isPremium"] as? Boolean) ?: false,
            completedWorkoutsToday = completedToday,
            completedWorkoutsDate = completedDate,
            weightHistory = history,
            registrationDate = (data["registrationDate"] as? String).orEmpty(),
            friendUids = (data["friendUids"] as? List<*>)?.filterIsInstance<String>() ?: emptyList(),
            updatedAt = (data["updatedAt"] as? Number)?.toLong() ?: System.currentTimeMillis()
        )
    }

    private fun mapFirebaseAuthError(e: Exception, defaultMsg: String): String {
        if (e is FirebaseAuthException) {
            return when (e.errorCode) {
                "ERROR_INVALID_EMAIL" -> "The email address format is invalid."
                "ERROR_WRONG_PASSWORD", "ERROR_INVALID_CREDENTIAL" -> "Incorrect email or password."
                "ERROR_USER_NOT_FOUND" -> "No account found with this email. Please Sign Up."
                "ERROR_EMAIL_ALREADY_IN_USE" -> "An account already exists with this email."
                "ERROR_WEAK_PASSWORD" -> "Password is too weak. Use at least 6 characters."
                "ERROR_OPERATION_NOT_ALLOWED" -> "Email/Password sign-in is disabled in Firebase Console. Enable it under Authentication -> Sign-in method."
                "ERROR_NETWORK_REQUEST_FAILED" -> "Network error. Please check your internet connection."
                else -> if (defaultMsg.contains("CONFIGURATION_NOT_FOUND", ignoreCase = true)) {
                    "Firebase Authentication is not configured yet. Enable Email/Password in Firebase Console -> Authentication -> Sign-in method."
                } else {
                    defaultMsg
                }
            }
        }
        if (defaultMsg.contains("CONFIGURATION_NOT_FOUND", ignoreCase = true)) {
            return "Firebase Authentication is not configured yet. Enable Email/Password in Firebase Console -> Authentication -> Sign-in method."
        }
        return defaultMsg
    }

    companion object {
        @Volatile
        private var INSTANCE: FitNestRepository? = null

        fun getInstance(context: Context): FitNestRepository {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: FitNestRepository(context).also { INSTANCE = it }
            }
        }

        fun todayDateKey(): String = dateKeyForOffset(0)

        fun dateKeyForOffset(dayOffset: Int): String {
            val cal = Calendar.getInstance()
            cal.add(Calendar.DAY_OF_YEAR, dayOffset)
            return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
        }

        fun dayOffsetFromDateKey(dateKey: String): Int {
            if (dateKey.isBlank()) return 0
            return try {
                val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }
                val parsed = parser.parse(dateKey) ?: return 0

                val targetCal = Calendar.getInstance().apply {
                    time = parsed
                    set(Calendar.HOUR_OF_DAY, 12)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                val todayCal = Calendar.getInstance().apply {
                    set(Calendar.HOUR_OF_DAY, 12)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                val diffDays = ((targetCal.timeInMillis - todayCal.timeInMillis) / 86_400_000L).toInt()
                diffDays.coerceAtMost(0)
            } catch (_: Exception) {
                0
            }
        }

        fun formatDisplayDate(dayOffset: Int): String {
            val cal = Calendar.getInstance()
            cal.add(Calendar.DAY_OF_YEAR, dayOffset)
            val datePart = SimpleDateFormat("dd MMM", Locale.getDefault()).format(cal.time)
            return when (dayOffset) {
                0 -> "Today, $datePart"
                -1 -> "Yesterday, $datePart"
                1 -> "Tomorrow, $datePart"
                else -> SimpleDateFormat("EEE, dd MMM", Locale.getDefault()).format(cal.time)
            }
        }
    }
}
