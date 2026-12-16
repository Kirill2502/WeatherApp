package com.example.weatherapp.domain.useCases

import com.example.weatherapp.domain.widget.WidgetUpdateTrigger
import javax.inject.Inject

class TriggerWidgetUpdateUseCase @Inject constructor(
    private val trigger: WidgetUpdateTrigger
) {
    operator fun invoke(city: String){
        trigger.triggerUpdate(city)
    }
}