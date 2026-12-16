package com.example.weatherapp.presentation.widget

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.example.weatherapp.R
import com.example.weatherapp.presentation.MainActivity
import com.example.weatherapp.presentation.mappers.toCardUi
import com.example.weatherapp.presentation.models.CurrentCardUi
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import java.io.File


/**
 * Виджет для отображения текущей погоды на главном экране устройства.
 * Использует Jetpack Glance для декларативного описания UI, который
 * под капотом преобразуется в RemoteViews.
 */
class WeatherWidget : GlanceAppWidget() {
    /**
     * Точка входа для отрисовки виджета. Система вызывает этот метод,
     * когда виджет появляется на экране или инициируется его обновление.
     * Метод является suspend, так как чтение из DataStore и Room происходит асинхронно.
     */
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        Log.d("WidgetDbg", "provideGlance id=$id")
        val entryPoint = EntryPointAccessors.fromApplication(context, WidgetEntryPoint::class.java)
        val cityPreferences = entryPoint.getCityPreferences()
        val getCurrentWeatherUseCase = entryPoint.getCurrentWeatherUseCase()

        provideContent {
            val city by cityPreferences.selectedCity.collectAsState(initial = null)

            val weather by remember(city) {
                val c = city
                if (c.isNullOrBlank()) flowOf<CurrentCardUi?>(null)
                else getCurrentWeatherUseCase(c)
                    .map { it?.toCardUi() }
                    .catch { emit(null) }
            }.collectAsState(initial = null)

            // Читаем файл при каждой композиции, он перезаписывается Worker-ом
            val iconFile = File(context.filesDir, "weather_icon.png")
            val iconPath = if (iconFile.exists()) iconFile.absolutePath else null

            val w = weather
            val c = city
            when {
                c.isNullOrBlank() -> WeatherWidgetContent(
                    cityName = context.getString(R.string.widget_no_city),
                    tempText = context.getString(R.string.widget_temp_placeholder),
                    conditionText = context.getString(R.string.widget_select_city),
                    iconPath = null
                )

                w != null -> WeatherWidgetContent(
                    cityName = w.cityName,
                    tempText = w.tempText,
                    conditionText = w.conditionText,
                    iconPath = iconPath
                )

                else -> WeatherWidgetContent(
                    cityName = c,
                    tempText = context.getString(R.string.widget_temp_placeholder_celsius),
                    conditionText = context.getString(R.string.widget_no_data),
                    iconPath = null
                )
            }
        }
    }


    /**
     * Декларативное описание UI виджета.
     * Использует GlanceModifier вместо стандартного Compose Modifier,
     * так как Glance ограничен возможностями RemoteViews.
     */
    @SuppressLint("RestrictedApi")
    @Composable
    private fun WeatherWidgetContent(
        cityName: String,
        tempText: String,
        conditionText: String,
        iconPath: String?
    ) {
        // 1. Достаем контекст прямо здесь с помощью Glance
        val context = LocalContext.current
        // Используем Box как главный контейнер
        Box(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(ColorProvider(R.color.card_blue_transparent))
                .cornerRadius(24.dp)
                .padding(12.dp)
                .clickable(
                    actionStartActivity(
                        Intent(context, MainActivity::class.java)
                            .apply {
                                flags =
                                    Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                            }
                    ))
        ) {
            // 1. ТЕКСТ (по центру)
            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .padding(start = 8.dp, end = 8.dp, top = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = cityName,
                    style = TextStyle(color = ColorProvider(Color.White), fontSize = 14.sp)
                )
                Spacer(modifier = GlanceModifier.height(4.dp))
                Text(
                    text = tempText,
                    style = TextStyle(color = ColorProvider(Color.White), fontSize = 28.sp)
                )
                Spacer(modifier = GlanceModifier.height(4.dp))
                Text(
                    text = conditionText,
                    modifier = GlanceModifier.fillMaxWidth(),
                    style = TextStyle(
                        color = ColorProvider(Color.LightGray),
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center
                    ),
                    maxLines = 2 // <--- Защита от слишком длинного текста
                )
            }
            // КАРТИНКА (в правом верхнем углу)
            if (iconPath != null) {
                val bitmap = BitmapFactory.decodeFile(iconPath)
                if (bitmap != null) {
                    // Оборачиваем Image в Box, чтобы использовать contentAlignment
                    Box(
                        modifier = GlanceModifier.fillMaxSize(),
                        contentAlignment = Alignment.TopEnd
                    ) {
                        Image(
                            provider = ImageProvider(bitmap),
                            contentDescription = context.getString(R.string.widget_icon_description),
                            modifier = GlanceModifier.size(40.dp)
                        )
                    }
                }
            }


        }
    }
}