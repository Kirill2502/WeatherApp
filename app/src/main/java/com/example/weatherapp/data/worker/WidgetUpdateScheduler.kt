package com.example.weatherapp.data.worker

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.example.weatherapp.domain.widget.WidgetUpdateTrigger
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Планировщик фоновых задач для обновления виджета.
 *
 * Управляет расписанием [WeatherUpdateWorker] через WorkManager:
 * 1. Периодическое обновление (каждые 30 минут), чтобы данные были актуальными.
 * 2. Немедленное обновление (по требованию, например, при смене города).
 */
@Singleton
class WidgetUpdateScheduler @Inject constructor(
    @ApplicationContext private val context: Context
) : WidgetUpdateTrigger {
    //Запустить обновление раз в 30 минут
    fun schedulePeriodicUpdates() {
        // 1. Создаем ограничения (Constraints).
        // Наш Worker не будет запускаться, если нет интернета.
        // Это экономит батарею и предотвращает лишние ошибки.
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        // 2. Создаем периодический запрос.
        // Минимальный интервал в Android — 15 минут. Мы ставим 30 минут.
        val workRequest = PeriodicWorkRequestBuilder<WeatherUpdateWorker>(
            30, TimeUnit.MINUTES // Можно поставить 15, но 30 безопаснее для батареи
        )
            .setConstraints(constraints)
            .build()

        // 3. Ставим задачу в очередь WorkManager.
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            "weather_widget_update", // Уникальное имя задачи
            ExistingPeriodicWorkPolicy.KEEP, // Если такая задача уже есть, не создавать новую (KEEP)
            workRequest
        )
    }//  Запустить обновление прямо сейчас!

    override fun triggerUpdate(city: String) {
        // Передаем город в Воркер через InputData
        val workRequest = OneTimeWorkRequestBuilder<WeatherUpdateWorker>()
            .setInputData(workDataOf("CITY_KEY" to city))
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            "weather_widget_immediate_update", // Уникальное имя
            ExistingWorkPolicy.REPLACE,// Если задача уже идет - заменить её новой
            workRequest
        )
    }
}