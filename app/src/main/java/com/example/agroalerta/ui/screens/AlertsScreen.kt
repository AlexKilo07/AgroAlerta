package com.example.agroalerta.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.agroalerta.data.local.SessionManager
import com.example.agroalerta.data.model.AlertaItem
import com.example.agroalerta.ui.theme.AgroBackground
import com.example.agroalerta.ui.theme.AgroGreenPrimary
import com.example.agroalerta.ui.theme.AgroTextDark
import com.example.agroalerta.ui.theme.AgroTextMuted
import com.example.agroalerta.ui.viewmodel.AgroViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlertsScreen(
    usuarioRol: String = "Supervisor",
    viewModel: AgroViewModel = viewModel()
) {
    val context = LocalContext.current
    val telefonoUsuario = remember { SessionManager.obtenerUsuarioTelefono(context) }

    val alertasActivas by viewModel.alertasActivas.collectAsState()
    val historialAlertas by viewModel.historialAlertas.collectAsState()

    var selectedTab by remember { mutableStateOf(0) }

    fun enviarAlertaSMS(alerta: AlertaItem) {
        val mensaje = "ALERTA AGROALERTA [$usuarioRol]: ${alerta.titulo} detectada en ${alerta.cuartel} (${alerta.fechaHora})."
        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("smsto:$telefonoUsuario")
            putExtra("sms_body", mensaje)
        }
        context.startActivity(intent)
    }

    fun llamarAlerta() {
        val intent = Intent(Intent.ACTION_DIAL).apply {
            data = Uri.parse("tel:$telefonoUsuario")
        }
        context.startActivity(intent)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (selectedTab == 0) "Alertas Activas" else "Historial",
                        fontWeight = FontWeight.Bold,
                        color = AgroGreenPrimary,
                        fontSize = 24.sp
                    )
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
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Pestañas Activas / Historial
            Surface(
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFFEFF4F0)
            ) {
                Row(modifier = Modifier.fillMaxSize().padding(4.dp)) {
                    Button(
                        onClick = { selectedTab = 0 },
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (selectedTab == 0) AgroGreenPrimary else Color.Transparent,
                            contentColor = if (selectedTab == 0) Color.White else AgroGreenPrimary
                        ),
                        elevation = null
                    ) {
                        Text("Activas (${alertasActivas.size})", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = { selectedTab = 1 },
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (selectedTab == 1) AgroGreenPrimary else Color.Transparent,
                            contentColor = if (selectedTab == 1) Color.White else AgroGreenPrimary
                        ),
                        elevation = null
                    ) {
                        Text("Historial (${historialAlertas.size})", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (selectedTab == 0) {
                if (alertasActivas.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("No hay alertas activas en este momento.", color = AgroTextMuted, fontSize = 14.sp)
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        items(alertasActivas) { alerta ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF0F0))
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("Alerta Crítica", fontSize = 11.sp, color = Color(0xFFD9383A), fontWeight = FontWeight.Bold)
                                            Text(alerta.titulo, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = AgroTextDark)
                                            Text("Ubicación: ${alerta.cuartel} • ${alerta.fechaHora}", fontSize = 12.sp, color = AgroTextMuted)
                                        }

                                        Button(
                                            onClick = { viewModel.marcarAlertaComoVista(alerta) },
                                            shape = RoundedCornerShape(8.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD9383A)),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                        ) {
                                            Text("Marcar vista", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                        }
                                    }

                                    HorizontalDivider(color = Color(0xFFFFCDD2))

                                    // Botones de Alerta por Mensaje (SMS) o Llamada para todos los roles
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = { enviarAlertaSMS(alerta) },
                                            modifier = Modifier.weight(1f).height(40.dp),
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Icon(Icons.Default.Sms, contentDescription = null, modifier = Modifier.size(16.dp), tint = AgroGreenPrimary)
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Alerta SMS", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AgroGreenPrimary)
                                        }

                                        OutlinedButton(
                                            onClick = { llamarAlerta() },
                                            modifier = Modifier.weight(1f).height(40.dp),
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color(0xFFD9383A))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Llamar Alerta", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFFD9383A))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                if (historialAlertas.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("No hay eventos registrados en MySQL.", color = AgroTextMuted, fontSize = 14.sp)
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        items(historialAlertas) { alerta ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = Color.White)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                        Box(
                                            modifier = Modifier.size(40.dp).clip(CircleShape).background(Color(0xFFFFF0F0)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Default.Warning, contentDescription = null, tint = Color(0xFFD9383A))
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column {
                                            Text("[${alerta.fechaHora}] - ${alerta.titulo}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = AgroGreenPrimary)
                                            Text("Cuartel: ${alerta.cuartel}", fontSize = 11.sp, color = AgroTextMuted)
                                        }
                                    }
                                    Text("Atendida", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = AgroGreenPrimary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}