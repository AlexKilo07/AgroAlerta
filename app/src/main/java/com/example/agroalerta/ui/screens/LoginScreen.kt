package com.example.agroalerta.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.agroalerta.data.repository.AgroRepository
import com.example.agroalerta.ui.theme.AgroBackground
import com.example.agroalerta.ui.theme.AgroGreenPrimary
import com.example.agroalerta.ui.theme.AgroTextDark
import com.example.agroalerta.ui.theme.AgroTextMuted
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginScreen(
    onLoginSuccess: (nombre: String, rol: String, telefono: String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var esModoRegistro by remember { mutableStateOf(false) }

    // Campos Login / Registro
    var nombre by remember { mutableStateOf("") }
    var usuario by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var telefono by remember { mutableStateOf("+569") }
    var rolSeleccionado by remember { mutableStateOf("Supervisor") }
    var expandedRol by remember { mutableStateOf(false) }

    var passwordVisible by remember { mutableStateOf(false) }
    var cargando by remember { mutableStateOf(false) }
    var mensajeFeedback by remember { mutableStateOf("") }
    var esError by remember { mutableStateOf(false) }

    val rolesDisponibles = listOf("Supervisor", "Técnico", "Gerente")

    fun procesarFormulario() {
        val userTrim = usuario.trim()
        val passTrim = password.trim()

        if (!esModoRegistro) {
            if (userTrim.isEmpty() || passTrim.isEmpty()) {
                esError = true
                mensajeFeedback = "Por favor ingresa usuario y contraseña."
                return
            }
            cargando = true
            mensajeFeedback = ""
            scope.launch {
                val res = AgroRepository.iniciarSesionMySQL(userTrim, passTrim)
                cargando = false
                if (res.success && res.user != null) {
                    onLoginSuccess(res.user.nombre, res.user.rol, res.user.telefono)
                } else {
                    esError = true
                    mensajeFeedback = res.message ?: "Credenciales inválidas."
                }
            }
        } else {
            val nombreTrim = nombre.trim()
            val telTrim = telefono.trim()
            if (nombreTrim.isEmpty() || userTrim.isEmpty() || passTrim.isEmpty() || telTrim.length < 8) {
                esError = true
                mensajeFeedback = "Completa todos los campos (incluyendo teléfono válido)."
                return
            }
            cargando = true
            mensajeFeedback = ""
            scope.launch {
                val res = AgroRepository.registrarUsuarioMySQL(nombreTrim, userTrim, passTrim, rolSeleccionado, telTrim)
                cargando = false
                if (res.success) {
                    esError = false
                    mensajeFeedback = "Usuario registrado en MySQL. Ya puedes iniciar sesión."
                    esModoRegistro = false
                    password = ""
                } else {
                    esError = true
                    mensajeFeedback = res.message ?: "Error al registrar usuario."
                }
            }
        }
    }

    Scaffold(containerColor = AgroBackground) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "AgroAlerta",
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                color = AgroGreenPrimary
            )
            Text(
                text = "Sistema de Monitoreo y Control",
                fontSize = 14.sp,
                color = AgroTextMuted,
                modifier = Modifier.padding(top = 4.dp, bottom = 28.dp)
            )

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = if (esModoRegistro) "Registrar Nuevo Usuario" else "Iniciar Sesión",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = AgroTextDark
                    )

                    if (esModoRegistro) {
                        OutlinedTextField(
                            value = nombre,
                            onValueChange = { nombre = it; mensajeFeedback = "" },
                            label = { Text("Nombre Completo") },
                            leadingIcon = { Icon(Icons.Default.Badge, contentDescription = null, tint = AgroGreenPrimary) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )
                    }

                    OutlinedTextField(
                        value = usuario,
                        onValueChange = { usuario = it; mensajeFeedback = "" },
                        label = { Text("Usuario") },
                        leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = AgroGreenPrimary) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )

                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it; mensajeFeedback = "" },
                        label = { Text("Contraseña") },
                        leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = AgroGreenPrimary) },
                        trailingIcon = {
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(
                                    imageVector = if (passwordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                    contentDescription = null
                                )
                            }
                        },
                        singleLine = true,
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )

                    if (esModoRegistro) {
                        OutlinedTextField(
                            value = telefono,
                            onValueChange = { telefono = it; mensajeFeedback = "" },
                            label = { Text("Teléfono (para SMS/Llamada)") },
                            leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null, tint = AgroGreenPrimary) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )

                        // Selector de Rol
                        Box(modifier = Modifier.fillMaxWidth()) {
                            OutlinedCard(
                                onClick = { expandedRol = true },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().height(56.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text("Rol en el Sistema", fontSize = 11.sp, color = AgroTextMuted)
                                        Text(rolSeleccionado, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = AgroTextDark)
                                    }
                                    Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = AgroGreenPrimary)
                                }
                            }
                            DropdownMenu(
                                expanded = expandedRol,
                                onDismissRequest = { expandedRol = false }
                            ) {
                                rolesDisponibles.forEach { rol ->
                                    DropdownMenuItem(
                                        text = { Text(rol) },
                                        onClick = {
                                            rolSeleccionado = rol
                                            expandedRol = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    if (mensajeFeedback.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (esError) Color(0xFFFFF0F0) else Color(0xFFE8F5E9),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = mensajeFeedback,
                                color = if (esError) Color(0xFFD9383A) else AgroGreenPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    Button(
                        onClick = { procesarFormulario() },
                        enabled = !cargando,
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AgroGreenPrimary)
                    ) {
                        if (cargando) {
                            CircularProgressIndicator(color = Color.White, modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                        } else {
                            Text(
                                text = if (esModoRegistro) "Registrar en Base de Datos" else "Ingresar al Sistema",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }

                    TextButton(
                        onClick = {
                            esModoRegistro = !esModoRegistro
                            mensajeFeedback = ""
                        },
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    ) {
                        Text(
                            text = if (esModoRegistro) "¿Ya tienes cuenta? Inicia sesión" else "¿No tienes cuenta? Regístrate aquí",
                            color = AgroGreenPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }
    }
}