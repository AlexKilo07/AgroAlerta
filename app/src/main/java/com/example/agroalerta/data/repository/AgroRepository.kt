package com.example.agroalerta.data.repository

import android.content.Context
import com.example.agroalerta.data.model.*
import com.example.agroalerta.data.remote.RetrofitClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ActuadorState(
    val cuartelId: String,
    val bombaEncendida: Boolean = false,
    val valvulaAbierta: Boolean = false,
    val antiHeladasActivo: Boolean = false
)

object AgroRepository {

    private val scope = CoroutineScope(Dispatchers.IO)
    private val api = RetrofitClient.apiService

    private val _telemetriaMap = MutableStateFlow(emptyMap<String, TelemetriaCuartel>())
    val telemetriaMap = _telemetriaMap.asStateFlow()

    private val _actuadoresMap = MutableStateFlow(emptyMap<String, ActuadorState>())
    val actuadoresMap = _actuadoresMap.asStateFlow()

    private val _visitasGps = MutableStateFlow<List<VisitaGps>>(emptyList())
    val visitasGps: StateFlow<List<VisitaGps>> = _visitasGps.asStateFlow()

    private val _historialAlertas = MutableStateFlow<List<AlertaItem>>(emptyList())
    val historialAlertas: StateFlow<List<AlertaItem>> = _historialAlertas.asStateFlow()

    private val _isOffline = MutableStateFlow(false)
    val isOffline: StateFlow<Boolean> = _isOffline.asStateFlow()

    fun init(context: Context) {
        sincronizarTodoDesdeMySQL()
    }

    fun sincronizarTodoDesdeMySQL() {
        scope.launch {
            try {
                val telemetriaList = api.obtenerTelemetria()
                _telemetriaMap.value = telemetriaList.associateBy { it.cuartelId }

                val actuadoresList = api.obtenerActuadores()
                _actuadoresMap.value = actuadoresList.associateBy { it.cuartelId }

                val historial = api.obtenerHistorial()
                _historialAlertas.value = historial

                val visitas = api.obtenerVisitas()
                _visitasGps.value = visitas

                _isOffline.value = false
            } catch (e: Exception) {
                e.printStackTrace()
                _isOffline.value = true
            }
        }
    }

    suspend fun iniciarSesionMySQL(usuario: String, password: String): LoginResponse {
        return try {
            api.login(LoginRequest(usuario, password))
        } catch (e: Exception) {
            LoginResponse(success = false, message = "Error de conexión con servidor MySQL: ${e.localizedMessage}")
        }
    }

    suspend fun registrarUsuarioMySQL(nombre: String, usuario: String, password: String, rol: String, telefono: String): GenericResponse {
        return try {
            api.register(RegisterRequest(nombre, usuario, password, rol, telefono))
        } catch (e: Exception) {
            GenericResponse(success = false, message = "No se pudo registrar en MySQL. Verifica el usuario o conexión.")
        }
    }

    // --- Función exclusiva Técnico: Cambiar estado de sensor en MySQL ---
    fun cambiarEstadoSensor(cuartelId: String, campoSensor: String, nuevoEstado: String) {
        val mapaActual = _telemetriaMap.value.toMutableMap()
        mapaActual[cuartelId]?.let { actual ->
            val actualizado = when (campoSensor) {
                "estado_sensor_temp" -> actual.copy(estadoSensorTemp = nuevoEstado)
                "estado_sensor_humedad" -> actual.copy(estadoSensorHumedad = nuevoEstado)
                "estado_sensor_caudal" -> actual.copy(estadoSensorCaudal = nuevoEstado)
                "estado_sensor_radiacion" -> actual.copy(estadoSensorRadiacion = nuevoEstado)
                else -> actual
            }
            mapaActual[cuartelId] = actualizado
            _telemetriaMap.value = mapaActual
        }

        scope.launch {
            try {
                api.actualizarEstadoSensor(cuartelId, UpdateSensorRequest(campoSensor, nuevoEstado))
                sincronizarTodoDesdeMySQL()
            } catch (e: Exception) {
                _isOffline.value = true
            }
        }
    }

