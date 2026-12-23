package com.parcelbox.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ParcelDao {

    @Query("SELECT * FROM parcels ORDER BY updatedAt DESC, id DESC")
    fun observeAll(): Flow<List<ParcelEntity>>

    @Query("SELECT * FROM parcels WHERE trackingNumber = :trackingNumber LIMIT 1")
    suspend fun findByTrackingNumber(trackingNumber: String): ParcelEntity?

    @Query("SELECT * FROM parcels WHERE id = :id LIMIT 1")
    suspend fun findById(id: Long): ParcelEntity?

    @Query("SELECT * FROM parcels WHERE status = :status ORDER BY deliveredAt ASC, id ASC")
    suspend fun listByStatus(status: String): List<ParcelEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(entity: ParcelEntity): Long

    @Update
    suspend fun update(entity: ParcelEntity)

    @Query("DELETE FROM parcels WHERE id = :id")
    suspend fun deleteById(id: Long): Int

    @Query("DELETE FROM parcels WHERE status = :status")
    suspend fun deleteByStatus(status: String): Int

    @Query("DELETE FROM parcels WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<Long>): Int
}
