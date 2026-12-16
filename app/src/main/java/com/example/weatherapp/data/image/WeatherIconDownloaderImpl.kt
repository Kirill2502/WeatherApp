package com.example.weatherapp.data.image

import android.content.Context
import android.graphics.Bitmap
import android.system.ErrnoException
import android.system.Os
import androidx.core.graphics.drawable.toBitmap
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.example.weatherapp.domain.error.AppError
import com.example.weatherapp.domain.image.WeatherIconDownloader
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject

/**
 * Реализация загрузчика иконок погоды.
 * Этот файл отвечает ровно за одну задачу:
 * превратить ссылку из интернета (http://...) в картинку, сохраненную на диске телефона.
 * Загружает изображение через Coil, преобразует его в Bitmap
 * и сохраняет последнюю успешную иконку во внутреннем хранилище приложения.
 */
class WeatherIconDownloaderImpl @Inject constructor(
    @ApplicationContext private val context: Context
) : WeatherIconDownloader {

    override suspend fun downloadAndSave(url: String) {

        // Создаём запрос Coil для загрузки изображения.
        val request = ImageRequest.Builder(context)
            .data(url)
            .allowHardware(false)
            .build()

        // Выполняем запрос.
        val result = context.imageLoader.execute(request = request)

        if (result !is SuccessResult) {
            throw AppError.UnknownError()
        }

        // Преобразуем полученное изображение в Bitmap.
        val bitmap = result.drawable.toBitmap(
            config = Bitmap.Config.ARGB_8888
        )

        // Основной файл, который впоследствии будет читать виджет.
        val iconFile = File(context.filesDir, "weather_icon.png")

        // Записываем новую иконку и заменяем старую на IO-потоке.
        withContext(Dispatchers.IO) {

            // Создаём уникальный временный файл в той же директории.
            // Это позволяет избежать конфликтов при одновременных загрузках.
            val tempFile = File.createTempFile(
                "weather_icon_",
                ".tmp",
                context.filesDir
            )

            try {
                // Записываем Bitmap во временный файл.
                FileOutputStream(tempFile).use { output ->

                    val success = bitmap.compress(
                        Bitmap.CompressFormat.PNG,
                        100,
                        output
                    )

                    if (!success) {
                        throw AppError.UnknownError()
                    }

                    // Гарантируем передачу данных файловой системе
                    // перед заменой основного файла.
                    output.fd.sync()
                }

                // Атомарно заменяем старую иконку новой.
                // Старый файл останется нетронутым, если операция завершится ошибкой.
                try {
                    Os.rename(
                        tempFile.absolutePath,
                        iconFile.absolutePath
                    )
                } catch (_: ErrnoException) {
                    throw AppError.UnknownError()
                }

            } finally {
                // Удаляем временный файл, если он остался после ошибки.
                if (tempFile.exists()) {
                    tempFile.delete()
                }
            }
        }
    }
}