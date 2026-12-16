package com.example.weatherapp

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.example.weatherapp.data.worker.WidgetUpdateScheduler
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class App: Application(), Configuration.Provider {
    @Inject
    lateinit var workerFactory: HiltWorkerFactory
    @Inject
    lateinit var widgetUpdateScheduler: WidgetUpdateScheduler

    override fun onCreate() {
        super.onCreate()
        // Запускаем планировщик при старте приложения.
        // Если задача уже была запланирована, она не дублируется благодаря KEEP.
        widgetUpdateScheduler.schedulePeriodicUpdates()

    }
    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

}