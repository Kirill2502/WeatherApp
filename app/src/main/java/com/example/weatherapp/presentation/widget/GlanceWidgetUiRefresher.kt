package com.example.weatherapp.presentation.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.updateAll
import com.example.weatherapp.domain.widget.WidgetUiRefresher
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

//реализация интерфейса для обновления данных с помощью виджета
class GlanceWidgetUiRefresher @Inject constructor(
    @ApplicationContext private val context: Context
) : WidgetUiRefresher {

    override suspend fun periodicUpdate() {
        val glanceIds = GlanceAppWidgetManager(context).getGlanceIds(WeatherWidget::class.java)
        Log.d("WidgetDbg", "periodicUpdate: glanceIds=${glanceIds.size}")

        // 1. Обычное обновление через Glance
        WeatherWidget().updateAll(context)
        Log.d("WidgetDbg", "updateAll done")

        // 2. Принудительный пинок лаунчеру
        val appWidgetManager = AppWidgetManager.getInstance(context)
        val componentName = ComponentName(context, WeatherWidgetReceiver::class.java)
        val ids = appWidgetManager.getAppWidgetIds(componentName)
        Log.d("WidgetDbg", "appWidgetIds=${ids.size}")

        if (ids.isNotEmpty()) {
            val intent = Intent(context, WeatherWidgetReceiver::class.java).apply {
                action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
            }
            context.sendBroadcast(intent)
        }
    }
}