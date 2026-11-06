-- Datos históricos reproducibles para Analítica, Reportes y Predicciones.
-- Carga 24 envíos TEST-HIST-* (enero a noviembre de 2026) con fechas reales,
-- atrasos deliberados, tramos con operadores/proveedores, contenedores con
-- asignaciones cerradas y efectos financieros equivalentes a la generación.
-- Patrones intencionales:
--   * Cliente 9002 -> Portugal (Lisboa): siempre se atrasa.
--   * Ruta Rosario -> Santos (Brasil): atrasos frecuentes e incidentes.
--   * Mendoza -> Santiago (Chile) y vuelos a Miami: puntuales.
--   * Operador 9104 (tramos marítimos): concentra las demoras.
-- Es autónomo (crea sus maestros si faltan) e idempotente para TEST-HIST-*.
-- Generado a partir de un único conjunto de datos compartido con
-- seed-analitica-neo4j.cypher y seed-analitica-mongodb.js.

BEGIN;

INSERT INTO tercero (id_tercero, tipo_persona, razon_social, cuit, email, telefono, direccion, pais, estado)
VALUES
    (9001, 'JURIDICA', 'Cliente de Prueba Logistica 1', '20-90010001-7', 'cliente.test.1@logistica.local', '11-4900-9001', 'Av. Cliente 9001', 'Argentina', 'ACTIVO'),
    (9002, 'JURIDICA', 'Cliente de Prueba Logistica 2', '20-90010002-6', 'cliente.test.2@logistica.local', '11-4900-9002', 'Av. Cliente 9002', 'Argentina', 'ACTIVO'),
    (9003, 'JURIDICA', 'Cliente de Prueba Logistica 3', '20-90010003-5', 'cliente.test.3@logistica.local', '11-4900-9003', 'Av. Cliente 9003', 'Argentina', 'ACTIVO'),
    (9004, 'JURIDICA', 'Cliente de Prueba Logistica 4', '20-90010004-4', 'cliente.test.4@logistica.local', '261-490-9004', 'Av. Cliente 9004', 'Argentina', 'ACTIVO'),
    (9101, 'JURIDICA', 'Proveedor de Transporte Test 1', '30-91010001-9', 'tercero.test.9101@logistica.local', '11-4900-9101', 'Av. Logistica 9101', 'Argentina', 'ACTIVO'),
    (9102, 'JURIDICA', 'Operador Logistico Test 1', '30-91020001-8', 'tercero.test.9102@logistica.local', '11-4900-9102', 'Av. Logistica 9102', 'Argentina', 'ACTIVO'),
    (9103, 'JURIDICA', 'Proveedor de Transporte Test 2', '30-91030001-7', 'tercero.test.9103@logistica.local', '11-4900-9103', 'Av. Logistica 9103', 'Argentina', 'ACTIVO'),
    (9104, 'JURIDICA', 'Operador Logistico Test 2', '30-91040001-6', 'tercero.test.9104@logistica.local', '11-4900-9104', 'Av. Logistica 9104', 'Argentina', 'ACTIVO'),
    (9105, 'JURIDICA', 'Aerolinea de Carga Test', '30-91050001-5', 'tercero.test.9105@logistica.local', '11-4900-9105', 'Av. Logistica 9105', 'Argentina', 'ACTIVO'),
    (9106, 'JURIDICA', 'Operador Logistico Test 3', '30-91060001-4', 'tercero.test.9106@logistica.local', '11-4900-9106', 'Av. Logistica 9106', 'Argentina', 'ACTIVO'),
    (9107, 'JURIDICA', 'Ferrocarril de Carga Test', '30-91070001-3', 'tercero.test.9107@logistica.local', '11-4900-9107', 'Av. Logistica 9107', 'Argentina', 'ACTIVO')
ON CONFLICT (id_tercero) DO NOTHING;

INSERT INTO tercero_rol (id_tercero, rol)
VALUES (9001, 'CLIENTE'), (9002, 'CLIENTE'), (9003, 'CLIENTE'), (9004, 'CLIENTE'), (9101, 'PROVEEDOR'), (9102, 'OPERADOR_LOGISTICO'), (9103, 'PROVEEDOR'), (9104, 'OPERADOR_LOGISTICO'), (9105, 'PROVEEDOR'), (9106, 'OPERADOR_LOGISTICO'), (9107, 'PROVEEDOR')
ON CONFLICT (id_tercero, rol) DO NOTHING;

INSERT INTO contenedor (id_contenedor, codigo_internacional, tipo, capacidad, estado)
VALUES
    ('TEST-HIST-CONT-01', 'THSU0000011', 'REFRIGERADO', '40T', 'ACTIVO'),
    ('TEST-HIST-CONT-02', 'THSU0000022', 'SECO', '40T', 'ACTIVO'),
    ('TEST-HIST-CONT-03', 'THSU0000033', 'REFRIGERADO', '20T', 'ACTIVO'),
    ('TEST-HIST-CONT-04', 'THSU0000044', 'SECO', '20T', 'ACTIVO'),
    ('TEST-HIST-CONT-05', 'THSU0000055', 'REFRIGERADO', '40T', 'ACTIVO')
ON CONFLICT (id_contenedor) DO NOTHING;

INSERT INTO sensor (id_sensor, numero_serie, tipo, fabricante, modelo, fecha_instalacion, estado_actual, bateria_actual)
VALUES
    ('TEST-HIST-SENS-011', 'THS-SER-011', 'TEMPERATURA', 'Sensor Test', 'HIST-TEM', TIMESTAMP '2025-12-01 00:00:00', 'ACTIVO', 80.00),
    ('TEST-HIST-SENS-012', 'THS-SER-012', 'GPS', 'Sensor Test', 'HIST-GPS', TIMESTAMP '2025-12-01 00:00:00', 'ACTIVO', 80.00),
    ('TEST-HIST-SENS-021', 'THS-SER-021', 'HUMEDAD', 'Sensor Test', 'HIST-HUM', TIMESTAMP '2025-12-01 00:00:00', 'ACTIVO', 80.00),
    ('TEST-HIST-SENS-022', 'THS-SER-022', 'GPS', 'Sensor Test', 'HIST-GPS', TIMESTAMP '2025-12-01 00:00:00', 'ACTIVO', 80.00),
    ('TEST-HIST-SENS-031', 'THS-SER-031', 'TEMPERATURA', 'Sensor Test', 'HIST-TEM', TIMESTAMP '2025-12-01 00:00:00', 'ACTIVO', 80.00),
    ('TEST-HIST-SENS-032', 'THS-SER-032', 'GPS', 'Sensor Test', 'HIST-GPS', TIMESTAMP '2025-12-01 00:00:00', 'ACTIVO', 80.00),
    ('TEST-HIST-SENS-041', 'THS-SER-041', 'HUMEDAD', 'Sensor Test', 'HIST-HUM', TIMESTAMP '2025-12-01 00:00:00', 'ACTIVO', 80.00),
    ('TEST-HIST-SENS-042', 'THS-SER-042', 'GPS', 'Sensor Test', 'HIST-GPS', TIMESTAMP '2025-12-01 00:00:00', 'ACTIVO', 80.00),
    ('TEST-HIST-SENS-051', 'THS-SER-051', 'TEMPERATURA', 'Sensor Test', 'HIST-TEM', TIMESTAMP '2025-12-01 00:00:00', 'ACTIVO', 80.00),
    ('TEST-HIST-SENS-052', 'THS-SER-052', 'GPS', 'Sensor Test', 'HIST-GPS', TIMESTAMP '2025-12-01 00:00:00', 'ACTIVO', 80.00)
