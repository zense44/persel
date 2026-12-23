package com.parcelbox.app.sms

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.parcelbox.app.ParcelBoxApp
import com.parcelbox.app.core.ParcelSmsParser
import com.parcelbox.app.data.ParcelRepository
import com.parcelbox.app.data.UpsertOutcome
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * 선택 연동: 사용자가 '알림 접근'을 켰을 때만 동작한다.
 * 카카오톡 알림톡으로 오는 택배 알림(제목=발신처, 본문=문자 내용)을 택배 문자와 같은 파서로 읽어 자동 등록한다.
 */
class ParcelNotificationListener : NotificationListenerService() {

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val posted = sbn ?: return
        if (posted.packageName !in ALLOWED_PACKAGES) return
        if (posted.packageName == packageName) return

        val app = applicationContext as? ParcelBoxApp ?: return
        val container = app.container
        if (!container.settingsRepository.current().smsAutoRegister) return

        val notification = posted.notification ?: return
        val extras = notification.extras ?: return
        val pieces = mutableListOf<String>()
        extras.getCharSequence(Notification.EXTRA_TITLE)?.let { pieces += it.toString() }
        extras.getCharSequence(Notification.EXTRA_TEXT)?.let { pieces += it.toString() }
        extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.let { pieces += it.toString() }
        extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)?.forEach { pieces += it.toString() }
        val combined = pieces.filter { it.isNotBlank() }.joinToString("\n")
        if (combined.isBlank()) return

        val parsed = ParcelSmsParser.parse(combined) ?: return
        val eventTime = if (posted.postTime > 0L) posted.postTime else System.currentTimeMillis()

        CoroutineScope(Dispatchers.IO).launch {
            val now = System.currentTimeMillis()
            val outcome = container.repository.upsertParsed(
                parsed = parsed,
                source = ParcelRepository.SOURCE_NOTIFICATION,
                eventTime = eventTime,
                now = now,
            )
            if (outcome != UpsertOutcome.UNCHANGED) {
                container.notifier.notifyRegistered(parsed, isNew = outcome == UpsertOutcome.ADDED)
            }
        }
    }

    companion object {
        /** 카카오톡 알림톡. 필요하면 여기에 쿠팡 앱 패키지 등을 추가할 수 있다. */
        private val ALLOWED_PACKAGES = setOf("com.kakao.talk")
    }
}
