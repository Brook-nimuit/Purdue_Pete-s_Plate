package com.brooknimuit.purduepetesplate.data

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Query

@JsonClass(generateAdapter = true)
data class RemoteMenuPeriod(
    val id: String,
    @Json(name = "menu_date") val menuDate: String,
    @Json(name = "period_type") val periodType: String,
    val status: String
)

@JsonClass(generateAdapter = true)
data class RemoteMenuItem(
    val id: String,
    @Json(name = "menu_period_id") val periodId: String,
    val name: String,
    val portion: String?,
    val calories: Double,
    @Json(name = "protein_g") val protein: Double,
    @Json(name = "carbs_g") val carbs: Double,
    @Json(name = "fat_g") val fat: Double,
    @Json(name = "sort_order") val sortOrder: Int
)

interface SupabaseMenuService {
    @GET("rest/v1/menu_periods")
    suspend fun periods(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authorization: String,
        @Query("select") select: String = "*",
        @Query("menu_date") dateFilter: String,
        @Query("period_type") periodFilter: String,
        @Query("status") statusFilter: String = "eq.open",
        @Query("order") order: String = "menu_date.desc",
        @Query("limit") limit: Int = 1
    ): List<RemoteMenuPeriod>

    @GET("rest/v1/menu_items")
    suspend fun items(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authorization: String,
        @Query("select") select: String = "*",
        @Query("menu_period_id") periodFilter: String,
        @Query("order") order: String = "sort_order.asc"
    ): List<RemoteMenuItem>
}
