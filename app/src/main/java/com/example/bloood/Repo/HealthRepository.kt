package com.example.bloood.Repo

import com.example.bloood.dao.BmiDao
import com.example.bloood.data.BmiRecord
import com.example.bloood.data.HealthTip
import com.example.bloood.dao.HealthTipDao
import com.example.bloood.data.BmiCalculator
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HealthRepository @Inject constructor(
    private val bmiDao: BmiDao,
    private val healthTipDao: HealthTipDao
) {


    suspend fun saveBmiRecord(heightCm: Float, weightKg: Float) {
        val result = BmiCalculator.calculate(heightCm, weightKg)
        bmiDao.insertRecord(
            BmiRecord(
                heightCm = heightCm,
                weightKg = weightKg,
                bmi = result.bmi,
                category = result.category.label
            )
        )
    }

    fun getRecentBmiRecords(): Flow<List<BmiRecord>> =
        bmiDao.getRecentRecords()

    suspend fun getLatestBmiRecord(): BmiRecord? =
        bmiDao.getLatestRecord()


    fun getAllHealthTips(): Flow<List<HealthTip>> =
        healthTipDao.getAllTips()

    fun getTipsByCategory(category: String): Flow<List<HealthTip>> =
        healthTipDao.getTipsByCategory(category)
}