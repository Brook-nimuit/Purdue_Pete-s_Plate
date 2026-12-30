package com.brooknimuit.purduepetesplate.domain;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class AuthPolicyTest {
    @Test
    public void lastNameMatchingIsCaseInsensitiveAndTrimsWhitespace() {
        assertTrue(AuthPolicy.INSTANCE.lastNameMatches("  McDonald ", "mcdonald"));
        assertTrue(AuthPolicy.INSTANCE.lastNameMatches("O'Neill", "o'neill"));
        assertFalse(AuthPolicy.INSTANCE.lastNameMatches("Smith", "Jones"));
    }

    @Test
    public void rememberedDeviceSkipsLoginOnlyWhenSessionIsActive() {
        assertFalse(AuthPolicy.INSTANCE.requiresLogin(true, true));
        assertTrue(AuthPolicy.INSTANCE.requiresLogin(true, false));
    }

    @Test
    public void loginIsRequiredWheneverRememberDeviceIsOff() {
        assertTrue(AuthPolicy.INSTANCE.requiresLogin(false, true));
        assertTrue(AuthPolicy.INSTANCE.requiresLogin(false, false));
    }
}
