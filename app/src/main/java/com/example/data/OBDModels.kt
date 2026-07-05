package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "diagnostic_logs")
data class DiagnosticLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val timestamp: Long = System.currentTimeMillis(),
    val logType: String, // "SCAN", "CONNECT", "FAULT_CLEAR"
    val message: String,
    val status: String // "SUCCESS", "WARNING", "INFO", "ERROR"
)

@Entity(tableName = "fault_codes")
data class FaultCode(
    @PrimaryKey val code: String,
    val description: String,
    val system: String, // "Engine", "Transmission", "Exhaust", "Tires"
    val severity: String, // "HIGH", "MEDIUM", "LOW"
    val isCleared: Boolean = false
)
