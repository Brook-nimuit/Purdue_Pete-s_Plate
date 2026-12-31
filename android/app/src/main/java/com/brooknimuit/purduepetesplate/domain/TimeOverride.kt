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
        realNow: ZonedDateTime
    ): ZonedDateTime {
        val config = parse(configuredValue)
        return if (config == null) {
            realNow
        } else {
            config.dateTime
        }
    }
}
