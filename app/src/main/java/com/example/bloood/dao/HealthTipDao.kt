package com.example.bloood.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.bloood.data.HealthTip
import kotlinx.coroutines.flow.Flow

@Dao
interface HealthTipDao {

    @Insert(onConflict = OnConflictStrategy.Companion.IGNORE)  // IGNORE = don't re-seed on relaunch
    suspend fun insertAll(tips: List<HealthTip>)

    @Query("SELECT * FROM health_tips ORDER BY category, id")
    fun getAllTips(): Flow<List<HealthTip>>

    @Query("SELECT * FROM health_tips WHERE category = :category ORDER BY id")
    fun getTipsByCategory(category: String): Flow<List<HealthTip>>

    @Query("SELECT COUNT(*) FROM health_tips")
    suspend fun getCount(): Int
}