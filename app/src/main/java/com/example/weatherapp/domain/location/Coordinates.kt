package com.example.weatherapp.domain.location

import java.util.Locale

data class Coordinates(
    val latitude: Double,
    val longitude: Double
) {
    fun toQuery(): String {
        val lat = String.format(Locale.US, "%.2f", latitude)
        val lon = String.format(Locale.US, "%.2f", longitude)
        return "$lat,$lon"
    }
}
