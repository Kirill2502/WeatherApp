package com.example.weatherapp.domain.widget
/**
 * Контракт для перерисовки UI виджета.
 *
 * Вызывается только тогда, когда данные уже готовы (например, Воркером).
 * Задача — просто обновить картинку на экране телефона.
 */
interface WidgetUiRefresher {
    suspend fun periodicUpdate()
}