package com.brooknimuit.purduepetesplate.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AuthPolicyTest {
    @Test
    fun lastNameMatchingIsCaseInsensitiveAndTrimsWhitespace() {
        assertTrue(AuthPolicy.lastNameMatches("  McDonald ", "mcdonald"))
        assertTrue(AuthPolicy.lastNameMatches("O'Neill", "o'neill"))
        assertFalse(AuthPolicy.lastNameMatches("Smith", "Jones"))
    }

    @Test
    fun rememberedDeviceSkipsLoginOnlyWhenSessionIsActive() {
        assertFalse(AuthPolicy.requiresLogin(rememberDevice = true, sessionActive = true))
        assertTrue(AuthPolicy.requiresLogin(rememberDevice = true, sessionActive = false))
    }

    @Test
    fun loginIsRequiredWheneverRememberDeviceIsOff() {
        assertTrue(AuthPolicy.requiresLogin(rememberDevice = false, sessionActive = true))
        assertTrue(AuthPolicy.requiresLogin(rememberDevice = false, sessionActive = false))
    }
}