    // --- Simulaciones y Restablecimiento en MySQL (Apagando el actuador correspondiente) ---
    fun simularHeladaCuartel(cuartelId: String) {
        val actual = _telemetriaMap.value[cuartelId] ?: return
        val req = SimularCuartelRequest(
            temperatura = "-1.8 °C",
            humedadSuelo = actual.humedadSuelo,
            caudal = actual.caudal,
            humedadRelativa = "88 %",
            estadoGlobal = "Riesgo de Helada Crítica",
            tieneRiesgo = true
        )
        val actuadorActual = _actuadoresMap.value[cuartelId] ?: ActuadorState(cuartelId)
        val actuadorApagado = actuadorActual.copy(antiHeladasActivo = false)

        ejecutarSimulacionConActuadorMySQL(cuartelId, req, actuadorApagado)
    }

    fun simularBajaHumedadCuartel(cuartelId: String) {
        val actual = _telemetriaMap.value[cuartelId] ?: return
        val req = SimularCuartelRequest(
            temperatura = actual.temperatura,
            humedadSuelo = "18 %",
            caudal = "5 L/min",
            humedadRelativa = actual.humedadRelativa,
            estadoGlobal = "Baja Humedad Crítica en Suelo",
            tieneRiesgo = true
        )
        val actuadorActual = _actuadoresMap.value[cuartelId] ?: ActuadorState(cuartelId)
        val actuadorApagado = actuadorActual.copy(valvulaAbierta = false)

        ejecutarSimulacionConActuadorMySQL(cuartelId, req, actuadorApagado)
    }

    fun simularBajoEstanqueCuartel(cuartelId: String) {
        val actual = _telemetriaMap.value[cuartelId] ?: return
        val req = SimularCuartelRequest(
            temperatura = actual.temperatura,
            humedadSuelo = actual.humedadSuelo,
            caudal = "0 L/min",
            humedadRelativa = actual.humedadRelativa,
            estadoGlobal = "Bajo Nivel de Estanque",
            tieneRiesgo = true
        )
        val actuadorActual = _actuadoresMap.value[cuartelId] ?: ActuadorState(cuartelId)
        val actuadorApagado = actuadorActual.copy(bombaEncendida = false)

        ejecutarSimulacionConActuadorMySQL(cuartelId, req, actuadorApagado)
    }

    private fun ejecutarSimulacionConActuadorMySQL(
        cuartelId: String,
        req: SimularCuartelRequest,
        nuevoActuador: ActuadorState
    ) {
        scope.launch {
            try {
                api.simularCuartel(cuartelId, req)
                api.actualizarActuador(cuartelId, nuevoActuador)
                sincronizarTodoDesdeMySQL()
            } catch (e: Exception) {
                _isOffline.value = true
            }
        }
    }

    fun restablecerCuartel(cuartelId: String) {
        val req = SimularCuartelRequest(
            temperatura = "19.5 °C",
            humedadSuelo = "65 %",
            caudal = "45 L/min",
            humedadRelativa = "55 %",
            estadoGlobal = "Estado OK",
            tieneRiesgo = false
        )
        val actuadorApagado = ActuadorState(
            cuartelId = cuartelId,
            bombaEncendida = false,
            valvulaAbierta = false,
            antiHeladasActivo = false
        )
        ejecutarSimulacionConActuadorMySQL(cuartelId, req, actuadorApagado)
    }

    fun registrarVisitaTerreno(cuartel: String, lat: Double, lng: Double) {
        val formato = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
        val fecha = formato.format(Date())
        scope.launch {
            try {
                api.registrarVisita(VisitaGps(cuartel = cuartel, latitud = lat, longitud = lng, fechaHora = fecha))
                sincronizarTodoDesdeMySQL()
            } catch (e: Exception) {
                _isOffline.value = true
            }
        }
    }

