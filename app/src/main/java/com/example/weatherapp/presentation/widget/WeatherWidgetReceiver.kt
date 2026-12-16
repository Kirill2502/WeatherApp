package com.example.weatherapp.presentation.widget

import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

//это broadcast receiver для поимки "сигнала" от системы андроид
// Система кричит → Ресивер ловит (потому что прописан в манифесте).
//Ресивер понимает, что делать (потому что мы дали ему WeatherWidget).
@AndroidEntryPoint
class WeatherWidgetReceiver() : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = WeatherWidget()
}