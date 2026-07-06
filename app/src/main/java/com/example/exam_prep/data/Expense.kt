package com.example.exam_prep.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "expenses")
data class Expense(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val description: String = "",
    val amount: Double,
    val category: String,
    val recurrenceValue: Int = 1,
    val recurrenceUnit: String = "Month",
    val nextDueDate: Long,
    val color: Int = 0xFF4CAF50.toInt(), // Default Green
    val reminderEnabled: Boolean = true,
    val reminderDaysBefore: Int = 0
)
