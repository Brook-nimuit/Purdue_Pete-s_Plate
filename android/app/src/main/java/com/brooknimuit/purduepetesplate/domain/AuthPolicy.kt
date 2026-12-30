package com.brooknimuit.purduepetesplate.domain

object AuthPolicy {
    fun lastNameMatches(stored: String, entered: String): Boolean =
        stored.trim().equals(entered.trim(), ignoreCase = true)

    fun requiresLogin(rememberDevice: Boolean, sessionActive: Boolean): Boolean =
        !rememberDevice || !sessionActive
}
