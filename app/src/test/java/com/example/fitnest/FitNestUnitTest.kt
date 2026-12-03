package com.example.fitnest

import com.example.fitnest.ai.FoodAnalyzerService
import com.example.fitnest.data.DummyAccountSeed
import com.example.fitnest.data.FitNestRepository
import com.example.fitnest.data.SessionManager
import com.example.fitnest.data.WorkoutCatalog
import com.example.fitnest.model.DailyMeal
import com.example.fitnest.model.LeaderboardUser
import com.example.fitnest.model.NotificationModel
import com.example.fitnest.model.UserProfile
import com.example.fitnest.network.OtpVerificationStatus
import com.example.fitnest.network.SmtpOtpMailer
import com.example.fitnest.utils.EmailValidator
import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FitNestUnitTest {

    @Test
    fun parseNutritionJson_handlesFencesAndNullFieldsSafely() {
        val raw = """
            ```json
            {
              "mealName": "Paneer Bowl",
              "confidencePercent": 93,
              "totalCalories": 480,
              "proteinGrams": 28,
              "carbsGrams": 35,
              "fatGrams": 22,
              "fiberGrams": null,
              "healthScore": 8,
              "aiAdvice": null,
              "items": [
                {"name": "Paneer", "portion": "150g", "calories": 320, "proteinG": 22, "carbsG": 6, "fatG": 20},
                {"name": null, "portion": null, "calories": 160, "proteinG": 6, "carbsG": 29, "fatG": 2}
              ]
            }
            ```
        """.trimIndent()

        val parsed = FoodAnalyzerService.parseNutritionJson(raw, "Gemini AI")
        assertNotNull(parsed)
        assertEquals("Paneer Bowl", parsed!!.mealName)
        assertEquals(480, parsed.totalCalories)
        assertEquals(28, parsed.proteinGrams)
        assertEquals(2, parsed.items.size)
        assertEquals("Food Item", parsed.items[1].name)
        assertTrue(parsed.aiAdvice.isNotBlank())
    }

    @Test
    fun parseNutritionJson_handlesNullItemsArraySafely() {
        val raw = """{"mealName":"Oats","totalCalories":280,"proteinGrams":10,"carbsGrams":46,"fatGrams":6,"items":null}"""
        val parsed = FoodAnalyzerService.parseNutritionJson(raw, "Gemini AI")
        assertNotNull(parsed)
        assertEquals(280, parsed!!.totalCalories)
        assertEquals(1, parsed.items.size)
    }

    @Test
    fun matchKnownFood_scalesMultiplierCorrectly() {
        val twoEggs = FoodAnalyzerService.matchKnownFood("2 egg")
        assertNotNull(twoEggs)
        assertEquals(156, twoEggs!!.calories)
        assertEquals(12, twoEggs.proteinG)
        assertTrue(twoEggs.portion.startsWith("2 x"))
    }

    @Test
    fun userProfile_levelAndBmiCalculations() {
        val profile = UserProfile(xp = 1250, weightKg = 70.0, heightCm = 175.0)
        assertEquals(6, profile.calculateLevel())
        assertEquals(1500, profile.currentLevelTargetXp())
        assertEquals(22.9, profile.calculateBmi(), 0.05)
        assertEquals("Normal", profile.bmiCategory())
    }

    @Test
    fun modelParsers_extractNumericValues() {
        assertEquals(620, DailyMeal.parseCaloriesInt("620 kcal"))
        assertEquals(1450, LeaderboardUser.parseXpInt("1450 XP"))
    }

    @Test
    fun emailValidator_validatesStrictFormatAndSuggestsTypos() {
        assertTrue(EmailValidator.validate("chirag.kf@gmail.com").isValid)
        assertTrue(EmailValidator.validate("athlete+fit@outlook.co.in").isValid)

        assertFalse(EmailValidator.validate("").isValid)
        assertFalse(EmailValidator.validate("bad email@gmail.com").isValid)
        assertFalse(EmailValidator.validate("bad..dot@gmail.com").isValid)
        assertFalse(EmailValidator.validate("user@domain.con").isValid)

        val typo = EmailValidator.validate("user@gamil.com")
        assertFalse(typo.isValid)
        assertEquals("user@gmail.com", typo.suggestedEmail)
    }

    @Test
    fun newUserProfile_startsWithZeroFakeDefaults() {
        val profile = UserProfile(uid = "u1", name = "Test", email = "test@gmail.com")
        assertEquals(0, profile.xp)
        assertEquals(0, profile.weeklySteps)
        assertEquals(0, profile.weeklyWorkouts)
        assertEquals(0, profile.hydrationMl)
        assertEquals(0, profile.streakDays)
        assertEquals(0, profile.mealsScanned)
        assertFalse(profile.onboardingCompleted)
        assertTrue(profile.joinedChallenges.isEmpty())
        assertTrue(profile.unlockedAchievements.isEmpty())
        assertTrue(profile.weightHistory.isEmpty())
    }

    @Test
    fun recommendedCaloriesAndWorkouts_adaptToUserPreferences() {
        val loseCalories = UserProfile.calculateRecommendedCalories(
            age = 24,
            gender = "Male",
            weightKg = 80.0,
            heightCm = 178.0,
            activityLevel = "Moderately Active",
            fitnessGoal = "Lose Weight"
        )
        val gainCalories = UserProfile.calculateRecommendedCalories(
            age = 24,
            gender = "Male",
            weightKg = 80.0,
            heightCm = 178.0,
            activityLevel = "Moderately Active",
            fitnessGoal = "Build Muscle"
        )
        assertTrue(gainCalories > loseCalories)

        val homeProfile = UserProfile(
            fitnessGoal = "Lose Weight",
            workoutPreference = "Home Workout",
            workoutFrequencyPerWeek = 4
        )
        val homeWorkout = WorkoutCatalog.recommendedWorkoutForProfile(homeProfile)
        assertTrue(
            WorkoutCatalog.homeWorkouts.any { it.title == homeWorkout.categoryName }
        )
    }

    @Test
    fun dayOffsetFromDateKey_clampsToZeroOrNegativeDays() {
        val today = FitNestRepository.todayDateKey()
        val twoDaysAgo = FitNestRepository.dateKeyForOffset(-2)
        val tomorrow = FitNestRepository.dateKeyForOffset(1)

        assertEquals(0, FitNestRepository.dayOffsetFromDateKey(today))
        assertEquals(-2, FitNestRepository.dayOffsetFromDateKey(twoDaysAgo))
        assertEquals(0, FitNestRepository.dayOffsetFromDateKey(tomorrow))
        assertEquals(0, FitNestRepository.dayOffsetFromDateKey(""))
    }

    @Test
    fun workoutCatalog_everyCategoryHasExercisesWithUniqueImages() {
        val expectedGymCounts = mapOf(
            "Chest & Triceps" to 6,
            "Back & Biceps" to 5,
            "Legs & Calves" to 6,
            "Shoulders & Traps" to 5,
            "Arms Blast" to 6,
            "Core & Abs" to 4,
            "Treadmill & Cardio" to 5
        )
        for ((title, count) in expectedGymCounts) {
            val exercises = WorkoutCatalog.getExercisesForCategory(title)
            assertEquals("Unexpected count for $title", count, exercises.size)
            assertEquals(
                "Duplicate images in $title",
                exercises.size,
                exercises.map { it.imageRes }.distinct().size
            )
        }

        for (category in WorkoutCatalog.homeWorkouts) {
            val exercises = WorkoutCatalog.getExercisesForCategory(category.title)
            assertTrue("Missing exercises for ${category.title}", exercises.size >= 4)
            assertEquals(
                "Duplicate images in ${category.title}",
                exercises.size,
                exercises.map { it.imageRes }.distinct().size
            )
        }
    }

    @Test
    fun singleExerciseCompletion_doesNotCompleteWholeCategory() {
        val exercises = WorkoutCatalog.getExercisesForCategory("Chest & Triceps")
        assertEquals(6, exercises.size)

        val oneDone = setOf(exercises.first().id)
        assertEquals(1, WorkoutCatalog.completedExerciseCount("Chest & Triceps", oneDone))
        assertFalse(WorkoutCatalog.isCategoryCompleted("Chest & Triceps", oneDone))

        val allDone = exercises.map { it.id }.toSet()
        assertEquals(6, WorkoutCatalog.completedExerciseCount("Chest & Triceps", allDone))
        assertTrue(WorkoutCatalog.isCategoryCompleted("Chest & Triceps", allDone))
    }

    @Test
    fun dummyAccountSeed_hasTenValidAccountsWithNameEmailsAndCommonPassword() {
        val accounts = DummyAccountSeed.accounts
        assertEquals(10, accounts.size)
        assertTrue(DummyAccountSeed.COMMON_PASSWORD.length >= 6)
        assertEquals(10, accounts.map { it.uid }.distinct().size)
        assertEquals(10, accounts.map { it.email }.distinct().size)

        for (account in accounts) {
            assertTrue("Invalid email ${account.email}", EmailValidator.validate(account.email).isValid)
            val firstName = account.name.substringBefore(" ").lowercase()
            assertTrue(
                "Email ${account.email} should match ${account.name}",
                account.email.startsWith("$firstName@")
            )
            val profile = DummyAccountSeed.toUserProfile(account, "2026-12-03")
            assertTrue(profile.onboardingCompleted)
            assertEquals(account.xp, profile.xp)
            val prevMeals = DummyAccountSeed.sampleScannedMealsForDay(account, "2026-12-02", -1)
            assertTrue("Missing sample meals for ${account.uid}", prevMeals.isNotEmpty())
            assertTrue(prevMeals.all { it.isCompleted && it.caloriesKcal > 0 })
        }
    }

    @Test
    fun parseNutritionJson_returnsNotFoundWhenIsFoodFalse() {
        val raw = """
            {
              "isFood": false,
              "mealName": "Food not found",
              "confidencePercent": 0,
              "totalCalories": 0,
              "proteinGrams": 0,
              "carbsGrams": 0,
              "fatGrams": 0,
              "items": []
            }
        """.trimIndent()

        val parsed = FoodAnalyzerService.parseNutritionJson(raw, "Gemini AI Vision")
        assertNotNull(parsed)
        assertFalse(parsed!!.isFoodFound)
        assertEquals("Food not found", parsed.mealName)
        assertEquals(0, parsed.totalCalories)
        assertTrue(parsed.items.isEmpty())
    }

    @Test
    fun parseNutritionJson_parsesMacrosAndMicrosCorrectly() {
        val raw = """
            {
              "isFood": true,
              "mealName": "Salmon Salad",
              "confidencePercent": 94,
              "totalCalories": 420,
              "proteinGrams": 36,
              "carbsGrams": 18,
              "fatGrams": 22,
              "fiberGrams": 6,
              "sugarGrams": 4,
              "sodiumMg": 310,
              "potassiumMg": 780,
              "calciumMg": 85,
              "ironMg": 2.3,
              "vitaminCMg": 32,
              "healthScore": 9,
              "items": [
                {"name": "Grilled Salmon", "portion": "150g", "calories": 310, "proteinG": 34, "carbsG": 0, "fatG": 18}
              ]
            }
        """.trimIndent()

        val parsed = FoodAnalyzerService.parseNutritionJson(raw, "Gemini AI Vision")
        assertNotNull(parsed)
        assertTrue(parsed!!.isFoodFound)
        assertEquals(6, parsed.fiberGrams)
        assertEquals(4, parsed.sugarGrams)
        assertEquals(310, parsed.sodiumMg)
        assertEquals(780, parsed.potassiumMg)
        assertEquals(85, parsed.calciumMg)
        assertEquals(2.3, parsed.ironMg, 0.05)
        assertEquals(32, parsed.vitaminCMg)
    }

    @Test
    fun matchKnownFood_prefersSpecificDishesOverGenericKeywords() {
        val biryani = FoodAnalyzerService.matchKnownFood("chicken biryani")
        assertNotNull(biryani)
        assertEquals("Chicken Biryani", biryani!!.name)
        assertEquals(520, biryani.calories)

        val omelette = FoodAnalyzerService.matchKnownFood("egg omelette")
        assertNotNull(omelette)
        assertEquals("2-Egg Omelette", omelette!!.name)
    }

    @Test
    fun parseNutritionJson_keepsFoodWhenItemsPresentAndBackfillsMacros() {
        val raw = """
            {
              "isFood": false,
              "mealName": "Dal & Roti",
              "totalCalories": 0,
              "proteinGrams": 0,
              "carbsGrams": 0,
              "fatGrams": 0,
              "items": [
                {"name": "Dal", "portion": "1 bowl", "calories": 180, "proteinG": 10, "carbsG": 24, "fatG": 5},
                {"name": "Roti", "portion": "2 pieces", "calories": 210, "proteinG": 6, "carbsG": 40, "fatG": 4}
              ]
            }
        """.trimIndent()

        val parsed = FoodAnalyzerService.parseNutritionJson(raw, "Gemini AI Vision")
        assertNotNull(parsed)
        assertTrue(parsed!!.isFoodFound)
        assertEquals(390, parsed.totalCalories)
        assertEquals(16, parsed.proteinGrams)
        assertEquals(64, parsed.carbsGrams)
        assertEquals(9, parsed.fatGrams)
    }

    @Test
    fun recommendedMacros_handlesUnsetWeightGracefully() {
        val (protein, carbs, fat) = UserProfile.calculateRecommendedMacros(
            dailyCalories = 2000,
            weightKg = 0.0,
            fitnessGoal = "Build Muscle"
        )
        assertTrue(protein >= 100)
        assertTrue(carbs > 0)
        assertTrue(fat >= 35)
    }

    @Test
    fun smtpOtpMailer_generatesSixDigitOtpAndValidatesCorrectly() {
        val otp = SmtpOtpMailer.generateOtp()
        assertEquals(6, otp.length)
        assertTrue(otp.all { it.isDigit() })

        val now = 1_000_000L
        val expiresAt = now + SmtpOtpMailer.OTP_VALIDITY_MS
        assertEquals(
            OtpVerificationStatus.VALID,
            SmtpOtpMailer.verifyOtp(otp, otp, expiresAt, now + 10_000L)
        )
        assertEquals(
            OtpVerificationStatus.INVALID,
            SmtpOtpMailer.verifyOtp("000000", if (otp == "000000") "111111" else otp, expiresAt, now + 10_000L)
        )
        assertEquals(
            OtpVerificationStatus.EXPIRED,
            SmtpOtpMailer.verifyOtp(otp, otp, expiresAt, expiresAt + 1L)
        )
    }

    @Test
    fun legacyGsonDeserialization_sanitizesMissingNonNullFieldsBeforeCopy() {
        val gson = Gson()
        val legacyNotifJson = """
            {"id":"n1","title":"Welcome","description":"Hello","time":"1m ago","iconRes":0,"timestamp":1700000000000}
        """.trimIndent()
        val rawNotif = gson.fromJson(legacyNotifJson, NotificationModel::class.java)
        val safeNotif = SessionManager.sanitizeNotification(rawNotif)
        val copiedNotif = safeNotif.copy(time = "Just now")
        assertEquals("general", copiedNotif.type)
        assertEquals("", copiedNotif.relatedUid)
        assertEquals("Just now", copiedNotif.time)
        assertFalse(copiedNotif.isRead)

        val legacyProfileJson = """
            {"uid":"u1","name":"Chirag","email":"c@example.com"}
        """.trimIndent()
        val rawProfile = gson.fromJson(legacyProfileJson, UserProfile::class.java)
        val safeProfile = SessionManager.sanitizeProfile(rawProfile)
        val copiedProfile = safeProfile.copy(hydrationDate = "2026-12-04")
        assertEquals("", copiedProfile.weekStartDate)
        assertEquals("2026-12-04", copiedProfile.hydrationDate)
        assertEquals("", copiedProfile.mobileNumber)
        assertEquals("", copiedProfile.city)
        assertEquals("", copiedProfile.address)
        assertTrue(copiedProfile.friendUids.isEmpty())
    }
}
