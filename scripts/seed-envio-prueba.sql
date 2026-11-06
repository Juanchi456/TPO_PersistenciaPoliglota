-- Datos reproducibles para validar el alta de envíos y sus efectos financieros.
-- Crea tres envíos, tramos, terceros, contenedores, sensores, facturas,
-- cuentas corrientes y movimientos. Es idempotente para los identificadores TEST-*.

BEGIN;

INSERT INTO tercero (id_tercero, tipo_persona, razon_social, cuit, email, telefono, direccion, pais, estado)
VALUES
    (9001, 'JURIDICA', 'Cliente de Prueba Logistica 1', '20-90010001-7', 'cliente.test.1@logistica.local', '11-4900-9001', 'Av. Cliente 9001', 'Argentina', 'ACTIVO'),
    (9002, 'JURIDICA', 'Cliente de Prueba Logistica 2', '20-90010002-6', 'cliente.test.2@logistica.local', '11-4900-9002', 'Av. Cliente 9002', 'Argentina', 'ACTIVO'),
    (9003, 'JURIDICA', 'Cliente de Prueba Logistica 3', '20-90010003-5', 'cliente.test.3@logistica.local', '11-4900-9003', 'Av. Cliente 9003', 'Argentina', 'ACTIVO'),
    (9101, 'JURIDICA', 'Proveedor de Transporte Test 1', '30-91010001-9', 'proveedor.test.1@logistica.local', '11-4900-9101', 'Av. Transporte 100', 'Argentina', 'ACTIVO'),
    (9102, 'JURIDICA', 'Operador Logistico Test 1', '30-91020001-8', 'operador.test.1@logistica.local', '11-4900-9102', 'Av. Logistica 200', 'Argentina', 'ACTIVO'),
    (9103, 'JURIDICA', 'Proveedor de Transporte Test 2', '30-91030001-7', 'proveedor.test.2@logistica.local', '11-4900-9103', 'Av. Transporte 300', 'Argentina', 'ACTIVO'),
    (9104, 'JURIDICA', 'Operador Logistico Test 2', '30-91040001-6', 'operador.test.2@logistica.local', '11-4900-9104', 'Av. Logistica 400', 'Argentina', 'ACTIVO')
ON CONFLICT (id_tercero) DO UPDATE SET estado = EXCLUDED.estado, tipo_persona = EXCLUDED.tipo_persona;

INSERT INTO tercero_rol (id_tercero, rol)
VALUES
    (9001, 'CLIENTE'), (9002, 'CLIENTE'), (9003, 'CLIENTE'),
    (9101, 'PROVEEDOR'), (9103, 'PROVEEDOR'),
    (9102, 'OPERADOR_LOGISTICO'), (9104, 'OPERADOR_LOGISTICO')
ON CONFLICT (id_tercero, rol) DO NOTHING;

INSERT INTO contenedor (id_contenedor, codigo_internacional, tipo, capacidad, estado)
VALUES
    ('TEST-CONT-001', 'TSTU9001001', 'REFRIGERADO', '20T', 'ACTIVO'),
    ('TEST-CONT-002', 'TSTU9002002', 'SECO', '40T', 'ACTIVO'),
    ('TEST-CONT-003', 'TSTU9003003', 'REFRIGERADO', '20T', 'ACTIVO')
ON CONFLICT (id_contenedor) DO UPDATE SET estado = EXCLUDED.estado;

INSERT INTO sensor (id_sensor, numero_serie, tipo, fabricante, modelo,
                    fecha_instalacion, estado_actual, bateria_actual)
