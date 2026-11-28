const express = require('express');
const mysql = require('mysql2/promise');
const cors = require('cors');

const app = express();
app.use(cors());
app.use(express.json());

// Configuración de tu MySQL Workbench (Ajusta la contraseña si tienes una)
const pool = mysql.createPool({
    host: 'localhost',
    user: 'root',
    password: 'alexkilo1711', // <-- Pon aquí tu clave de MySQL Workbench si usas una
    database: 'agroalerta_db',
    waitForConnections: true,
    connectionLimit: 10
});

// 1. LOGIN
app.post('/api/login', async (req, res) => {
    const { usuario, password } = req.body;
    try {
        const [rows] = await pool.query(
            'SELECT id, nombre, usuario, rol, telefono FROM usuarios WHERE LOWER(usuario) = LOWER(?) AND password = ?',
            [usuario, password]
        );
        if (rows.length > 0) {
            res.json({ success: true, user: rows[0] });
        } else {
            res.status(401).json({ success: false, message: 'Credenciales incorrectas' });
        }
    } catch (err) {
        res.status(500).json({ success: false, message: err.message });
    }
});

// 2. REGISTRO DE NUEVO USUARIO
app.post('/api/register', async (req, res) => {
    const { nombre, usuario, password, rol, telefono } = req.body;
    try {
        await pool.query(
            'INSERT INTO usuarios (nombre, usuario, password, rol, telefono) VALUES (?, ?, ?, ?, ?)',
            [nombre, usuario, password, rol, telefono]
        );
        res.json({ success: true, message: 'Usuario registrado en MySQL' });
    } catch (err) {
        res.status(400).json({ success: false, message: 'El usuario ya existe o datos inválidos' });
    }
});

// 3. OBTENER TELEMETRÍA Y ESTADOS DE SENSORES
app.get('/api/telemetria', async (req, res) => {
    try {
        const [rows] = await pool.query('SELECT * FROM cuarteles_telemetria');
        const formateado = rows.map(r => ({
            cuartelId: r.cuartel_id,
            temperatura: r.temperatura,
            humedadSuelo: r.humedad_suelo,
            caudal: r.caudal,
            radiacionSolar: r.radiacion_solar,
            humedadRelativa: r.humedad_relativa,
            estadoGlobal: r.estado_global,
            tieneRiesgo: r.tiene_riesgo === 1,
            estadoSensorTemp: r.estado_sensor_temp,
            estadoSensorHumedad: r.estado_sensor_humedad,
            estadoSensorCaudal: r.estado_sensor_caudal,
            estadoSensorRadiacion: r.estado_sensor_radiacion
        }));
        res.json(formateado);
    } catch (err) {
        res.status(500).json({ error: err.message });
    }
});

// 4. ACTUALIZAR ESTADO DE SENSOR (Función exclusiva Técnico: 'OK', 'En mantención', 'Error')
app.put('/api/telemetria/:cuartelId/sensor', async (req, res) => {
    const { cuartelId } = req.params;
    const { campoSensor, nuevoEstado } = req.body; 
    // campoSensor: 'estado_sensor_temp' | 'estado_sensor_humedad' | 'estado_sensor_caudal' | 'estado_sensor_radiacion'
    const columnasPermitidas = ['estado_sensor_temp', 'estado_sensor_humedad', 'estado_sensor_caudal', 'estado_sensor_radiacion'];
    if (!columnasPermitidas.includes(campoSensor)) {
        return res.status(400).json({ error: 'Sensor no válido' });
    }
    try {
        await pool.query(`UPDATE cuarteles_telemetria SET ${campoSensor} = ? WHERE cuartel_id = ?`, [nuevoEstado, cuartelId]);
        res.json({ success: true });
    } catch (err) {
        res.status(500).json({ error: err.message });
    }
});

