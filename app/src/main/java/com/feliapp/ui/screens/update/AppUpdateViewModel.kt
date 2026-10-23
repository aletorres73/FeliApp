package com.feliapp.ui.screens.update

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.feliapp.data.remote.RemoteInitConfig
import com.feliapp.domain.entities.UpdateState
import com.feliapp.domain.usescases.InitConfigUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AppUpdateUiState(
    val updateState: UpdateState = UpdateState.OK,
    val releaseNotes: String = "",
    val releaseConfig: RemoteInitConfig = RemoteInitConfig(),
    val isDownloading: Boolean = false,
    val userDismissedOptional: Boolean = false,
    val errorMessage: String? = null
) {
    val shouldShowDialog: Boolean
        get() = when (updateState) {
            UpdateState.FORCE_UPDATE -> true
            UpdateState.OPTIONAL_UPDATE -> !userDismissedOptional
            UpdateState.OK -> false
        }
}

@HiltViewModel
class AppUpdateViewModel @Inject constructor(
    private val initConfigUseCase: InitConfigUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(AppUpdateUiState())
    val uiState: StateFlow<AppUpdateUiState> = _uiState.asStateFlow()

    init {
        checkAppUpdate()
    }

    fun checkAppUpdate() {
        viewModelScope.launch {
            try {
                val (state, releaseNotes, config) = initConfigUseCase.fetchAndEvaluate()
                Log.i(
                    "FeliAppUpdater",
                    "Checked update: state=$state, version=${config.versionName}"
                )
                _uiState.update { current ->
                    current.copy(
                        updateState = state,
                        releaseNotes = releaseNotes,
                        releaseConfig = config
                    )
                }
            } catch (e: Exception) {
                Log.e("FeliAppUpdater", "Error checking app update: ${e.message}", e)
            }
        }
    }

    fun startDownload(context: Context) {
        _uiState.update { it.copy(isDownloading = true, errorMessage = null) }

        viewModelScope.launch {
            val success = initConfigUseCase.downloadApk(context)
            if (!success) {
                _uiState.update {
                    it.copy(
                        isDownloading = false,
                        errorMessage = "No se pudo iniciar la descarga. Verifica tu conexión o configuración."
                    )
                }
            }
        }
    }

    fun dismissDialog() {
        if (_uiState.value.updateState == UpdateState.OPTIONAL_UPDATE) {
            _uiState.update { it.copy(userDismissedOptional = true) }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }
}
