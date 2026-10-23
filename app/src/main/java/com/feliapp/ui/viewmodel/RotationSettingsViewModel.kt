package com.feliapp.ui.viewmodel

import androidx.lifecycle.ViewModel
import com.feliapp.data.repositories.RotationSettingsRepository
import com.feliapp.domain.model.product.RotationSettings
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

@HiltViewModel
class RotationSettingsViewModel @Inject constructor(
    private val rotationSettingsRepository: RotationSettingsRepository
) : ViewModel() {

    val settings: StateFlow<RotationSettings> = rotationSettingsRepository.settings

    fun saveSettings(newSettings: RotationSettings) {
        rotationSettingsRepository.saveSettings(newSettings)
    }

    fun resetToDefaults() {
        rotationSettingsRepository.resetToDefaults()
    }
}
