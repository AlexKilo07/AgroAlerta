CREATE DATABASE IF NOT EXISTS agroalerta_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE agroalerta_db;

-- 1. Tabla de Usuarios (Soporte para Registro, Login y Roles de la Rúbrica)
CREATE TABLE usuarios (
    id INT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(100) NOT NULL,
    usuario VARCHAR(50) NOT NULL UNIQUE,
    password VARCHAR(100) NOT NULL,
    rol ENUM('Supervisor', 'Técnico', 'Gerente') NOT NULL,
    telefono VARCHAR(20) NOT NULL
);

-- Usuarios iniciales precargados para pruebas
INSERT INTO usuarios (nombre, usuario, password, rol, telefono) VALUES
('Andrea Soto', 'supervisor', '1234', 'Supervisor', '+56911111111'),
('Carlos Gómez', 'tecnico', '1234', 'Técnico', '+56922222222'),
('Roberto Díaz', 'gerente', '1234', 'Gerente', '+56933333333');

-- 2. Tabla de Telemetría y Estado Técnico de Sensores por Cuartel
CREATE TABLE cuarteles_telemetria (
    cuartel_id VARCHAR(50) PRIMARY KEY,
    temperatura VARCHAR(20) NOT NULL,
    humedad_suelo VARCHAR(20) NOT NULL,
    caudal VARCHAR(20) NOT NULL,
    radiacion_solar VARCHAR(20) NOT NULL,
    humedad_relativa VARCHAR(20) NOT NULL,
    estado_global VARCHAR(100) NOT NULL DEFAULT 'Estado OK',
    tiene_riesgo TINYINT(1) NOT NULL DEFAULT 0,
    -- Estados manipulables por el Técnico ('OK', 'En mantención', 'Error')
    estado_sensor_temp ENUM('OK', 'En mantención', 'Error') NOT NULL DEFAULT 'OK',
    estado_sensor_humedad ENUM('OK', 'En mantención', 'Error') NOT NULL DEFAULT 'OK',
    estado_sensor_caudal ENUM('OK', 'En mantención', 'Error') NOT NULL DEFAULT 'OK',
    estado_sensor_radiacion ENUM('OK', 'En mantención', 'Error') NOT NULL DEFAULT 'OK'
);

INSERT INTO cuarteles_telemetria 
(cuartel_id, temperatura, humedad_suelo, caudal, radiacion_solar, humedad_relativa, estado_global, tiene_riesgo, estado_sensor_temp, estado_sensor_humedad) 
VALUES
('Cuartel 1', '18.5 °C', '65 %', '45 L/min', '650 W/m²', '55 %', 'Estado OK', 0, 'OK', 'OK'),
('Cuartel 2', '20.1 °C', '62 %', '42 L/min', '680 W/m²', '52 %', 'Estado OK', 0, 'OK', 'OK'),
('Cuartel 3', '-1.5 °C', '70 %', '38 L/min', '410 W/m²', '88 %', 'Riesgo de Helada Crítica', 1, 'Error', 'OK'),
('Cuartel 4', '23.4 °C', '22 %', '12 L/min', '740 W/m²', '40 %', 'Baja Humedad Crítica en Suelo', 1, 'OK', 'En mantención');

-- 3. Tabla de Actuadores por Cuartel
CREATE TABLE actuadores (
    cuartel_id VARCHAR(50) PRIMARY KEY,
    bomba_encendida TINYINT(1) NOT NULL DEFAULT 0,
    valvula_abierta TINYINT(1) NOT NULL DEFAULT 0,
    antiheladas_activo TINYINT(1) NOT NULL DEFAULT 0
);

INSERT INTO actuadores (cuartel_id, bomba_encendida, valvula_abierta, antiheladas_activo) VALUES
('Cuartel 1', 0, 0, 0),
('Cuartel 2', 0, 0, 0),
('Cuartel 3', 0, 0, 0),
('Cuartel 4', 0, 0, 0);

-- 4. Tabla de Historial de Alertas Atendidas
CREATE TABLE alertas_historial (
    id INT AUTO_INCREMENT PRIMARY KEY,
    titulo VARCHAR(100) NOT NULL,
    cuartel_id VARCHAR(50) NOT NULL,
    fecha_hora VARCHAR(50) NOT NULL
);

-- 5. Tabla de Visitas Técnicas GPS
CREATE TABLE visitas_gps (
    id INT AUTO_INCREMENT PRIMARY KEY,
    cuartel VARCHAR(50) NOT NULL,
    latitud DOUBLE NOT NULL,
    longitud DOUBLE NOT NULL,
    fecha_hora VARCHAR(50) NOT NULL
);