ON CONFLICT (id_sensor) DO NOTHING;

INSERT INTO contenedor_sensor (id_contenedor, id_sensor, fecha_desde)
VALUES
    ('TEST-HIST-CONT-01', 'TEST-HIST-SENS-011', TIMESTAMP '2025-12-01 00:00:00'),
    ('TEST-HIST-CONT-01', 'TEST-HIST-SENS-012', TIMESTAMP '2025-12-01 00:00:00'),
    ('TEST-HIST-CONT-02', 'TEST-HIST-SENS-021', TIMESTAMP '2025-12-01 00:00:00'),
    ('TEST-HIST-CONT-02', 'TEST-HIST-SENS-022', TIMESTAMP '2025-12-01 00:00:00'),
    ('TEST-HIST-CONT-03', 'TEST-HIST-SENS-031', TIMESTAMP '2025-12-01 00:00:00'),
    ('TEST-HIST-CONT-03', 'TEST-HIST-SENS-032', TIMESTAMP '2025-12-01 00:00:00'),
    ('TEST-HIST-CONT-04', 'TEST-HIST-SENS-041', TIMESTAMP '2025-12-01 00:00:00'),
    ('TEST-HIST-CONT-04', 'TEST-HIST-SENS-042', TIMESTAMP '2025-12-01 00:00:00'),
    ('TEST-HIST-CONT-05', 'TEST-HIST-SENS-051', TIMESTAMP '2025-12-01 00:00:00'),
    ('TEST-HIST-CONT-05', 'TEST-HIST-SENS-052', TIMESTAMP '2025-12-01 00:00:00')
ON CONFLICT (id_contenedor, id_sensor, fecha_desde) DO NOTHING;

DELETE FROM pago p USING factura f
WHERE p.id_factura = f.id_factura AND p.fecha_emision_factura = f.fecha_emision
  AND f.id_envio LIKE 'TEST-HIST-%';
DELETE FROM movimiento_cuenta WHERE id_envio LIKE 'TEST-HIST-%';
DELETE FROM factura_detalle WHERE id_envio LIKE 'TEST-HIST-%';
DELETE FROM factura WHERE id_envio LIKE 'TEST-HIST-%';
DELETE FROM tramo WHERE id_envio LIKE 'TEST-HIST-%';
DELETE FROM envio_contenedor WHERE id_envio LIKE 'TEST-HIST-%';
DELETE FROM envio WHERE id_envio LIKE 'TEST-HIST-%';

INSERT INTO envio (id_envio, id_cliente, codigo_seguimiento, fecha_creacion,
                   fecha_despacho_planificada, fecha_despacho_real,
                   fecha_entrega_planificada, fecha_entrega_real,
                   origen, origen_pais, destino, destino_pais, estado, prioridad,
                   peso, volumen, costo_total, fecha_ultima_actualizacion)
