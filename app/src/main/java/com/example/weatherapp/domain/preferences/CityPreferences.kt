package com.example.weatherapp.domain.preferences

import kotlinx.coroutines.flow.Flow
/**
 * Контракт для хранения и чтения выбранного пользователем города.
 *
 * Используется для того, чтобы виджет (который живет в отдельном процессе)
 * мог узнать, для какого города ему нужно отображать погоду,
 * даже когда приложение полностью закрыто.
 */
interface CityPreferences {
    // Сохранить город (suspend, потому что запись в файл — это асинхронная операция)
    suspend fun saveCity(city: String): Result<Unit>

    // Получить город. Flow<String?> потому что:
    // 1. Данные читаются асинхронно.
    // 2. Города может не быть (null), пока пользователь его не выбрал.
    val selectedCity: Flow<String?>
}