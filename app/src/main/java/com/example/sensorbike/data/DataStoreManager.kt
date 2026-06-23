package com.example.sensorbike.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class DataStoreManager(private val context: Context) {

    companion object {
        val TRANSMISSION_RATIO = doublePreferencesKey("transmission_ratio")
        val WHEEL_CIRCUMFERENCE_MM = intPreferencesKey("wheel_circumference_mm")
    }

    val transmissionRatio: Flow<Double> = context.dataStore.data.map { preferences ->
        preferences[TRANSMISSION_RATIO] ?: 1.0
    }

    val wheelCircumference: Flow<Int> = context.dataStore.data.map { preferences ->
        preferences[WHEEL_CIRCUMFERENCE_MM] ?: 2100
    }

    suspend fun saveTransmissionRatio(ratio: Double) {
        context.dataStore.edit { preferences ->
            preferences[TRANSMISSION_RATIO] = ratio
        }
    }

    suspend fun saveWheelCircumference(mm: Int) {
        context.dataStore.edit { preferences ->
            preferences[WHEEL_CIRCUMFERENCE_MM] = mm
        }
    }
}