VALUES
    ('TEST-HIST-001', 9001, 'TEST-HTRACK-001', DATE '2026-01-05', TIMESTAMP '2026-01-07 00:00:00', TIMESTAMP '2026-01-07 00:00:00', TIMESTAMP '2026-01-27 00:00:00', TIMESTAMP '2026-01-27 00:00:00', 'Buenos Aires', 'Argentina', 'Madrid', 'España', 'ENTREGADO', 'NORMAL', 10750.000, 44.000, 4063.50, TIMESTAMP '2026-01-27 00:00:00'),
    ('TEST-HIST-002', 9001, 'TEST-HTRACK-002', DATE '2026-02-10', TIMESTAMP '2026-02-12 00:00:00', TIMESTAMP '2026-02-12 00:00:00', TIMESTAMP '2026-03-04 00:00:00', TIMESTAMP '2026-03-05 00:00:00', 'Buenos Aires', 'Argentina', 'Madrid', 'España', 'ENTREGADO', 'NORMAL', 11500.000, 48.000, 4131.00, TIMESTAMP '2026-03-05 00:00:00'),
    ('TEST-HIST-003', 9001, 'TEST-HTRACK-003', DATE '2026-03-02', TIMESTAMP '2026-03-04 00:00:00', TIMESTAMP '2026-03-04 00:00:00', TIMESTAMP '2026-03-13 00:00:00', TIMESTAMP '2026-03-17 00:00:00', 'Rosario', 'Argentina', 'Santos', 'Brasil', 'ENTREGADO', 'ALTA', 12250.000, 40.000, 3334.50, TIMESTAMP '2026-03-17 00:00:00'),
    ('TEST-HIST-004', 9001, 'TEST-HTRACK-004', DATE '2026-04-06', TIMESTAMP '2026-04-08 00:00:00', TIMESTAMP '2026-04-08 00:00:00', TIMESTAMP '2026-04-11 00:00:00', TIMESTAMP '2026-04-11 00:00:00', 'Buenos Aires', 'Argentina', 'Miami', 'Estados Unidos', 'ENTREGADO', 'URGENTE', 10000.000, 44.000, 5103.00, TIMESTAMP '2026-04-11 00:00:00'),
    ('TEST-HIST-005', 9001, 'TEST-HTRACK-005', DATE '2026-06-01', TIMESTAMP '2026-06-03 00:00:00', TIMESTAMP '2026-06-03 00:00:00', TIMESTAMP '2026-06-23 00:00:00', TIMESTAMP '2026-06-23 00:00:00', 'Buenos Aires', 'Argentina', 'Madrid', 'España', 'ENTREGADO', 'NORMAL', 10750.000, 48.000, 3996.00, TIMESTAMP '2026-06-23 00:00:00'),
    ('TEST-HIST-006', 9001, 'TEST-HTRACK-006', DATE '2026-07-06', TIMESTAMP '2026-07-08 00:00:00', TIMESTAMP '2026-07-08 00:00:00', TIMESTAMP '2026-07-17 00:00:00', TIMESTAMP '2026-07-20 00:00:00', 'Rosario', 'Argentina', 'Santos', 'Brasil', 'ENTREGADO', 'ALTA', 11500.000, 40.000, 3199.50, TIMESTAMP '2026-07-20 00:00:00'),
    ('TEST-HIST-007', 9002, 'TEST-HTRACK-007', DATE '2026-01-12', TIMESTAMP '2026-01-14 00:00:00', TIMESTAMP '2026-01-14 00:00:00', TIMESTAMP '2026-02-05 00:00:00', TIMESTAMP '2026-02-10 00:00:00', 'Cordoba', 'Argentina', 'Lisboa', 'Portugal', 'ENTREGADO', 'NORMAL', 6250.000, 26.000, 4293.00, TIMESTAMP '2026-02-10 00:00:00'),
    ('TEST-HIST-008', 9002, 'TEST-HTRACK-008', DATE '2026-04-13', TIMESTAMP '2026-04-15 00:00:00', TIMESTAMP '2026-04-15 00:00:00', TIMESTAMP '2026-05-07 00:00:00', TIMESTAMP '2026-05-11 00:00:00', 'Cordoba', 'Argentina', 'Lisboa', 'Portugal', 'ENTREGADO', 'NORMAL', 4000.000, 30.000, 4360.50, TIMESTAMP '2026-05-11 00:00:00'),
    ('TEST-HIST-009', 9002, 'TEST-HTRACK-009', DATE '2026-07-13', TIMESTAMP '2026-07-15 00:00:00', TIMESTAMP '2026-07-15 00:00:00', TIMESTAMP '2026-08-06 00:00:00', TIMESTAMP '2026-08-12 00:00:00', 'Cordoba', 'Argentina', 'Lisboa', 'Portugal', 'ENTREGADO', 'ALTA', 4750.000, 22.000, 4428.00, TIMESTAMP '2026-08-12 00:00:00'),
    ('TEST-HIST-010', 9002, 'TEST-HTRACK-010', DATE '2026-05-04', TIMESTAMP '2026-05-06 00:00:00', TIMESTAMP '2026-05-06 00:00:00', TIMESTAMP '2026-05-26 00:00:00', TIMESTAMP '2026-05-26 00:00:00', 'Buenos Aires', 'Argentina', 'Madrid', 'España', 'ENTREGADO', 'NORMAL', 5500.000, 26.000, 3996.00, TIMESTAMP '2026-05-26 00:00:00'),
    ('TEST-HIST-011', 9003, 'TEST-HTRACK-011', DATE '2026-02-02', TIMESTAMP '2026-02-04 00:00:00', TIMESTAMP '2026-02-04 00:00:00', TIMESTAMP '2026-02-28 00:00:00', TIMESTAMP '2026-03-02 00:00:00', 'Buenos Aires', 'Argentina', 'Paris', 'Francia', 'ENTREGADO', 'NORMAL', 3750.000, 17.000, 5069.25, TIMESTAMP '2026-03-02 00:00:00'),
    ('TEST-HIST-012', 9003, 'TEST-HTRACK-012', DATE '2026-06-15', TIMESTAMP '2026-06-17 00:00:00', TIMESTAMP '2026-06-17 00:00:00', TIMESTAMP '2026-07-11 00:00:00', TIMESTAMP '2026-07-11 00:00:00', 'Buenos Aires', 'Argentina', 'Paris', 'Francia', 'ENTREGADO', 'NORMAL', 1500.000, 9.000, 5170.50, TIMESTAMP '2026-07-11 00:00:00'),
    ('TEST-HIST-013', 9003, 'TEST-HTRACK-013', DATE '2026-08-03', TIMESTAMP '2026-08-05 00:00:00', TIMESTAMP '2026-08-05 00:00:00', TIMESTAMP '2026-08-08 00:00:00', TIMESTAMP '2026-08-08 00:00:00', 'Buenos Aires', 'Argentina', 'Miami', 'Estados Unidos', 'ENTREGADO', 'URGENTE', 2250.000, 13.000, 5035.50, TIMESTAMP '2026-08-08 00:00:00'),
    ('TEST-HIST-014', 9004, 'TEST-HTRACK-014', DATE '2026-01-19', TIMESTAMP '2026-01-21 00:00:00', TIMESTAMP '2026-01-21 00:00:00', TIMESTAMP '2026-01-24 00:00:00', TIMESTAMP '2026-01-24 00:00:00', 'Mendoza', 'Argentina', 'Santiago', 'Chile', 'ENTREGADO', 'NORMAL', 8000.000, 38.000, 864.00, TIMESTAMP '2026-01-24 00:00:00'),
    ('TEST-HIST-015', 9004, 'TEST-HTRACK-015', DATE '2026-03-16', TIMESTAMP '2026-03-18 00:00:00', TIMESTAMP '2026-03-18 00:00:00', TIMESTAMP '2026-03-21 00:00:00', TIMESTAMP '2026-03-21 00:00:00', 'Mendoza', 'Argentina', 'Santiago', 'Chile', 'ENTREGADO', 'NORMAL', 8750.000, 30.000, 729.00, TIMESTAMP '2026-03-21 00:00:00'),
    ('TEST-HIST-016', 9004, 'TEST-HTRACK-016', DATE '2026-05-18', TIMESTAMP '2026-05-20 00:00:00', TIMESTAMP '2026-05-20 00:00:00', TIMESTAMP '2026-05-23 00:00:00', TIMESTAMP '2026-05-24 00:00:00', 'Mendoza', 'Argentina', 'Santiago', 'Chile', 'ENTREGADO', 'NORMAL', 6500.000, 34.000, 762.75, TIMESTAMP '2026-05-24 00:00:00'),
    ('TEST-HIST-017', 9004, 'TEST-HTRACK-017', DATE '2026-08-17', TIMESTAMP '2026-08-19 00:00:00', TIMESTAMP '2026-08-19 00:00:00', TIMESTAMP '2026-08-22 00:00:00', TIMESTAMP '2026-08-22 00:00:00', 'Mendoza', 'Argentina', 'Santiago', 'Chile', 'ENTREGADO', 'NORMAL', 7250.000, 38.000, 796.50, TIMESTAMP '2026-08-22 00:00:00'),
    ('TEST-HIST-018', 9004, 'TEST-HTRACK-018', DATE '2026-09-07', TIMESTAMP '2026-09-09 00:00:00', TIMESTAMP '2026-09-09 00:00:00', TIMESTAMP '2026-09-18 00:00:00', TIMESTAMP '2026-09-18 00:00:00', 'Rosario', 'Argentina', 'Santos', 'Brasil', 'ENTREGADO', 'NORMAL', 8000.000, 30.000, 3334.50, TIMESTAMP '2026-09-18 00:00:00'),
    ('TEST-HIST-019', 9003, 'TEST-HTRACK-019', DATE '2026-09-21', TIMESTAMP '2026-09-23 00:00:00', TIMESTAMP '2026-09-23 00:00:00', TIMESTAMP '2026-10-02 00:00:00', TIMESTAMP '2026-10-07 00:00:00', 'Rosario', 'Argentina', 'Santos', 'Brasil', 'ENTREGADO', 'ALTA', 3750.000, 13.000, 3402.00, TIMESTAMP '2026-10-07 00:00:00'),
    ('TEST-HIST-020', 9001, 'TEST-HTRACK-020', DATE '2026-09-14', TIMESTAMP '2026-09-16 00:00:00', TIMESTAMP '2026-09-16 00:00:00', TIMESTAMP '2026-10-06 00:00:00', TIMESTAMP '2026-10-06 00:00:00', 'Buenos Aires', 'Argentina', 'Madrid', 'España', 'ENTREGADO', 'NORMAL', 10000.000, 48.000, 3996.00, TIMESTAMP '2026-10-06 00:00:00'),
    ('TEST-HIST-021', 9002, 'TEST-HTRACK-021', DATE '2026-10-16', TIMESTAMP '2026-10-18 00:00:00', TIMESTAMP '2026-10-18 00:00:00', TIMESTAMP '2026-11-09 00:00:00', NULL, 'Cordoba', 'Argentina', 'Lisboa', 'Portugal', 'EN_TRANSITO', 'NORMAL', 4750.000, 22.000, 4225.50, TIMESTAMP '2026-11-04 12:00:00'),
    ('TEST-HIST-022', 9001, 'TEST-HTRACK-022', DATE '2026-10-12', TIMESTAMP '2026-10-14 00:00:00', TIMESTAMP '2026-10-14 00:00:00', TIMESTAMP '2026-10-23 00:00:00', NULL, 'Rosario', 'Argentina', 'Santos', 'Brasil', 'DEMORADO', 'ALTA', 11500.000, 44.000, 3267.00, TIMESTAMP '2026-11-04 12:00:00'),
    ('TEST-HIST-023', 9004, 'TEST-HTRACK-023', DATE '2026-11-01', TIMESTAMP '2026-11-03 00:00:00', TIMESTAMP '2026-11-03 00:00:00', TIMESTAMP '2026-11-06 00:00:00', NULL, 'Mendoza', 'Argentina', 'Santiago', 'Chile', 'EN_TRANSITO', 'NORMAL', 8750.000, 38.000, 830.25, TIMESTAMP '2026-11-04 12:00:00'),
    ('TEST-HIST-024', 9003, 'TEST-HTRACK-024', DATE '2026-05-25', TIMESTAMP '2026-05-27 00:00:00', NULL, TIMESTAMP '2026-05-30 00:00:00', NULL, 'Buenos Aires', 'Argentina', 'Miami', 'Estados Unidos', 'CANCELADO', 'NORMAL', 1500.000, 9.000, 5103.00, TIMESTAMP '2026-05-26 00:00:00');

