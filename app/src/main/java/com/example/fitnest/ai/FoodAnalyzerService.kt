package com.example.fitnest.ai

import android.graphics.Bitmap
import android.util.Base64
import com.example.fitnest.BuildConfig
import com.example.fitnest.model.DetectedFoodItem
import com.example.fitnest.model.FoodAnalysisResult
import com.example.fitnest.network.GeminiContent
import com.example.fitnest.network.GeminiGenerationConfig
import com.example.fitnest.network.GeminiInlineData
import com.example.fitnest.network.GeminiPart
import com.example.fitnest.network.GeminiRequest
import com.example.fitnest.network.GeminiResponse
import com.example.fitnest.network.GeminiThinkingConfig
import com.example.fitnest.network.GeminiVisionApi
import com.example.fitnest.network.OpenFoodFactsApi
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

class FoodAnalyzerService {

    private val okHttpClient: OkHttpClient by lazy {
        val logger = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.NONE
        }
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .writeTimeout(35, TimeUnit.SECONDS)
            .addInterceptor(logger)
            .build()
    }

    private val openFoodFactsClient: OkHttpClient by lazy {
        okHttpClient.newBuilder()
            .addInterceptor { chain ->
                val req = chain.request().newBuilder()
                    .header("User-Agent", "FitNest-Android/1.0 (contact@fitnest.app)")
                    .build()
                chain.proceed(req)
            }
            .build()
    }

    private val geminiApi: GeminiVisionApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://generativelanguage.googleapis.com/")
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(GeminiVisionApi::class.java)
    }

    private val openFoodFactsApi: OpenFoodFactsApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://world.openfoodfacts.org/")
            .client(openFoodFactsClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(OpenFoodFactsApi::class.java)
    }

    private val geminiModels = listOf(
        "gemini-2.5-flash",
        "gemini-2.5-flash-lite",
        "gemini-2.0-flash",
        "gemini-flash-latest"
    )

    private fun buildGenerationConfig(model: String): GeminiGenerationConfig {
        val thinking = if (model.startsWith("gemini-2.5")) GeminiThinkingConfig(thinkingBudget = 0) else null
        return GeminiGenerationConfig(
            temperature = 0.1,
            topP = 0.9,
            maxOutputTokens = 2048,
            responseMimeType = "application/json",
            thinkingConfig = thinking
        )
    }

    private fun extractResponseText(response: GeminiResponse): String? {
        val parts = response.candidates?.firstOrNull()?.content?.parts ?: return null
        val nonThought = parts
            .filter { it.thought != true && !it.text.isNullOrBlank() }
            .joinToString("") { it.text.orEmpty() }
            .trim()
        if (nonThought.isNotEmpty()) return nonThought
        return parts.lastOrNull { !it.text.isNullOrBlank() }?.text?.trim()
    }

    suspend fun analyzeFoodImage(
        bitmap: Bitmap,
        hintText: String? = null,
        userApiKey: String = ""
    ): FoodAnalysisResult = withContext(Dispatchers.IO) {
        val effectiveKey = userApiKey.ifBlank { BuildConfig.GEMINI_API_KEY }.trim()
        var lastErrorMsg: String? = null

        // 1. Analyze photo using Gemini Vision AI
        if (effectiveKey.isNotBlank()) {
            val base64Image = bitmapToBase64(bitmap)
            val prompt = buildString {
                append(
                    "You are an expert sports nutritionist and visual food recognition AI. " +
                        "Carefully examine the entire image, including plates, bowls, tiffins, containers, wrappers, " +
                        "cups, glasses, bottles, hands, desks, and backgrounds. " +
                        "If ANY edible food, cooked dish (including Indian, Asian, Western, or homemade meals), " +
                        "snack, fruit, vegetable, packaged food, ingredient, or beverage (even partially visible, " +
                        "in a cup/mug/bottle, held by a person, or on a table with non-food items) is present, " +
                        "you MUST set \"isFood\": true and analyze every visible food or drink item. " +
                        "ONLY set \"isFood\": false when there is genuinely NO edible food or beverage anywhere in the image " +
                        "(for example: only an empty plate, blank wall, person/face with no food, or electronics with no food). "
                )
                append(
                    "When food or drink IS visible: set \"isFood\": true, identify specific dish and item names, " +
                        "estimate realistic serving weights/volumes (e.g. \"150g\", \"1 bowl (250g)\", \"2 pieces\"), " +
                        "calculate accurate macronutrients (calories consistent with 4*protein + 4*carbs + 9*fat, " +
                        "proteinGrams, carbsGrams, fatGrams, fiberGrams, sugarGrams) AND micronutrients " +
                        "(sodiumMg, potassiumMg, calciumMg, ironMg, vitaminCMg), confidencePercent (50-99), " +
                        "healthScore (1-10), and concise actionable aiAdvice (max 140 chars). "
                )
                if (!hintText.isNullOrBlank()) {
                    append("User hint describing the meal: \"$hintText\". ")
                }
                append(
                    "Return ONLY valid JSON matching this schema: " +
                        "{\"isFood\": boolean, \"mealName\": string, \"confidencePercent\": int, \"totalCalories\": int, " +
                        "\"proteinGrams\": int, \"carbsGrams\": int, \"fatGrams\": int, \"fiberGrams\": int, \"sugarGrams\": int, " +
                        "\"sodiumMg\": int, \"potassiumMg\": int, \"calciumMg\": int, \"ironMg\": number, \"vitaminCMg\": int, " +
                        "\"healthScore\": int, \"aiAdvice\": string, " +
                        "\"items\": [{\"name\": string, \"portion\": string, \"calories\": int, \"proteinG\": int, \"carbsG\": int, \"fatG\": int, " +
                        "\"fiberG\": int, \"sugarG\": int, \"sodiumMg\": int, \"potassiumMg\": int, \"calciumMg\": int, \"ironMg\": number, \"vitaminCMg\": int}]}"
                )
            }

            var explicitlyNotFood: FoodAnalysisResult? = null
            for (model in geminiModels) {
                try {
                    val request = GeminiRequest(
                        contents = listOf(
                            GeminiContent(
                                parts = listOf(
                                    GeminiPart(text = prompt),
                                    GeminiPart(
                                        inlineData = GeminiInlineData(
                                            mimeType = "image/jpeg",
                                            data = base64Image
                                        )
                                    )
                                )
                            )
                        ),
                        generationConfig = buildGenerationConfig(model)
                    )
                    val response = geminiApi.generateContent(model, effectiveKey, request)
                    val rawJson = extractResponseText(response)
                    if (!rawJson.isNullOrBlank()) {
                        val parsed = parseNutritionJson(rawJson, "Gemini AI Vision")
                        if (parsed != null) {
                            if (parsed.isFoodFound) return@withContext parsed
                            explicitlyNotFood = parsed
                        }
                    }
                } catch (e: Exception) {
                    lastErrorMsg = formatGeminiError(e)
                }
            }
            if (explicitlyNotFood != null && hintText.isNullOrBlank()) {
                return@withContext explicitlyNotFood
            }
        } else {
            lastErrorMsg = "Gemini API key is missing in local.properties."
        }

        // 2. If user provided a food description hint, analyze via text pipeline
        if (!hintText.isNullOrBlank()) {
            return@withContext analyzeFoodTextInternal(hintText, effectiveKey)
        }

        // 3. Do not fabricate a meal when image scan failed or API key cannot be reached
        val advice = if (lastErrorMsg != null) {
            "$lastErrorMsg You can also type the food name below."
        } else {
            "Food not found in the image. Please capture or choose a clear meal photo."
        }
        return@withContext notFoundResult(
            source = if (lastErrorMsg != null) "Gemini API Error" else "Food Not Found",
            advice = advice
        )
    }

    suspend fun analyzeFoodText(
        query: String,
        userApiKey: String = ""
    ): FoodAnalysisResult = withContext(Dispatchers.IO) {
        val effectiveKey = userApiKey.ifBlank { BuildConfig.GEMINI_API_KEY }.trim()
        analyzeFoodTextInternal(query, effectiveKey)
    }

    private suspend fun analyzeFoodTextInternal(
        query: String,
        effectiveKey: String
    ): FoodAnalysisResult {
        if (effectiveKey.isNotBlank()) {
            val prompt =
                "Analyze this meal or food query as an expert sports nutritionist: \"$query\". " +
                    "Treat regional dishes (Indian, Asian, Continental, homemade, snacks, drinks, supplements, raw ingredients) as valid foods. " +
                    "ONLY set \"isFood\": false if the input is clearly gibberish or a non-edible object/place. " +
                    "Otherwise set \"isFood\": true, split into individual items if multiple foods are mentioned, scale macros by any specified quantity, " +
                    "and return ONLY valid JSON with schema: " +
                    "{\"isFood\": boolean, \"mealName\": string, \"confidencePercent\": int, \"totalCalories\": int, " +
                    "\"proteinGrams\": int, \"carbsGrams\": int, \"fatGrams\": int, \"fiberGrams\": int, \"sugarGrams\": int, " +
                    "\"sodiumMg\": int, \"potassiumMg\": int, \"calciumMg\": int, \"ironMg\": number, \"vitaminCMg\": int, " +
                    "\"healthScore\": int, \"aiAdvice\": string, " +
                    "\"items\": [{\"name\": string, \"portion\": string, \"calories\": int, \"proteinG\": int, \"carbsG\": int, \"fatG\": int, " +
                    "\"fiberG\": int, \"sugarG\": int, \"sodiumMg\": int, \"potassiumMg\": int, \"calciumMg\": int, \"ironMg\": number, \"vitaminCMg\": int}]}"

            for (model in geminiModels) {
                try {
                    val request = GeminiRequest(
                        contents = listOf(GeminiContent(parts = listOf(GeminiPart(text = prompt)))),
                        generationConfig = buildGenerationConfig(model)
                    )
                    val response = geminiApi.generateContent(model, effectiveKey, request)
                    val rawJson = extractResponseText(response)
                    if (!rawJson.isNullOrBlank()) {
                        val parsed = parseNutritionJson(rawJson, "Gemini AI")
                        if (parsed != null && parsed.isFoodFound) return parsed
                    }
                } catch (_: Exception) {
                }
            }
        }

        // Split multi-item queries (e.g. "paneer, roti and salad" or "2 eggs with toast")
        val tokens = query.split(Regex(",|\\+|&|\\s+and\\s+|\\s+with\\s+", RegexOption.IGNORE_CASE))
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        val detectedItems = mutableListOf<DetectedFoodItem>()
        var usedRemoteApi = false

        for (token in tokens) {
            val localMatch = matchKnownFood(token)
            if (localMatch != null) {
                detectedItems.add(localMatch)
            } else {
                val remoteMatch = fetchFromOpenFoodFacts(token)
                if (remoteMatch != null) {
                    usedRemoteApi = true
                    detectedItems.add(remoteMatch)
                }
            }
        }

        if (detectedItems.isEmpty()) {
            return notFoundResult(
                source = "Food Not Found",
                advice = "Food not found for \"$query\". Try a food name like Chicken, Paneer, Dal, Roti, Oats, or Banana."
            )
        }

        return buildSummaryResult(
            mealName = detectedItems.joinToString(", ") { it.name },
            items = detectedItems,
            confidence = if (usedRemoteApi) 89 else 92,
            source = if (usedRemoteApi) "OpenFoodFacts API" else "FitNest Nutrition AI"
        )
    }

    suspend fun lookupFoodItem(query: String): DetectedFoodItem? = withContext(Dispatchers.IO) {
        val effectiveKey = BuildConfig.GEMINI_API_KEY.trim()
        if (effectiveKey.isNotBlank()) {
            val prompt =
                "Nutrition lookup for \"$query\". Treat regional dishes, snacks, fruits, and drinks as valid foods. " +
                    "If it is clearly not an edible food or drink, return {\"isFood\": false}. " +
                    "Otherwise return ONLY JSON: {\"isFood\": true, \"mealName\": string, \"totalCalories\": int, " +
                    "\"proteinGrams\": int, \"carbsGrams\": int, \"fatGrams\": int, \"fiberGrams\": int, \"sugarGrams\": int, " +
                    "\"sodiumMg\": int, \"potassiumMg\": int, \"calciumMg\": int, \"ironMg\": number, \"vitaminCMg\": int, " +
                    "\"items\": [{\"name\": string, \"portion\": string, \"calories\": int, \"proteinG\": int, \"carbsG\": int, \"fatG\": int, " +
                    "\"fiberG\": int, \"sugarG\": int, \"sodiumMg\": int, \"potassiumMg\": int, \"calciumMg\": int, \"ironMg\": number, \"vitaminCMg\": int}]}"
            for (model in geminiModels) {
                try {
                    val request = GeminiRequest(
                        contents = listOf(GeminiContent(parts = listOf(GeminiPart(text = prompt)))),
                        generationConfig = buildGenerationConfig(model)
                    )
                    val response = geminiApi.generateContent(model, effectiveKey, request)
                    val rawJson = extractResponseText(response)
                    if (!rawJson.isNullOrBlank()) {
                        val parsed = parseNutritionJson(rawJson, "Gemini AI")
                        if (parsed != null && parsed.isFoodFound) {
                            return@withContext parsed.items.firstOrNull()
                        }
                    }
                } catch (_: Exception) {
                }
            }
        }
        matchKnownFood(query) ?: fetchFromOpenFoodFacts(query)
    }

    private suspend fun fetchFromOpenFoodFacts(query: String): DetectedFoodItem? {
        return try {
            val resp = openFoodFactsApi.searchProducts(query.trim())
            val product = resp.products?.firstOrNull { p ->
                val n = p.nutriments
                val hasKcal = (n?.energyKcal100g ?: 0.0) > 0.0
                val hasMacros = ((n?.proteins100g ?: 0.0) + (n?.carbs100g ?: 0.0) + (n?.fat100g ?: 0.0)) > 0.0
                !p.productName.isNullOrBlank() && (hasKcal || hasMacros)
            } ?: return null

            val n = product.nutriments!!
            val parsedGrams = Regex("(\\d+(?:\\.\\d+)?)\\s*(?:g|ml)", RegexOption.IGNORE_CASE)
                .find(product.servingSize.orEmpty())
                ?.groupValues?.getOrNull(1)?.toDoubleOrNull()
            val scale = if (parsedGrams != null && parsedGrams > 0.0) parsedGrams / 100.0 else 1.0
            val computedKcal100g = n.energyKcal100g?.takeIf { it > 0.0 }
                ?: (((n.proteins100g ?: 0.0) * 4.0) + ((n.carbs100g ?: 0.0) * 4.0) + ((n.fat100g ?: 0.0) * 9.0))
            DetectedFoodItem(
                name = product.productName!!.trim().take(30),
                portion = product.servingSize?.takeIf { it.isNotBlank() } ?: "100g serving",
                calories = (computedKcal100g * scale).roundToInt().coerceIn(0, 1500),
                proteinG = ((n.proteins100g ?: 0.0) * scale).roundToInt().coerceIn(0, 120),
                carbsG = ((n.carbs100g ?: 0.0) * scale).roundToInt().coerceIn(0, 200),
                fatG = ((n.fat100g ?: 0.0) * scale).roundToInt().coerceIn(0, 100),
                fiberG = ((n.fiber100g ?: 0.0) * scale).roundToInt().coerceIn(0, 50),
                sugarG = ((n.sugars100g ?: 0.0) * scale).roundToInt().coerceIn(0, 120),
                sodiumMg = (((n.sodium100g ?: 0.0) * 1000.0) * scale).roundToInt().coerceIn(0, 4000),
                potassiumMg = (((n.potassium100g ?: 0.0) * 1000.0) * scale).roundToInt().coerceIn(0, 3000),
                calciumMg = (((n.calcium100g ?: 0.0) * 1000.0) * scale).roundToInt().coerceIn(0, 1500),
                ironMg = (((n.iron100g ?: 0.0) * 1000.0) * scale * 10.0).roundToInt() / 10.0,
                vitaminCMg = (((n.vitaminC100g ?: 0.0) * 1000.0) * scale).roundToInt().coerceIn(0, 500)
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun formatGeminiError(e: Exception): String {
        if (e is HttpException) {
            val code = e.code()
            val body = try {
                e.response()?.errorBody()?.string()
            } catch (_: Exception) {
                null
            }
            val serverMsg = if (!body.isNullOrBlank()) {
                try {
                    JsonParser.parseString(body).asJsonObject
                        .getAsJsonObject("error")
                        ?.get("message")
                        ?.asString
                } catch (_: Exception) {
                    null
                }
            } else null

            return when {
                code == 403 && serverMsg?.contains("billing", ignoreCase = true) == true ->
                    "Gemini API (403): Enable billing on your Google AI Studio project for photo scanning."
                code == 401 || code == 403 ->
                    "Gemini API ($code): ${serverMsg ?: "API key unauthorized for this project."}"
                code == 429 ->
                    "Gemini API (429): Rate limit or quota exceeded. Please try again shortly."
                else ->
                    "Gemini API ($code): ${serverMsg ?: e.message()}"
            }
        }
        return "Unable to connect to Gemini AI. Check your internet connection."
    }

    private fun bitmapToBase64(bitmap: Bitmap): String {
        val maxDim = 1024
        val ratio = minOf(
            maxDim.toFloat() / bitmap.width.coerceAtLeast(1),
            maxDim.toFloat() / bitmap.height.coerceAtLeast(1),
            1f
        )
        val targetW = (bitmap.width * ratio).roundToInt().coerceAtLeast(1)
        val targetH = (bitmap.height * ratio).roundToInt().coerceAtLeast(1)
        val resized = if (ratio < 1f) Bitmap.createScaledBitmap(bitmap, targetW, targetH, true) else bitmap

        val stream = ByteArrayOutputStream()
        resized.compress(Bitmap.CompressFormat.JPEG, 88, stream)
        if (resized != bitmap) resized.recycle()
        return Base64.encodeToString(stream.toByteArray(), Base64.NO_WRAP)
    }

    companion object {
        fun notFoundResult(
            source: String = "Food Not Found",
            advice: String = "Food not found in the image. Please capture or choose a clear meal photo."
        ): FoodAnalysisResult = FoodAnalysisResult(
            mealName = "Food not found",
            confidencePercent = 0,
            items = emptyList(),
            totalCalories = 0,
            proteinGrams = 0,
            carbsGrams = 0,
            fatGrams = 0,
            fiberGrams = 0,
            healthScore = 0,
            aiAdvice = advice,
            source = source,
            isFoodFound = false,
            sugarGrams = 0,
            sodiumMg = 0,
            potassiumMg = 0,
            calciumMg = 0,
            ironMg = 0.0,
            vitaminCMg = 0
        )

        private fun JsonObject.optString(key: String): String? {
            val elem = get(key) ?: return null
            if (elem.isJsonNull) return null
            return try {
                elem.asString
            } catch (_: Exception) {
                null
            }
        }

        private fun JsonObject.optBoolean(key: String, default: Boolean): Boolean {
            val elem = get(key) ?: return default
            if (elem.isJsonNull) return default
            return try {
                elem.asBoolean
            } catch (_: Exception) {
                default
            }
        }

        private fun JsonObject.optInt(key: String, default: Int): Int {
            val elem = get(key) ?: return default
            if (elem.isJsonNull) return default
            return try {
                elem.asDouble.roundToInt()
            } catch (_: Exception) {
                default
            }
        }

        private fun JsonObject.optDouble(key: String, default: Double): Double {
            val elem = get(key) ?: return default
            if (elem.isJsonNull) return default
            return try {
                (elem.asDouble * 10.0).roundToInt() / 10.0
            } catch (_: Exception) {
                default
            }
        }

        private fun JsonObject.optArray(key: String): JsonArray? {
            val elem = get(key) ?: return null
            return if (elem.isJsonArray) elem.asJsonArray else null
        }

        fun parseNutritionJson(rawText: String, sourceLabel: String): FoodAnalysisResult? {
            return try {
                val cleaned = rawText
                    .replace("```json", "")
                    .replace("```", "")
                    .trim()
                val start = cleaned.indexOf('{')
                val end = cleaned.lastIndexOf('}')
                if (start < 0 || end <= start) return null
                val jsonObj = JsonParser.parseString(cleaned.substring(start, end + 1)).asJsonObject

                val isFood = jsonObj.optBoolean("isFood", true)
                val mealName = jsonObj.optString("mealName")?.takeIf { it.isNotBlank() } ?: "Scanned Meal"
                val aiAdviceRaw = jsonObj.optString("aiAdvice")?.takeIf { it.isNotBlank() }

                val items = mutableListOf<DetectedFoodItem>()
                val itemsArray = jsonObj.optArray("items")
                itemsArray?.forEach { elem ->
                    if (!elem.isJsonObject) return@forEach
                    val obj = elem.asJsonObject
                    items.add(
                        DetectedFoodItem(
                            name = obj.optString("name")?.takeIf { it.isNotBlank() } ?: "Food Item",
                            portion = obj.optString("portion")?.takeIf { it.isNotBlank() } ?: "1 serving",
                            calories = obj.optInt("calories", 0).coerceAtLeast(0),
                            proteinG = obj.optInt("proteinG", 0).coerceAtLeast(0),
                            carbsG = obj.optInt("carbsG", 0).coerceAtLeast(0),
                            fatG = obj.optInt("fatG", 0).coerceAtLeast(0),
                            fiberG = obj.optInt("fiberG", 0).coerceAtLeast(0),
                            sugarG = obj.optInt("sugarG", 0).coerceAtLeast(0),
                            sodiumMg = obj.optInt("sodiumMg", 0).coerceAtLeast(0),
                            potassiumMg = obj.optInt("potassiumMg", 0).coerceAtLeast(0),
                            calciumMg = obj.optInt("calciumMg", 0).coerceAtLeast(0),
                            ironMg = obj.optDouble("ironMg", 0.0).coerceAtLeast(0.0),
                            vitaminCMg = obj.optInt("vitaminCMg", 0).coerceAtLeast(0)
                        )
                    )
                }

                val totalCalories = jsonObj.optInt("totalCalories", 0).coerceAtLeast(0)
                val explicitNotFound = mealName.equals("Food not found", ignoreCase = true) ||
                    mealName.equals("No food found", ignoreCase = true)
                val hasDetectedFood = items.isNotEmpty() || totalCalories > 0
                if ((!isFood && !hasDetectedFood) || (explicitNotFound && items.isEmpty())) {
                    return notFoundResult(
                        source = sourceLabel,
                        advice = aiAdviceRaw ?: "No food detected in this image. Please capture or choose a clear meal photo."
                    )
                }

                val confidence = jsonObj.optInt("confidencePercent", 90).coerceIn(40, 99)
                val rawProtein = jsonObj.optInt("proteinGrams", 0).coerceAtLeast(0)
                val rawCarbs = jsonObj.optInt("carbsGrams", 0).coerceAtLeast(0)
                val rawFat = jsonObj.optInt("fatGrams", 0).coerceAtLeast(0)
                val protein = if (rawProtein > 0) rawProtein else items.sumOf { it.proteinG }
                val carbs = if (rawCarbs > 0) rawCarbs else items.sumOf { it.carbsG }
                val fat = if (rawFat > 0) rawFat else items.sumOf { it.fatG }
                val fiber = jsonObj.optInt("fiberGrams", 0).coerceAtLeast(0)
                val sugar = jsonObj.optInt("sugarGrams", 0).coerceAtLeast(0)
                val sodium = jsonObj.optInt("sodiumMg", 0).coerceAtLeast(0)
                val potassium = jsonObj.optInt("potassiumMg", 0).coerceAtLeast(0)
                val calcium = jsonObj.optInt("calciumMg", 0).coerceAtLeast(0)
                val iron = jsonObj.optDouble("ironMg", 0.0).coerceAtLeast(0.0)
                val vitaminC = jsonObj.optInt("vitaminCMg", 0).coerceAtLeast(0)
                val healthScore = jsonObj.optInt("healthScore", 8).coerceIn(1, 10)
                val finalCalories = if (totalCalories > 0) totalCalories else items.sumOf { it.calories }
                val aiAdvice = aiAdviceRaw ?: generateNutritionAdvice(finalCalories, protein, carbs, fat)

                if (finalCalories <= 0 && items.isEmpty()) {
                    return notFoundResult(
                        source = sourceLabel,
                        advice = aiAdviceRaw ?: "No food detected in this image. Please capture or choose a clear meal photo."
                    )
                }

                val finalFiber = if (fiber > 0) fiber else items.sumOf { it.fiberG }
                val finalSugar = if (sugar > 0) sugar else items.sumOf { it.sugarG }
                val finalSodium = if (sodium > 0) sodium else items.sumOf { it.sodiumMg }
                val finalPotassium = if (potassium > 0) potassium else items.sumOf { it.potassiumMg }
                val finalCalcium = if (calcium > 0) calcium else items.sumOf { it.calciumMg }
                val finalIron = if (iron > 0.0) iron else ((items.sumOf { it.ironMg } * 10.0).roundToInt() / 10.0)
                val finalVitaminC = if (vitaminC > 0) vitaminC else items.sumOf { it.vitaminCMg }

                FoodAnalysisResult(
                    mealName = mealName,
                    confidencePercent = confidence,
                    items = items.ifEmpty {
                        listOf(
                            DetectedFoodItem(
                                name = mealName,
                                portion = "1 serving",
                                calories = finalCalories,
                                proteinG = protein,
                                carbsG = carbs,
                                fatG = fat,
                                fiberG = finalFiber,
                                sugarG = finalSugar,
                                sodiumMg = finalSodium,
                                potassiumMg = finalPotassium,
                                calciumMg = finalCalcium,
                                ironMg = finalIron,
                                vitaminCMg = finalVitaminC
                            )
                        )
                    },
                    totalCalories = finalCalories,
                    proteinGrams = protein,
                    carbsGrams = carbs,
                    fatGrams = fat,
                    fiberGrams = finalFiber,
                    healthScore = healthScore,
                    aiAdvice = aiAdvice,
                    source = sourceLabel,
                    isFoodFound = true,
                    sugarGrams = finalSugar,
                    sodiumMg = finalSodium,
                    potassiumMg = finalPotassium,
                    calciumMg = finalCalcium,
                    ironMg = finalIron,
                    vitaminCMg = finalVitaminC
                )
            } catch (_: Exception) {
                null
            }
        }

        fun buildSummaryResult(
            mealName: String,
            items: List<DetectedFoodItem>,
            confidence: Int,
            source: String
        ): FoodAnalysisResult {
            if (items.isEmpty()) {
                return notFoundResult(source = source)
            }
            val totalCal = items.sumOf { it.calories }
            val totalPro = items.sumOf { it.proteinG }
            val totalCarb = items.sumOf { it.carbsG }
            val totalFat = items.sumOf { it.fatG }
            val itemFiber = items.sumOf { it.fiberG }
            val fiber = if (itemFiber > 0) itemFiber else (totalCarb * 0.14f).roundToInt().coerceAtLeast(2)
            val sugar = items.sumOf { it.sugarG }
            val sodium = items.sumOf { it.sodiumMg }
            val potassium = items.sumOf { it.potassiumMg }
            val calcium = items.sumOf { it.calciumMg }
            val iron = (items.sumOf { it.ironMg } * 10.0).roundToInt() / 10.0
            val vitaminC = items.sumOf { it.vitaminCMg }
            val healthScore = calculateHealthScore(totalCal, totalPro, totalFat)
            return FoodAnalysisResult(
                mealName = mealName,
                confidencePercent = confidence,
                items = items,
                totalCalories = totalCal,
                proteinGrams = totalPro,
                carbsGrams = totalCarb,
                fatGrams = totalFat,
                fiberGrams = fiber,
                healthScore = healthScore,
                aiAdvice = generateNutritionAdvice(totalCal, totalPro, totalCarb, totalFat),
                source = source,
                isFoodFound = true,
                sugarGrams = sugar,
                sodiumMg = sodium,
                potassiumMg = potassium,
                calciumMg = calcium,
                ironMg = iron,
                vitaminCMg = vitaminC
            )
        }

        fun calculateHealthScore(calories: Int, protein: Int, fat: Int): Int {
            var score = 7
            if (protein >= 25) score += 2
            else if (protein >= 15) score += 1
            if (calories in 250..700) score += 1
            if (fat > 35 || calories > 950) score -= 2
            return score.coerceIn(3, 10)
        }

        fun generateNutritionAdvice(calories: Int, protein: Int, carbs: Int, fat: Int): String {
            return when {
                protein >= 30 && calories <= 700 ->
                    "High-protein balanced meal ($protein g protein). Ideal for muscle recovery!"
                calories > 800 ->
                    "Calorie-dense meal ($calories kcal). Consider pairing with extra greens or a walk."
                carbs > protein * 3 && protein < 15 ->
                    "Carb-heavy meal. Adding eggs, paneer, or chicken boosts satiety & protein."
                else ->
                    "Well-balanced energy profile ($calories kcal). Fits smoothly into your daily target."
            }
        }

        fun matchKnownFood(query: String): DetectedFoodItem? {
            val q = query.lowercase().trim()
            if (q.isEmpty()) return null
            val multiplier = Regex("^(\\d+)\\s*x?\\s+").find(q)?.groupValues?.get(1)?.toIntOrNull()?.coerceIn(1, 6) ?: 1

            val sortedEntries = knownFoods.entries.sortedByDescending { it.key.length }
            val wordMatch = sortedEntries.firstOrNull { (key, _) ->
                Regex("\\b${Regex.escape(key)}\\b").containsMatchIn(q)
            }
            val base = (wordMatch ?: sortedEntries.firstOrNull { (key, _) -> q.contains(key) })?.value
                ?: return null
            if (multiplier == 1) return base
            return base.copy(
                portion = "$multiplier x ${base.portion}",
                calories = base.calories * multiplier,
                proteinG = base.proteinG * multiplier,
                carbsG = base.carbsG * multiplier,
                fatG = base.fatG * multiplier,
                fiberG = base.fiberG * multiplier,
                sugarG = base.sugarG * multiplier,
                sodiumMg = base.sodiumMg * multiplier,
                potassiumMg = base.potassiumMg * multiplier,
                calciumMg = base.calciumMg * multiplier,
                ironMg = ((base.ironMg * multiplier) * 10.0).roundToInt() / 10.0,
                vitaminCMg = base.vitaminCMg * multiplier
            )
        }

        val knownFoods: Map<String, DetectedFoodItem> = linkedMapOf(
            "grilled chicken" to DetectedFoodItem("Grilled Chicken", "150g", 250, 42, 0, 6, 0, 0, 110, 390, 18, 1.4, 0),
            "butter chicken" to DetectedFoodItem("Butter Chicken", "1 bowl (220g)", 430, 28, 12, 30, 2, 5, 680, 380, 65, 1.8, 8),
            "chicken biryani" to DetectedFoodItem("Chicken Biryani", "1 plate", 520, 26, 62, 18, 4, 4, 680, 410, 65, 2.2, 8),
            "chicken" to DetectedFoodItem("Chicken Breast", "150g", 245, 40, 0, 6, 0, 0, 105, 380, 16, 1.3, 0),
            "fried rice" to DetectedFoodItem("Fried Rice", "1 bowl", 330, 8, 52, 10, 3, 2, 540, 180, 32, 1.2, 6),
            "brown rice" to DetectedFoodItem("Brown Rice", "1 cup", 215, 5, 45, 2, 4, 1, 10, 154, 20, 1.0, 0),
            "rice" to DetectedFoodItem("Steamed Rice", "1 cup", 205, 4, 44, 1, 1, 0, 4, 55, 16, 0.4, 0),
            "salad" to DetectedFoodItem("Fresh Salad", "1 bowl", 85, 3, 12, 3, 4, 4, 65, 340, 45, 1.2, 28),
            "paneer bhurji" to DetectedFoodItem("Paneer Bhurji", "150g", 310, 20, 8, 22, 2, 3, 390, 240, 360, 1.1, 10),
            "paneer" to DetectedFoodItem("Paneer Tikka", "150g", 320, 22, 6, 23, 1, 3, 340, 210, 380, 0.8, 6),
            "aloo paratha" to DetectedFoodItem("Aloo Paratha", "1 piece", 290, 6, 42, 11, 4, 2, 360, 280, 28, 1.8, 8),
            "paratha" to DetectedFoodItem("Whole Wheat Paratha", "1 piece", 210, 5, 28, 9, 3, 1, 220, 120, 18, 1.4, 0),
            "roti" to DetectedFoodItem("Whole Wheat Roti", "1 piece", 105, 3, 20, 2, 3, 1, 120, 95, 12, 1.1, 0),
            "chapati" to DetectedFoodItem("Chapati", "1 piece", 105, 3, 20, 2, 3, 1, 120, 95, 12, 1.1, 0),
            "naan" to DetectedFoodItem("Butter Naan", "1 piece", 260, 7, 42, 7, 2, 3, 380, 110, 40, 1.6, 0),
            "dal" to DetectedFoodItem("Yellow Dal Tadka", "1 bowl", 180, 10, 24, 5, 6, 2, 380, 360, 35, 2.4, 4),
            "rajma" to DetectedFoodItem("Rajma Masala", "1 bowl", 230, 12, 36, 5, 9, 3, 420, 480, 55, 3.2, 6),
            "chole" to DetectedFoodItem("Chole Masala", "1 bowl", 250, 11, 38, 6, 8, 4, 450, 420, 62, 2.9, 8),
            "khichdi" to DetectedFoodItem("Moong Dal Khichdi", "1 bowl", 260, 10, 44, 5, 5, 2, 340, 290, 35, 2.1, 3),
            "omelette" to DetectedFoodItem("2-Egg Omelette", "1 serving", 190, 14, 2, 14, 0, 1, 210, 150, 60, 1.8, 2),
            "egg" to DetectedFoodItem("Boiled Egg", "1 large", 78, 6, 1, 5, 0, 1, 62, 63, 25, 0.9, 0),
            "oat" to DetectedFoodItem("Oatmeal Bowl", "1 bowl", 280, 10, 46, 6, 7, 4, 95, 290, 140, 2.6, 0),
            "muesli" to DetectedFoodItem("Muesli with Milk", "1 bowl", 310, 11, 52, 6, 6, 12, 130, 320, 180, 2.4, 0),
            "cornflakes" to DetectedFoodItem("Cornflakes with Milk", "1 bowl", 220, 8, 42, 3, 2, 10, 240, 220, 160, 2.0, 0),
            "banana" to DetectedFoodItem("Banana", "1 medium", 105, 1, 27, 0, 3, 14, 1, 422, 6, 0.3, 10),
            "apple" to DetectedFoodItem("Apple", "1 medium", 95, 0, 25, 0, 4, 19, 2, 195, 11, 0.2, 8),
            "mango" to DetectedFoodItem("Mango", "1 cup", 100, 1, 25, 1, 3, 23, 2, 277, 18, 0.3, 60),
            "orange" to DetectedFoodItem("Orange", "1 medium", 65, 1, 16, 0, 3, 12, 0, 237, 52, 0.1, 70),
            "yogurt" to DetectedFoodItem("Greek Yogurt", "150g", 130, 14, 7, 4, 0, 6, 55, 210, 175, 0.1, 1),
            "curd" to DetectedFoodItem("Fresh Curd", "150g", 115, 6, 8, 6, 0, 7, 65, 220, 180, 0.2, 1),
            "whey" to DetectedFoodItem("Whey Protein Shake", "1 scoop", 120, 24, 3, 1, 1, 2, 85, 160, 140, 0.6, 0),
            "protein" to DetectedFoodItem("Protein Shake", "1 scoop", 125, 24, 4, 2, 1, 2, 95, 170, 150, 0.7, 0),
            "salmon" to DetectedFoodItem("Grilled Salmon", "150g", 310, 34, 0, 18, 0, 0, 95, 540, 22, 0.8, 0),
            "fish" to DetectedFoodItem("Grilled Fish Fillet", "150g", 230, 32, 0, 10, 0, 0, 110, 460, 28, 0.9, 2),
            "broccoli" to DetectedFoodItem("Steamed Broccoli", "1 cup", 55, 4, 11, 1, 5, 2, 45, 316, 47, 0.7, 81),
            "sweet potato" to DetectedFoodItem("Sweet Potato", "150g", 135, 2, 31, 0, 5, 6, 54, 505, 45, 0.9, 29),
            "potato" to DetectedFoodItem("Boiled Potato", "150g", 130, 3, 30, 0, 3, 1, 8, 568, 12, 0.5, 20),
            "avocado" to DetectedFoodItem("Avocado", "1/2 fruit", 120, 2, 6, 11, 5, 1, 6, 364, 9, 0.4, 8),
            "peanut butter" to DetectedFoodItem("Peanut Butter", "1 tbsp", 95, 4, 3, 8, 1, 2, 75, 105, 8, 0.3, 0),
            "toast" to DetectedFoodItem("Whole Grain Toast", "2 slices", 160, 6, 28, 2, 4, 3, 270, 130, 52, 1.5, 0),
            "bread" to DetectedFoodItem("Whole Wheat Bread", "2 slices", 150, 6, 27, 2, 4, 3, 250, 120, 48, 1.4, 0),
            "sandwich" to DetectedFoodItem("Grilled Sandwich", "1 serving", 320, 14, 38, 12, 4, 4, 560, 240, 140, 2.0, 6),
            "burger" to DetectedFoodItem("Burger", "1 piece", 450, 22, 42, 22, 3, 7, 780, 310, 120, 2.8, 4),
            "pizza" to DetectedFoodItem("Cheese Pizza", "2 slices", 520, 22, 58, 22, 3, 6, 980, 320, 340, 2.6, 4),
            "biryani" to DetectedFoodItem("Chicken Biryani", "1 plate", 520, 26, 62, 18, 4, 4, 680, 410, 65, 2.2, 8),
            "idli" to DetectedFoodItem("Steamed Idli", "2 pieces", 140, 4, 28, 1, 2, 1, 180, 90, 18, 0.8, 0),
            "dosa" to DetectedFoodItem("Masala Dosa", "1 piece", 310, 7, 46, 11, 4, 3, 420, 280, 32, 1.6, 9),
            "upma" to DetectedFoodItem("Vegetable Upma", "1 bowl", 220, 6, 36, 6, 3, 2, 340, 175, 22, 1.5, 6),
            "poha" to DetectedFoodItem("Vegetable Poha", "1 bowl", 240, 5, 42, 6, 4, 3, 310, 220, 28, 2.5, 12),
            "samosa" to DetectedFoodItem("Samosa", "1 piece", 260, 4, 28, 15, 3, 2, 360, 180, 18, 1.2, 4),
            "noodles" to DetectedFoodItem("Hakka Noodles", "1 bowl", 360, 9, 54, 12, 4, 3, 620, 190, 28, 1.6, 8),
            "pasta" to DetectedFoodItem("Whole Wheat Pasta", "1 bowl", 340, 12, 58, 7, 7, 4, 220, 260, 38, 2.1, 4),
            "momos" to DetectedFoodItem("Steamed Momos", "6 pieces", 280, 12, 40, 8, 2, 2, 520, 180, 30, 1.4, 4),
            "tofu" to DetectedFoodItem("Grilled Tofu", "150g", 160, 16, 4, 9, 2, 1, 24, 220, 280, 2.6, 0),
            "soya" to DetectedFoodItem("Soya Chunks", "50g dry", 172, 26, 16, 1, 6, 2, 15, 680, 160, 4.5, 0),
            "nuts" to DetectedFoodItem("Mixed Almonds & Walnuts", "30g", 185, 6, 5, 16, 3, 1, 2, 185, 55, 1.0, 0),
            "almond" to DetectedFoodItem("Almonds", "30g", 175, 6, 6, 15, 4, 1, 1, 220, 80, 1.1, 0),
            "cheese" to DetectedFoodItem("Cheddar Cheese", "30g", 120, 7, 1, 10, 0, 0, 190, 28, 215, 0.1, 0),
            "milk" to DetectedFoodItem("Low-Fat Milk", "250ml", 110, 8, 12, 3, 0, 12, 110, 375, 300, 0.1, 0),
            "lassi" to DetectedFoodItem("Sweet Lassi", "250ml", 190, 6, 28, 6, 0, 24, 95, 290, 220, 0.2, 2),
            "coffee" to DetectedFoodItem("Milk Coffee", "1 cup", 85, 4, 9, 3, 0, 8, 55, 210, 110, 0.1, 0),
            "chai" to DetectedFoodItem("Masala Chai", "1 cup", 95, 3, 13, 3, 0, 11, 45, 160, 95, 0.1, 0),
            "tea" to DetectedFoodItem("Milk Tea", "1 cup", 85, 3, 12, 3, 0, 10, 40, 145, 90, 0.1, 0),
            "smoothie" to DetectedFoodItem("Fruit Protein Smoothie", "300ml", 240, 15, 36, 4, 4, 24, 90, 450, 180, 0.8, 22),
            "soup" to DetectedFoodItem("Vegetable Soup", "1 bowl", 110, 4, 18, 3, 4, 4, 480, 320, 40, 1.2, 18)
        )
    }
}
