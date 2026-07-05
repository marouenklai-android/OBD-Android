package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface OBDDao {
    // Diagnostic Logs
    @Query("SELECT * FROM diagnostic_logs ORDER BY timestamp DESC")
    fun getAllLogs(): Flow<List<DiagnosticLog>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: DiagnosticLog)

    @Query("DELETE FROM diagnostic_logs")
    suspend fun clearAllLogs()

    // Fault Codes
    @Query("SELECT * FROM fault_codes")
    fun getAllFaults(): Flow<List<FaultCode>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFaults(faults: List<FaultCode>)

    @Update
    suspend fun updateFault(fault: FaultCode)

    @Query("UPDATE fault_codes SET isCleared = 1")
    suspend fun clearAllFaults()
    
    @Query("DELETE FROM fault_codes")
    suspend fun deleteAllFaults()
}