VALUES
    ('TEST-SENS-001', 'TEST-SER-001', 'TEMPERATURA', 'Sensor Test', 'ST-100', TIMESTAMP '2026-11-02 00:00:00', 'ACTIVO', 95.00),
    ('TEST-SENS-002', 'TEST-SER-002', 'GPS', 'Sensor Test', 'SG-200', TIMESTAMP '2026-11-02 00:00:00', 'ACTIVO', 90.00),
    -- En ERROR: al simular lecturas, las de este sensor abren un incidente SENSOR_EN_ERROR.
    ('TEST-SENS-003', 'TEST-SER-003', 'HUMEDAD', 'Sensor Test', 'SH-300', TIMESTAMP '2026-11-02 00:00:00', 'ERROR', 88.00),
    -- G18: cada contenedor tiene su sensor GPS.
    ('TEST-SENS-004', 'TEST-SER-004', 'GPS', 'Sensor Test', 'SG-200', TIMESTAMP '2026-11-01 00:00:00', 'ACTIVO', 92.00),
    ('TEST-SENS-005', 'TEST-SER-005', 'GPS', 'Sensor Test', 'SG-200', TIMESTAMP '2026-11-03 00:00:00', 'ACTIVO', 93.00)
ON CONFLICT (id_sensor) DO UPDATE SET estado_actual = EXCLUDED.estado_actual,
                                       bateria_actual = EXCLUDED.bateria_actual;

INSERT INTO contenedor_sensor (id_contenedor, id_sensor, fecha_desde)
VALUES
    ('TEST-CONT-001', 'TEST-SENS-001', TIMESTAMP '2026-11-02 00:00:00'),
    ('TEST-CONT-002', 'TEST-SENS-002', TIMESTAMP '2026-11-02 00:00:00'),
    ('TEST-CONT-003', 'TEST-SENS-003', TIMESTAMP '2026-11-02 00:00:00'),
    ('TEST-CONT-001', 'TEST-SENS-004', TIMESTAMP '2026-11-01 00:00:00'),
    ('TEST-CONT-003', 'TEST-SENS-005', TIMESTAMP '2026-11-03 00:00:00')
ON CONFLICT (id_contenedor, id_sensor, fecha_desde) DO NOTHING;

-- Borra todos los envíos TEST-ENV-*, no solo los tres de esta semilla: así no
-- quedan envíos de prueba cargados a mano o por pruebas interrumpidas
-- (por ejemplo, con tramos sin origen ni destino) ni sus efectos financieros.
DELETE FROM pago p USING factura f
WHERE p.id_factura = f.id_factura AND p.fecha_emision_factura = f.fecha_emision
  AND f.id_envio LIKE 'TEST-ENV-%';
DELETE FROM movimiento_cuenta WHERE id_envio LIKE 'TEST-ENV-%';
DELETE FROM factura_detalle WHERE id_envio LIKE 'TEST-ENV-%';
DELETE FROM factura WHERE id_envio LIKE 'TEST-ENV-%';
DELETE FROM tramo WHERE id_envio LIKE 'TEST-ENV-%';
DELETE FROM envio_contenedor WHERE id_envio LIKE 'TEST-ENV-%';
DELETE FROM envio WHERE id_envio LIKE 'TEST-ENV-%';

INSERT INTO envio (id_envio, id_cliente, codigo_seguimiento, fecha_creacion,
                   fecha_despacho_planificada, fecha_entrega_planificada,
                   origen, origen_pais, destino, destino_pais, estado, prioridad,
                   peso, volumen, costo_total, fecha_ultima_actualizacion)
VALUES
    ('TEST-ENV-001', 9001, 'TEST-TRACK-001', DATE '2026-11-01', TIMESTAMP '2026-11-03 00:00:00', TIMESTAMP '2026-11-12 00:00:00', 'Buenos Aires', 'Argentina', 'Madrid', 'España', 'PREPARANDO', 'ALTA', 100.000, 10.000, 1500.00, TIMESTAMP '2026-11-01 00:00:00'),
    ('TEST-ENV-002', 9002, 'TEST-TRACK-002', DATE '2026-11-02', TIMESTAMP '2026-11-04 00:00:00', TIMESTAMP '2026-11-14 00:00:00', 'Cordoba', 'Argentina', 'Lisboa', 'Portugal', 'EN_TRANSITO', 'NORMAL', 250.000, 20.000, 2200.00, TIMESTAMP '2026-11-02 00:00:00'),
    ('TEST-ENV-003', 9003, 'TEST-TRACK-003', DATE '2026-11-03', TIMESTAMP '2026-11-05 00:00:00', TIMESTAMP '2026-11-16 00:00:00', 'Rosario', 'Argentina', 'Paris', 'Francia', 'PENDIENTE', 'NORMAL', 80.000, 8.000, 1100.00, TIMESTAMP '2026-11-03 00:00:00');

