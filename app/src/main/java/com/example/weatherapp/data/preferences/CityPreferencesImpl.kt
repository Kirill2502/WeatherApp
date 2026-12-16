package com.example.weatherapp.data.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.core.IOException
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.weatherapp.domain.error.AppError
import com.example.weatherapp.domain.preferences.CityPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

//реализация сохранения города для виджета
@Singleton
class CityPreferencesImpl @Inject constructor(
    private val dataStore: DataStore<Preferences>
) : CityPreferences {
    private val cityKey = stringPreferencesKey("selected_city")
    override suspend fun saveCity(city: String): Result<Unit> {
        return try {
            dataStore.edit { preferences ->
                preferences[cityKey] = city
            }
            Result.success(Unit)
        } catch (e: IOException) {
            // Ошибка записи на диск
            Result.failure(AppError.DataBaseError())
        } catch (e: Exception) {
            Result.failure(e)
        }

    }

    override val selectedCity: Flow<String?> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { preferences ->
            preferences[cityKey]
        }
}