package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DiagnosticLog
import com.example.data.FaultCode
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun OBDParentScreen(viewModel: OBDViewModel) {
    val telemetryState by viewModel.telemetryState.collectAsState()
    val scanState by viewModel.scanState.collectAsState()
    val connectionStatus by viewModel.connectionStatus.collectAsState()
    val faults by viewModel.faultCodes.collectAsState()
    val logs by viewModel.diagnosticLogs.collectAsState()

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            HeaderSection(
                vehicleName = viewModel.connectedVehicleName,
                status = connectionStatus,
                onSettingsClick = { viewModel.setTab(Tab.PROFILE) }
            )
        },
        bottomBar = {
            OBDBottomNav(
                currentTab = viewModel.currentTab,
                onTabSelected = { viewModel.setTab(it) }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (viewModel.currentTab) {
                Tab.DASH -> DashScreen(
                    telemetryState = telemetryState,
                    scanState = scanState,
                    connectionStatus = connectionStatus,
                    faults = faults,
                    isSimulationActive = viewModel.isSimulationActive,
                    onScanClick = { viewModel.scanVehicleSystems() },
                    onNavigateToFaults = { viewModel.setTab(Tab.FAULTS) }
                )
                Tab.CONNECT -> ConnectScreen(
                    connectionStatus = connectionStatus,
                    connectedDeviceName = viewModel.connectedDeviceName,
                    pairedDevices = viewModel.mockBluetoothDevices,
                    isSimulationActive = viewModel.isSimulationActive,
                    onConnectClick = { viewModel.connectToDevice(it) },
                    onDisconnectClick = { viewModel.disconnect() },
                    onSimulationToggle = { viewModel.toggleSimulation(it) }
                )
                Tab.LOGS -> LogsScreen(
                    logs = logs,
                    onClearLogs = { viewModel.clearLogs() }
                )
                Tab.FAULTS -> FaultsScreen(
                    faults = faults,
                    onClearFault = { viewModel.clearFault(it) },
                    onClearAllFaults = { viewModel.clearAllFaults() },
                    onRestoreFaults = { viewModel.restoreAllFaults() }
                )
                Tab.PROFILE -> ProfileScreen(
                    currentVehicleName = viewModel.connectedVehicleName,
                    onVehicleChange = { viewModel.updateVehicleProfile(it) }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HeaderSection(
    vehicleName: String,
    status: ConnectionStatus,
    onSettingsClick: () -> Unit
) {
    CenterAlignedTopAppBar(
        colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
            containerColor = MaterialTheme.colorScheme.background
        ),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.2f), RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.DirectionsCar,
                        contentDescription = "Car",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(horizontalAlignment = Alignment.Start) {
                    Text(
                        text = vehicleName,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .background(
                                    when (status) {
                                        ConnectionStatus.CONNECTED -> GreenAccent
                                        ConnectionStatus.CONNECTING -> YellowAccent
                                        ConnectionStatus.DISCONNECTED -> MaterialTheme.colorScheme.error
                                    },
                                    CircleShape
                                )
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = when (status) {
                                ConnectionStatus.CONNECTED -> "Connected via Bluetooth OBDII"
                                ConnectionStatus.CONNECTING -> "Connecting to adapter..."
                                ConnectionStatus.DISCONNECTED -> "Disconnected"
                            },
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }
        },
        actions = {
            IconButton(
                onClick = onSettingsClick,
                modifier = Modifier.testTag("settings_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = "Settings",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
        },
        modifier = Modifier.border(0.dp, Color.Transparent)
    )
}

@Composable
fun DashScreen(
    telemetryState: TelemetryState,
    scanState: ScanState,
    connectionStatus: ConnectionStatus,
    faults: List<FaultCode>,
    isSimulationActive: Boolean,
    onScanClick: () -> Unit,
    onNavigateToFaults: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        // Simulation Notice
        if (isSimulationActive) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = YellowAccent.copy(alpha = 0.1f)),
                    border = BorderStroke(1.dp, YellowAccent.copy(alpha = 0.3f)),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = "Simulation Mode",
                            tint = YellowAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Safety Simulation Mode: Generating active engine readings",
                            fontSize = 11.sp,
                            color = YellowAccent,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        // Circular Speedometer Gauge
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    // Gauge Canvas
                    val activeColor = MaterialTheme.colorScheme.primary
                    val trackColor = if (isSystemInDarkTheme()) Color(0xFF1E293B) else Color(0xFFE2E8F0)
                    Box(
                        modifier = Modifier.size(230.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.size(210.dp)) {
                            val strokeWidth = 8.dp.toPx()
                            val glowWidth = 12.dp.toPx()
                            val sizeMin = size.minDimension - glowWidth
                            val radius = sizeMin / 2f
                            val center = Offset(size.width / 2f, size.height / 2f)

                            // 1. Draw Background Track Circle
                            drawCircle(
                                color = trackColor,
                                radius = radius,
                                center = center,
                                style = Stroke(width = strokeWidth)
                            )

                            // 2. Draw Speedometer Active Sweep Arc
                            // Total sweep angle is 270 degrees, starting from 135 degrees (bottom left) to 45 degrees (bottom right)
                            val speedPercent = (telemetryState.speedKmh / 240f).coerceIn(0f, 1f)
                            val sweepAngle = 270f * speedPercent

                            drawArc(
                                color = activeColor,
                                startAngle = 135f,
                                sweepAngle = sweepAngle,
                                useCenter = false,
                                style = Stroke(width = strokeWidth + 2.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }

                        // Center Speed value
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "${telemetryState.speedKmh}",
                                fontSize = 56.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground,
                                letterSpacing = (-2).sp
                            )
                            Text(
                                text = "km/h",
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.secondary,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Secondary stats: Gear, RPM, Load
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "GEAR",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.secondary,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = telemetryState.gear,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        VerticalDivider(
                            modifier = Modifier
                                .height(32.dp)
                                .width(1.dp),
                            color = if (isSystemInDarkTheme()) Color(0xFF1E293B) else Color(0xFFE2E8F0)
                        )

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "RPM",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.secondary,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = String.format("%,d", telemetryState.rpm),
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }

                        VerticalDivider(
                            modifier = Modifier
                                .height(32.dp)
                                .width(1.dp),
                            color = if (isSystemInDarkTheme()) Color(0xFF1E293B) else Color(0xFFE2E8F0)
                        )

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "LOAD",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.secondary,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${telemetryState.loadPercent}%",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                }
            }
        }

        // Primary Scan Button & Progress UI
        item {
            Column(modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = onScanClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("scan_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    enabled = !scanState.isScanning
                ) {
                    if (scanState.isScanning) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(24.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.Analytics, contentDescription = "Scan")
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "SCAN VEHICLE SYSTEMS",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }
                    }
                }

                AnimatedVisibility(visible = scanState.isScanning) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp)
                    ) {
                        LinearProgressIndicator(
                            progress = { scanState.progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = if (isSystemInDarkTheme()) Color(0xFF1E293B) else Color(0xFFE2E8F0),
                            strokeCap = StrokeCap.Round
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = scanState.currentSystem,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = "${(scanState.progress * 100).toInt()}%",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                AnimatedVisibility(visible = !scanState.isScanning && scanState.resultsMessage.isNotEmpty()) {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = "Scan Result",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = scanState.resultsMessage,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }

        // Gauges Grid (Engine Temp & Fuel Level)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Engine Temperature
                Card(
                    modifier = Modifier.weight(1f),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Thermostat,
                                contentDescription = "Engine Temp",
                                tint = OrangeAccent,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Engine Temp",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.secondary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "${telemetryState.engineTempC}",
                                fontSize = 28.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "°C",
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.padding(bottom = 4.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        // Progress bar representation
                        val limit = 120f
                        val fraction = (telemetryState.engineTempC / limit).coerceIn(0f, 1f)
                        LinearProgressIndicator(
                            progress = { fraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp),
                            color = OrangeAccent,
                            trackColor = if (isSystemInDarkTheme()) Color(0xFF1E293B) else Color(0xFFE2E8F0),
                            strokeCap = StrokeCap.Round
                        )
                    }
                }

                // Fuel Level Card
                Card(
                    modifier = Modifier.weight(1f),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocalGasStation,
                                contentDescription = "Fuel Level",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Fuel Level",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.secondary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "${telemetryState.fuelLevelPercent}",
                                fontSize = 28.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "%",
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.padding(bottom = 4.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        val fuelFraction = (telemetryState.fuelLevelPercent / 100f).coerceIn(0f, 1f)
                        LinearProgressIndicator(
                            progress = { fuelFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = if (isSystemInDarkTheme()) Color(0xFF1E293B) else Color(0xFFE2E8F0),
                            strokeCap = StrokeCap.Round
                        )
                    }
                }
            }
        }

        // Live Boost Pressure Graph
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.ShowChart,
                                contentDescription = "Chart",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Boost Pressure",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Box(
                            modifier = Modifier
                                .background(
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                                    RoundedCornerShape(4.dp)
                                )
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "LIVE",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // Simulated bar columns
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp)
                    ) {
                        // Graph columns
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.Bottom
                        ) {
                            telemetryState.boostHistory.forEach { psi ->
                                val maxPsi = 20f
                                val heightFrac = (psi / maxPsi).coerceIn(0.08f, 1.0f)
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight(heightFrac)
                                        .background(
                                            brush = Brush.verticalGradient(
                                                colors = if (psi >= 14.5f) {
                                                    listOf(OrangeAccent, MaterialTheme.colorScheme.primary)
                                                } else {
                                                    listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
                                                }
                                            ),
                                            shape = RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp)
                                        )
                                )
                            }
                        }

                        // Horizontal Target Threshold line (14.5 PSI)
                        val lineFraction = 14.5f / 20f
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight(lineFraction)
                                .align(Alignment.BottomStart)
                        ) {
                            // Border line drawn at the very top of this box
                            HorizontalDivider(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .align(Alignment.TopStart),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                                thickness = 1.dp
                            )
                            
                            Text(
                                text = "14.5 PSI",
                                fontSize = 9.sp,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(top = 2.dp)
                            )
                        }
                    }
                }
            }
        }

        // Live Diagnostic Status List (reflects DB)
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "SYSTEM HEALTH",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary,
                            letterSpacing = 1.sp
                        )
                        
                        Text(
                            text = "Manage Faults",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.clickable { onNavigateToFaults() }
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Checking Room Database states for active (non-cleared) faults.
                    val engineOK = faults.none { !it.isCleared && it.system == "Engine" }
                    val exhaustOK = faults.none { !it.isCleared && it.system == "Exhaust" }
                    val tiresOK = faults.none { !it.isCleared && it.system == "Tires" }
                    val transmissionOK = faults.none { !it.isCleared && it.system == "Transmission" }

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        // Transmission
                        HealthRow(
                            systemName = "Transmission",
                            statusLabel = if (transmissionOK) "Stable" else "Fault Detected",
                            isOk = transmissionOK,
                            severity = "LOW"
                        )

                        // Exhaust Emissions
                        HealthRow(
                            systemName = "Exhaust Emissions",
                            statusLabel = if (exhaustOK) "Normal" else "Service Required",
                            isOk = exhaustOK,
                            severity = "MEDIUM"
                        )

                        // Tire Pressure
                        HealthRow(
                            systemName = "Tire Pressure",
                            statusLabel = if (tiresOK) "Stable" else "Check Rear Left",
                            isOk = tiresOK,
                            severity = "LOW"
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun HealthRow(systemName: String, statusLabel: String, isOk: Boolean, severity: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = if (isOk) Icons.Default.CheckCircle else Icons.Default.Warning,
                contentDescription = statusLabel,
                tint = if (isOk) GreenAccent else if (severity == "HIGH") OrangeAccent else YellowAccent,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = systemName,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Medium
            )
        }
        Text(
            text = statusLabel,
            fontSize = 12.sp,
            color = if (isOk) MaterialTheme.colorScheme.secondary else if (severity == "HIGH") OrangeAccent else YellowAccent,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun ConnectScreen(
    connectionStatus: ConnectionStatus,
    connectedDeviceName: String,
    pairedDevices: List<Pair<String, String>>,
    isSimulationActive: Boolean,
    onConnectClick: (String) -> Unit,
    onDisconnectClick: () -> Unit,
    onSimulationToggle: (Boolean) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "OBDII CONNECTION SETTINGS",
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.secondary,
                letterSpacing = 1.sp
            )
        }

        // Active Connection Status Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Status",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary
                        )

                        Box(
                            modifier = Modifier
                                .background(
                                    when (connectionStatus) {
                                        ConnectionStatus.CONNECTED -> GreenAccent.copy(alpha = 0.15f)
                                        ConnectionStatus.CONNECTING -> YellowAccent.copy(alpha = 0.15f)
                                        ConnectionStatus.DISCONNECTED -> MaterialTheme.colorScheme.error.copy(alpha = 0.15f)
                                    },
                                    RoundedCornerShape(6.dp)
                                )
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = connectionStatus.name,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = when (connectionStatus) {
                                    ConnectionStatus.CONNECTED -> GreenAccent
                                    ConnectionStatus.CONNECTING -> YellowAccent
                                    ConnectionStatus.DISCONNECTED -> MaterialTheme.colorScheme.error
                                }
                            )
                        }
                    }

                    if (connectionStatus == ConnectionStatus.CONNECTED) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Bluetooth,
                                contentDescription = "Bluetooth",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = connectedDeviceName,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Protocol: ISO 15765-4 CAN (11bit ID, 500 kbaud)",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = onDisconnectClick,
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("disconnect_button")
                        ) {
                            Text("DISCONNECT ADAPTER", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Simulator Safety Toggle
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
                shape = RoundedCornerShape(14.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Safety Simulator Mode",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Enable dynamic engine values simulation for demonstrations.",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    Switch(
                        checked = isSimulationActive,
                        onCheckedChange = onSimulationToggle,
                        colors = SwitchDefaults.colors(checkedThumbColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier.testTag("simulation_toggle")
                    )
                }
            }
        }

        // Discovery List / Selectable OBDII adapters
        if (connectionStatus != ConnectionStatus.CONNECTED) {
            item {
                Text(
                    text = "AVAILABLE OBDII BLUETOOTH DEVICES",
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.secondary,
                    letterSpacing = 1.sp,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            items(pairedDevices) { dev ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onConnectClick(dev.first) }
                        .testTag("device_card_${dev.first.replace(" ", "_")}"),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Bluetooth,
                                contentDescription = "BT",
                                tint = MaterialTheme.colorScheme.secondary
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = dev.first,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = dev.second,
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }

                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = "Connect",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LogsScreen(
    logs: List<DiagnosticLog>,
    onClearLogs: () -> Unit
) {
    val formatter = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "DIAGNOSTIC HANDSHAKE LOGS",
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.secondary,
                letterSpacing = 1.sp
            )

            if (logs.isNotEmpty()) {
                Text(
                    text = "Clear Logs",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clickable { onClearLogs() }
                        .testTag("clear_logs_button")
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (logs.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.ListAlt,
                        contentDescription = "Empty",
                        tint = MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f),
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "No diagnostic activities logged yet.",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(logs) { log ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.1f)),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .padding(top = 4.dp)
                                    .background(
                                        when (log.status) {
                                            "SUCCESS" -> GreenAccent
                                            "WARNING" -> YellowAccent
                                            "ERROR" -> MaterialTheme.colorScheme.error
                                            else -> MaterialTheme.colorScheme.primary
                                        },
                                        CircleShape
                                    )
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = log.logType,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = formatter.format(Date(log.timestamp)),
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = log.message,
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FaultsScreen(
    faults: List<FaultCode>,
    onClearFault: (String) -> Unit,
    onClearAllFaults: () -> Unit,
    onRestoreFaults: () -> Unit
) {
    val activeFaults = faults.filter { !it.isCleared }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "ACTIVE FAULTS (DTC CODES)",
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.secondary,
                letterSpacing = 1.sp
            )

            if (activeFaults.isNotEmpty()) {
                Text(
                    text = "Clear All DTCs",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clickable { onClearAllFaults() }
                        .testTag("clear_all_dtcs")
                )
            } else {
                Text(
                    text = "Restore defaults",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier
                        .clickable { onRestoreFaults() }
                        .testTag("restore_dtcs")
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (activeFaults.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "Healthy",
                        tint = GreenAccent,
                        modifier = Modifier.size(56.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "NO FAULT CODES DETECTED",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "All systems reporting normal operating health parameters.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.secondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 24.dp)
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(activeFaults) { fault ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .background(
                                                if (fault.severity == "HIGH") OrangeAccent.copy(alpha = 0.15f) else YellowAccent.copy(alpha = 0.15f),
                                                RoundedCornerShape(6.dp)
                                            )
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = fault.code,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = if (fault.severity == "HIGH") OrangeAccent else YellowAccent
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = fault.system,
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.secondary,
                                        fontWeight = FontWeight.Medium
                                    )
                                }

                                Text(
                                    text = "CLEAR CODE",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier
                                        .clickable { onClearFault(fault.code) }
                                        .testTag("clear_fault_${fault.code}")
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Text(
                                text = fault.description,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Severity: ${fault.severity}",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ProfileScreen(
    currentVehicleName: String,
    onVehicleChange: (String) -> Unit
) {
    val vehicleOptions = listOf(
        "Model S Performance",
        "Model 3 Long Range",
        "Cyberbeast Tri-Motor",
        "Model Y Dual Motor",
        "Custom Performance Tuned"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "VEHICLE PERFORMANCE PROFILE",
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.secondary,
            letterSpacing = 1.sp
        )

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
            shape = RoundedCornerShape(14.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Select Connected Car Profile",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                vehicleOptions.forEach { name ->
                    val isSelected = name == currentVehicleName
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onVehicleChange(name) }
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = name,
                            fontSize = 14.sp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                        )
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Selected",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f))
                }
            }
        }

        // Vehicle specifications metadata panel
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "OBDII Handshake Parameters",
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                SpecLine("PID Database Version", "v4.1.2-M3")
                SpecLine("VIN Protocol Checksum", "F893BD82A")
                SpecLine("CAN Bus Baud Rate", "500 kbaud")
                SpecLine("ELM327 Firmware", "v2.1 Genuine")
            }
        }
    }
}

@Composable
fun SpecLine(label: String, valStr: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, fontSize = 11.sp, color = MaterialTheme.colorScheme.secondary)
        Text(text = valStr, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun OBDBottomNav(
    currentTab: Tab,
    onTabSelected: (Tab) -> Unit
) {
    // Explicitly respects navigationBar safe area insets to avoid overlapping system gesture lines
    NavigationBar(
        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars),
        containerColor = MaterialTheme.colorScheme.background,
        tonalElevation = 8.dp
    ) {
        NavigationBarItem(
            selected = currentTab == Tab.DASH,
            onClick = { onTabSelected(Tab.DASH) },
            icon = {
                Icon(
                    imageVector = if (currentTab == Tab.DASH) Icons.Default.Dashboard else Icons.Outlined.Dashboard,
                    contentDescription = "Dash"
                )
            },
            label = { Text("Dash", fontSize = 10.sp, fontWeight = FontWeight.Bold) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = MaterialTheme.colorScheme.primary,
                selectedTextColor = MaterialTheme.colorScheme.primary,
                indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
            ),
            modifier = Modifier.testTag("nav_dash")
        )

        NavigationBarItem(
            selected = currentTab == Tab.CONNECT,
            onClick = { onTabSelected(Tab.CONNECT) },
            icon = {
                Icon(
                    imageVector = if (currentTab == Tab.CONNECT) Icons.Default.BluetoothSearching else Icons.Default.Bluetooth,
                    contentDescription = "Connect"
                )
            },
            label = { Text("Connect", fontSize = 10.sp, fontWeight = FontWeight.Bold) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = MaterialTheme.colorScheme.primary,
                selectedTextColor = MaterialTheme.colorScheme.primary,
                indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
            ),
            modifier = Modifier.testTag("nav_connect")
        )

        NavigationBarItem(
            selected = currentTab == Tab.LOGS,
            onClick = { onTabSelected(Tab.LOGS) },
            icon = {
                Icon(
                    imageVector = if (currentTab == Tab.LOGS) Icons.Default.ListAlt else Icons.Outlined.ListAlt,
                    contentDescription = "Logs"
                )
            },
            label = { Text("Logs", fontSize = 10.sp, fontWeight = FontWeight.Bold) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = MaterialTheme.colorScheme.primary,
                selectedTextColor = MaterialTheme.colorScheme.primary,
                indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
            ),
            modifier = Modifier.testTag("nav_logs")
        )

        NavigationBarItem(
            selected = currentTab == Tab.FAULTS,
            onClick = { onTabSelected(Tab.FAULTS) },
            icon = {
                Icon(
                    imageVector = if (currentTab == Tab.FAULTS) Icons.Default.Error else Icons.Outlined.ErrorOutline,
                    contentDescription = "Faults"
                )
            },
            label = { Text("Faults", fontSize = 10.sp, fontWeight = FontWeight.Bold) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = MaterialTheme.colorScheme.primary,
                selectedTextColor = MaterialTheme.colorScheme.primary,
                indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
            ),
            modifier = Modifier.testTag("nav_faults")
        )

        NavigationBarItem(
            selected = currentTab == Tab.PROFILE,
            onClick = { onTabSelected(Tab.PROFILE) },
            icon = {
                Icon(
                    imageVector = if (currentTab == Tab.PROFILE) Icons.Default.Person else Icons.Outlined.Person,
                    contentDescription = "Profile"
                )
            },
            label = { Text("Profile", fontSize = 10.sp, fontWeight = FontWeight.Bold) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = MaterialTheme.colorScheme.primary,
                selectedTextColor = MaterialTheme.colorScheme.primary,
                indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
            ),
            modifier = Modifier.testTag("nav_profile")
        )
    }
}

// Simple helper to avoid complicated badge layouts
@Composable
fun viewModelCountFaults(currentTab: Tab, faultsState: Any?): Unit {
    // Just a placeholder for Composable signature consistency, we don't need a heavy badge row
}
