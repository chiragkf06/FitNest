package com.example.fitnest.network

import com.google.gson.annotations.SerializedName
import retrofit2.http.GET
import retrofit2.http.Query

data class OpenFoodSearchResponse(
    val products: List<OpenFoodProduct>? = null
)

data class OpenFoodProduct(
    @SerializedName("product_name")
    val productName: String? = null,
    val nutriments: OpenFoodNutriments? = null,
    @SerializedName("serving_size")
    val servingSize: String? = null
)

data class OpenFoodNutriments(
    @SerializedName("energy-kcal_100g")
    val energyKcal100g: Double? = null,
    @SerializedName("proteins_100g")
    val proteins100g: Double? = null,
    @SerializedName("carbohydrates_100g")
    val carbs100g: Double? = null,
    @SerializedName("fat_100g")
    val fat100g: Double? = null,
    @SerializedName("fiber_100g")
    val fiber100g: Double? = null,
    @SerializedName("sugars_100g")
    val sugars100g: Double? = null,
    @SerializedName("sodium_100g")
    val sodium100g: Double? = null,
    @SerializedName("potassium_100g")
    val potassium100g: Double? = null,
    @SerializedName("calcium_100g")
    val calcium100g: Double? = null,
    @SerializedName("iron_100g")
    val iron100g: Double? = null,
    @SerializedName("vitamin-c_100g")
    val vitaminC100g: Double? = null
)

interface OpenFoodFactsApi {
    @GET("cgi/search.pl")
    suspend fun searchProducts(
        @Query("search_terms") query: String,
        @Query("search_simple") searchSimple: Int = 1,
        @Query("action") action: String = "process",
        @Query("json") json: Int = 1,
        @Query("page_size") pageSize: Int = 5
    ): OpenFoodSearchResponse
}
