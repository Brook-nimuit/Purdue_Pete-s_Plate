package com.brooknimuit.purduepetesplate.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class TimeOverrideTest {
    @Test
    fun parsesAndSelectsSimulatedPurdueTime() {
        val real = ZonedDateTime.parse("2026-01-02T12:30:00-05:00[America/Indiana/Indianapolis]")
        val configured = "2026-11-12T08:15:00-05:00[America/Indiana/Indianapolis]"

        val selected = TimeOverride.selectRealOrSimulated(configured, real)

        assertEquals("2026-11-12", selected.toLocalDate().toString())
        assertEquals("08:15", selected.toLocalTime().toString())
    }

    @Test
    fun invalidOrMissingOverrideFallsBackToRealTime() {
        val real = ZonedDateTime.parse("2026-01-02T12:30:00-05:00[America/Indiana/Indianapolis]")

        assertEquals(real, TimeOverride.selectRealOrSimulated(null, real))
        assertEquals(real, TimeOverride.selectRealOrSimulated("not-a-time", real))
        assertNull(TimeOverride.parse("not-a-time"))
    }

    @Test
    fun activePeriodUsesTheSelectedTime() {
        val selected = TimeOverride.selectRealOrSimulated(
            "2026-11-12T10:30:00-05:00[America/Indiana/Indianapolis]",
            ZonedDateTime.now(ZoneId.of("America/Indiana/Indianapolis"))
        )

        assertEquals("breakfast", AppRepositoryPeriodTestHelper.activePeriod(selected))
    }

    @Test
    fun overrideProgressesFromItsSelectedDateTime() {
        val real = ZonedDateTime.parse("2026-01-02T12:30:00-05:00[America/Indiana/Indianapolis]")
        val configured = "2026-11-12T08:15:00-05:00[America/Indiana/Indianapolis]"
        val configuredAtMillis = 1_000L

        val selected = TimeOverride.selectRealOrSimulated(
            configured,
            real,
            configuredAtMillis,
            configuredAtMillis + 90_000
        )

        assertEquals("2026-11-12T08:16:30-05:00[America/Indiana/Indianapolis]", selected.toString())
    }

    @Test
    fun debugTestStartIsDecemberFourthAtTheRequestedTime() {
        val selected = TimeOverride.parse(TimeOverride.DEBUG_TEST_START)

        assertEquals("2026-12-04", selected?.dateTime?.toLocalDate().toString())
        assertEquals("21:12", selected?.dateTime?.toLocalTime().toString())
    }
}

private object AppRepositoryPeriodTestHelper {
    fun activePeriod(time: ZonedDateTime): String =
        com.brooknimuit.purduepetesplate.data.AppRepository.activePeriodType(time.toLocalTime())
}
