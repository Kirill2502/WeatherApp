package com.example.weatherapp.domain.image
/**
 * Интерфейс для загрузки и сохранения иконки погоды виджета.
 * Позволяет Worker использовать загрузчик, не зная деталей
 * реализации загрузки и хранения изображения.
 */
interface WeatherIconDownloader {
    suspend fun downloadAndSave(url: String)
}