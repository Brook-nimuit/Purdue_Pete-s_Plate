package com.brooknimuit.purduepetesplate.domain

import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeParseException

data class SimulatedTimeConfig(
    val zone: ZoneId,
    val dateTime: ZonedDateTime
)

object TimeOverride {
    const val PREFERENCE_NAME = "purdue_time_override"
    const val PREFERENCE_KEY = "simulated_purdue_datetime"
    const val CONFIGURED_VALUE_KEY = "simulated_purdue_datetime_last_seen"
    const val CONFIGURED_AT_KEY = "simulated_purdue_datetime_configured_at"
    const val DEBUG_TEST_START = "2026-12-04T21:12:00-05:00[America/Indiana/Indianapolis]"

    fun parse(value: String?): SimulatedTimeConfig? {
        if (value.isNullOrBlank()) return null
        return try {
            val dateTime = ZonedDateTime.parse(value.trim())
            SimulatedTimeConfig(dateTime.zone, dateTime)
        } catch (_: DateTimeParseException) {
            null
        }
    }

    fun selectRealOrSimulated(
        configuredValue: String?,
        realNow: ZonedDateTime,
        configuredAtEpochMillis: Long? = null,
        readAtEpochMillis: Long = System.currentTimeMillis()
    ): ZonedDateTime {
        val config = parse(configuredValue)
        return if (config == null) {
            realNow
        } else {
            val anchorMillis = configuredAtEpochMillis ?: return config.dateTime
            val elapsedMillis = (readAtEpochMillis - anchorMillis).coerceAtLeast(0)
            config.dateTime.plusNanos(elapsedMillis * 1_000_000)
        }
    }
}
