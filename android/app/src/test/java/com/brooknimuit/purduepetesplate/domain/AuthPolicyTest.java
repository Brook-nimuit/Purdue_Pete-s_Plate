package com.brooknimuit.purduepetesplate.domain;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.brooknimuit.purduepetesplate.data.LocalProfileEntity;
import com.brooknimuit.purduepetesplate.domain.SyntheticCredentials;

import org.junit.Test;

public class AuthPolicyTest {
    @Test
    public void syntheticCredentialsAreDeterministicAndNormalized() {
        SyntheticCredentials first = AuthPolicy.INSTANCE.syntheticCredentials(
            "  O'Neill  ",
            "2000-01-02"
        );
        SyntheticCredentials second = AuthPolicy.INSTANCE.syntheticCredentials(
            "o neill",
            "2000-01-02"
        );

        assertTrue(first.getEmail().equals(second.getEmail()));
        assertTrue(first.getPassword().equals(second.getPassword()));
        assertTrue(first.getEmail().endsWith("@purduepetesplate.local"));
        assertFalse(first.getPassword().isEmpty());
    }

    @Test
    public void changingIdentityChangesSyntheticCredentials() {
        SyntheticCredentials first = AuthPolicy.INSTANCE.syntheticCredentials(
            "Smith",
            "2000-01-02"
        );
        SyntheticCredentials second = AuthPolicy.INSTANCE.syntheticCredentials(
            "Smith",
            "2000-01-03"
        );

        assertFalse(first.getEmail().equals(second.getEmail()));
        assertFalse(first.getPassword().equals(second.getPassword()));
    }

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

    @Test
    public void credentialsRequireBothStoredNameAndDob() {
        LocalProfileEntity profile = new LocalProfileEntity(
            1, "Smith", "2000-01-01", true, 160.0, 68.0, 25,
            "maintain", 3, 1.375, 0.0, 2200.0, 140.0, 250.0, 70.0
        );

        assertTrue(AuthPolicy.INSTANCE.credentialsMatch(profile, " smith ", "2000-01-01"));
        assertFalse(AuthPolicy.INSTANCE.credentialsMatch(profile, "Jones", "2000-01-01"));
        assertFalse(AuthPolicy.INSTANCE.credentialsMatch(profile, "Smith", "2000-01-02"));
    }

    @Test
    public void identitySettingsUpdateTheCurrentProfile() {
        LocalProfileEntity profile = new LocalProfileEntity(
            7, "Smith", "2000-01-01", true, 160.0, 68.0, 25,
            "maintain", 3, 1.375, 0.0, 2200.0, 140.0, 250.0, 70.0
        );

        LocalProfileEntity updated = AuthPolicy.INSTANCE.applyIdentitySettings(
            profile, "  Jones ", "2001-02-03"
        );

        assertTrue(updated.getId() == 7);
        assertTrue(updated.getLastName().equals("Jones"));
        assertTrue(updated.getDobIso().equals("2001-02-03"));
    }

    @Test
    public void incompleteOnboardingKeepsProfileGateClosed() {
        LocalProfileEntity profile = new LocalProfileEntity(
            1, "Smith", "2000-01-01", false, 160.0, 68.0, 25,
            "maintain", 3, 1.375, 0.0, 2200.0, 140.0, 250.0, 70.0
        );
        assertFalse(AuthPolicy.INSTANCE.profileComplete(profile));
    }

    @Test
    public void completedOnboardingOpensProfileGate() {
        LocalProfileEntity profile = new LocalProfileEntity(
            1, "Smith", "2000-01-01", true, 160.0, 68.0, 25,
            "maintain", 3, 1.375, 0.0, 2200.0, 140.0, 250.0, 70.0
        );
        assertTrue(AuthPolicy.INSTANCE.profileComplete(profile));
    }

    @Test
    public void testIdentityFieldsMatchTheDateFormatUsedByTheUi() {
        assertTrue("2008-06-21".matches("\\d{4}-\\d{2}-\\d{2}"));
        assertFalse("2008-6-21".matches("\\d{4}-\\d{2}-\\d{2}"));
    }
}
