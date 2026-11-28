package com.example.agroalerta.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.agroalerta.data.model.TelemetriaCuartel
import com.example.agroalerta.data.repository.AgroRepository
import com.example.agroalerta.ui.theme.*
import com.google.android.gms.location.LocationServices

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CuartelDetailScreen(
    cuartelName: String = "Cuartel 1",
    usuarioRol: String = "Supervisor",
    onBackClick: () -> Unit = {},
    onNavigateToActuadores: () -> Unit = {},
    onNavigateToHistorial: () -> Unit = {}
) {
    val context = LocalContext.current
    val fusedLocationClient = remember { LocationServices.getFusedLocationProviderClient(context) }
    val esTecnico = usuarioRol.equals("Técnico", ignoreCase = true)

    val telemetriaMap by AgroRepository.telemetriaMap.collectAsState()
    val cuartelInfo = telemetriaMap[cuartelName] ?: TelemetriaCuartel(
        cuartelId = cuartelName,
        temperatura = "-- °C",
        humedadSuelo = "-- %",
        caudal = "-- L/min",
        radiacionSolar = "-- W/m²",
        humedadRelativa = "-- %"
    )

    @SuppressLint("MissingPermission")
    fun obtenerUbicacionYRegistrar() {
        fusedLocationClient.lastLocation.addOnSuccessListener { location ->
            if (location != null) {
                AgroRepository.registrarVisitaTerreno(cuartelName, location.latitude, location.longitude)
                Toast.makeText(context, "Visita guardada en MySQL ($cuartelName)", Toast.LENGTH_SHORT).show()
            } else {
                AgroRepository.registrarVisitaTerreno(cuartelName, -33.7251, -70.7320)
                Toast.makeText(context, "Visita registrada (Predio Buin)", Toast.LENGTH_SHORT).show()
            }
            onNavigateToHistorial()
        }.addOnFailureListener {
            Toast.makeText(context, "Error al obtener señal GPS", Toast.LENGTH_SHORT).show()
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) obtenerUbicacionYRegistrar()
        else Toast.makeText(context, "Se requiere permiso GPS para registrar la visita", Toast.LENGTH_SHORT).show()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(cuartelName, fontWeight = FontWeight.Bold, color = AgroGreenPrimary) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Volver", tint = AgroGreenPrimary)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = AgroBackground)
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(AgroBackground)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Button(
                onClick = {
                    val tienePermiso = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.ACCESS_FINE_LOCATION
                    ) == PackageManager.PERMISSION_GRANTED
                    if (tienePermiso) obtenerUbicacionYRegistrar()
                    else locationPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AgroGreenPrimary)
            ) {
                Icon(imageVector = Icons.Default.LocationOn, contentDescription = "GPS", tint = Color.White)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Registrar visita en terreno (GPS)", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }

            Text(
                text = if (esTecnico) "Diagnóstico y Estado de Sensores" else "Telemetría en Tiempo Real",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = AgroGreenPrimary)
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SensorCard(
                    icon = Icons.Default.Thermostat,
                    iconTint = Color(0xFFE57373),
                    title = "Sensor Temperatura",
                    parametroValor = cuartelInfo.temperatura,
                    estadoTecnico = cuartelInfo.estadoSensorTemp,
                    esTecnico = esTecnico,
                    onCambiarEstado = { nuevo ->
                        AgroRepository.cambiarEstadoSensor(cuartelName, "estado_sensor_temp", nuevo)
                        Toast.makeText(context, "Temp actualizado a $nuevo en MySQL", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.weight(1f)
                )

                SensorCard(
                    icon = Icons.Default.WaterDrop,
                    iconTint = Color(0xFF64B5F6),
                    title = "Sensor Humedad",
                    parametroValor = cuartelInfo.humedadSuelo,
                    estadoTecnico = cuartelInfo.estadoSensorHumedad,
                    esTecnico = esTecnico,
                    onCambiarEstado = { nuevo ->
                        AgroRepository.cambiarEstadoSensor(cuartelName, "estado_sensor_humedad", nuevo)
                        Toast.makeText(context, "Humedad actualizado a $nuevo en MySQL", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.weight(1f)
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SensorCard(
                    icon = Icons.Default.Speed,
                    iconTint = Color(0xFF81C784),
                    title = "Sensor Caudal",
                    parametroValor = cuartelInfo.caudal,
                    estadoTecnico = cuartelInfo.estadoSensorCaudal,
                    esTecnico = esTecnico,
                    onCambiarEstado = { nuevo ->
                        AgroRepository.cambiarEstadoSensor(cuartelName, "estado_sensor_caudal", nuevo)
                        Toast.makeText(context, "Caudal actualizado a $nuevo en MySQL", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.weight(1f)
                )

                SensorCard(
                    icon = Icons.Default.WbSunny,
                    iconTint = Color(0xFFFFB74D),
                    title = "Sensor Radiación",
                    parametroValor = cuartelInfo.radiacionSolar,
                    estadoTecnico = cuartelInfo.estadoSensorRadiacion,
                    esTecnico = esTecnico,
                    onCambiarEstado = { nuevo ->
                        AgroRepository.cambiarEstadoSensor(cuartelName, "estado_sensor_radiacion", nuevo)
                        Toast.makeText(context, "Radiación actualizado a $nuevo en MySQL", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.weight(1f)
                )
            }

            Button(
                onClick = onNavigateToActuadores,
                modifier = Modifier.fillMaxWidth().height(54.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AgroGreenPrimary)
            ) {
                Icon(imageVector = Icons.Default.Power, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = if (esTecnico) "Ver Estado de Actuadores" else "Panel de Actuadores",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = Color.White)
                )
            }
        }
    }
}

@Composable
fun SensorCard(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    parametroValor: String,
    estadoTecnico: String,
    esTecnico: Boolean,
    onCambiarEstado: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expandedMenu by remember { mutableStateOf(false) }
    val estadosOpciones = listOf("OK", "En mantención", "Error")

    val colorEstado = when (estadoTecnico) {
        "Error" -> Color(0xFFD9383A)
        "En mantención" -> Color(0xFFF57C00)
        else -> AgroGreenPrimary
    }

    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(iconTint.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = title, tint = iconTint, modifier = Modifier.size(26.dp))
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(text = title, fontSize = 12.sp, color = AgroTextMuted, fontWeight = FontWeight.Medium)
            Spacer(modifier = Modifier.height(6.dp))

            if (esTecnico) {
                // El Técnico ve el estado y puede cambiarlo entre OK, En mantención y Error
                Box {
                    Surface(
                        onClick = { expandedMenu = true },
                        shape = RoundedCornerShape(8.dp),
                        color = colorEstado.copy(alpha = 0.12f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = estadoTecnico,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = colorEstado
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = colorEstado, modifier = Modifier.size(16.dp))
                        }
                    }

                    DropdownMenu(
                        expanded = expandedMenu,
                        onDismissRequest = { expandedMenu = false }
                    ) {
                        estadosOpciones.forEach { opcion ->
                            DropdownMenuItem(
                                text = { Text(opcion, fontWeight = FontWeight.SemiBold) },
                                onClick = {
                                    expandedMenu = false
                                    onCambiarEstado(opcion)
                                }
                            )
                        }
                    }
                }
            } else {
                // Supervisor ve el valor numérico del sensor
                Text(text = parametroValor, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = AgroTextDark)
            }
        }
    }
}