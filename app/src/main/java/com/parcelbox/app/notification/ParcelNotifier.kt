package com.parcelbox.app.notification

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.parcelbox.app.R
import com.parcelbox.app.core.CarrierCatalog
import com.parcelbox.app.data.ParsedParcel

/** 문자·알림으로 택배가 자동 등록될 때 로컬 알림을 띄운다. (POST_NOTIFICATIONS 필요) */
class ParcelNotifier(private val context: Context) {

    private val appContext: Context = context.applicationContext

    fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "택배 등록 알림",
                    NotificationManager.IMPORTANCE_DEFAULT,
                ).apply {
                    description = "문자·알림에서 택배가 자동 등록될 때 알려줘요."
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun notifyRegistered(parsed: ParsedParcel, isNew: Boolean) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(appContext, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        ensureChannel()
        val carrier = CarrierCatalog.byId(parsed.carrierId)
        val title = if (isNew) "새 택배가 등록됐어요" else "배송 상태가 업데이트됐어요"
        val detail = listOfNotNull(
            parsed.itemName.takeIf { it.isNotBlank() },
            parsed.status.label,
        ).joinToString(" · ")
        val text = "${carrier.name} ${parsed.trackingNumber}" + if (detail.isNotBlank()) " · $detail" else ""
        val notification = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_parcel)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        runCatching {
            NotificationManagerCompat.from(appContext).notify(parsed.trackingNumber.hashCode(), notification)
        }
    }

    companion object {
        const val CHANNEL_ID = "parcel_box_registered"
    }
}
