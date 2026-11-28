package com.example.agroalerta.data.model

data class Usuario(
    val id: Int = 0,
    val nombre: String,
    val usuario: String,
    val rol: String, // "Supervisor", "Técnico", "Gerente"
    val telefono: String
)

data class LoginRequest(
    val usuario: String,
    val password: String
)

data class LoginResponse(
    val success: Boolean,
    val user: Usuario? = null,
    val message: String? = null
)

data class RegisterRequest(
    val nombre: String,
    val usuario: String,
    val password: String,
    val rol: String,
    val telefono: String
)

data class GenericResponse(
    val success: Boolean,
    val message: String? = null
)

data class TelemetriaCuartel(
    val cuartelId: String,
    val temperatura: String,
    val humedadSuelo: String,
    val caudal: String,
    val radiacionSolar: String,
    val humedadRelativa: String,
    val estadoGlobal: String = "Estado OK",
    val tieneRiesgo: Boolean = false,
    val estadoSensorTemp: String = "OK",      // "OK", "En mantención", "Error"
    val estadoSensorHumedad: String = "OK",   // "OK", "En mantención", "Error"
    val estadoSensorCaudal: String = "OK",    // "OK", "En mantención", "Error"
    val estadoSensorRadiacion: String = "OK"  // "OK", "En mantención", "Error"
)

data class UpdateSensorRequest(
    val campoSensor: String,
    val nuevoEstado: String
)

data class SimularCuartelRequest(
    val temperatura: String,
    val humedadSuelo: String,
    val caudal: String,
    val humedadRelativa: String,
    val estadoGlobal: String,
    val tieneRiesgo: Boolean
)

data class AlertaItem(
    val id: Int,
    val titulo: String,
    val cuartel: String,
    val esCritica: Boolean,
    val fechaHora: String
)

data class AlertaHistorialRequest(
    val titulo: String,
    val cuartel: String,
    val fechaHora: String
)

data class VisitaGps(
    val id: Long = System.currentTimeMillis(),
    val cuartel: String,
    val latitud: Double,
    val longitud: Double,
    val fechaHora: String
)