INSERT INTO envio_contenedor (id_envio, id_contenedor, fecha_asignacion, fecha_desasignacion)
VALUES
    ('TEST-HIST-001', 'TEST-HIST-CONT-01', TIMESTAMP '2026-01-05 00:00:00', TIMESTAMP '2026-01-27 00:00:00'),
    ('TEST-HIST-002', 'TEST-HIST-CONT-04', TIMESTAMP '2026-02-10 00:00:00', TIMESTAMP '2026-03-05 00:00:00'),
    ('TEST-HIST-003', 'TEST-HIST-CONT-03', TIMESTAMP '2026-03-02 00:00:00', TIMESTAMP '2026-03-17 00:00:00'),
    ('TEST-HIST-004', 'TEST-HIST-CONT-02', TIMESTAMP '2026-04-06 00:00:00', TIMESTAMP '2026-04-11 00:00:00'),
    ('TEST-HIST-005', 'TEST-HIST-CONT-02', TIMESTAMP '2026-06-01 00:00:00', TIMESTAMP '2026-06-23 00:00:00'),
    ('TEST-HIST-006', 'TEST-HIST-CONT-03', TIMESTAMP '2026-07-06 00:00:00', TIMESTAMP '2026-07-20 00:00:00'),
    ('TEST-HIST-007', 'TEST-HIST-CONT-02', TIMESTAMP '2026-01-12 00:00:00', TIMESTAMP '2026-02-10 00:00:00'),
    ('TEST-HIST-008', 'TEST-HIST-CONT-05', TIMESTAMP '2026-04-13 00:00:00', TIMESTAMP '2026-05-11 00:00:00'),
    ('TEST-HIST-009', 'TEST-HIST-CONT-02', TIMESTAMP '2026-07-13 00:00:00', TIMESTAMP '2026-08-12 00:00:00'),
    ('TEST-HIST-010', 'TEST-HIST-CONT-04', TIMESTAMP '2026-05-04 00:00:00', TIMESTAMP '2026-05-26 00:00:00'),
    ('TEST-HIST-011', 'TEST-HIST-CONT-05', TIMESTAMP '2026-02-02 00:00:00', TIMESTAMP '2026-03-02 00:00:00'),
    ('TEST-HIST-012', 'TEST-HIST-CONT-04', TIMESTAMP '2026-06-15 00:00:00', TIMESTAMP '2026-07-11 00:00:00'),
    ('TEST-HIST-013', 'TEST-HIST-CONT-04', TIMESTAMP '2026-08-03 00:00:00', TIMESTAMP '2026-08-08 00:00:00'),
    ('TEST-HIST-014', 'TEST-HIST-CONT-03', TIMESTAMP '2026-01-19 00:00:00', TIMESTAMP '2026-01-24 00:00:00'),
    ('TEST-HIST-015', 'TEST-HIST-CONT-01', TIMESTAMP '2026-03-16 00:00:00', TIMESTAMP '2026-03-21 00:00:00'),
    ('TEST-HIST-016', 'TEST-HIST-CONT-02', TIMESTAMP '2026-05-18 00:00:00', TIMESTAMP '2026-05-24 00:00:00'),
    ('TEST-HIST-017', 'TEST-HIST-CONT-04', TIMESTAMP '2026-08-17 00:00:00', TIMESTAMP '2026-08-22 00:00:00'),
    ('TEST-HIST-018', 'TEST-HIST-CONT-02', TIMESTAMP '2026-09-07 00:00:00', TIMESTAMP '2026-09-18 00:00:00'),
    ('TEST-HIST-019', 'TEST-HIST-CONT-01', TIMESTAMP '2026-09-21 00:00:00', TIMESTAMP '2026-10-07 00:00:00'),
    ('TEST-HIST-020', 'TEST-HIST-CONT-04', TIMESTAMP '2026-09-14 00:00:00', TIMESTAMP '2026-10-06 00:00:00'),
    ('TEST-HIST-021', 'TEST-HIST-CONT-02', TIMESTAMP '2026-10-16 00:00:00', NULL),
    ('TEST-HIST-022', 'TEST-HIST-CONT-05', TIMESTAMP '2026-10-12 00:00:00', NULL),
    ('TEST-HIST-023', 'TEST-HIST-CONT-04', TIMESTAMP '2026-11-01 00:00:00', NULL),
    ('TEST-HIST-024', 'TEST-HIST-CONT-02', TIMESTAMP '2026-05-25 00:00:00', TIMESTAMP '2026-05-26 00:00:00');

