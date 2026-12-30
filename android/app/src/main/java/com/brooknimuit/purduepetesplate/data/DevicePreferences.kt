package com.brooknimuit.purduepetesplate.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.devicePreferences by preferencesDataStore("device_preferences")

class DevicePreferences(context: Context) {
    private val preferences = context.devicePreferences

    val rememberDevice: Flow<Boolean> =
        preferences.data.map { it[REMEMBER_DEVICE] ?: false }

    val sessionActive: Flow<Boolean> =
        preferences.data.map { it[SESSION_ACTIVE] ?: false }

    suspend fun setRememberDevice(value: Boolean) {
        preferences.edit { it[REMEMBER_DEVICE] = value }
    }

    suspend fun setSessionActive(value: Boolean) {
        preferences.edit { it[SESSION_ACTIVE] = value }
    }

    suspend fun clearSession() {
        preferences.edit { it.remove(SESSION_ACTIVE) }
    }

    private companion object {
        val REMEMBER_DEVICE = booleanPreferencesKey("remember_device")
        val SESSION_ACTIVE = booleanPreferencesKey("session_active")
    }
}
