package com.example.weatherapp.di

//отвечает за зависимости, связанные с настройками и DataStore

import com.example.weatherapp.data.preferences.CityPreferencesImpl
import com.example.weatherapp.domain.preferences.CityPreferences
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class PreferencesModule {
    @Binds
    @Singleton
    abstract fun bindPreferences(impl: CityPreferencesImpl): CityPreferences
}