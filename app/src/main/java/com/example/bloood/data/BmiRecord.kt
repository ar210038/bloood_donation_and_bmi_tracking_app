package com.example.bloood.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "bmi_records")
data class BmiRecord(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val heightCm: Float,
    val weightKg: Float,
    val bmi: Float,
    val category: String,       // "Underweight" | "Normal" | "Overweight" | "Obese"
    val recordedAt: Long = System.currentTimeMillis()
)