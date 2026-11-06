-- Datos reproducibles para validar el alta de envíos y sus efectos financieros.
-- Crea seis envíos (ENV-2026-0062 a ENV-2026-0067), tramos, terceros,
-- contenedores, sensores, facturas, cuentas corrientes, cobros y pagos.
-- Es idempotente para esos envíos.

BEGIN;

INSERT INTO tercero (id_tercero, tipo_persona, razon_social, cuit, email, telefono, direccion, pais, estado)
VALUES
    (9001, 'JURIDICA', 'Frigorífico La Pampeana S.A.', '30-70845123-8', 'comex@lapampeana.com.ar', '+54 11 4943-7120', 'Av. Juan de Garay 2850, CABA', 'Argentina', 'ACTIVO'),
    (9002, 'JURIDICA', 'Bodegas Altos de Córdoba S.A.', '30-71230456-8', 'exportaciones@altosdecordoba.com.ar', '+54 351 427-8810', 'Ruta Provincial 5 km 12, Alta Gracia, Córdoba', 'Argentina', 'ACTIVO'),
    (9003, 'JURIDICA', 'Textil Río de la Plata S.R.L.', '30-70518392-5', 'logistica@textilrdp.com.ar', '+54 11 4855-3021', 'Av. Warnes 1650, CABA', 'Argentina', 'ACTIVO'),
    (9004, 'JURIDICA', 'Frutas del Valle de Uco S.A.', '30-71654208-0', 'despachos@frutasdeuco.com.ar', '+54 2622 42-2190', 'Ruta Nacional 40 km 3080, Tunuyán, Mendoza', 'Argentina', 'ACTIVO'),
    (9005, 'JURIDICA', 'Agroexportadora del Litoral S.A.', '30-70992374-5', 'embarques@agrolitoral.com.ar', '+54 341 440-6672', 'Av. Wheelwright 1820, Rosario, Santa Fe', 'Argentina', 'ACTIVO'),
    (9006, 'JURIDICA', 'Laboratorios Farmacéuticos Tandil S.A.', '30-71388015-5', 'supplychain@labtandil.com.ar', '+54 249 442-5590', 'Av. Santamarina 1350, Tandil, Buenos Aires', 'Argentina', 'ACTIVO'),
    (9101, 'JURIDICA', 'Transportes Ruta 9 S.R.L.', '30-70415566-9', 'trafico@transportesruta9.com.ar', '+54 341 458-2210', 'Av. Circunvalación 2350, Rosario, Santa Fe', 'Argentina', 'ACTIVO'),
    (9102, 'JURIDICA', 'Rioplatense Operaciones Logísticas S.A.', '30-70630918-3', 'operaciones@rioplatenselog.com.ar', '+54 11 4317-6600', 'Av. Ramón S. Castillo 1580, CABA', 'Argentina', 'ACTIVO'),
    (9103, 'JURIDICA', 'Naviera Atlántico Sur S.A.', '30-70288143-5', 'reservas@navieraatlanticosur.com.ar', '+54 11 5272-4100', 'Av. Eduardo Madero 940 piso 12, CABA', 'Argentina', 'ACTIVO'),
    (9104, 'JURIDICA', 'Agencia Marítima del Sur S.A.', '30-70857702-9', 'agencia@maritimadelsur.com.ar', '+54 11 4311-9080', '25 de Mayo 555 piso 8, CABA', 'Argentina', 'ACTIVO'),
    (9105, 'JURIDICA', 'Aerocargas Pampa S.A.', '30-71047736-8', 'cargas@aeropampa.com.ar', '+54 11 5480-2200', 'Terminal de Cargas, Aeropuerto Internacional Ezeiza', 'Argentina', 'ACTIVO'),
    (9106, 'JURIDICA', 'Cordillera Logística Integral S.A.', '30-71519284-1', 'coordinacion@cordilleralogistica.com.ar', '+54 261 431-7755', 'Acceso Este 3450, Guaymallén, Mendoza', 'Argentina', 'ACTIVO'),
    (9108, 'JURIDICA', 'Camiones del Litoral S.R.L.', '30-70376829-2', 'despacho@camionesdellitoral.com.ar', '+54 341 462-1180', 'Av. Pellegrini 5400, Rosario, Santa Fe', 'Argentina', 'ACTIVO'),
    (9109, 'JURIDICA', 'Puerto Nuevo Operadores S.A.', '30-70944512-6', 'operaciones@puertonuevoop.com.ar', '+54 11 4310-2770', 'Av. Edison 1100, Puerto Nuevo, CABA', 'Argentina', 'ACTIVO'),
    (9110, 'JURIDICA', 'Línea Naviera Cruz del Sur S.A.', '30-71285604-8', 'booking@navieracruzdelsur.com.ar', '+54 11 5031-8800', 'Av. Alicia Moreau de Justo 1150, CABA', 'Argentina', 'ACTIVO'),
    (9111, 'JURIDICA', 'Ultramar Logística S.A.', '30-70511299-8', 'trafico@ultramarlogistica.com.ar', '+54 11 4515-6300', 'Tucumán 141 piso 6, CABA', 'Argentina', 'ACTIVO'),
    (9112, 'JURIDICA', 'Transportes Frigoríficos Patagonia S.R.L.', '30-71450877-2', 'flota@frigopatagonia.com.ar', '+54 291 455-6040', 'Ruta Nacional 3 km 698, Bahía Blanca', 'Argentina', 'ACTIVO'),
    (9113, 'JURIDICA', 'Andes Air Cargo S.A.', '30-71862034-8', 'ventas@andesaircargo.com.ar', '+54 11 5480-7710', 'Terminal de Cargas, Aeropuerto Internacional Ezeiza', 'Argentina', 'ACTIVO'),
    (9114, 'JURIDICA', 'Transglobal Forwarding S.A.', '30-70693442-8', 'air@transglobalfwd.com.ar', '+54 11 4893-1200', 'Av. del Libertador 6350 piso 3, CABA', 'Argentina', 'ACTIVO')
