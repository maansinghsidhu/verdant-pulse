package io.appfactory.verdantpulse.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import io.appfactory.verdantpulse.AppContainer

class VerdantViewModelFactory(private val container: AppContainer) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = when {
        modelClass.isAssignableFrom(ConservatoryViewModel::class.java) -> ConservatoryViewModel(container) as T
        modelClass.isAssignableFrom(LuxMeterViewModel::class.java) -> LuxMeterViewModel(container) as T
        modelClass.isAssignableFrom(ProStudioViewModel::class.java) -> ProStudioViewModel(container) as T
        modelClass.isAssignableFrom(SettingsViewModel::class.java) -> SettingsViewModel(container) as T
        else -> error("Unknown ViewModel class: ${modelClass.name}")
    }
}