INSERT INTO tramo (id_tramo, id_envio, orden, medio_transporte,
                   fecha_salida_planificada, fecha_salida_real,
                   fecha_llegada_estimada, fecha_llegada_real,
                   estado, costo, id_operador_logistico, id_proveedor,
                   costo_operador, costo_proveedor)
VALUES
    ('TEST-HIST-001-T1', 'TEST-HIST-001', 1, 'CAMION', TIMESTAMP '2026-01-07 00:00:00', TIMESTAMP '2026-01-07 00:00:00', TIMESTAMP '2026-01-08 00:00:00', TIMESTAMP '2026-01-08 00:00:00', 'COMPLETADO', 405.00, 9102, 9101, 243.00, 162.00),
    ('TEST-HIST-001-T2', 'TEST-HIST-001', 2, 'BARCO', TIMESTAMP '2026-01-09 00:00:00', TIMESTAMP '2026-01-09 00:00:00', TIMESTAMP '2026-01-27 00:00:00', TIMESTAMP '2026-01-27 00:00:00', 'COMPLETADO', 2605.00, 9104, 9103, 1563.00, 1042.00),
    ('TEST-HIST-002-T1', 'TEST-HIST-002', 1, 'CAMION', TIMESTAMP '2026-02-12 00:00:00', TIMESTAMP '2026-02-12 00:00:00', TIMESTAMP '2026-02-13 00:00:00', TIMESTAMP '2026-02-13 00:00:00', 'COMPLETADO', 430.00, 9102, 9101, 258.00, 172.00),
    ('TEST-HIST-002-T2', 'TEST-HIST-002', 2, 'BARCO', TIMESTAMP '2026-02-14 00:00:00', TIMESTAMP '2026-02-14 00:00:00', TIMESTAMP '2026-03-04 00:00:00', TIMESTAMP '2026-03-05 00:00:00', 'COMPLETADO', 2630.00, 9104, 9103, 1578.00, 1052.00),
    ('TEST-HIST-003-T1', 'TEST-HIST-003', 1, 'CAMION', TIMESTAMP '2026-03-04 00:00:00', TIMESTAMP '2026-03-04 00:00:00', TIMESTAMP '2026-03-06 00:00:00', TIMESTAMP '2026-03-06 00:00:00', 'COMPLETADO', 535.00, 9102, 9101, 321.00, 214.00),
    ('TEST-HIST-003-T2', 'TEST-HIST-003', 2, 'BARCO', TIMESTAMP '2026-03-07 00:00:00', TIMESTAMP '2026-03-07 00:00:00', TIMESTAMP '2026-03-13 00:00:00', TIMESTAMP '2026-03-17 00:00:00', 'COMPLETADO', 1935.00, 9104, 9103, 1161.00, 774.00),
    ('TEST-HIST-004-T1', 'TEST-HIST-004', 1, 'CAMION', TIMESTAMP '2026-04-08 00:00:00', TIMESTAMP '2026-04-08 00:00:00', TIMESTAMP '2026-04-09 00:00:00', TIMESTAMP '2026-04-09 00:00:00', 'COMPLETADO', 480.00, 9102, 9101, 288.00, 192.00),
    ('TEST-HIST-004-T2', 'TEST-HIST-004', 2, 'AVION', TIMESTAMP '2026-04-10 00:00:00', TIMESTAMP '2026-04-10 00:00:00', TIMESTAMP '2026-04-11 00:00:00', TIMESTAMP '2026-04-11 00:00:00', 'COMPLETADO', 3300.00, 9106, 9105, 1980.00, 1320.00),
    ('TEST-HIST-005-T1', 'TEST-HIST-005', 1, 'CAMION', TIMESTAMP '2026-06-03 00:00:00', TIMESTAMP '2026-06-03 00:00:00', TIMESTAMP '2026-06-04 00:00:00', TIMESTAMP '2026-06-04 00:00:00', 'COMPLETADO', 380.00, 9102, 9101, 228.00, 152.00),
    ('TEST-HIST-005-T2', 'TEST-HIST-005', 2, 'BARCO', TIMESTAMP '2026-06-05 00:00:00', TIMESTAMP '2026-06-05 00:00:00', TIMESTAMP '2026-06-23 00:00:00', TIMESTAMP '2026-06-23 00:00:00', 'COMPLETADO', 2580.00, 9104, 9103, 1548.00, 1032.00),
    ('TEST-HIST-006-T1', 'TEST-HIST-006', 1, 'CAMION', TIMESTAMP '2026-07-08 00:00:00', TIMESTAMP '2026-07-08 00:00:00', TIMESTAMP '2026-07-10 00:00:00', TIMESTAMP '2026-07-10 00:00:00', 'COMPLETADO', 485.00, 9102, 9101, 291.00, 194.00),
    ('TEST-HIST-006-T2', 'TEST-HIST-006', 2, 'BARCO', TIMESTAMP '2026-07-11 00:00:00', TIMESTAMP '2026-07-11 00:00:00', TIMESTAMP '2026-07-17 00:00:00', TIMESTAMP '2026-07-20 00:00:00', 'COMPLETADO', 1885.00, 9104, 9103, 1131.00, 754.00),
    ('TEST-HIST-007-T1', 'TEST-HIST-007', 1, 'CAMION', TIMESTAMP '2026-01-14 00:00:00', TIMESTAMP '2026-01-14 00:00:00', TIMESTAMP '2026-01-15 00:00:00', TIMESTAMP '2026-01-15 00:00:00', 'COMPLETADO', 430.00, 9102, 9101, 258.00, 172.00),
    ('TEST-HIST-007-T2', 'TEST-HIST-007', 2, 'BARCO', TIMESTAMP '2026-01-16 00:00:00', TIMESTAMP '2026-01-16 00:00:00', TIMESTAMP '2026-02-05 00:00:00', TIMESTAMP '2026-02-10 00:00:00', 'COMPLETADO', 2750.00, 9104, 9103, 1650.00, 1100.00),
    ('TEST-HIST-008-T1', 'TEST-HIST-008', 1, 'CAMION', TIMESTAMP '2026-04-15 00:00:00', TIMESTAMP '2026-04-15 00:00:00', TIMESTAMP '2026-04-16 00:00:00', TIMESTAMP '2026-04-16 00:00:00', 'COMPLETADO', 455.00, 9102, 9101, 273.00, 182.00),
    ('TEST-HIST-008-T2', 'TEST-HIST-008', 2, 'BARCO', TIMESTAMP '2026-04-17 00:00:00', TIMESTAMP '2026-04-17 00:00:00', TIMESTAMP '2026-05-07 00:00:00', TIMESTAMP '2026-05-11 00:00:00', 'COMPLETADO', 2775.00, 9104, 9103, 1665.00, 1110.00),
    ('TEST-HIST-009-T1', 'TEST-HIST-009', 1, 'CAMION', TIMESTAMP '2026-07-15 00:00:00', TIMESTAMP '2026-07-15 00:00:00', TIMESTAMP '2026-07-16 00:00:00', TIMESTAMP '2026-07-16 00:00:00', 'COMPLETADO', 480.00, 9102, 9101, 288.00, 192.00),
    ('TEST-HIST-009-T2', 'TEST-HIST-009', 2, 'BARCO', TIMESTAMP '2026-07-17 00:00:00', TIMESTAMP '2026-07-17 00:00:00', TIMESTAMP '2026-08-06 00:00:00', TIMESTAMP '2026-08-12 00:00:00', 'COMPLETADO', 2800.00, 9104, 9103, 1680.00, 1120.00),
    ('TEST-HIST-010-T1', 'TEST-HIST-010', 1, 'CAMION', TIMESTAMP '2026-05-06 00:00:00', TIMESTAMP '2026-05-06 00:00:00', TIMESTAMP '2026-05-07 00:00:00', TIMESTAMP '2026-05-07 00:00:00', 'COMPLETADO', 380.00, 9102, 9101, 228.00, 152.00),
    ('TEST-HIST-010-T2', 'TEST-HIST-010', 2, 'BARCO', TIMESTAMP '2026-05-08 00:00:00', TIMESTAMP '2026-05-08 00:00:00', TIMESTAMP '2026-05-26 00:00:00', TIMESTAMP '2026-05-26 00:00:00', 'COMPLETADO', 2580.00, 9104, 9103, 1548.00, 1032.00),
    ('TEST-HIST-011-T1', 'TEST-HIST-011', 1, 'CAMION', TIMESTAMP '2026-02-04 00:00:00', TIMESTAMP '2026-02-04 00:00:00', TIMESTAMP '2026-02-05 00:00:00', TIMESTAMP '2026-02-05 00:00:00', 'COMPLETADO', 405.00, 9102, 9101, 243.00, 162.00),
    ('TEST-HIST-011-T2', 'TEST-HIST-011', 2, 'BARCO', TIMESTAMP '2026-02-06 00:00:00', TIMESTAMP '2026-02-06 00:00:00', TIMESTAMP '2026-02-26 00:00:00', TIMESTAMP '2026-02-28 00:00:00', 'COMPLETADO', 2725.00, 9104, 9103, 1635.00, 1090.00),
    ('TEST-HIST-011-T3', 'TEST-HIST-011', 3, 'TREN', TIMESTAMP '2026-02-27 00:00:00', TIMESTAMP '2026-03-01 00:00:00', TIMESTAMP '2026-02-28 00:00:00', TIMESTAMP '2026-03-02 00:00:00', 'COMPLETADO', 625.00, 9106, 9107, 375.00, 250.00),
    ('TEST-HIST-012-T1', 'TEST-HIST-012', 1, 'CAMION', TIMESTAMP '2026-06-17 00:00:00', TIMESTAMP '2026-06-17 00:00:00', TIMESTAMP '2026-06-18 00:00:00', TIMESTAMP '2026-06-18 00:00:00', 'COMPLETADO', 430.00, 9102, 9101, 258.00, 172.00),
    ('TEST-HIST-012-T2', 'TEST-HIST-012', 2, 'BARCO', TIMESTAMP '2026-06-19 00:00:00', TIMESTAMP '2026-06-19 00:00:00', TIMESTAMP '2026-07-09 00:00:00', TIMESTAMP '2026-07-09 00:00:00', 'COMPLETADO', 2750.00, 9104, 9103, 1650.00, 1100.00),
    ('TEST-HIST-012-T3', 'TEST-HIST-012', 3, 'TREN', TIMESTAMP '2026-07-10 00:00:00', TIMESTAMP '2026-07-10 00:00:00', TIMESTAMP '2026-07-11 00:00:00', TIMESTAMP '2026-07-11 00:00:00', 'COMPLETADO', 650.00, 9106, 9107, 390.00, 260.00),
    ('TEST-HIST-013-T1', 'TEST-HIST-013', 1, 'CAMION', TIMESTAMP '2026-08-05 00:00:00', TIMESTAMP '2026-08-05 00:00:00', TIMESTAMP '2026-08-06 00:00:00', TIMESTAMP '2026-08-06 00:00:00', 'COMPLETADO', 455.00, 9102, 9101, 273.00, 182.00),
    ('TEST-HIST-013-T2', 'TEST-HIST-013', 2, 'AVION', TIMESTAMP '2026-08-07 00:00:00', TIMESTAMP '2026-08-07 00:00:00', TIMESTAMP '2026-08-08 00:00:00', TIMESTAMP '2026-08-08 00:00:00', 'COMPLETADO', 3275.00, 9106, 9105, 1965.00, 1310.00),
    ('TEST-HIST-014-T1', 'TEST-HIST-014', 1, 'CAMION', TIMESTAMP '2026-01-21 00:00:00', TIMESTAMP '2026-01-21 00:00:00', TIMESTAMP '2026-01-24 00:00:00', TIMESTAMP '2026-01-24 00:00:00', 'COMPLETADO', 640.00, 9106, 9101, 384.00, 256.00),
    ('TEST-HIST-015-T1', 'TEST-HIST-015', 1, 'CAMION', TIMESTAMP '2026-03-18 00:00:00', TIMESTAMP '2026-03-18 00:00:00', TIMESTAMP '2026-03-21 00:00:00', TIMESTAMP '2026-03-21 00:00:00', 'COMPLETADO', 540.00, 9106, 9101, 324.00, 216.00),
    ('TEST-HIST-016-T1', 'TEST-HIST-016', 1, 'CAMION', TIMESTAMP '2026-05-20 00:00:00', TIMESTAMP '2026-05-20 00:00:00', TIMESTAMP '2026-05-23 00:00:00', TIMESTAMP '2026-05-24 00:00:00', 'COMPLETADO', 565.00, 9106, 9101, 339.00, 226.00),
    ('TEST-HIST-017-T1', 'TEST-HIST-017', 1, 'CAMION', TIMESTAMP '2026-08-19 00:00:00', TIMESTAMP '2026-08-19 00:00:00', TIMESTAMP '2026-08-22 00:00:00', TIMESTAMP '2026-08-22 00:00:00', 'COMPLETADO', 590.00, 9106, 9101, 354.00, 236.00),
    ('TEST-HIST-018-T1', 'TEST-HIST-018', 1, 'CAMION', TIMESTAMP '2026-09-09 00:00:00', TIMESTAMP '2026-09-09 00:00:00', TIMESTAMP '2026-09-11 00:00:00', TIMESTAMP '2026-09-11 00:00:00', 'COMPLETADO', 535.00, 9102, 9101, 321.00, 214.00),
    ('TEST-HIST-018-T2', 'TEST-HIST-018', 2, 'BARCO', TIMESTAMP '2026-09-12 00:00:00', TIMESTAMP '2026-09-12 00:00:00', TIMESTAMP '2026-09-18 00:00:00', TIMESTAMP '2026-09-18 00:00:00', 'COMPLETADO', 1935.00, 9104, 9103, 1161.00, 774.00),
    ('TEST-HIST-019-T1', 'TEST-HIST-019', 1, 'CAMION', TIMESTAMP '2026-09-23 00:00:00', TIMESTAMP '2026-09-23 00:00:00', TIMESTAMP '2026-09-25 00:00:00', TIMESTAMP '2026-09-25 00:00:00', 'COMPLETADO', 560.00, 9102, 9101, 336.00, 224.00),
    ('TEST-HIST-019-T2', 'TEST-HIST-019', 2, 'BARCO', TIMESTAMP '2026-09-26 00:00:00', TIMESTAMP '2026-09-26 00:00:00', TIMESTAMP '2026-10-02 00:00:00', TIMESTAMP '2026-10-07 00:00:00', 'COMPLETADO', 1960.00, 9104, 9103, 1176.00, 784.00),
    ('TEST-HIST-020-T1', 'TEST-HIST-020', 1, 'CAMION', TIMESTAMP '2026-09-16 00:00:00', TIMESTAMP '2026-09-16 00:00:00', TIMESTAMP '2026-09-17 00:00:00', TIMESTAMP '2026-09-17 00:00:00', 'COMPLETADO', 380.00, 9102, 9101, 228.00, 152.00),
    ('TEST-HIST-020-T2', 'TEST-HIST-020', 2, 'BARCO', TIMESTAMP '2026-09-18 00:00:00', TIMESTAMP '2026-09-18 00:00:00', TIMESTAMP '2026-10-06 00:00:00', TIMESTAMP '2026-10-06 00:00:00', 'COMPLETADO', 2580.00, 9104, 9103, 1548.00, 1032.00),
    ('TEST-HIST-021-T1', 'TEST-HIST-021', 1, 'CAMION', TIMESTAMP '2026-10-18 00:00:00', TIMESTAMP '2026-10-18 00:00:00', TIMESTAMP '2026-10-19 00:00:00', TIMESTAMP '2026-10-19 00:00:00', 'COMPLETADO', 405.00, 9102, 9101, 243.00, 162.00),
    ('TEST-HIST-021-T2', 'TEST-HIST-021', 2, 'BARCO', TIMESTAMP '2026-10-20 00:00:00', TIMESTAMP '2026-10-20 00:00:00', TIMESTAMP '2026-11-09 00:00:00', NULL, 'EN_CURSO', 2725.00, 9104, 9103, 1635.00, 1090.00),
    ('TEST-HIST-022-T1', 'TEST-HIST-022', 1, 'CAMION', TIMESTAMP '2026-10-14 00:00:00', TIMESTAMP '2026-10-14 00:00:00', TIMESTAMP '2026-10-16 00:00:00', TIMESTAMP '2026-10-16 00:00:00', 'COMPLETADO', 510.00, 9102, 9101, 306.00, 204.00),
    ('TEST-HIST-022-T2', 'TEST-HIST-022', 2, 'BARCO', TIMESTAMP '2026-10-17 00:00:00', TIMESTAMP '2026-10-17 00:00:00', TIMESTAMP '2026-10-23 00:00:00', NULL, 'EN_CURSO', 1910.00, 9104, 9103, 1146.00, 764.00),
    ('TEST-HIST-023-T1', 'TEST-HIST-023', 1, 'CAMION', TIMESTAMP '2026-11-03 00:00:00', TIMESTAMP '2026-11-03 00:00:00', TIMESTAMP '2026-11-06 00:00:00', NULL, 'EN_CURSO', 615.00, 9106, 9101, 369.00, 246.00),
    ('TEST-HIST-024-T1', 'TEST-HIST-024', 1, 'CAMION', TIMESTAMP '2026-05-27 00:00:00', NULL, TIMESTAMP '2026-05-28 00:00:00', NULL, 'CANCELADO', 480.00, 9102, 9101, 288.00, 192.00),
    ('TEST-HIST-024-T2', 'TEST-HIST-024', 2, 'AVION', TIMESTAMP '2026-05-29 00:00:00', NULL, TIMESTAMP '2026-05-30 00:00:00', NULL, 'CANCELADO', 3300.00, 9106, 9105, 1980.00, 1320.00);

