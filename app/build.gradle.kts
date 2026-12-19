import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt.android)
    alias(libs.plugins.compose.compiler)
}
val localProperties = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}
val keystorePath: String? = localProperties.getProperty("KEYSTORE_FILE")

android {
    buildFeatures {
        viewBinding = true
        buildConfig = true
        compose = true
    }
    // Описываем, ЧЕМ подписывать приложение. Здесь только описание набора данных
    // для подписи, сама подпись произойдёт при сборке release.
    signingConfigs {
        // На CI (GitHub) файла local.properties нет, значит, keystorePath == null.
        // Тогда конфигурацию не создаём вообще, и сборка тестов не падает.
        if (keystorePath != null) {
            // Создаём конфигурацию с именем "release". По этому имени на неё
            // ссылается buildTypes: signingConfigs.getByName("release")
            create("release") {
                storeFile = file(keystorePath)
                // Пароль, которым защищён сам файл хранилища.
                storePassword = localProperties.getProperty("KEYSTORE_PASSWORD")
                // Имя ключа внутри файла. В одном хранилище может быть несколько
                // ключей, alias говорит, какой именно взять (у нас "weatherapp").
                keyAlias = localProperties.getProperty("KEY_ALIAS")
                // Пароль самого ключа. У нас он равен паролю хранилища (формат PKCS12).
                keyPassword = localProperties.getProperty("KEY_PASSWORD")
            }
        }
    }
    namespace = "com.example.weatherapp"
    compileSdk = 37

    defaultConfig {
        applicationId = "ru.kirill.pogoda"
        minSdk = 24
        //noinspection OldTargetApi
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        // Источники ключа по порядку: local.properties -> переменная окружения -> пустая строка.
        // Пустая строка нужна, чтобы CI мог собрать проект и запустить unit-тесты без настоящего ключа.
        val weatherApiKey = localProperties.getProperty("WEATHER_API_KEY")
            ?: System.getenv("WEATHER_API_KEY")
            ?: ""
        buildConfigField("String", "WEATHER_API_KEY", "\"$weatherApiKey\"")

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            // Подпись подключаем, только если ключ настроен (на CI его нет)
            if (keystorePath != null) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
        isCoreLibraryDesugaringEnabled = true
    }
    kotlin {
        jvmToolchain(11)
    }
}

dependencies {
    implementation(libs.androidx.ui)
    coreLibraryDesugaring(libs.desugar.jdk.libs)
    implementation(libs.picasso)
    implementation(libs.androidx.fragment.ktx)
    implementation(libs.play.services.location)
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)

    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.gson)
    implementation(libs.okhttp.logging.interceptor)
    implementation(libs.gson)
    implementation(libs.androidx.swiperefreshlayout)

    testImplementation(libs.mockk)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.androidx.core.testing)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.material)
    implementation(libs.androidx.activity)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.cardview)
    implementation(libs.androidx.viewpager2)
    implementation(libs.androidx.recyclerview)
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    // Glance для виджетов
    implementation(libs.androidx.glance.appwidget)
    implementation(libs.androidx.glance.material3)
    implementation(libs.coil)
    // WorkManager для фонового обновления
    implementation(libs.androidx.work.runtime.ktx)
    // Hilt для WorkManager
    implementation(libs.androidx.hilt.work)

    implementation(libs.androidx.datastore.preferences)
    ksp(libs.androidx.hilt.compiler)


    ksp(libs.room.compiler)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
}
gradle.taskGraph.whenReady {
    val isRelease = allTasks.any { it.name.contains("Release", ignoreCase = true) }
    val key =
        localProperties.getProperty("WEATHER_API_KEY") ?: System.getenv("WEATHER_API_KEY") ?: ""
    if (isRelease && key.isBlank()) {
        throw GradleException("WEATHER_API_KEY не задан: добавьте его в local.properties")
    }
}