ON CONFLICT (id_tercero) DO UPDATE SET estado = EXCLUDED.estado, tipo_persona = EXCLUDED.tipo_persona;

INSERT INTO tercero_rol (id_tercero, rol)
VALUES (9001, 'CLIENTE'), (9002, 'CLIENTE'), (9003, 'CLIENTE'), (9004, 'CLIENTE'), (9005, 'CLIENTE'), (9006, 'CLIENTE'), (9101, 'PROVEEDOR'), (9102, 'OPERADOR_LOGISTICO'), (9103, 'PROVEEDOR'), (9104, 'OPERADOR_LOGISTICO'), (9105, 'PROVEEDOR'), (9106, 'OPERADOR_LOGISTICO'), (9108, 'PROVEEDOR'), (9109, 'OPERADOR_LOGISTICO'), (9110, 'PROVEEDOR'), (9111, 'OPERADOR_LOGISTICO'), (9112, 'PROVEEDOR'), (9113, 'PROVEEDOR'), (9114, 'OPERADOR_LOGISTICO')
ON CONFLICT (id_tercero, rol) DO NOTHING;

INSERT INTO contenedor (id_contenedor, codigo_internacional, tipo, capacidad, estado)
VALUES
    ('CNT-0011', 'PLGU7318400', 'REFRIGERADO', '20T', 'ACTIVO'),
    ('CNT-0012', 'PLGU7318571', 'SECO', '40T', 'ACTIVO'),
    ('CNT-0013', 'PLGU7318632', 'REFRIGERADO', '20T', 'ACTIVO'),
    ('CNT-0014', 'PLGU7318798', 'SECO', '40T', 'ACTIVO'),
    ('CNT-0015', 'PLGU7318822', 'SECO', '40T', 'ACTIVO'),
    ('CNT-0016', 'PLGU7318967', 'REFRIGERADO', '20T', 'ACTIVO')
ON CONFLICT (id_contenedor) DO UPDATE SET estado = EXCLUDED.estado;