-- Los envíos EN_TRANSITO deben seguir en plazo cuando se carga la semilla: si su
-- entrega planificada quedó a menos de 3 días de hoy, se corre (junto con la
-- llegada estimada de sus tramos pendientes) hasta hoy + 3 días. Sin esto, con
-- el paso del tiempo pasarían a "ya demorados" y cambiarían las predicciones.
-- TEST-HIST-022 (DEMORADO) no se toca: su atraso es deliberado.
WITH corrimiento AS (
    SELECT id_envio,
           ((CURRENT_DATE + 3) - fecha_entrega_planificada::date) * INTERVAL '1 day' AS dias
    FROM envio
    WHERE id_envio LIKE 'TEST-HIST-%' AND estado = 'EN_TRANSITO'
      AND fecha_entrega_planificada::date < CURRENT_DATE + 3
), envios_corridos AS (
    UPDATE envio e SET fecha_entrega_planificada = e.fecha_entrega_planificada + c.dias
    FROM corrimiento c WHERE e.id_envio = c.id_envio
    RETURNING e.id_envio
)
UPDATE tramo t SET fecha_llegada_estimada = t.fecha_llegada_estimada + c.dias
FROM corrimiento c
WHERE t.id_envio = c.id_envio AND t.fecha_llegada_real IS NULL;

