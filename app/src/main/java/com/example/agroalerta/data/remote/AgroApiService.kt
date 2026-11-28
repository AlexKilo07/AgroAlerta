package com.example.agroalerta.data.remote

import com.example.agroalerta.data.model.*
import com.example.agroalerta.data.repository.ActuadorState
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.*

interface AgroApiService {

    @POST("login")
    suspend fun login(@Body request: LoginRequest): LoginResponse

    @POST("register")
    suspend fun register(@Body request: RegisterRequest): GenericResponse

    @GET("telemetria")
    suspend fun obtenerTelemetria(): List<TelemetriaCuartel>

    @PUT("telemetria/{cuartelId}/sensor")
    suspend fun actualizarEstadoSensor(
        @Path("cuartelId") cuartelId: String,
        @Body request: UpdateSensorRequest
    ): GenericResponse

    @PUT("telemetria/{cuartelId}/simular")
    suspend fun simularCuartel(
        @Path("cuartelId") cuartelId: String,
        @Body request: SimularCuartelRequest
    ): GenericResponse

    @GET("actuadores")
    suspend fun obtenerActuadores(): List<ActuadorState>

    @PUT("actuadores/{cuartelId}")
    suspend fun actualizarActuador(
        @Path("cuartelId") cuartelId: String,
        @Body state: ActuadorState
    ): GenericResponse

    @GET("historial")
    suspend fun obtenerHistorial(): List<AlertaItem>

    @POST("historial")
    suspend fun registrarAlertaHistorial(@Body request: AlertaHistorialRequest): GenericResponse

    @GET("visitas")
    suspend fun obtenerVisitas(): List<VisitaGps>

    @POST("visitas")
    suspend fun registrarVisita(@Body visita: VisitaGps): GenericResponse
}

object RetrofitClient {
    // 10.0.2.2 apunta al localhost de tu PC desde el Emulador Android
    private const val BASE_URL = "http://192.168.1.38:3000/api/"

    val apiService: AgroApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(AgroApiService::class.java)
    }
}