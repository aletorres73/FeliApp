package com.feliapp.data.repositories

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import com.feliapp.domain.model.product.RotationSettings
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RotationSettingsRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("feli_app_prefs", Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(getSettings())
    val settings: StateFlow<RotationSettings> = _settings.asStateFlow()

    fun getSettings(): RotationSettings {
        return RotationSettings(
            analysisWindowDays = prefs.getInt(KEY_ANALYSIS_WINDOW, 30),
            inactivityDays = prefs.getInt(KEY_INACTIVITY_DAYS, 20),
            highRotationThreshold = prefs.getFloat(KEY_HIGH_THRESHOLD, 0.4f),
            mediumRotationThreshold = prefs.getFloat(KEY_MEDIUM_THRESHOLD, 0.1f),
            targetDaysOfStock = prefs.getInt(KEY_TARGET_DAYS_OF_STOCK, 14),
            highDailyProfitThreshold = prefs.getFloat(KEY_HIGH_DAILY_PROFIT, 5000f),
            mediumDailyProfitThreshold = prefs.getFloat(KEY_MEDIUM_DAILY_PROFIT, 1500f),
            lowStock = prefs.getInt(KEY_LOW_STOCK, 3),
            lowWeight = prefs.getFloat(KEY_LOW_WEIGHT, 0.3f)
        )
    }

    fun getDashboardRangePreference(): String {
        return prefs.getString(KEY_DASHBOARD_RANGE, "TODAY") ?: "TODAY"
    }

    fun saveDashboardRangePreference(range: String) {
        prefs.edit {
            putString(KEY_DASHBOARD_RANGE, range)
        }
    }

    fun saveSettings(settings: RotationSettings) {
        prefs.edit {
            putInt(KEY_ANALYSIS_WINDOW, settings.analysisWindowDays)
            putInt(KEY_INACTIVITY_DAYS, settings.inactivityDays)
            putFloat(KEY_HIGH_THRESHOLD, settings.highRotationThreshold)
            putFloat(KEY_MEDIUM_THRESHOLD, settings.mediumRotationThreshold)
            putInt(KEY_TARGET_DAYS_OF_STOCK, settings.targetDaysOfStock)
            putFloat(KEY_HIGH_DAILY_PROFIT, settings.highDailyProfitThreshold)
            putFloat(KEY_MEDIUM_DAILY_PROFIT, settings.mediumDailyProfitThreshold)
            putInt(KEY_LOW_STOCK, settings.lowStock)
            putFloat(KEY_LOW_WEIGHT, settings.lowWeight)
        }
        _settings.value = settings
    }

    fun resetToDefaults() {
        saveSettings(RotationSettings())
    }

    companion object {
        private const val KEY_ANALYSIS_WINDOW = "rotation_analysis_window_days"
        private const val KEY_INACTIVITY_DAYS = "rotation_inactivity_days"
        private const val KEY_HIGH_THRESHOLD = "rotation_high_threshold"
        private const val KEY_MEDIUM_THRESHOLD = "rotation_medium_threshold"
        private const val KEY_TARGET_DAYS_OF_STOCK = "rotation_target_days_of_stock"
        private const val KEY_HIGH_DAILY_PROFIT = "rotation_high_daily_profit"
        private const val KEY_MEDIUM_DAILY_PROFIT = "rotation_medium_daily_profit"
        private const val KEY_LOW_STOCK = "stock_low_stock"
        private const val KEY_LOW_WEIGHT = "stock_low_weight"
        private const val KEY_DASHBOARD_RANGE = "dashboard_range_preference"
    }
}
