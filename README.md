# AgroAlerta - Sistema de Monitoreo y Control Agrícola

Aplicación móvil nativa desarrollada en **Android (Kotlin + Jetpack Compose)** conectada a una arquitectura cliente-servidor mediante una **API REST en Node.js / Express** y base de datos relacional **MySQL**.

---

## 📋 Requisitos Previos en un PC Nuevo

Antes de clonar y ejecutar el proyecto, asegúrate de contar con las siguientes herramientas instaladas:

1. **Git**: Para clonar el repositorio y gestionar las ramas.
2. **MySQL Server & MySQL Workbench** (o XAMPP / Laragon): Motor de base de datos relacional corriendo en el puerto `3306`.
3. **Node.js (v18 LTS o superior)**: Entorno de ejecución para levantar el servidor puente (`backend/server.js`).
4. **Android Studio (Ladybug o superior)**: Con SDK de Android 34/35 instalado.

---

## 🚀 Guía Paso a Paso para Arrancar el Proyecto

### Paso 1: Clonar el Repositorio y Seleccionar la Rama
Abre una terminal (PowerShell, CMD o Git Bash) en la carpeta donde deseas alojar el proyecto y ejecuta:

```bash
git clone https://github.com/AlexKilo07/AgroAlerta.git
cd AgroAlerta
git checkout evaluacion-3-mysql
```

---

### Paso 2: Configurar la Base de Datos en MySQL Workbench
1. Abre **MySQL Workbench** e inicia sesión en tu instancia local (`127.0.0.1:3306`).
2. Ve a **File > Open SQL Script...** y selecciona el archivo ubicado en:
   ```text
   AgroAlerta/backend/agroalerta_db.sql
   ```
3. Presiona el ícono del **rayo (⚡)** para ejecutar todo el script.
4. Haz clic en el ícono de **Actualizar (Refresh)** en el panel izquierdo *Schemas* y verifica que se haya creado la base de datos **`agroalerta_db`** con las siguientes 5 tablas:
   * `usuarios`
   * `cuarteles_telemetria`
   * `actuadores`
   * `alertas_historial`
   * `visitas_gps`

---

### Paso 3: Configurar y Encender el Servidor Backend (Node.js)
1. Abre una terminal dentro de la carpeta `backend`:
   ```bash
   cd backend
   ```
2. Instala las dependencias necesarias (`express`, `mysql2`, `cors`):
   ```bash
   npm install
   ```
3. Abre el archivo `backend/server.js` con cualquier editor de texto y verifica que las credenciales de conexión a MySQL coincidan con las del PC nuevo:
   ```javascript
   const db = mysql.createPool({
       host: 'localhost',
       user: 'root',
       password: '', // Cambia esto si tu MySQL local tiene contraseña (ej. 'root')
       database: 'agroalerta_db'
   });
   ```
4. Inicia el servidor API REST:
   ```bash
   node server.js
   ```
   > **Verificación:** La consola debe imprimir: `API AgroAlerta conectada a MySQL corriendo en puerto 3000`. Puedes comprobarlo abriendo `http://localhost:3000/api/telemetria` en el navegador del PC.

---

### Paso 4: Configurar la Red en Android Studio (Emulador vs. Celular Físico)
Abre la carpeta raíz **`AgroAlerta`** en **Android Studio**, espera a que finalice la sincronización de Gradle y abre el archivo:
```text
app/src/main/java/com/example/agroalerta/data/remote/AgroApiService.kt
```

Ajusta la constante `BASE_URL` en `RetrofitClient` según el dispositivo donde ejecutarás la aplicación:

#### Opción A: Usando el Emulador de Android Studio
Usa la IP especial `10.0.2.2`, que redirige automáticamente al `localhost` del PC:
```kotlin
private const val BASE_URL = "http://10.0.2.2:3000/api/"
```

#### Opción B: Usando un Teléfono Android Físico por Wi-Fi
1. Asegúrate de que el PC y el teléfono estén conectados a la **misma red Wi-Fi**.
2. En la terminal del PC ejecuta `ipconfig` (Windows) o `ifconfig` (Mac/Linux) y copia tu **Dirección IPv4** (ejemplo: `192.168.1.38`).
3. Coloca esa IP manteniendo el puerto `:3000`:
   ```kotlin
   private const val BASE_URL = "http://192.168.1.38:3000/api/"
   ```
4. **Firewall de Windows**: Si el teléfono no logra conectarse por bloqueo del Firewall, abre PowerShell como Administrador en el PC y ejecuta:
   ```powershell
   New-NetFirewallRule -DisplayName "Node AgroAlerta 3000" -Direction Inbound -LocalPort 3000 -Protocol TCP -Action Allow
   ```

#### Opción C: Usando un Teléfono Android Físico por Cable USB (Si el Wi-Fi bloquea conexiones)
Si estás en una red institucional/universitaria que bloquea el tráfico entre dispositivos:
1. Configura `BASE_URL` como `http://localhost:3000/api/`.
2. Conecta el teléfono por cable USB con la **Depuración USB** activada y ejecuta en la terminal de Android Studio:
   ```bash
   adb reverse tcp:3000 tcp:3000
   ```

---

### Paso 5: Compilar y Ejecutar la Aplicación
1. En Android Studio, selecciona tu emulador o dispositivo físico en la barra superior.
2. Presiona el botón verde **Run (`▶`)**.

---

## 🔐 Credenciales de Prueba y Roles del Sistema

La base de datos incluye tres usuarios precargados para validar los permisos y vistas diferenciadas de cada rol (también puedes registrar nuevos usuarios desde la pantalla de Login):

| Rol | Usuario | Contraseña | Permisos y Funcionalidades Principales |
| :--- | :--- | :--- | :--- |
| **Supervisor** | `supervisor` | `1234` | Acceso total: visualiza parámetros numéricos de sensores, controla actuadores (Bomba, Válvula, Anti-Heladas), registra visitas GPS, simula eventos y gestiona alertas. |
| **Técnico** | `tecnico` | `1234` | Mantenimiento en terreno: visualiza cuarteles y cambia el estado de cada sensor (`OK`, `En mantención`, `Error`). Los actuadores están en modo solo lectura. |
| **Gerente** | `gerente` | `1234` | Vista ejecutiva: visualiza únicamente el estado global del predio, promedios generales y centro de control operativo (sin acceso a manipular cuarteles ni actuadores). |

> **Nota sobre Alertas y Mitigación:** Todos los roles tienen acceso a la pestaña **Alertas** para enviar notificaciones por **SMS** o iniciar **Llamadas** de emergencia. Cuando se simula un riesgo en un cuartel (Helada, Baja Humedad o Estanque Bajo), su actuador asociado se desactiva automáticamente y la alerta se resuelve al volver a activarlo desde el panel del Supervisor.