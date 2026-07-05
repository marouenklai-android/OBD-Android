package com.example.data

import kotlinx.coroutines.flow.Flow

class OBDRepository(private val obdDao: OBDDao) {
    val allLogs: Flow<List<DiagnosticLog>> = obdDao.getAllLogs()
    val allFaults: Flow<List<FaultCode>> = obdDao.getAllFaults()

    suspend fun insertLog(log: DiagnosticLog) {
        obdDao.insertLog(log)
    }

    suspend fun clearLogs() {
        obdDao.clearAllLogs()
    }

    suspend fun insertFaults(faults: List<FaultCode>) {
        obdDao.insertFaults(faults)
    }

    suspend fun updateFault(fault: FaultCode) {
        obdDao.updateFault(fault)
    }

    suspend fun clearAllFaults() {
        obdDao.clearAllFaults()
    }
    
    suspend fun resetFaultsDatabase() {
        obdDao.deleteAllFaults()
    }
}
