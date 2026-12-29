package com.example.starwarsgarage.data.local

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

/** [day] is the local midnight, in milliseconds, of the day the starship was chosen. */
data class DailyStarship(val day: Long, val id: String)

@Singleton
class ShowstopperDataStoreManager @Inject constructor(
    private val dataStore: DataStore<Preferences>
) {
    private object PreferencesKeys {
        val LAST_FETCH_DAY = longPreferencesKey("last_fetch_day")
        val DAILY_STARSHIP_ID = stringPreferencesKey("daily_starship_id")
    }

    suspend fun saveDailyStarship(starship: DailyStarship) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.LAST_FETCH_DAY] = starship.day
            preferences[PreferencesKeys.DAILY_STARSHIP_ID] = starship.id
        }
    }

    suspend fun getDailyStarship(): DailyStarship? {
        val preferences = dataStore.data.first()
        return DailyStarship(
            day = preferences[PreferencesKeys.LAST_FETCH_DAY] ?: return null,
            id = preferences[PreferencesKeys.DAILY_STARSHIP_ID] ?: return null
        )
    }
}