-- Origen y destino de cada tramo, encadenados: el primero sale del origen del
-- envío, el último llega a su destino y los intermedios pasan por el puerto,
-- aeropuerto o estación correspondiente al cambio de medio de transporte.
-- La escala antes de un barco o avión queda en el país de origen; las demás, en
-- el país de destino.
UPDATE tramo t
SET origen = r.origen, destino = r.destino, origen_pais = r.origen_pais, destino_pais = r.destino_pais
FROM (
    SELECT id_tramo,
           CASE WHEN orden = 1 THEN envio_origen
                ELSE LAG(escala) OVER (PARTITION BY id_envio ORDER BY orden) END AS origen,
           CASE WHEN orden = ultimo THEN envio_destino ELSE escala END AS destino,
           CASE WHEN orden = 1 THEN envio_origen_pais
                ELSE LAG(escala_pais) OVER (PARTITION BY id_envio ORDER BY orden) END AS origen_pais,
           CASE WHEN orden = ultimo THEN envio_destino_pais ELSE escala_pais END AS destino_pais
    FROM (
        SELECT t.id_tramo, t.id_envio, t.orden, e.origen AS envio_origen, e.destino AS envio_destino,
               e.origen_pais AS envio_origen_pais, e.destino_pais AS envio_destino_pais,
               CASE WHEN LEAD(t.medio_transporte) OVER (PARTITION BY t.id_envio ORDER BY t.orden)
                         IN ('BARCO', 'AVION') THEN e.origen_pais
                    ELSE e.destino_pais END AS escala_pais,
               MAX(t.orden) OVER (PARTITION BY t.id_envio) AS ultimo,
               CASE LEAD(t.medio_transporte) OVER (PARTITION BY t.id_envio ORDER BY t.orden)
                   WHEN 'BARCO' THEN 'Puerto de ' || puerto_origen
                   WHEN 'AVION' THEN 'Aeropuerto de ' || e.origen
                   ELSE CASE t.medio_transporte
                            WHEN 'BARCO' THEN 'Puerto de ' || puerto_destino
                            WHEN 'AVION' THEN 'Aeropuerto de ' || e.destino
                            WHEN 'TREN' THEN 'Estacion de ' || e.destino
                            ELSE 'Deposito de ' || e.destino
                        END
               END AS escala
        FROM tramo t
        JOIN envio e ON e.id_envio = t.id_envio
        -- Ciudades sin puerto: se usa el puerto más cercano.
        CROSS JOIN LATERAL (SELECT
            CASE e.origen WHEN 'Cordoba' THEN 'Rosario' WHEN 'Mendoza' THEN 'Buenos Aires' ELSE e.origen END
                AS puerto_origen,
            CASE e.destino WHEN 'Madrid' THEN 'Valencia' WHEN 'Paris' THEN 'Le Havre'
                           WHEN 'Santiago' THEN 'Valparaiso' ELSE e.destino END
                AS puerto_destino) p
        WHERE t.id_envio LIKE 'TEST-HIST-%'
    ) base
) r
WHERE r.id_tramo = t.id_tramo;

