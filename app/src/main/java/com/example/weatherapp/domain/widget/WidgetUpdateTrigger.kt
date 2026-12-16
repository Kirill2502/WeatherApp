package com.example.weatherapp.domain.widget
/**
 * Контракт для запуска немедленного фонового обновления виджета(при смене города).
 * Домену не важно, как именно это происходит (через WorkManager или иначе).
 */
interface WidgetUpdateTrigger {
    fun triggerUpdate(city: String)
}