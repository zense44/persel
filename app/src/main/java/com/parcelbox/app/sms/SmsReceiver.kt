package com.parcelbox.app.sms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import com.parcelbox.app.ParcelBoxApp
import com.parcelbox.app.core.ParcelSmsParser
import com.parcelbox.app.data.ParcelRepository
import com.parcelbox.app.data.UpsertOutcome
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * SMS_RECEIVED 브로드캐스트 수신 → 택배 문자면 자동 등록.
 * 멀티파트 문자는 발신번호별로 합쳐서 한 통으로 파싱한다.
 */
class SmsReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
        val app = context.applicationContext as? ParcelBoxApp ?: return
        val container = app.container
        if (!container.settingsRepository.current().smsAutoRegister) return

        val messages = runCatching { Telephony.Sms.Intents.getMessagesFromIntent(intent) }.getOrNull() ?: return
        if (messages.isEmpty()) return

        val bodiesBySender = linkedMapOf<String, StringBuilder>()
        var latestTimestamp = 0L
        for (message in messages) {
            val sender = message.originatingAddress ?: ""
            bodiesBySender.getOrPut(sender) { StringBuilder() }.append(message.messageBody ?: "")
            if (message.timestampMillis > latestTimestamp) latestTimestamp = message.timestampMillis
        }

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val now = System.currentTimeMillis()
                val eventTime = if (latestTimestamp > 0L) latestTimestamp else now
                for ((_, bodyBuilder) in bodiesBySender) {
                    val parsed = ParcelSmsParser.parse(bodyBuilder.toString()) ?: continue
                    val outcome = container.repository.upsertParsed(
                        parsed = parsed,
                        source = ParcelRepository.SOURCE_SMS,
                        eventTime = eventTime,
                        now = now,
                    )
                    if (outcome != UpsertOutcome.UNCHANGED) {
                        container.notifier.notifyRegistered(parsed, isNew = outcome == UpsertOutcome.ADDED)
                    }
                }
            } catch (e: Exception) {
                android.util.Log.w("ParcelBoxSms", "택배 문자 처리 실패", e)
            } finally {
                runCatching { pendingResult.finish() }
            }
        }
    }
}