INSERT INTO envio_contenedor (id_envio, id_contenedor, fecha_asignacion)
VALUES
    ('TEST-ENV-001', 'TEST-CONT-001', TIMESTAMP '2026-11-01 00:00:00'),
    ('TEST-ENV-002', 'TEST-CONT-002', TIMESTAMP '2026-11-02 00:00:00'),
    ('TEST-ENV-003', 'TEST-CONT-003', TIMESTAMP '2026-11-03 00:00:00');

INSERT INTO tramo (id_tramo, id_envio, orden, medio_transporte, origen, destino, fecha_salida_planificada,
                   fecha_llegada_estimada, estado, costo, id_operador_logistico, id_proveedor,
                   costo_operador, costo_proveedor, origen_pais, destino_pais)
VALUES
    ('TEST-TRAMO-001-A', 'TEST-ENV-001', 1, 'CAMION', 'Buenos Aires', 'Puerto de Buenos Aires', TIMESTAMP '2026-11-03 00:00:00', TIMESTAMP '2026-11-04 00:00:00', 'PENDIENTE', 500.00, 9102, 9101, 300.00, 200.00, 'Argentina', 'Argentina'),
    ('TEST-TRAMO-001-B', 'TEST-ENV-001', 2, 'BARCO', 'Puerto de Buenos Aires', 'Madrid', TIMESTAMP '2026-11-05 00:00:00', TIMESTAMP '2026-11-10 00:00:00', 'PENDIENTE', 700.00, 9104, 9103, 420.00, 280.00, 'Argentina', 'España'),
    ('TEST-TRAMO-002-A', 'TEST-ENV-002', 1, 'CAMION', 'Cordoba', 'Aeropuerto de Cordoba', TIMESTAMP '2026-11-04 00:00:00', TIMESTAMP '2026-11-05 00:00:00', 'EN_CURSO', 800.00, 9102, 9101, 480.00, 320.00, 'Argentina', 'Argentina'),
    ('TEST-TRAMO-002-B', 'TEST-ENV-002', 2, 'AVION', 'Aeropuerto de Cordoba', 'Lisboa', TIMESTAMP '2026-11-06 00:00:00', TIMESTAMP '2026-11-11 00:00:00', 'PENDIENTE', 900.00, 9104, 9103, 540.00, 360.00, 'Argentina', 'Portugal'),
    ('TEST-TRAMO-003-A', 'TEST-ENV-003', 1, 'CAMION', 'Rosario', 'Puerto de Rosario', TIMESTAMP '2026-11-05 00:00:00', TIMESTAMP '2026-11-06 00:00:00', 'PENDIENTE', 400.00, 9102, 9101, 240.00, 160.00, 'Argentina', 'Argentina'),
    ('TEST-TRAMO-003-B', 'TEST-ENV-003', 2, 'BARCO', 'Puerto de Rosario', 'Paris', TIMESTAMP '2026-11-07 00:00:00', TIMESTAMP '2026-11-14 00:00:00', 'PENDIENTE', 500.00, 9104, 9103, 300.00, 200.00, 'Argentina', 'Francia');

-- Efectos financieros equivalentes a la generación del envío. Saldos desde el
-- punto de vista de la empresa: DEBITO suma (factura al cliente, pago a un
-- tercero) y CREDITO resta (cobro al cliente, servicio contratado).
INSERT INTO cuenta_corriente (id_cliente, id_tercero, tipo_cuenta, moneda, saldo, fecha_actualizacion)
VALUES
    (9001, 9001, 'CLIENTE', 'ARS', 0, CURRENT_TIMESTAMP),
    (9002, 9002, 'CLIENTE', 'ARS', 0, CURRENT_TIMESTAMP),
    (9003, 9003, 'CLIENTE', 'ARS', 0, CURRENT_TIMESTAMP),
    (NULL, 9101, 'PROVEEDOR', 'ARS', 0, CURRENT_TIMESTAMP),
    (NULL, 9103, 'PROVEEDOR', 'ARS', 0, CURRENT_TIMESTAMP),
    (NULL, 9102, 'OPERADOR_LOGISTICO', 'ARS', 0, CURRENT_TIMESTAMP),
    (NULL, 9104, 'OPERADOR_LOGISTICO', 'ARS', 0, CURRENT_TIMESTAMP)
