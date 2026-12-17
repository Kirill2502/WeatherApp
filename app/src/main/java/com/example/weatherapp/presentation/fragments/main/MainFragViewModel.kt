package com.example.weatherapp.presentation.fragments.main

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.weatherapp.R
import com.example.weatherapp.domain.error.AppError
import com.example.weatherapp.domain.location.LocationResult
import com.example.weatherapp.domain.location.LocationTracker
import com.example.weatherapp.domain.preferences.CityPreferences
import com.example.weatherapp.domain.useCases.GetCurrentWeatherUseCase
import com.example.weatherapp.domain.useCases.GetForecastWeatherUseCase
import com.example.weatherapp.domain.useCases.RefreshWeatherUseCase
import com.example.weatherapp.domain.useCases.TriggerWidgetUpdateUseCase
import com.example.weatherapp.presentation.holders.CityHolder
import com.example.weatherapp.presentation.holders.SelectedDayHolder
import com.example.weatherapp.presentation.mappers.toCardUi
import com.example.weatherapp.presentation.models.CurrentCardUi
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException

@HiltViewModel
class MainFragViewModel @Inject constructor(
    private val getCurrentWeatherUseCase: GetCurrentWeatherUseCase,
    private val getForecastWeatherUseCase: GetForecastWeatherUseCase,// <--- НУЖЕН, ЧТОБЫ ИСКАТЬ ДЕНЬ ПО ДАТЕ
    private val refreshWeatherUseCase: RefreshWeatherUseCase,
    private val selectedDayHolder: SelectedDayHolder,
    private val cityHolder: CityHolder,
    private val locationTracker: LocationTracker,
    private val cityPreferences: CityPreferences,
    private val triggerWidgetUpdateUseCase: TriggerWidgetUpdateUseCase


) : ViewModel() {
    private val _uiState = MutableStateFlow(MainUiState())
    val uiState = _uiState.asStateFlow()

    // Channel доставит каждый эффект ровно один раз.
// Если хранить ошибку в состоянии, после поворота экрана Toast показался бы снова.
    private val _effects = Channel<MainFragmentUiEffect>(Channel.BUFFERED)
    val effects = _effects.receiveAsFlow()

    // Поток, который будет хранить текущий город и триггерить обновления
    private val currentCityFlow = MutableStateFlow<String?>(null)
    private var currentCity: String? = null

    //Это защита от повторного запроса GPS при повороте экрана.
    private var initialLoadRequested = false
    private var loadJob: Job? = null

    init {
        observeWeather()
    }


    fun onEvent(event: MainFragmentUiEvent) {
        when (event) {
            is MainFragmentUiEvent.ScreenOpened -> {
                // Геолокацию запрашиваем только один раз — при первом открытии экрана
                if (!initialLoadRequested) {
                    initialLoadRequested = true
                    viewModelScope.launch {
                        val saved = cityPreferences.selectedCity.firstOrNull()
                        if (!saved.isNullOrBlank()) {
                            currentCity = saved
                            cityHolder.set(saved)
                            currentCityFlow.value = saved
                        }
                        loadWeatherByLocation(askToEnableLocation = true)
                    }
                }
            }

            is MainFragmentUiEvent.LoadWeather -> {
                loadWeather(event.city)
            }

            is MainFragmentUiEvent.RefreshWeather -> {
                // Город ещё не выбран (например, не было разрешения) — пробуем геолокацию
                currentCity?.let { refresh(it) }
                    ?: loadWeatherByLocation(askToEnableLocation = true)
            }
            //Это событие прилетает, когда пользователь нажал на кнопку синхронизации,
            // или вернулся из настроек, или только что выдал разрешение.
            is MainFragmentUiEvent.LoadWeatherByLocation -> {
                loadWeatherByLocation(event.askToEnableLocation)
            }


        }
    }

    private fun loadWeatherByLocation(askToEnableLocation: Boolean) {
        viewModelScope.launch {
            when (val result = locationTracker.getCurrentLocation()) {
                is LocationResult.Success -> loadWeather(result.coordinates.toQuery())

                LocationResult.PermissionDenied ->
                    _effects.send(MainFragmentUiEffect.RequestLocationPermission)

                LocationResult.LocationDisabled ->
                    if (askToEnableLocation) {
                        _effects.send(MainFragmentUiEffect.ShowLocationDisabledDialog)
                    }

                LocationResult.Error ->
                    _effects.send(
                        MainFragmentUiEffect.ShowError(
                            R.string.error_location
                        )
                    )
            }

        }
    }

    @OptIn(ExperimentalCoroutinesApi::class) // Нужно для flatMapLatest
    private fun observeWeather() {
        viewModelScope.launch {
            currentCityFlow
                .filterNotNull() // Ждем, пока появится первый город
                .flatMapLatest { city -> // flatMapLatest убивает старую подписку при смене города!
                    combine(
                        getCurrentWeatherUseCase(city),
                        getForecastWeatherUseCase(city),
                        selectedDayHolder.selectedDay
                    ) { current, forecast, selectedDate ->
                        // Логика сборки карточки
                        val selectedDay = forecast.firstOrNull { it.date == selectedDate }
                        when {
                            selectedDay != null -> selectedDay.toCardUi(current?.cityName.orEmpty())
                            current != null -> current.toCardUi()
                            else -> CurrentCardUi()
                        }
                    }
                }
                .collect { card ->
                    // Обновляем состояние. Данные приходят ТОЛЬКО от последнего города.
                    _uiState.update {
                        it.copy(
                            currentCard = card,
                            city = currentCityFlow.value ?: ""
                        )
                    }
                }
        }
    }


    private fun refresh(city: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshing = true) }
            try {
                val result = refreshWeatherUseCase(city)
                result.onFailure { e ->
                    _effects.send(MainFragmentUiEffect.ShowError(e.toUserMessage()))
                }
            } finally {
                // Запускаем Воркер только после того, как Room обновлён
                triggerWidgetUpdateUseCase(city)
                _uiState.update { it.copy(isRefreshing = false) }
            }


        }
    }

    @StringRes
    private fun Throwable.toUserMessage(): Int = when (this) {
        is AppError.NetworkError -> R.string.error_network
        is AppError.ParseError -> R.string.error_parsing
        is AppError.ServerError -> if (code == 400) R.string.error_city_not_found
        else R.string.error_server

        is AppError.DataBaseError -> R.string.error_database
        is AppError.UnknownError -> R.string.error_unknown
        else -> R.string.error_else
    }


    // общая логика — и для города, и для координат
    private fun loadWeather(city: String) {
        val city = city.trim()
        if (city.isBlank()) {
            return
        }

        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.update { it.copy(isRefreshing = true) }
            try {
                val result = try {
                    refreshWeatherUseCase(city)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Result.failure(AppError.UnknownError())
                }

                if (result.isSuccess) {
                    currentCity = city
                    cityHolder.set(city)
                    selectedDayHolder.clear()
                    currentCityFlow.value = city
                    cityPreferences.saveCity(city)   // до триггера: виджет читает город из DataStore
                    triggerWidgetUpdateUseCase(city)
                } else {
                    val error = result.exceptionOrNull() ?: AppError.UnknownError()
                    _effects.send(MainFragmentUiEffect.ShowError(error.toUserMessage()))
                }
            } finally {
                _uiState.update { it.copy(isRefreshing = false) }
            }
        }
    }
}