INSERT INTO sensor (id_sensor, numero_serie, tipo, fabricante, modelo,
                    fecha_instalacion, estado_actual, bateria_actual)
VALUES
    ('SNS-0029', 'TL420-26-30952', 'TEMPERATURA', 'Termolog Instruments', 'TL-420 Reefer', TIMESTAMP '2026-11-02 00:00:00', 'ACTIVO', 90.00),
    ('SNS-0030', 'GT900-26-38871', 'GPS', 'Geotrack Systems', 'GT-900 Satelital', TIMESTAMP '2026-11-01 00:00:00', 'ACTIVO', 93.00),
    ('SNS-0031', 'GT900-26-46790', 'GPS', 'Geotrack Systems', 'GT-900 Satelital', TIMESTAMP '2026-11-02 00:00:00', 'ACTIVO', 96.00),
    -- En ERROR: al simular lecturas, las de este sensor abren un incidente SENSOR_EN_ERROR.
    ('SNS-0032', 'HS310-26-54709', 'HUMEDAD', 'Hygrosense', 'HS-310', TIMESTAMP '2026-11-02 00:00:00', 'ERROR', 88.00),
    ('SNS-0033', 'GT900-26-62628', 'GPS', 'Geotrack Systems', 'GT-900 Satelital', TIMESTAMP '2026-11-03 00:00:00', 'ACTIVO', 94.00),
    ('SNS-0034', 'GT900-26-70547', 'GPS', 'Geotrack Systems', 'GT-900 Satelital', TIMESTAMP '2026-11-03 00:00:00', 'ACTIVO', 97.00),
    ('SNS-0035', 'HS310-26-78466', 'HUMEDAD', 'Hygrosense', 'HS-310', TIMESTAMP '2026-11-04 00:00:00', 'ACTIVO', 92.00),
    ('SNS-0036', 'GT900-26-86385', 'GPS', 'Geotrack Systems', 'GT-900 Satelital', TIMESTAMP '2026-11-04 00:00:00', 'ACTIVO', 95.00),
    ('SNS-0037', 'TL420-26-94304', 'TEMPERATURA', 'Termolog Instruments', 'TL-420 Reefer', TIMESTAMP '2026-11-04 00:00:00', 'ACTIVO', 90.00),
    ('SNS-0038', 'GT900-26-02223', 'GPS', 'Geotrack Systems', 'GT-900 Satelital', TIMESTAMP '2026-11-04 00:00:00', 'ACTIVO', 93.00)
ON CONFLICT (id_sensor) DO UPDATE SET estado_actual = EXCLUDED.estado_actual,
                                       bateria_actual = EXCLUDED.bateria_actual;

-- Cada contenedor tiene su sensor GPS (G18).
INSERT INTO contenedor_sensor (id_contenedor, id_sensor, fecha_desde)
VALUES
    ('CNT-0011', 'SNS-0029', TIMESTAMP '2026-11-02 00:00:00'),
    ('CNT-0011', 'SNS-0030', TIMESTAMP '2026-11-01 00:00:00'),
    ('CNT-0012', 'SNS-0031', TIMESTAMP '2026-11-02 00:00:00'),
    ('CNT-0013', 'SNS-0032', TIMESTAMP '2026-11-02 00:00:00'),
    ('CNT-0013', 'SNS-0033', TIMESTAMP '2026-11-03 00:00:00'),
    ('CNT-0014', 'SNS-0034', TIMESTAMP '2026-11-03 00:00:00'),
    ('CNT-0015', 'SNS-0035', TIMESTAMP '2026-11-04 00:00:00'),
    ('CNT-0015', 'SNS-0036', TIMESTAMP '2026-11-04 00:00:00'),
    ('CNT-0016', 'SNS-0037', TIMESTAMP '2026-11-04 00:00:00'),
    ('CNT-0016', 'SNS-0038', TIMESTAMP '2026-11-04 00:00:00')
ON CONFLICT (id_contenedor, id_sensor, fecha_desde) DO NOTHING;

