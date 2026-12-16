package com.example.weatherapp.presentation.widget

import com.example.weatherapp.domain.preferences.CityPreferences
import com.example.weatherapp.domain.useCases.GetCurrentWeatherUseCase
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

//создали спец ключ
@EntryPoint
@InstallIn(SingletonComponent::class)
interface WidgetEntryPoint {
    fun getCityPreferences(): CityPreferences
    fun getCurrentWeatherUseCase(): GetCurrentWeatherUseCase
}