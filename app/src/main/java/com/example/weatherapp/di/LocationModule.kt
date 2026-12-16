package com.example.weatherapp.di

import com.example.weatherapp.data.location.FusedLocationTracker
import com.example.weatherapp.domain.location.LocationTracker
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
/**
 * DI-модуль для геолокации.
 *
 * Связывает доменный интерфейс LocationTracker с его конкретной реализацией
 * на базе FusedLocationProvider. Благодаря этому ViewModel не зависит от
 * Android-фреймворка и может быть легко протестирована.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class LocationModule {
    @Binds
    abstract fun bindLocationTracker(tracker: FusedLocationTracker): LocationTracker
}