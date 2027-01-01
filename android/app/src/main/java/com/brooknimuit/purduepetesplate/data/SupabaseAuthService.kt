package com.brooknimuit.purduepetesplate.data

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Query

@JsonClass(generateAdapter = true)
data class AuthRequest(
    val email: String,
    val password: String
)

@JsonClass(generateAdapter = true)
data class AuthUser(
    val id: String
)

@JsonClass(generateAdapter = true)
data class AuthResponse(
    @Json(name = "access_token") val accessToken: String?,
    @Json(name = "token_type") val tokenType: String?,
    val user: AuthUser?
)

@JsonClass(generateAdapter = true)
data class RemoteProfile(
    val id: String,
    @Json(name = "last_name") val lastName: String?,
    @Json(name = "dob_iso") val dobIso: String?,
    @Json(name = "onboarding_complete") val onboardingComplete: Boolean?,
    @Json(name = "weight_lbs") val weightLbs: Double?,
    @Json(name = "height_in") val heightIn: Double?,
    val age: Int?,
    val goal: String?,
    @Json(name = "meals_per_day") val mealsPerDay: Int?,
    @Json(name = "activity_factor") val activityFactor: Double?,
    @Json(name = "calorie_adjustment") val calorieAdjustment: Double?,
    @Json(name = "target_calories") val targetCalories: Double?,
    @Json(name = "target_protein_g") val targetProtein: Double?,
    @Json(name = "target_carbs_g") val targetCarbs: Double?,
    @Json(name = "target_fat_g") val targetFat: Double?
)

data class RemoteProfileUpsert(
    val id: String,
    @Json(name = "last_name") val lastName: String,
    @Json(name = "dob_iso") val dobIso: String,
    @Json(name = "onboarding_complete") val onboardingComplete: Boolean,
    @Json(name = "weight_lbs") val weightLbs: Double,
    @Json(name = "height_in") val heightIn: Double,
    val age: Int,
    val goal: String,
    @Json(name = "meals_per_day") val mealsPerDay: Int,
    @Json(name = "activity_factor") val activityFactor: Double,
    @Json(name = "calorie_adjustment") val calorieAdjustment: Double,
    @Json(name = "target_calories") val targetCalories: Double,
    @Json(name = "target_protein_g") val targetProtein: Double,
    @Json(name = "target_carbs_g") val targetCarbs: Double,
    @Json(name = "target_fat_g") val targetFat: Double
)

interface SupabaseAuthService {
    @POST("auth/v1/signup")
    suspend fun signup(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authorization: String,
        @Body request: AuthRequest
    ): AuthResponse

    @POST("auth/v1/token")
    suspend fun token(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authorization: String,
        @Query("grant_type") grantType: String = "password",
        @Body request: AuthRequest
    ): AuthResponse

    @GET("rest/v1/profiles")
    suspend fun profile(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authorization: String,
        @Query("select") select: String = "*",
        @Query("id") idFilter: String,
        @Query("limit") limit: Int = 1
    ): List<RemoteProfile>

    @PATCH("rest/v1/profiles")
    suspend fun upsertProfile(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authorization: String,
        @Header("Prefer") prefer: String = "return=representation",
        @Query("id") idFilter: String,
        @Body profile: RemoteProfileUpsert
    ): List<RemoteProfile>
}
