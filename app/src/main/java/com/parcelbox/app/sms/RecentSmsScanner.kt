package com.parcelbox.app.sms

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.Telephony
import androidx.core.content.ContextCompat
import com.parcelbox.app.data.ScannedSms

/** READ_SMS 로 최근 N일 받은 문자를 읽어 온다. 파싱·병합은 ParcelRepository 가 한다. */
class RecentSmsScanner(private val context: Context) {

    private val appContext: Context = context.applicationContext

    fun hasReadSmsPermission(): Boolean =
        ContextCompat.checkSelfPermission(appContext, Manifest.permission.READ_SMS) ==
            PackageManager.PERMISSION_GRANTED

    fun scanRecent(days: Int = 30, now: Long = System.currentTimeMillis()): List<ScannedSms> {
        if (!hasReadSmsPermission()) return emptyList()
        val since = now - days.toLong() * 24L * 60L * 60L * 1000L
        val projection = arrayOf(
            Telephony.Sms.ADDRESS,
            Telephony.Sms.BODY,
            Telephony.Sms.DATE,
        )
        val selection = "${Telephony.Sms.DATE} >= ?"
        val sortOrder = "${Telephony.Sms.DATE} DESC"

        val cursor = runCatching {
            appContext.contentResolver.query(
                Telephony.Sms.Inbox.CONTENT_URI,
                projection,
                selection,
                arrayOf(since.toString()),
                sortOrder,
            )
        }.getOrNull() ?: return emptyList()

        val results = mutableListOf<ScannedSms>()
        cursor.use { c ->
            val addressIndex = c.getColumnIndex(Telephony.Sms.ADDRESS)
            val bodyIndex = c.getColumnIndex(Telephony.Sms.BODY)
            val dateIndex = c.getColumnIndex(Telephony.Sms.DATE)
            var scanned = 0
            while (c.moveToNext() && scanned < MAX_MESSAGES) {
                val body = if (bodyIndex >= 0) c.getString(bodyIndex).orEmpty() else ""
                if (body.isBlank()) continue
                scanned++
                results += ScannedSms(
                    body = body,
                    dateMillis = if (dateIndex >= 0) c.getLong(dateIndex) else now,
                    address = if (addressIndex >= 0) c.getString(addressIndex).orEmpty() else "",
                )
            }
        }
        return results
    }

    companion object {
        private const val MAX_MESSAGES = 4000
    }
}