DELETE FROM pago p USING factura f
WHERE p.id_factura = f.id_factura AND p.fecha_emision_factura = f.fecha_emision
  AND f.id_envio BETWEEN 'ENV-2026-0062' AND 'ENV-2026-0067';
DELETE FROM movimiento_cuenta WHERE id_envio BETWEEN 'ENV-2026-0062' AND 'ENV-2026-0067';
DELETE FROM factura_detalle WHERE id_envio BETWEEN 'ENV-2026-0062' AND 'ENV-2026-0067';
DELETE FROM factura WHERE id_envio BETWEEN 'ENV-2026-0062' AND 'ENV-2026-0067';
DELETE FROM tramo WHERE id_envio BETWEEN 'ENV-2026-0062' AND 'ENV-2026-0067';
DELETE FROM envio_contenedor WHERE id_envio BETWEEN 'ENV-2026-0062' AND 'ENV-2026-0067';
DELETE FROM envio WHERE id_envio BETWEEN 'ENV-2026-0062' AND 'ENV-2026-0067';

INSERT INTO envio (id_envio, id_cliente, codigo_seguimiento, fecha_creacion,
                   fecha_despacho_planificada, fecha_entrega_planificada,
                   origen, origen_pais, destino, destino_pais, estado, prioridad,
                   peso, volumen, costo_total, fecha_ultima_actualizacion)
VALUES
    ('ENV-2026-0062', 9001, 'CX481653227AR', DATE '2026-11-01', TIMESTAMP '2026-11-03 00:00:00', TIMESTAMP '2026-11-12 00:00:00', 'Buenos Aires', 'Argentina', 'Valencia', 'España', 'PREPARANDO', 'ALTA', 100.000, 10.000, 1500.00, TIMESTAMP '2026-11-01 00:00:00'),
    ('ENV-2026-0063', 9002, 'CX481660537AR', DATE '2026-11-02', TIMESTAMP '2026-11-04 00:00:00', TIMESTAMP '2026-11-14 00:00:00', 'Córdoba', 'Argentina', 'Lisboa', 'Portugal', 'EN_TRANSITO', 'NORMAL', 250.000, 20.000, 2200.00, TIMESTAMP '2026-11-02 00:00:00'),
    ('ENV-2026-0064', 9003, 'CX481667844AR', DATE '2026-11-03', TIMESTAMP '2026-11-05 00:00:00', TIMESTAMP '2026-11-16 00:00:00', 'Rosario', 'Argentina', 'Le Havre', 'Francia', 'PENDIENTE', 'NORMAL', 80.000, 8.000, 1100.00, TIMESTAMP '2026-11-03 00:00:00'),
    ('ENV-2026-0065', 9004, 'CX481675151AR', DATE '2026-11-03', TIMESTAMP '2026-11-05 00:00:00', TIMESTAMP '2026-11-08 00:00:00', 'Mendoza', 'Argentina', 'Santiago', 'Chile', 'PENDIENTE', 'NORMAL', 7400.000, 34.000, 950.00, TIMESTAMP '2026-11-03 00:00:00'),
    ('ENV-2026-0066', 9005, 'CX481682461AR', DATE '2026-11-04', TIMESTAMP '2026-11-05 00:00:00', TIMESTAMP '2026-11-14 00:00:00', 'Rosario', 'Argentina', 'Santos', 'Brasil', 'EN_TRANSITO', 'ALTA', 21500.000, 55.000, 3200.00, TIMESTAMP '2026-11-04 00:00:00'),
    ('ENV-2026-0067', 9006, 'CX481689779AR', DATE '2026-11-04', TIMESTAMP '2026-11-06 00:00:00', TIMESTAMP '2026-11-09 00:00:00', 'Buenos Aires', 'Argentina', 'Miami', 'Estados Unidos', 'PREPARANDO', 'URGENTE', 1700.000, 8.000, 4900.00, TIMESTAMP '2026-11-04 00:00:00');

