package com.parcelbox.app.data

import android.content.Context
import android.content.SharedPreferences
import com.parcelbox.app.util.Secrets
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** 앱 설정값. 기본값: 문자 자동 등록 ON · 배송 완료 다음 날 자동 삭제 ON · API 키 없음. */
data class AppSettings(
    val smsAutoRegister: Boolean = true,
    val autoCleanupEnabled: Boolean = true,
    val sweetTrackerKey: String = "",
) {
    val hasSweetTrackerKey: Boolean get() = Secrets.isConfigured(sweetTrackerKey)
    val maskedSweetTrackerKey: String get() = Secrets.mask(sweetTrackerKey)
}

class SettingsRepository(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    fun current(): AppSettings = _settings.value

    private fun load(): AppSettings = AppSettings(
        smsAutoRegister = prefs.getBoolean(KEY_SMS_AUTO, true),
        autoCleanupEnabled = prefs.getBoolean(KEY_AUTO_CLEANUP, true),
        sweetTrackerKey = prefs.getString(KEY_SWEETTRACKER, "").orEmpty(),
    )

    fun setSmsAutoRegister(enabled: Boolean) {
        persist(_settings.value.copy(smsAutoRegister = enabled))
    }

    fun setAutoCleanupEnabled(enabled: Boolean) {
        persist(_settings.value.copy(autoCleanupEnabled = enabled))
    }

    fun setSweetTrackerKey(key: String) {
        persist(_settings.value.copy(sweetTrackerKey = key.trim()))
    }

    private fun persist(next: AppSettings) {
        _settings.value = next
        prefs.edit()
            .putBoolean(KEY_SMS_AUTO, next.smsAutoRegister)
            .putBoolean(KEY_AUTO_CLEANUP, next.autoCleanupEnabled)
            .putString(KEY_SWEETTRACKER, next.sweetTrackerKey)
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "parcel_box_settings"
        private const val KEY_SMS_AUTO = "sms_auto_register"
        private const val KEY_AUTO_CLEANUP = "auto_cleanup_enabled"
        private const val KEY_SWEETTRACKER = "sweettracker_api_key"
    }
}