-- Efectos financieros, iguales a JdbcFinanzasRepository.registrarGeneracion:
-- factura al cliente (DEBITO) y servicio contratado a cada tercero del tramo por
-- su propio costo (CREDITO). Saldo positivo = a favor de la empresa.
-- Los envíos cancelados conservan su factura, como ocurre al cancelar desde la terminal.
INSERT INTO cuenta_corriente (id_cliente, id_tercero, tipo_cuenta, moneda, saldo, fecha_actualizacion)
SELECT CASE WHEN r.rol = 'CLIENTE' THEN r.id_tercero END, r.id_tercero, r.rol, 'ARS', 0, CURRENT_TIMESTAMP
FROM tercero_rol r
WHERE r.id_tercero IN (9001, 9002, 9003, 9004, 9101, 9102, 9103, 9104, 9105, 9106, 9107)
  AND NOT EXISTS (
      SELECT 1 FROM cuenta_corriente cc
      WHERE COALESCE(cc.id_tercero, cc.id_cliente) = r.id_tercero AND cc.tipo_cuenta = r.rol
  );

INSERT INTO factura (id_cliente, id_tercero, tipo_factura, periodo, id_envio, fecha_emision, importe_total, estado)
SELECT e.id_cliente, e.id_cliente, 'EMITIDA', to_char(e.fecha_creacion, 'YYYY-MM'), e.id_envio,
       e.fecha_creacion, e.costo_total, 'Pendiente'
FROM envio e
WHERE e.id_envio LIKE 'TEST-HIST-%';

INSERT INTO factura_detalle (id_factura, fecha_emision_factura, id_envio, concepto, cantidad, precio_unitario, subtotal)
SELECT f.id_factura, f.fecha_emision, f.id_envio, 'Servicio logístico del envío ' || f.id_envio, 1,
       f.importe_total, f.importe_total
FROM factura f
WHERE f.id_envio LIKE 'TEST-HIST-%';

INSERT INTO movimiento_cuenta (id_cuenta, fecha, tipo, concepto, importe, id_factura, id_envio, saldo_resultante)
SELECT cc.id_cuenta, e.fecha_creacion, 'DEBITO', 'Factura del envío ' || e.id_envio,
       e.costo_total, f.id_factura, e.id_envio, 0
FROM envio e
JOIN factura f ON f.id_envio = e.id_envio
JOIN cuenta_corriente cc ON COALESCE(cc.id_tercero, cc.id_cliente) = e.id_cliente AND cc.tipo_cuenta = 'CLIENTE'
WHERE e.id_envio LIKE 'TEST-HIST-%';

INSERT INTO movimiento_cuenta (id_cuenta, fecha, tipo, concepto, importe, id_envio, saldo_resultante)
SELECT cc.id_cuenta, e.fecha_creacion, 'CREDITO', 'Servicio contratado: tramo ' || t.id_tramo,
       CASE cc.tipo_cuenta WHEN 'PROVEEDOR' THEN t.costo_proveedor ELSE t.costo_operador END, e.id_envio, 0
FROM tramo t
JOIN envio e ON e.id_envio = t.id_envio
JOIN cuenta_corriente cc
  ON (cc.id_tercero = t.id_proveedor AND cc.tipo_cuenta = 'PROVEEDOR')
  OR (cc.id_tercero = t.id_operador_logistico AND cc.tipo_cuenta = 'OPERADOR_LOGISTICO')
WHERE e.id_envio LIKE 'TEST-HIST-%'
  AND CASE cc.tipo_cuenta WHEN 'PROVEEDOR' THEN t.costo_proveedor ELSE t.costo_operador END > 0;

-- El saldo de cada cuenta afectada se recalcula a partir de todos sus
-- movimientos (débitos menos créditos), por lo que el resultado no depende del
-- orden en que se ejecuten este seed y seed-envio-prueba.sql.
UPDATE cuenta_corriente cc
SET saldo = movimientos.total, fecha_actualizacion = CURRENT_TIMESTAMP
FROM (
    SELECT id_cuenta, SUM(CASE WHEN tipo = 'DEBITO' THEN importe ELSE -importe END) AS total
    FROM movimiento_cuenta
    WHERE id_cuenta IN (SELECT id_cuenta FROM movimiento_cuenta WHERE id_envio LIKE 'TEST-HIST-%')
    GROUP BY id_cuenta
) movimientos
WHERE movimientos.id_cuenta = cc.id_cuenta;

-- Saldo resultante acumulado en orden cronológico dentro de cada cuenta.
UPDATE movimiento_cuenta mc
SET saldo_resultante = acumulado.saldo
FROM (
    SELECT id_movimiento,
           SUM(CASE WHEN tipo = 'DEBITO' THEN importe ELSE -importe END)
               OVER (PARTITION BY id_cuenta ORDER BY fecha, id_movimiento) AS saldo
    FROM movimiento_cuenta
) acumulado
WHERE acumulado.id_movimiento = mc.id_movimiento
  AND mc.id_cuenta IN (SELECT id_cuenta FROM movimiento_cuenta WHERE id_envio LIKE 'TEST-HIST-%');

COMMIT;