INSERT INTO envio_contenedor (id_envio, id_contenedor, fecha_asignacion)
VALUES
    ('ENV-2026-0062', 'CNT-0011', TIMESTAMP '2026-11-01 00:00:00'),
    ('ENV-2026-0063', 'CNT-0012', TIMESTAMP '2026-11-02 00:00:00'),
    ('ENV-2026-0064', 'CNT-0013', TIMESTAMP '2026-11-03 00:00:00'),
    ('ENV-2026-0065', 'CNT-0014', TIMESTAMP '2026-11-03 00:00:00'),
    ('ENV-2026-0066', 'CNT-0015', TIMESTAMP '2026-11-04 00:00:00'),
    ('ENV-2026-0067', 'CNT-0016', TIMESTAMP '2026-11-04 00:00:00');

INSERT INTO tramo (id_tramo, id_envio, orden, medio_transporte, origen, destino, fecha_salida_planificada,
                   fecha_llegada_estimada, estado, costo, id_operador_logistico, id_proveedor,
                   costo_operador, costo_proveedor, origen_pais, destino_pais)
VALUES
    ('ENV-2026-0062-T1', 'ENV-2026-0062', 1, 'CAMION', 'Buenos Aires', 'Puerto de Buenos Aires', TIMESTAMP '2026-11-03 00:00:00', TIMESTAMP '2026-11-04 00:00:00', 'PENDIENTE', 500.00, 9102, 9101, 300.00, 200.00, 'Argentina', 'Argentina'),
    ('ENV-2026-0062-T2', 'ENV-2026-0062', 2, 'BARCO', 'Puerto de Buenos Aires', 'Valencia', TIMESTAMP '2026-11-05 00:00:00', TIMESTAMP '2026-11-10 00:00:00', 'PENDIENTE', 700.00, 9104, 9103, 420.00, 280.00, 'Argentina', 'España'),
    ('ENV-2026-0063-T1', 'ENV-2026-0063', 1, 'CAMION', 'Córdoba', 'Aeropuerto de Córdoba', TIMESTAMP '2026-11-04 00:00:00', TIMESTAMP '2026-11-05 00:00:00', 'EN_CURSO', 800.00, 9102, 9101, 480.00, 320.00, 'Argentina', 'Argentina'),
    ('ENV-2026-0063-T2', 'ENV-2026-0063', 2, 'AVION', 'Aeropuerto de Córdoba', 'Lisboa', TIMESTAMP '2026-11-06 00:00:00', TIMESTAMP '2026-11-11 00:00:00', 'PENDIENTE', 900.00, 9106, 9105, 540.00, 360.00, 'Argentina', 'Portugal'),
    ('ENV-2026-0064-T1', 'ENV-2026-0064', 1, 'CAMION', 'Rosario', 'Puerto de Rosario', TIMESTAMP '2026-11-05 00:00:00', TIMESTAMP '2026-11-06 00:00:00', 'PENDIENTE', 400.00, 9102, 9101, 240.00, 160.00, 'Argentina', 'Argentina'),
    ('ENV-2026-0064-T2', 'ENV-2026-0064', 2, 'BARCO', 'Puerto de Rosario', 'Le Havre', TIMESTAMP '2026-11-07 00:00:00', TIMESTAMP '2026-11-14 00:00:00', 'PENDIENTE', 500.00, 9104, 9103, 300.00, 200.00, 'Argentina', 'Francia'),
    ('ENV-2026-0065-T1', 'ENV-2026-0065', 1, 'CAMION', 'Mendoza', 'Santiago', TIMESTAMP '2026-11-05 00:00:00', TIMESTAMP '2026-11-08 00:00:00', 'PENDIENTE', 700.00, 9106, 9101, 420.00, 280.00, 'Argentina', 'Chile'),
    ('ENV-2026-0066-T1', 'ENV-2026-0066', 1, 'CAMION', 'Rosario', 'Puerto de Rosario', TIMESTAMP '2026-11-05 00:00:00', TIMESTAMP '2026-11-06 00:00:00', 'EN_CURSO', 600.00, 9109, 9108, 360.00, 240.00, 'Argentina', 'Argentina'),
    ('ENV-2026-0066-T2', 'ENV-2026-0066', 2, 'BARCO', 'Puerto de Rosario', 'Santos', TIMESTAMP '2026-11-07 00:00:00', TIMESTAMP '2026-11-14 00:00:00', 'PENDIENTE', 1800.00, 9111, 9110, 1080.00, 720.00, 'Argentina', 'Brasil'),
    ('ENV-2026-0067-T1', 'ENV-2026-0067', 1, 'CAMION', 'Buenos Aires', 'Aeropuerto de Buenos Aires', TIMESTAMP '2026-11-06 00:00:00', TIMESTAMP '2026-11-07 00:00:00', 'PENDIENTE', 450.00, 9109, 9112, 270.00, 180.00, 'Argentina', 'Argentina'),
    ('ENV-2026-0067-T2', 'ENV-2026-0067', 2, 'AVION', 'Aeropuerto de Buenos Aires', 'Miami', TIMESTAMP '2026-11-08 00:00:00', TIMESTAMP '2026-11-09 00:00:00', 'PENDIENTE', 3200.00, 9114, 9113, 1920.00, 1280.00, 'Argentina', 'Estados Unidos');

