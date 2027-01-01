package com.brooknimuit.purduepetesplate.domain

import com.brooknimuit.purduepetesplate.data.LocalProfileEntity
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.text.Normalizer
import java.util.Locale

data class SyntheticCredentials(
    val email: String,
    val password: String
)

object AuthPolicy {
    fun syntheticCredentials(lastName: String, dobIso: String): SyntheticCredentials {
        val normalizedName = Normalizer.normalize(lastName.trim(), Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "")
            .lowercase(Locale.ROOT)
            .replace(Regex("[^a-z0-9]+"), "")
        val identity = "$normalizedName|${dobIso.trim()}"
        val digest = sha256(identity)
        val email = "purdue-pete-$digest@purduepetesplate.local"
        val password = "Ppp-${sha256("password|$identity")}!Aa9"
        return SyntheticCredentials(email, password)
    }

    private fun sha256(value: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest(value.toByteArray(StandardCharsets.UTF_8))
            .joinToString("") { "%02x".format(it) }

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