ON CONFLICT DO NOTHING;

INSERT INTO factura (id_cliente, id_tercero, tipo_factura, periodo, id_envio, fecha_emision, importe_total, estado)
VALUES
    (9001, 9001, 'EMITIDA', '2026-11', 'TEST-ENV-001', DATE '2026-11-01', 1500.00, 'Pendiente'),
    (9002, 9002, 'EMITIDA', '2026-11', 'TEST-ENV-002', DATE '2026-11-02', 2200.00, 'Pendiente'),
    (9003, 9003, 'EMITIDA', '2026-11', 'TEST-ENV-003', DATE '2026-11-03', 1100.00, 'Pendiente');

INSERT INTO factura_detalle (id_factura, fecha_emision_factura, id_envio, concepto, cantidad, precio_unitario, subtotal)
SELECT f.id_factura, f.fecha_emision, f.id_envio, 'Servicio logistico', 1, f.importe_total, f.importe_total
FROM factura f
WHERE f.id_envio IN ('TEST-ENV-001', 'TEST-ENV-002', 'TEST-ENV-003');

INSERT INTO movimiento_cuenta (id_cuenta, fecha, tipo, concepto, importe, id_factura, id_envio, saldo_resultante)
SELECT cc.id_cuenta, e.fecha_creacion, 'DEBITO', 'Factura del envio ' || e.id_envio,
       e.costo_total, f.id_factura, e.id_envio, e.costo_total
FROM envio e
JOIN factura f ON f.id_envio = e.id_envio
JOIN cuenta_corriente cc ON cc.id_tercero = e.id_cliente AND cc.tipo_cuenta = 'CLIENTE'
WHERE e.id_envio IN ('TEST-ENV-001', 'TEST-ENV-002', 'TEST-ENV-003');

-- Servicio contratado: cada tercero del tramo por su propio costo.
INSERT INTO movimiento_cuenta (id_cuenta, fecha, tipo, concepto, importe, id_envio, saldo_resultante)
SELECT cc.id_cuenta, e.fecha_creacion, 'CREDITO', 'Servicio contratado: tramo ' || t.id_tramo,
       CASE cc.tipo_cuenta WHEN 'PROVEEDOR' THEN t.costo_proveedor ELSE t.costo_operador END, e.id_envio, 0
FROM tramo t
JOIN envio e ON e.id_envio = t.id_envio
JOIN cuenta_corriente cc
  ON (cc.id_tercero = t.id_proveedor AND cc.tipo_cuenta = 'PROVEEDOR')
  OR (cc.id_tercero = t.id_operador_logistico AND cc.tipo_cuenta = 'OPERADOR_LOGISTICO')
WHERE e.id_envio IN ('TEST-ENV-001', 'TEST-ENV-002', 'TEST-ENV-003')
  AND CASE cc.tipo_cuenta WHEN 'PROVEEDOR' THEN t.costo_proveedor ELSE t.costo_operador END > 0;

-- Cobros de prueba: parcial de la factura de TEST-ENV-001 y total de la de
-- TEST-ENV-003 (que queda Pagado). Se borran y recrean con los envíos TEST-ENV-*.
INSERT INTO pago (id_factura, fecha_emision_factura, fecha_pago, monto, medio_pago, id_tercero, tipo_pago, id_cuenta)
SELECT f.id_factura, f.fecha_emision, c.fecha, c.monto, 'TRANSFERENCIA', f.id_tercero, 'COBRO', cc.id_cuenta
FROM (VALUES ('TEST-ENV-001', DATE '2026-11-10', 500.00),
             ('TEST-ENV-003', DATE '2026-11-12', 1100.00)) AS c(id_envio, fecha, monto)