-- Efectos financieros equivalentes a la generación del envío. Saldos desde el
-- punto de vista de la empresa: DEBITO suma (factura al cliente, pago a un
-- tercero) y CREDITO resta (cobro al cliente, servicio contratado).
INSERT INTO cuenta_corriente (id_cliente, id_tercero, tipo_cuenta, moneda, saldo, fecha_actualizacion)
SELECT CASE WHEN r.rol = 'CLIENTE' THEN r.id_tercero END, r.id_tercero, r.rol, 'ARS', 0, CURRENT_TIMESTAMP
FROM tercero_rol r
WHERE r.id_tercero IN (9001, 9002, 9003, 9004, 9005, 9006, 9101, 9102, 9103, 9104, 9105, 9106, 9108, 9109, 9110, 9111, 9112, 9113, 9114)
  AND NOT EXISTS (
      SELECT 1 FROM cuenta_corriente cc
      WHERE COALESCE(cc.id_tercero, cc.id_cliente) = r.id_tercero AND cc.tipo_cuenta = r.rol
  );

INSERT INTO factura (id_cliente, id_tercero, tipo_factura, periodo, id_envio, fecha_emision, importe_total, estado)
SELECT e.id_cliente, e.id_cliente, 'EMITIDA', to_char(e.fecha_creacion, 'YYYY-MM'), e.id_envio,
       e.fecha_creacion, e.costo_total, 'Pendiente'
FROM envio e
WHERE e.id_envio BETWEEN 'ENV-2026-0062' AND 'ENV-2026-0067';

INSERT INTO factura_detalle (id_factura, fecha_emision_factura, id_envio, concepto, cantidad, precio_unitario, subtotal)
SELECT f.id_factura, f.fecha_emision, f.id_envio, 'Servicio logístico del envío ' || f.id_envio, 1,
       f.importe_total, f.importe_total
FROM factura f
WHERE f.id_envio BETWEEN 'ENV-2026-0062' AND 'ENV-2026-0067';

INSERT INTO movimiento_cuenta (id_cuenta, fecha, tipo, concepto, importe, id_factura, id_envio, saldo_resultante)
SELECT cc.id_cuenta, e.fecha_creacion, 'DEBITO', 'Factura del envío ' || e.id_envio,
       e.costo_total, f.id_factura, e.id_envio, e.costo_total
FROM envio e
JOIN factura f ON f.id_envio = e.id_envio
JOIN cuenta_corriente cc ON cc.id_tercero = e.id_cliente AND cc.tipo_cuenta = 'CLIENTE'
WHERE e.id_envio BETWEEN 'ENV-2026-0062' AND 'ENV-2026-0067';

