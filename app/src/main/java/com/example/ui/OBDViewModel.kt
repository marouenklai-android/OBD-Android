package com.example.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DiagnosticLog
import com.example.data.FaultCode
import com.example.data.OBDDatabase
import com.example.data.OBDRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.random.Random

enum class Tab {
    DASH, CONNECT, LOGS, FAULTS, PROFILE
}

enum class ConnectionStatus {
    DISCONNECTED, CONNECTING, CONNECTED
}

data class TelemetryState(
    val speedKmh: Int = 104,
    val rpm: Int = 3450,
    val loadPercent: Int = 42,
    val gear: String = "D4",
    val engineTempC: Int = 92,
    val fuelLevelPercent: Int = 68,
    val boostPressurePsi: Float = 14.5f,
    val boostHistory: List<Float> = listOf(5f, 7f, 6f, 8f, 10f, 9f, 11f, 13f, 11f, 10f, 9f, 8f)
)

data class ScanState(
    val isScanning: Boolean = false,
    val progress: Float = 0f,
    val currentSystem: String = "",
    val resultsMessage: String = ""
)

class OBDViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: OBDRepository
    
    // UI Navigation Tab
    var currentTab by mutableStateOf(Tab.DASH)
        private set

    // Live Telemetry
    private val _telemetryState = MutableStateFlow(TelemetryState())
    val telemetryState: StateFlow<TelemetryState> = _telemetryState.asStateFlow()

    // Scan State
    private val _scanState = MutableStateFlow(ScanState())
    val scanState: StateFlow<ScanState> = _scanState.asStateFlow()

    // Connection State
    private val _connectionStatus = MutableStateFlow(ConnectionStatus.CONNECTED) // Starts connected to match image
    val connectionStatus: StateFlow<ConnectionStatus> = _connectionStatus.asStateFlow()

    // Connected device details
    var connectedDeviceName by mutableStateOf("OBDII Bluetooth Adapter")
        private set
    var connectedVehicleName by mutableStateOf("Model S Performance")
        private set

    // Bluetooth discovery simulations
    val mockBluetoothDevices = listOf(
        "OBDII Bluetooth Adapter" to "00:11:22:33:44:55",
        "V-LINK Engine OBD" to "AA:BB:CC:DD:EE:FF",
        "CarLink Scanner" to "12:34:56:78:90:AB",
        "Tesla Custom Diagnostic" to "DE:AD:BE:EF:00:11"
    )

    // Simulation toggle (Active by default to show live gauges immediately)
    var isSimulationActive by mutableStateOf(true)
        private set

    // Flows from Room
    val diagnosticLogs: StateFlow<List<DiagnosticLog>>
    val faultCodes: StateFlow<List<FaultCode>>

    private var simulationJob: Job? = null
    private var scanJob: Job? = null

    init {
        val database = OBDDatabase.getDatabase(application)
        repository = OBDRepository(database.obdDao())

        diagnosticLogs = repository.allLogs.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        faultCodes = repository.allFaults.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        // Seed default database if empty
        viewModelScope.launch {
            val existing = repository.allFaults.first()
            if (existing.isEmpty()) {
                seedInitialDatabase()
            }
        }

        // Start live simulation
        startSimulation()
    }

    private suspend fun seedInitialDatabase() {
        val defaultFaults = listOf(
            FaultCode("P0300", "Random/Multiple Cylinder Misfire Detected", "Engine", "HIGH"),
            FaultCode("P0420", "Catalyst System Efficiency Below Threshold", "Exhaust", "MEDIUM"),
            FaultCode("C0073", "Tire Pressure Sensor Low - Rear Left", "Tires", "LOW")
        )
        repository.insertFaults(defaultFaults)
        
        repository.insertLog(
            DiagnosticLog(
                logType = "CONNECT",
                message = "Connected to Model S Performance via Bluetooth OBDII",
                status = "SUCCESS"
            )
        )
        repository.insertLog(
            DiagnosticLog(
                logType = "INFO",
                message = "Initial system audit loaded. 3 pending fault codes discovered.",
                status = "WARNING"
            )
        )
    }

    fun setTab(tab: Tab) {
        currentTab = tab
    }

    fun toggleSimulation(active: Boolean) {
        isSimulationActive = active
        if (active) {
            startSimulation()
        } else {
            simulationJob?.cancel()
        }
    }

    private fun startSimulation() {
        simulationJob?.cancel()
        simulationJob = viewModelScope.launch {
            var tick = 0
            var currentSpeed = 104
            var currentRpm = 3450
            var currentLoad = 42
            var currentTemp = 92
            var currentFuel = 68
            var currentBoost = 14.5f
            val history = _telemetryState.value.boostHistory.toMutableList()

            while (true) {
                delay(1000)
                if (_connectionStatus.value == ConnectionStatus.CONNECTED) {
                    tick++
                    
                    // Realistic fluctuations
                    // Gear Shifting Logic
                    val gear = when {
                        currentSpeed < 20 -> "D1"
                        currentSpeed < 45 -> "D2"
                        currentSpeed < 75 -> "D3"
                        currentSpeed < 110 -> "D4"
                        currentSpeed < 145 -> "D5"
                        else -> "D6"
                    }

                    // Fluctuate Speed
                    val speedDelta = Random.nextInt(-4, 5)
                    currentSpeed = (currentSpeed + speedDelta).coerceIn(80, 160)

                    // RPM linked to gear and speed
                    val baseRpm = when (gear) {
                        "D1" -> currentSpeed * 150
                        "D2" -> currentSpeed * 75
                        "D3" -> currentSpeed * 45
                        "D4" -> currentSpeed * 32
                        "D5" -> currentSpeed * 24
                        else -> currentSpeed * 18
                    }
                    currentRpm = (baseRpm + Random.nextInt(-100, 101)).coerceIn(1200, 6200)

                    // Engine Load %
                    currentLoad = (currentLoad + Random.nextInt(-5, 6)).coerceIn(20, 95)

                    // Coolant Temp fluctuates slightly
                    currentTemp = (92 + Random.nextInt(-1, 2)).coerceIn(88, 98)

                    // Fuel levels depleting extremely slowly (just to look alive)
                    if (tick % 120 == 0) {
                        currentFuel = (currentFuel - 1).coerceIn(1, 100)
                    }

                    // Boost pressure linked to RPM & Load
                    val targetBoost = (currentLoad / 6f) + (currentRpm / 1500f) + Random.nextFloat() * 1.5f
                    currentBoost = Math.round(targetBoost * 10) / 10f

                    // Scroll boost pressure chart
                    if (history.size >= 12) {
                        history.removeAt(0)
                    }
                    history.add(currentBoost)

                    _telemetryState.value = TelemetryState(
                        speedKmh = currentSpeed,
                        rpm = currentRpm,
                        loadPercent = currentLoad,
                        gear = gear,
                        engineTempC = currentTemp,
                        fuelLevelPercent = currentFuel,
                        boostPressurePsi = currentBoost,
                        boostHistory = history.toList()
                    )
                }
            }
        }
    }

    // Connect to a Bluetooth device
    fun connectToDevice(deviceName: String) {
        scanJob?.cancel()
        _connectionStatus.value = ConnectionStatus.CONNECTING
        viewModelScope.launch {
            repository.insertLog(
                DiagnosticLog(
                    logType = "CONNECT",
                    message = "Initializing Bluetooth handshake with $deviceName...",
                    status = "INFO"
                )
            )
            delay(2000)
            _connectionStatus.value = ConnectionStatus.CONNECTED
            connectedDeviceName = deviceName
            
            repository.insertLog(
                DiagnosticLog(
                    logType = "CONNECT",
                    message = "OBDII Link Established on $deviceName. Car detected: $connectedVehicleName",
                    status = "SUCCESS"
                )
            )
        }
    }

    fun disconnect() {
        _connectionStatus.value = ConnectionStatus.DISCONNECTED
        viewModelScope.launch {
            repository.insertLog(
                DiagnosticLog(
                    logType = "CONNECT",
                    message = "OBDII Link disconnected by user.",
                    status = "INFO"
                )
            )
        }
    }

    // Scan Vehicle Systems Routine
    fun scanVehicleSystems() {
        if (_scanState.value.isScanning) return

        scanJob = viewModelScope.launch {
            _scanState.value = ScanState(isScanning = true, progress = 0.0f, currentSystem = "Initializing OBD scan...")
            
            val systems = listOf(
                "ECU Control Unit" to 0.15f,
                "Transmission Control" to 0.35f,
                "Exhaust & Catalytic Converter" to 0.55f,
                "ABS & Braking Sensors" to 0.75f,
                "TPMS (Tire Pressure Monitors)" to 0.90f,
                "Complete" to 1.0f
            )

            for (sys in systems) {
                _scanState.value = _scanState.value.copy(
                    progress = sys.second,
                    currentSystem = "Scanning ${sys.first}..."
                )
                delay(800)
            }

            // After scan, let's see how many active (non-cleared) faults remain
            val activeFaults = faultCodes.value.filter { !it.isCleared }
            val message = if (activeFaults.isEmpty()) {
                "Scan complete: All systems normal."
            } else {
                "Scan complete: ${activeFaults.size} diagnostic fault code(s) detected."
            }

            _scanState.value = ScanState(
                isScanning = false,
                progress = 1.0f,
                currentSystem = "Scan Complete",
                resultsMessage = message
            )

            // Insert a persistent log
            repository.insertLog(
                DiagnosticLog(
                    logType = "SCAN",
                    message = "Vehicle system diagnostics scan: $message",
                    status = if (activeFaults.isEmpty()) "SUCCESS" else "WARNING"
                )
            )
        }
    }

    // Clear specific fault
    fun clearFault(code: String) {
        viewModelScope.launch {
            val faults = faultCodes.value
            val target = faults.find { it.code == code }
            if (target != null) {
                repository.updateFault(target.copy(isCleared = true))
                repository.insertLog(
                    DiagnosticLog(
                        logType = "FAULT_CLEAR",
                        message = "Cleared Fault DTC $code (${target.description})",
                        status = "SUCCESS"
                    )
                )
            }
        }
    }

    // Clear all faults
    fun clearAllFaults() {
        viewModelScope.launch {
            repository.clearAllFaults()
            repository.insertLog(
                DiagnosticLog(
                    logType = "FAULT_CLEAR",
                    message = "Bulk clear command executed: All active Diagnostic Trouble Codes cleared.",
                    status = "SUCCESS"
                )
            )
        }
    }

    // Reset Fault Database (for testing / demo)
    fun restoreAllFaults() {
        viewModelScope.launch {
            repository.resetFaultsDatabase()
            seedInitialDatabase()
            repository.insertLog(
                DiagnosticLog(
                    logType = "INFO",
                    message = "Diagnostic Trouble Codes database restored to default settings.",
                    status = "INFO"
                )
            )
        }
    }

    // Update Profile Vehicle Settings
    fun updateVehicleProfile(vehicleName: String) {
        connectedVehicleName = vehicleName
        viewModelScope.launch {
            repository.insertLog(
                DiagnosticLog(
                    logType = "INFO",
                    message = "Vehicle profile updated: Car set to $vehicleName",
                    status = "INFO"
                )
            )
        }
    }

    fun clearLogs() {
        viewModelScope.launch {
            repository.clearLogs()
        }
    }

    override fun onCleared() {
        super.onCleared()
        simulationJob?.cancel()
        scanJob?.cancel()
    }
}
