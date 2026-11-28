package com.example.agroalerta

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.example.agroalerta.data.local.SessionManager
import com.example.agroalerta.data.repository.AgroRepository
import com.example.agroalerta.ui.screens.*
import com.example.agroalerta.ui.theme.AgroAlertaTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        AgroRepository.init(applicationContext)

        enableEdgeToEdge()
        setContent {
            AgroAlertaTheme {
                val sesionActiva = remember { SessionManager.esSesionValida(applicationContext) }

                var currentScreen by remember {
                    mutableStateOf(if (sesionActiva) "home" else "login")
                }
                var selectedCuartel by remember { mutableStateOf("Cuartel 1") }

                var usuarioActualNombre by remember {
                    mutableStateOf(
                        if (sesionActiva) SessionManager.obtenerUsuarioNombre(applicationContext)
                        else "Andrea Soto"
                    )
                }
                var usuarioActualRol by remember {
                    mutableStateOf(
                        if (sesionActiva) SessionManager.obtenerUsuarioRol(applicationContext)
                        else "Supervisor"
                    )
                }

                // Navegación Segura: Intercepta el botón Atrás del teléfono para evitar volver al Login sin cerrar sesión
                BackHandler(enabled = currentScreen != "login" && currentScreen != "home") {
                    currentScreen = when (currentScreen) {
                        "actuadores", "historial" -> "detail"
                        else -> "home"
                    }
                }

                when (currentScreen) {
                    "login" -> {
                        LoginScreen(
                            onLoginSuccess = { nombre, rol, telefono ->
                                SessionManager.guardarSesion(applicationContext, nombre, rol, telefono)
                                usuarioActualNombre = nombre
                                usuarioActualRol = rol
                                AgroRepository.sincronizarTodoDesdeMySQL()
                                currentScreen = "home"
                            }
                        )
                    }

                    "home", "alerts", "settings" -> {
                        val activeTab = when (currentScreen) {
                            "alerts" -> 1
                            "settings" -> 2
                            else -> 0
                        }

                        HomeScreen(
                            selectedTab = activeTab,
                            usuarioRol = usuarioActualRol,
                            onNavigateToInicio = { currentScreen = "home" },
                            onNavigateToAlertas = { currentScreen = "alerts" },
                            onNavigateToAjustes = { currentScreen = "settings" }
                        ) { paddingValues ->
                            when (currentScreen) {
                                "home" -> HomeContent(
                                    paddingValues = paddingValues,
                                    usuarioRol = usuarioActualRol,
                                    onCuartelSelected = { name ->
                                        // Guardrail: el Gerente no accede al detalle operativo de sensores/actuadores
                                        if (!usuarioActualRol.equals("Gerente", ignoreCase = true)) {
                                            selectedCuartel = name
                                            currentScreen = "detail"
                                        }
                                    }
                                )

                                "alerts" -> Box(modifier = Modifier.padding(paddingValues)) {
                                    AlertsScreen(usuarioRol = usuarioActualRol)
                                }

                                "settings" -> Box(modifier = Modifier.padding(paddingValues)) {
                                    SettingsScreen(
                                        usuarioNombre = usuarioActualNombre,
                                        usuarioRol = usuarioActualRol,
                                        onLogoutClick = {
                                            SessionManager.cerrarSesion(applicationContext)
                                            currentScreen = "login"
                                        }
                                    )
                                }
                            }
                        }
                    }

                    "detail" -> {
                        CuartelDetailScreen(
                            cuartelName = selectedCuartel,
                            usuarioRol = usuarioActualRol,
                            onBackClick = { currentScreen = "home" },
                            onNavigateToActuadores = { currentScreen = "actuadores" },
                            onNavigateToHistorial = { currentScreen = "historial" }
                        )
                    }

                    "actuadores" -> {
                        ActuadoresScreen(
                            cuartelName = selectedCuartel,
                            usuarioRol = usuarioActualRol,
                            onBackClick = { currentScreen = "detail" }
                        )
                    }

                    "historial" -> {
                        VisitasHistorialScreen(
                            cuartelFilter = selectedCuartel,
                            onBackClick = { currentScreen = "detail" }
                        )
                    }
                }
            }
        }
    }
}