package com.parcelbox.app.permissions

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class PermissionStatus(val label: String) {
    GRANTED("허용됨"),
    MISSING("허용 필요"),
    NOT_APPLICABLE("해당 없음"),
    PERMANENTLY_DENIED("설정에서 허용"),
}

enum class PermissionKind {
    RUNTIME,
    NOTIFICATION_LISTENER,
}

data class PermissionEntry(
    val id: String,
    val title: String,
    val description: String,
    val status: PermissionStatus,
    val kind: PermissionKind,
    val permissions: List<String> = emptyList(),
)

data class PermissionsUiState(
    val entries: List<PermissionEntry> = emptyList(),
    val runtimePermissionsToRequest: List<String> = emptyList(),
    val missingCount: Int = 0,
    val allGranted: Boolean = true,
) {
    val hasMissing: Boolean get() = missingCount > 0
}

/**
 * 앱 내 권한 관리자.
 * 문자 수신(RECEIVE_SMS) · 문자 읽기(READ_SMS) · 알림(POST_NOTIFICATIONS) · 알림 접근(선택, NotificationListenerService).
 * 두 번 거부해 '설정에서 허용' 상태가 된 권한은 앱 설정 딥링크로 안내한다.
 */
class PermissionsManager(context: Context) {
    private val appContext: Context = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(buildState())
    val state: StateFlow<PermissionsUiState> = _state.asStateFlow()

    fun refresh() {
        _state.value = buildState()
    }

    fun isGranted(permission: String): Boolean =
        ContextCompat.checkSelfPermission(appContext, permission) == PackageManager.PERMISSION_GRANTED

    fun isNotificationListenerEnabled(): Boolean = runCatching {
        NotificationManagerCompat.getEnabledListenerPackages(appContext).contains(appContext.packageName)
    }.getOrDefault(false)

    fun onPermissionResults(
        results: Map<String, Boolean>,
        shouldShowRationale: Map<String, Boolean>,
    ) {
        val editor = prefs.edit()
        results.forEach { (permission, granted) ->
            if (granted) {
                editor.putBoolean(permanentKey(permission), false)
            } else if (shouldShowRationale[permission] == false) {
                editor.putBoolean(permanentKey(permission), true)
            }
        }
        editor.apply()
        refresh()
    }

    private fun runtimePermissionsFor(id: String): List<String> = when (id) {
        ID_RECEIVE_SMS -> listOf(Manifest.permission.RECEIVE_SMS)
        ID_READ_SMS -> listOf(Manifest.permission.READ_SMS)
        ID_NOTIFICATIONS -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            listOf(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            emptyList()
        }
        else -> emptyList()
    }

    private fun buildState(): PermissionsUiState {
        val entries = mutableListOf<PermissionEntry>()
        val requestable = mutableListOf<String>()
        var missingRequired = 0

        fun addRuntimeEntry(id: String, title: String, description: String) {
            val permissions = runtimePermissionsFor(id)
            val status: PermissionStatus = when {
                permissions.isEmpty() -> PermissionStatus.NOT_APPLICABLE
                permissions.all { isGranted(it) } -> PermissionStatus.GRANTED
                else -> {
                    val missing = permissions.filter { !isGranted(it) }
                    missingRequired += 1
                    val permanent = missing.any { prefs.getBoolean(permanentKey(it), false) }
                    if (permanent) {
                        PermissionStatus.PERMANENTLY_DENIED
                    } else {
                        requestable += missing
                        PermissionStatus.MISSING
                    }
                }
            }
            entries += PermissionEntry(
                id = id,
                title = title,
                description = description,
                status = status,
                kind = PermissionKind.RUNTIME,
                permissions = permissions,
            )
        }

        addRuntimeEntry(
            id = ID_RECEIVE_SMS,
            title = "문자 수신",
            description = "택배 문자가 오면 택배사·운송장번호·상태를 읽어 자동으로 등록해요 (RECEIVE_SMS)",
        )
        addRuntimeEntry(
            id = ID_READ_SMS,
            title = "문자 읽기",
            description = "최근 30일 문자에서 택배 문자만 골라 한 번에 찾아요 (READ_SMS)",
        )
        addRuntimeEntry(
            id = ID_NOTIFICATIONS,
            title = "알림",
            description = "새 택배가 자동 등록되면 알려 줘요 (Android 13+ POST_NOTIFICATIONS)",
        )

        val listenerEnabled = isNotificationListenerEnabled()
        entries += PermissionEntry(
            id = ID_NOTIFICATION_ACCESS,
            title = "알림 접근 (선택)",
            description = "카카오톡 알림톡으로 오는 택배 알림도 자동으로 인식해요. 직접 켜지 않아도 문자 자동 등록은 그대로 동작해요.",
            status = if (listenerEnabled) PermissionStatus.GRANTED else PermissionStatus.MISSING,
            kind = PermissionKind.NOTIFICATION_LISTENER,
        )

        return PermissionsUiState(
            entries = entries,
            runtimePermissionsToRequest = requestable.distinct(),
            missingCount = missingRequired,
            allGranted = missingRequired == 0,
        )
    }

    private fun permanentKey(permission: String): String = "permanent_denied_$permission"

    companion object {
        private const val PREFS_NAME = "parcel_box_permissions"

        const val ID_RECEIVE_SMS = "receive_sms"
        const val ID_READ_SMS = "read_sms"
        const val ID_NOTIFICATIONS = "notifications"
        const val ID_NOTIFICATION_ACCESS = "notification_access"
    }
}
