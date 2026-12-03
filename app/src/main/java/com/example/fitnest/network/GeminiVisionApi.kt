package com.example.fitnest.network

import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

data class GeminiRequest(
    val contents: List<GeminiContent>,
    val generationConfig: GeminiGenerationConfig? = GeminiGenerationConfig()
)

data class GeminiContent(
    val parts: List<GeminiPart>
)

data class GeminiPart(
    val text: String? = null,
    val inlineData: GeminiInlineData? = null
)

data class GeminiInlineData(
    val mimeType: String,
    val data: String
)

data class GeminiThinkingConfig(
    val thinkingBudget: Int = 0
)

data class GeminiGenerationConfig(
    val temperature: Double = 0.1,
    val topP: Double = 0.9,
    val maxOutputTokens: Int = 2048,
    val responseMimeType: String = "application/json",
    val thinkingConfig: GeminiThinkingConfig? = null
)

data class GeminiResponse(
    val candidates: List<GeminiCandidate>? = null
)

data class GeminiCandidate(
    val content: GeminiCandidateContent? = null,
    val finishReason: String? = null
)

data class GeminiCandidateContent(
    val parts: List<GeminiTextPart>? = null
)

data class GeminiTextPart(
    val text: String? = null,
    val thought: Boolean? = null
)

interface GeminiVisionApi {
    @POST("v1beta/models/{model}:generateContent")
    suspend fun generateContent(
        @Path("model") model: String,
        @Query("key") apiKey: String,
        @Body request: GeminiRequest
    ): GeminiResponse
}
