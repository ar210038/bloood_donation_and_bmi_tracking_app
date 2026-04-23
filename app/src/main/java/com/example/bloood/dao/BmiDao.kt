package com.example.bloood.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.bloood.data.BmiRecord
import kotlinx.coroutines.flow.Flow

@Dao
interface BmiDao {

    @Insert(onConflict = OnConflictStrategy.Companion.REPLACE)
    suspend fun insertRecord(record: BmiRecord)

    /** Most recent 10 records for the history screen */
    @Query("SELECT * FROM bmi_records ORDER BY recordedAt DESC LIMIT 10")
    fun getRecentRecords(): Flow<List<BmiRecord>>

    /** Latest single record for the dashboard summary */
    @Query("SELECT * FROM bmi_records ORDER BY recordedAt DESC LIMIT 1")
    suspend fun getLatestRecord(): BmiRecord?

    @Query("DELETE FROM bmi_records")
    suspend fun clearAll()
}