JOIN factura f ON f.id_envio = c.id_envio
JOIN cuenta_corriente cc ON cc.id_tercero = f.id_tercero AND cc.tipo_cuenta = 'CLIENTE';

INSERT INTO movimiento_cuenta (id_cuenta, fecha, tipo, concepto, importe, id_factura, id_envio, saldo_resultante)
SELECT p.id_cuenta, p.fecha_pago, 'CREDITO', 'Cobro de la factura ' || f.id_factura,
       p.monto, f.id_factura, f.id_envio, 0
FROM pago p
JOIN factura f ON f.id_factura = p.id_factura AND f.fecha_emision = p.fecha_emision_factura
WHERE p.tipo_pago = 'COBRO' AND f.id_envio IN ('TEST-ENV-001', 'TEST-ENV-003');

UPDATE factura SET estado = 'Pagado' WHERE id_envio = 'TEST-ENV-003';

-- Un pago de prueba a un proveedor para comprobar el circuito de pagos.
INSERT INTO pago (fecha_pago, monto, medio_pago, id_tercero, tipo_pago, id_cuenta)
SELECT DATE '2026-11-15', 200.00, 'TRANSFERENCIA', 9101, 'PAGO', cc.id_cuenta
FROM cuenta_corriente cc
WHERE cc.id_tercero = 9101 AND cc.tipo_cuenta = 'PROVEEDOR'
  AND NOT EXISTS (SELECT 1 FROM pago p WHERE p.id_tercero = 9101 AND p.fecha_pago = DATE '2026-11-15');

INSERT INTO movimiento_cuenta (id_cuenta, fecha, tipo, concepto, importe, id_envio, saldo_resultante)
SELECT cc.id_cuenta, TIMESTAMP '2026-11-15 00:00:00', 'DEBITO', 'Pago de prueba a proveedor 9101',
       200.00, NULL, 0
FROM cuenta_corriente cc
WHERE cc.id_tercero = 9101 AND cc.tipo_cuenta = 'PROVEEDOR'
  AND NOT EXISTS (
      SELECT 1 FROM movimiento_cuenta mc
      WHERE mc.id_cuenta = cc.id_cuenta
        AND mc.concepto = 'Pago de prueba a proveedor 9101'
  );

-- El saldo de cada cuenta de prueba se deriva de todos sus movimientos
-- (débitos menos créditos; puede ser negativo), por lo que no depende del orden
-- en que se carguen este seed y seed-analitica.sql.
UPDATE cuenta_corriente cc
SET saldo = COALESCE(movimientos.total, 0), fecha_actualizacion = CURRENT_TIMESTAMP
FROM cuenta_corriente base
LEFT JOIN (
    SELECT id_cuenta, SUM(CASE WHEN tipo = 'DEBITO' THEN importe ELSE -importe END) AS total
    FROM movimiento_cuenta
    GROUP BY id_cuenta
) movimientos ON movimientos.id_cuenta = base.id_cuenta
WHERE base.id_cuenta = cc.id_cuenta
  AND COALESCE(cc.id_tercero, cc.id_cliente) IN (9001, 9002, 9003, 9101, 9102, 9103, 9104);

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
  AND mc.id_cuenta IN (
      SELECT id_cuenta FROM cuenta_corriente
      WHERE COALESCE(id_tercero, id_cliente) IN (9001, 9002, 9003, 9101, 9102, 9103, 9104));

-- Control: ningún tramo de prueba puede quedar sin origen o destino.
DO $$
DECLARE incompletos INTEGER;
BEGIN
    SELECT count(*) INTO incompletos FROM tramo
    WHERE id_envio LIKE 'TEST-%'
      AND (origen IS NULL OR btrim(origen) = '' OR destino IS NULL OR btrim(destino) = '');
    IF incompletos > 0 THEN
        RAISE EXCEPTION 'Hay % tramo(s) TEST-* sin origen o destino', incompletos;
    END IF;
END $$;

COMMIT;
