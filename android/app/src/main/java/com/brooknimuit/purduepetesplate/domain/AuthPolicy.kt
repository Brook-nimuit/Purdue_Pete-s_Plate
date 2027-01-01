package com.brooknimuit.purduepetesplate.domain

import com.brooknimuit.purduepetesplate.data.LocalProfileEntity

object AuthPolicy {
    fun lastNameMatches(stored: String, entered: String): Boolean =
        stored.trim().equals(entered.trim(), ignoreCase = true)

    fun credentialsMatch(profile: LocalProfileEntity?, lastName: String, dobIso: String): Boolean =
        profile != null &&
            lastNameMatches(profile.lastName, lastName) &&
            profile.dobIso == dobIso.trim()

    fun applyIdentitySettings(
        profile: LocalProfileEntity,
        lastName: String,
        dobIso: String
    ): LocalProfileEntity = profile.copy(
        lastName = lastName.trim(),
        dobIso = dobIso.trim()
    )

    fun requiresLogin(rememberDevice: Boolean, sessionActive: Boolean): Boolean =
        !rememberDevice || !sessionActive

    fun profileComplete(profile: LocalProfileEntity?): Boolean =
        profile != null &&
            profile.onboardingComplete &&
            profile.lastName.isNotBlank() &&
            Regex("\\d{4}-\\d{2}-\\d{2}").matches(profile.dobIso) &&
            profile.weightLbs > 0 &&
            profile.heightIn > 0 &&
            profile.age > 0 &&
            profile.targetCalories > 0 &&
            profile.targetProtein > 0 &&
            profile.targetCarbs > 0 &&
            profile.targetFat > 0
}