    fun marcarAlertaAtendida(cuartel: String, titulo: String, fechaHora: String) {
        scope.launch {
            try {
                api.registrarAlertaHistorial(AlertaHistorialRequest(titulo, cuartel, fechaHora))
                sincronizarTodoDesdeMySQL()
            } catch (e: Exception) {
                _isOffline.value = true
            }
        }
    }

    // --- Actuadores en MySQL (Solucionan la alerta al activarse) ---
    fun toggleBomba(cuartelId: String) {
        val actual = _actuadoresMap.value[cuartelId] ?: ActuadorState(cuartelId)
        val nuevoEncendido = !actual.bombaEncendida
        val nuevoActuador = actual.copy(bombaEncendida = nuevoEncendido)

        val teleActual = _telemetriaMap.value[cuartelId]
        val teleNormalizada = if (nuevoEncendido && teleActual != null && teleActual.estadoGlobal.contains("Estanque")) {
            SimularCuartelRequest(
                temperatura = teleActual.temperatura,
                humedadSuelo = teleActual.humedadSuelo,
                caudal = "45 L/min",
                humedadRelativa = teleActual.humedadRelativa,
                estadoGlobal = "Estado OK",
                tieneRiesgo = false
            )
        } else null

        actualizarActuadorYMitigarMySQL(cuartelId, nuevoActuador, teleNormalizada)
    }

    fun toggleValvula(cuartelId: String) {
        val actual = _actuadoresMap.value[cuartelId] ?: ActuadorState(cuartelId)
        val nuevoAbierta = !actual.valvulaAbierta
        val nuevoActuador = actual.copy(valvulaAbierta = nuevoAbierta)

        val teleActual = _telemetriaMap.value[cuartelId]
        val teleNormalizada = if (nuevoAbierta && teleActual != null && teleActual.estadoGlobal.contains("Humedad")) {
            SimularCuartelRequest(
                temperatura = teleActual.temperatura,
                humedadSuelo = "65 %",
                caudal = "40 L/min",
                humedadRelativa = teleActual.humedadRelativa,
                estadoGlobal = "Estado OK",
                tieneRiesgo = false
            )
        } else null

        actualizarActuadorYMitigarMySQL(cuartelId, nuevoActuador, teleNormalizada)
    }

    fun toggleAntiHeladas(cuartelId: String) {
        val actual = _actuadoresMap.value[cuartelId] ?: ActuadorState(cuartelId)
        val nuevoActivo = !actual.antiHeladasActivo
        val nuevoActuador = actual.copy(antiHeladasActivo = nuevoActivo)

        val teleActual = _telemetriaMap.value[cuartelId]
        val teleNormalizada = if (nuevoActivo && teleActual != null && teleActual.estadoGlobal.contains("Helada")) {
            SimularCuartelRequest(
                temperatura = "4.5 °C",
                humedadSuelo = teleActual.humedadSuelo,
                caudal = teleActual.caudal,
                humedadRelativa = teleActual.humedadRelativa,
                estadoGlobal = "Estado OK",
                tieneRiesgo = false
            )
        } else null

        actualizarActuadorYMitigarMySQL(cuartelId, nuevoActuador, teleNormalizada)
    }

    private fun actualizarActuadorYMitigarMySQL(
        cuartelId: String,
        nuevoState: ActuadorState,
        teleNormalizada: SimularCuartelRequest?
    ) {
        val mapaActual = _actuadoresMap.value.toMutableMap()
        mapaActual[cuartelId] = nuevoState
        _actuadoresMap.value = mapaActual

        scope.launch {
            try {
                api.actualizarActuador(cuartelId, nuevoState)
                if (teleNormalizada != null) {
                    api.simularCuartel(cuartelId, teleNormalizada)
                }
                sincronizarTodoDesdeMySQL()
            } catch (e: Exception) {
                _isOffline.value = true
            }
        }
    }
}