-- Servicio contratado: cada tercero del tramo por su propio costo.
INSERT INTO movimiento_cuenta (id_cuenta, fecha, tipo, concepto, importe, id_envio, saldo_resultante)
SELECT cc.id_cuenta, e.fecha_creacion, 'CREDITO', 'Servicio contratado: tramo ' || t.id_tramo,
       CASE cc.tipo_cuenta WHEN 'PROVEEDOR' THEN t.costo_proveedor ELSE t.costo_operador END, e.id_envio, 0
FROM tramo t
JOIN envio e ON e.id_envio = t.id_envio
JOIN cuenta_corriente cc
  ON (cc.id_tercero = t.id_proveedor AND cc.tipo_cuenta = 'PROVEEDOR')
  OR (cc.id_tercero = t.id_operador_logistico AND cc.tipo_cuenta = 'OPERADOR_LOGISTICO')
WHERE e.id_envio BETWEEN 'ENV-2026-0062' AND 'ENV-2026-0067'
  AND CASE cc.tipo_cuenta WHEN 'PROVEEDOR' THEN t.costo_proveedor ELSE t.costo_operador END > 0;

-- Cobros: parcial de la factura de ENV-2026-0062, total de la de ENV-2026-0064 (que
-- queda Pagado) y parcial de la de ENV-2026-0066. Se borran y recrean con los envíos.
INSERT INTO pago (id_factura, fecha_emision_factura, fecha_pago, monto, medio_pago, id_tercero, tipo_pago, id_cuenta)
SELECT f.id_factura, f.fecha_emision, c.fecha, c.monto, 'TRANSFERENCIA', f.id_tercero, 'COBRO', cc.id_cuenta
FROM (VALUES ('ENV-2026-0062', DATE '2026-11-10', 500.00),
             ('ENV-2026-0064', DATE '2026-11-12', 1100.00),
             ('ENV-2026-0066', DATE '2026-11-05', 1000.00)) AS c(id_envio, fecha, monto)
JOIN factura f ON f.id_envio = c.id_envio
JOIN cuenta_corriente cc ON cc.id_tercero = f.id_tercero AND cc.tipo_cuenta = 'CLIENTE';

INSERT INTO movimiento_cuenta (id_cuenta, fecha, tipo, concepto, importe, id_factura, id_envio, saldo_resultante)
SELECT p.id_cuenta, p.fecha_pago, 'CREDITO', 'Cobro de la factura ' || f.id_factura,
       p.monto, f.id_factura, f.id_envio, 0
FROM pago p
JOIN factura f ON f.id_factura = p.id_factura AND f.fecha_emision = p.fecha_emision_factura
WHERE p.tipo_pago = 'COBRO' AND f.id_envio BETWEEN 'ENV-2026-0062' AND 'ENV-2026-0067';

UPDATE factura SET estado = 'Pagado' WHERE id_envio = 'ENV-2026-0064';

-- Pagos a proveedores y operadores logísticos para comprobar el circuito de pagos.
INSERT INTO pago (fecha_pago, monto, medio_pago, id_tercero, tipo_pago, id_cuenta)
SELECT DATE '2026-11-15', 200.00, 'TRANSFERENCIA', 9101, 'PAGO', cc.id_cuenta
FROM cuenta_corriente cc
WHERE cc.id_tercero = 9101 AND cc.tipo_cuenta = 'PROVEEDOR'
  AND NOT EXISTS (SELECT 1 FROM pago p WHERE p.id_tercero = 9101 AND p.fecha_pago = DATE '2026-11-15');

INSERT INTO movimiento_cuenta (id_cuenta, fecha, tipo, concepto, importe, id_envio, saldo_resultante)
SELECT cc.id_cuenta, TIMESTAMP '2026-11-15 00:00:00', 'DEBITO', 'Pago por transferencia a Transportes Ruta 9 S.R.L.',
       200.00, NULL, 0