// 5. SIMULAR / RESTABLECER RIESGO EN CUARTEL
app.put('/api/telemetria/:cuartelId/simular', async (req, res) => {
    const { cuartelId } = req.params;
    const { temperatura, humedadSuelo, caudal, humedadRelativa, estadoGlobal, tieneRiesgo } = req.body;
    try {
        await pool.query(
            `UPDATE cuarteles_telemetria 
             SET temperatura = ?, humedad_suelo = ?, caudal = ?, humedad_relativa = ?, estado_global = ?, tiene_riesgo = ? 
             WHERE cuartel_id = ?`,
            [temperatura, humedadSuelo, caudal, humedadRelativa, estadoGlobal, tieneRiesgo ? 1 : 0, cuartelId]
        );
        res.json({ success: true });
    } catch (err) {
        res.status(500).json({ error: err.message });
    }
});

// 6. OBTENER ACTUADORES
app.get('/api/actuadores', async (req, res) => {
    try {
        const [rows] = await pool.query('SELECT * FROM actuadores');
        const formateado = rows.map(r => ({
            cuartelId: r.cuartel_id,
            bombaEncendida: r.bomba_encendida === 1,
            valvulaAbierta: r.valvula_abierta === 1,
            antiHeladasActivo: r.antiheladas_activo === 1
        }));
        res.json(formateado);
    } catch (err) {
        res.status(500).json({ error: err.message });
    }
});

// 7. ACTUALIZAR ACTUADORES (Función Supervisor)
app.put('/api/actuadores/:cuartelId', async (req, res) => {
    const { cuartelId } = req.params;
    const { bombaEncendida, valvulaAbierta, antiHeladasActivo } = req.body;
    try {
        await pool.query(
            'UPDATE actuadores SET bomba_encendida = ?, valvula_abierta = ?, antiheladas_activo = ? WHERE cuartel_id = ?',
            [bombaEncendida ? 1 : 0, valvulaAbierta ? 1 : 0, antiHeladasActivo ? 1 : 0, cuartelId]
        );
        res.json({ success: true });
    } catch (err) {
        res.status(500).json({ error: err.message });
    }
});

// 8. HISTORIAL ALERTAS (GET y POST)
app.get('/api/historial', async (req, res) => {
    try {
        const [rows] = await pool.query('SELECT * FROM alertas_historial ORDER BY id DESC');
        res.json(rows.map(r => ({
            id: r.id,
            titulo: r.titulo,
            cuartel: r.cuartel_id,
            fechaHora: r.fecha_hora,
            esCritica: r.titulo.includes('Helada') || r.titulo.includes('Crítica')
        })));
    } catch (err) {
        res.status(500).json({ error: err.message });
    }
});

app.post('/api/historial', async (req, res) => {
    const { titulo, cuartel, fechaHora } = req.body;
    try {
        await pool.query('INSERT INTO alertas_historial (titulo, cuartel_id, fecha_hora) VALUES (?, ?, ?)', [titulo, cuartel, fechaHora]);
        await pool.query('UPDATE cuarteles_telemetria SET tiene_riesgo = 0 WHERE cuartel_id = ?', [cuartel]);
        res.json({ success: true });
    } catch (err) {
        res.status(500).json({ error: err.message });
    }
});

// 9. VISITAS GPS (GET y POST)
app.get('/api/visitas', async (req, res) => {
    try {
        const [rows] = await pool.query('SELECT * FROM visitas_gps ORDER BY id DESC');
        res.json(rows.map(r => ({
            id: r.id,
            cuartel: r.cuartel,
            latitud: r.latitud,
            longitud: r.longitud,
            fechaHora: r.fecha_hora
        })));
    } catch (err) {
        res.status(500).json({ error: err.message });
    }
});

app.post('/api/visitas', async (req, res) => {
    const { cuartel, latitud, longitud, fechaHora } = req.body;
    try {
        await pool.query('INSERT INTO visitas_gps (cuartel, latitud, longitud, fecha_hora) VALUES (?, ?, ?, ?)', [cuartel, latitud, longitud, fechaHora]);
        res.json({ success: true });
    } catch (err) {
        res.status(500).json({ error: err.message });
    }
});

app.listen(3000, '0.0.0.0', () => {
    console.log('API AgroAlerta conectada a MySQL corriendo en puerto 3000');
});