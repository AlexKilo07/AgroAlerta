package com.example.agroalerta.data.local

import android.content.Context

object SessionManager {
    private const val PREF_NAME = "AgroAlertaSession"
    private const val KEY_LOGIN_TIME = "login_time"
    private const val KEY_USER_NAME = "user_name"
    private const val KEY_USER_ROLE = "user_role"
    private const val KEY_USER_PHONE = "user_phone"
    private const val KEY_PUSH = "push_notifications_enabled"
    private const val SESSION_DURATION_MS = 60 * 60 * 1000L // 1 hora

    fun guardarSesion(context: Context, nombre: String, rol: String, telefono: String) {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        prefs.edit().apply {
            putLong(KEY_LOGIN_TIME, System.currentTimeMillis())
            putString(KEY_USER_NAME, nombre)
            putString(KEY_USER_ROLE, rol)
            putString(KEY_USER_PHONE, telefono)
            apply()
        }
    }

    fun esSesionValida(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val loginTime = prefs.getLong(KEY_LOGIN_TIME, 0L)
        if (loginTime == 0L) return false
        return (System.currentTimeMillis() - loginTime) < SESSION_DURATION_MS
    }

    fun obtenerUsuarioNombre(context: Context): String =
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(KEY_USER_NAME, "Usuario") ?: "Usuario"

    fun obtenerUsuarioRol(context: Context): String =
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(KEY_USER_ROLE, "Supervisor") ?: "Supervisor"

    fun obtenerUsuarioTelefono(context: Context): String =
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(KEY_USER_PHONE, "+56911111111") ?: "+56911111111"

    fun guardarNotificacionesPush(context: Context, activado: Boolean) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_PUSH, activado).apply()
    }

    fun obtenerNotificacionesPush(context: Context): Boolean =
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_PUSH, true)

    fun cerrarSesion(context: Context) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit().clear().apply()
    }
}