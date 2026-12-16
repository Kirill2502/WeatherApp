package com.example.weatherapp.di

//отвечает за уведомления, связанные с обновлением виджета.

import com.example.weatherapp.data.worker.WidgetUpdateScheduler
import com.example.weatherapp.domain.widget.WidgetUiRefresher
import com.example.weatherapp.domain.widget.WidgetUpdateTrigger
import com.example.weatherapp.presentation.widget.GlanceWidgetUiRefresher
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton


@Module
@InstallIn(SingletonComponent::class)
abstract class WidgetModule {

    @Binds
    @Singleton
    abstract fun bindWidgetUpdateNotifier(
        impl: GlanceWidgetUiRefresher
    ): WidgetUiRefresher

    @Binds
    @Singleton
    abstract fun bindWidgetUpdateTrigger(
        impl: WidgetUpdateScheduler
    ): WidgetUpdateTrigger
}