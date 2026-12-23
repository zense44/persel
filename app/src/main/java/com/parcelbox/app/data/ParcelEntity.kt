package com.parcelbox.app.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * 추적 중인 택배 한 건.
 *
 * [deliveredAt] 은 "배송완료로 바뀐 시각(epoch millis)" 이고, 자동 삭제 정책은 이 시각의
 * Asia/Seoul 날짜 다음 날 00:00 이후에 삭제한다.
 */
@Entity(
    tableName = "parcels",
    indices = [Index(value = ["trackingNumber"], unique = true)],
)
data class ParcelEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val carrierId: String,
    val trackingNumber: String,
    val itemName: String = "",
    val status: String = ParcelStatus.REGISTERED.name,
    val lastEventText: String = "",
    val lastEventAt: Long = 0L,
    val deliveredAt: Long? = null,
    val customsNumber: String = "",
    val source: String = "manual",
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
)

val ParcelEntity.parcelStatus: ParcelStatus
    get() = ParcelStatus.fromName(status)

val ParcelEntity.isCompleted: Boolean
    get() = parcelStatus.isCompleted
