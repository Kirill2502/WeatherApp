package com.example.weatherapp.data.worker

import android.content.Context
import android.util.Log
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.weatherapp.domain.error.AppError
import com.example.weatherapp.domain.image.WeatherIconDownloader
import com.example.weatherapp.domain.preferences.CityPreferences
import com.example.weatherapp.domain.useCases.GetCurrentWeatherUseCase
import com.example.weatherapp.domain.useCases.RefreshWeatherUseCase
import com.example.weatherapp.domain.widget.WidgetUiRefresher
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.firstOrNull

/**
 * Фоновый Worker для обновления данных виджета.
 *
 * Запускается по расписанию (или по триггеру из приложения).
 * Его задача — автономно (без участия UI) выполнить цепочку действий:
 * 1. Узнать текущий выбранный город из DataStore.
 * 2. Скачать свежую погоду из сети и сохранить её в Room.
 * 3. Скачать новую иконку погоды (если она изменилась).
 * 4. Дать команду виджету перерисоваться с новыми данными.
 */
@HiltWorker
class WeatherUpdateWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParam: WorkerParameters,
    private val cityPreferences: CityPreferences,
    private val refreshWeatherUseCase: RefreshWeatherUseCase,
    private val getCurrentWeatherUseCase: GetCurrentWeatherUseCase,
    private val widgetUiRefresher: WidgetUiRefresher,
    private val weatherIconDownloader: WeatherIconDownloader,


    ) : CoroutineWorker(appContext, workerParam) {
    override suspend fun doWork(): Result {
        Log.d("WidgetDbg", "Worker start input=${inputData.getString("CITY_KEY")} attempt=$runAttemptCount")
        // 1. Берём город из параметров (если запуск из приложения), иначе из DataStore (если по таймеру)
        val cityFromInput = inputData.getString("CITY_KEY")

        val city = cityFromInput ?: try {
            cityPreferences.selectedCity.firstOrNull()
        } catch (e: Exception) {
            return Result.failure()
        }

        // 2. Если города нет — делать нечего
        if (city.isNullOrBlank()) {
            return Result.success()
        }

        // 3. Если Воркер запущен по таймеру (cityFromInput == null) — сами обновляем погоду в сети.
        // Если запущен из приложения при смене города — ViewModel уже обновила Room, второй запрос не нужен.
        if (cityFromInput == null) {
            val result = try {
                refreshWeatherUseCase(city)
            } catch (e: Exception) {
                return Result.retry()
            }

            if (result.isFailure) {
                val error = result.exceptionOrNull()
                return when (error) {
                    is AppError.NetworkError, is AppError.DataBaseError -> Result.retry()
                    is AppError.ServerError, is AppError.ParseError -> Result.failure()
                    else -> Result.retry()
                }
            }
        }

        // 4. Достаём свежую погоду из Room
        val weather = try {
            getCurrentWeatherUseCase(city).firstOrNull()
        } catch (e: Exception) {
            null
        }

        // 5. Скачиваем иконку (если есть ссылка)
        if (weather != null && weather.iconUrl.isNotBlank()) {
            try {
                weatherIconDownloader.downloadAndSave(weather.iconUrl)
            } catch (e: AppError) {
                // Ошибка картинки не критична — идём дальше
            } catch (e: Exception) {
                // Системная ошибка — тоже идём дальше
            }
        }

        // 6. Обновляем виджет
        widgetUiRefresher.periodicUpdate()
        return Result.success()
    }

}