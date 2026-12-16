package com.example.weatherapp.di
// Отвечает за подключение загрузчика иконки погоды,
// которая отображается в виджете и обновляется при получении новых данных.

import com.example.weatherapp.data.image.WeatherIconDownloaderImpl
import com.example.weatherapp.domain.image.WeatherIconDownloader
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class WeatherIconModule {
    @Binds
    @Singleton
    abstract fun bindWeatherIconDownloader(
        impl: WeatherIconDownloaderImpl
    ): WeatherIconDownloader
}