FROM cuenta_corriente cc
WHERE cc.id_tercero = 9101 AND cc.tipo_cuenta = 'PROVEEDOR'
  AND NOT EXISTS (
      SELECT 1 FROM movimiento_cuenta mc
      WHERE mc.id_cuenta = cc.id_cuenta AND mc.concepto = 'Pago por transferencia a Transportes Ruta 9 S.R.L.'
  );

INSERT INTO pago (fecha_pago, monto, medio_pago, id_tercero, tipo_pago, id_cuenta)
SELECT DATE '2026-11-16', 240.00, 'TRANSFERENCIA', 9108, 'PAGO', cc.id_cuenta
FROM cuenta_corriente cc
WHERE cc.id_tercero = 9108 AND cc.tipo_cuenta = 'PROVEEDOR'
  AND NOT EXISTS (SELECT 1 FROM pago p WHERE p.id_tercero = 9108 AND p.fecha_pago = DATE '2026-11-16');

INSERT INTO movimiento_cuenta (id_cuenta, fecha, tipo, concepto, importe, id_envio, saldo_resultante)
SELECT cc.id_cuenta, TIMESTAMP '2026-11-16 00:00:00', 'DEBITO', 'Pago por transferencia a Camiones del Litoral S.R.L.',
       240.00, NULL, 0
FROM cuenta_corriente cc
WHERE cc.id_tercero = 9108 AND cc.tipo_cuenta = 'PROVEEDOR'
  AND NOT EXISTS (
      SELECT 1 FROM movimiento_cuenta mc
      WHERE mc.id_cuenta = cc.id_cuenta AND mc.concepto = 'Pago por transferencia a Camiones del Litoral S.R.L.'
  );

INSERT INTO pago (fecha_pago, monto, medio_pago, id_tercero, tipo_pago, id_cuenta)
SELECT DATE '2026-11-16', 400.00, 'TRANSFERENCIA', 9109, 'PAGO', cc.id_cuenta
FROM cuenta_corriente cc
WHERE cc.id_tercero = 9109 AND cc.tipo_cuenta = 'OPERADOR_LOGISTICO'
  AND NOT EXISTS (SELECT 1 FROM pago p WHERE p.id_tercero = 9109 AND p.fecha_pago = DATE '2026-11-16');

INSERT INTO movimiento_cuenta (id_cuenta, fecha, tipo, concepto, importe, id_envio, saldo_resultante)
SELECT cc.id_cuenta, TIMESTAMP '2026-11-16 00:00:00', 'DEBITO', 'Pago por transferencia a Puerto Nuevo Operadores S.A.',
       400.00, NULL, 0
FROM cuenta_corriente cc
WHERE cc.id_tercero = 9109 AND cc.tipo_cuenta = 'OPERADOR_LOGISTICO'
  AND NOT EXISTS (
      SELECT 1 FROM movimiento_cuenta mc
      WHERE mc.id_cuenta = cc.id_cuenta AND mc.concepto = 'Pago por transferencia a Puerto Nuevo Operadores S.A.'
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
  AND COALESCE(cc.id_tercero, cc.id_cliente) IN (9001, 9002, 9003, 9004, 9005, 9006, 9101, 9102, 9103, 9104, 9105, 9106, 9108, 9109, 9110, 9111, 9112, 9113, 9114);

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
      WHERE COALESCE(id_tercero, id_cliente) IN (9001, 9002, 9003, 9004, 9005, 9006, 9101, 9102, 9103, 9104, 9105, 9106, 9108, 9109, 9110, 9111, 9112, 9113, 9114));

-- Control: ningún tramo de prueba puede quedar sin origen o destino.
DO $$
DECLARE incompletos INTEGER;
BEGIN
    SELECT count(*) INTO incompletos FROM tramo
    WHERE id_envio BETWEEN 'ENV-2026-0062' AND 'ENV-2026-0067'
      AND (origen IS NULL OR btrim(origen) = '' OR destino IS NULL OR btrim(destino) = '');
    IF incompletos > 0 THEN
        RAISE EXCEPTION 'Hay % tramo(s) de prueba sin origen o destino', incompletos;
    END IF;
END $$;

COMMIT;
