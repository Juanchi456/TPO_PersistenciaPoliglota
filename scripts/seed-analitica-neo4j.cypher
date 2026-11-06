// Proyección idempotente de los datos TEST-HIST-* cargados por seed-analitica.sql.
// Se ejecuta después del seed de PostgreSQL. Mismas propiedades y relaciones que
// Neo4jShipmentProjectionRepositoryImpl y Neo4jPartyProjectionRepositoryImpl.

MATCH (t:Tramo)
WHERE t.id_tramo STARTS WITH 'TEST-HIST-'
DETACH DELETE t;
MATCH (e:Envio)
WHERE e.id_envio STARTS WITH 'TEST-HIST-'
DETACH DELETE e;
MATCH (c:Contenedor)
WHERE c.id_contenedor STARTS WITH 'TEST-HIST-'
OPTIONAL MATCH (c)-[r:TIENE_SENSOR]->()
DELETE r;

UNWIND [
  {id: 9001, razon: 'Cliente de Prueba Logistica 1', cuit: '20-90010001-7', email: 'cliente.test.1@logistica.local'},
  {id: 9002, razon: 'Cliente de Prueba Logistica 2', cuit: '20-90010002-6', email: 'cliente.test.2@logistica.local'},
  {id: 9003, razon: 'Cliente de Prueba Logistica 3', cuit: '20-90010003-5', email: 'cliente.test.3@logistica.local'},
  {id: 9004, razon: 'Cliente de Prueba Logistica 4', cuit: '20-90010004-4', email: 'cliente.test.4@logistica.local'}
] AS dato
// ON CREATE: igual que seed-analitica.sql (ON CONFLICT DO NOTHING), no pisa
// los datos de maestros que ya existen y pudieron modificarse desde la terminal.
MERGE (c:Cliente {id_cliente: dato.id})
ON CREATE SET c.razon_social = dato.razon, c.cuit = dato.cuit, c.email = dato.email,
    c.pais = 'Argentina', c.estado = 'ACTIVO';

UNWIND [
  {id: 9101, razon: 'Proveedor de Transporte Test 1', cuit: '30-91010001-9', rol: 'PROVEEDOR'},
  {id: 9102, razon: 'Operador Logistico Test 1', cuit: '30-91020001-8', rol: 'OPERADOR_LOGISTICO'},
  {id: 9103, razon: 'Proveedor de Transporte Test 2', cuit: '30-91030001-7', rol: 'PROVEEDOR'},
  {id: 9104, razon: 'Operador Logistico Test 2', cuit: '30-91040001-6', rol: 'OPERADOR_LOGISTICO'},
  {id: 9105, razon: 'Aerolinea de Carga Test', cuit: '30-91050001-5', rol: 'PROVEEDOR'},
  {id: 9106, razon: 'Operador Logistico Test 3', cuit: '30-91060001-4', rol: 'OPERADOR_LOGISTICO'},
  {id: 9107, razon: 'Ferrocarril de Carga Test', cuit: '30-91070001-3', rol: 'PROVEEDOR'}
] AS dato
MERGE (t:Tercero {id_tercero: dato.id})
ON CREATE SET t.razon_social = dato.razon, t.cuit = dato.cuit, t.tipo_persona = 'JURIDICA',
    t.pais = 'Argentina', t.estado = 'ACTIVO';

UNWIND [
  {id: 'TEST-HIST-CONT-01', codigo: 'THSU0000011', tipo: 'REFRIGERADO', capacidad: '40T'},
  {id: 'TEST-HIST-CONT-02', codigo: 'THSU0000022', tipo: 'SECO', capacidad: '40T'},
  {id: 'TEST-HIST-CONT-03', codigo: 'THSU0000033', tipo: 'REFRIGERADO', capacidad: '20T'},
  {id: 'TEST-HIST-CONT-04', codigo: 'THSU0000044', tipo: 'SECO', capacidad: '20T'},
  {id: 'TEST-HIST-CONT-05', codigo: 'THSU0000055', tipo: 'REFRIGERADO', capacidad: '40T'}
] AS dato
MERGE (c:Contenedor {id_contenedor: dato.id})
SET c.codigo_internacional = dato.codigo, c.tipo = dato.tipo,
    c.capacidad = dato.capacidad, c.estado = 'ACTIVO';

UNWIND [
  {id: 'TEST-HIST-SENS-011', serie: 'THS-SER-011', tipo: 'TEMPERATURA', contenedor: 'TEST-HIST-CONT-01'},
  {id: 'TEST-HIST-SENS-012', serie: 'THS-SER-012', tipo: 'GPS', contenedor: 'TEST-HIST-CONT-01'},
  {id: 'TEST-HIST-SENS-021', serie: 'THS-SER-021', tipo: 'HUMEDAD', contenedor: 'TEST-HIST-CONT-02'},
  {id: 'TEST-HIST-SENS-022', serie: 'THS-SER-022', tipo: 'GPS', contenedor: 'TEST-HIST-CONT-02'},
  {id: 'TEST-HIST-SENS-031', serie: 'THS-SER-031', tipo: 'TEMPERATURA', contenedor: 'TEST-HIST-CONT-03'},
  {id: 'TEST-HIST-SENS-032', serie: 'THS-SER-032', tipo: 'GPS', contenedor: 'TEST-HIST-CONT-03'},
  {id: 'TEST-HIST-SENS-041', serie: 'THS-SER-041', tipo: 'HUMEDAD', contenedor: 'TEST-HIST-CONT-04'},
  {id: 'TEST-HIST-SENS-042', serie: 'THS-SER-042', tipo: 'GPS', contenedor: 'TEST-HIST-CONT-04'},
  {id: 'TEST-HIST-SENS-051', serie: 'THS-SER-051', tipo: 'TEMPERATURA', contenedor: 'TEST-HIST-CONT-05'},
  {id: 'TEST-HIST-SENS-052', serie: 'THS-SER-052', tipo: 'GPS', contenedor: 'TEST-HIST-CONT-05'}
] AS dato
MERGE (s:Sensor {id_sensor: dato.id})
SET s.numero_serie = dato.serie, s.tipo = dato.tipo, s.fabricante = 'Sensor Test',
    s.estado_actual = 'ACTIVO', s.bateria_actual = 80.0
WITH s, dato
MATCH (c:Contenedor {id_contenedor: dato.contenedor})
MERGE (c)-[:TIENE_SENSOR {fecha_desde: '2025-12-01T00:00'}]->(s);

UNWIND [
  {id: 'TEST-HIST-001', cliente: 9001, tracking: 'TEST-HTRACK-001', creado: '2026-01-05', origen: 'Buenos Aires', origenPais: 'Argentina', destino: 'Madrid', destinoPais: 'España', estado: 'ENTREGADO', prioridad: 'NORMAL', peso: 10750.0, volumen: 44.0, costo: 4063.5, contenedor: 'TEST-HIST-CONT-01'},
  {id: 'TEST-HIST-002', cliente: 9001, tracking: 'TEST-HTRACK-002', creado: '2026-02-10', origen: 'Buenos Aires', origenPais: 'Argentina', destino: 'Madrid', destinoPais: 'España', estado: 'ENTREGADO', prioridad: 'NORMAL', peso: 11500.0, volumen: 48.0, costo: 4131.0, contenedor: 'TEST-HIST-CONT-04'},
  {id: 'TEST-HIST-003', cliente: 9001, tracking: 'TEST-HTRACK-003', creado: '2026-03-02', origen: 'Rosario', origenPais: 'Argentina', destino: 'Santos', destinoPais: 'Brasil', estado: 'ENTREGADO', prioridad: 'ALTA', peso: 12250.0, volumen: 40.0, costo: 3334.5, contenedor: 'TEST-HIST-CONT-03'},
  {id: 'TEST-HIST-004', cliente: 9001, tracking: 'TEST-HTRACK-004', creado: '2026-04-06', origen: 'Buenos Aires', origenPais: 'Argentina', destino: 'Miami', destinoPais: 'Estados Unidos', estado: 'ENTREGADO', prioridad: 'URGENTE', peso: 10000.0, volumen: 44.0, costo: 5103.0, contenedor: 'TEST-HIST-CONT-02'},
  {id: 'TEST-HIST-005', cliente: 9001, tracking: 'TEST-HTRACK-005', creado: '2026-06-01', origen: 'Buenos Aires', origenPais: 'Argentina', destino: 'Madrid', destinoPais: 'España', estado: 'ENTREGADO', prioridad: 'NORMAL', peso: 10750.0, volumen: 48.0, costo: 3996.0, contenedor: 'TEST-HIST-CONT-02'},
  {id: 'TEST-HIST-006', cliente: 9001, tracking: 'TEST-HTRACK-006', creado: '2026-07-06', origen: 'Rosario', origenPais: 'Argentina', destino: 'Santos', destinoPais: 'Brasil', estado: 'ENTREGADO', prioridad: 'ALTA', peso: 11500.0, volumen: 40.0, costo: 3199.5, contenedor: 'TEST-HIST-CONT-03'},
  {id: 'TEST-HIST-007', cliente: 9002, tracking: 'TEST-HTRACK-007', creado: '2026-01-12', origen: 'Cordoba', origenPais: 'Argentina', destino: 'Lisboa', destinoPais: 'Portugal', estado: 'ENTREGADO', prioridad: 'NORMAL', peso: 6250.0, volumen: 26.0, costo: 4293.0, contenedor: 'TEST-HIST-CONT-02'},
  {id: 'TEST-HIST-008', cliente: 9002, tracking: 'TEST-HTRACK-008', creado: '2026-04-13', origen: 'Cordoba', origenPais: 'Argentina', destino: 'Lisboa', destinoPais: 'Portugal', estado: 'ENTREGADO', prioridad: 'NORMAL', peso: 4000.0, volumen: 30.0, costo: 4360.5, contenedor: 'TEST-HIST-CONT-05'},
  {id: 'TEST-HIST-009', cliente: 9002, tracking: 'TEST-HTRACK-009', creado: '2026-07-13', origen: 'Cordoba', origenPais: 'Argentina', destino: 'Lisboa', destinoPais: 'Portugal', estado: 'ENTREGADO', prioridad: 'ALTA', peso: 4750.0, volumen: 22.0, costo: 4428.0, contenedor: 'TEST-HIST-CONT-02'},
  {id: 'TEST-HIST-010', cliente: 9002, tracking: 'TEST-HTRACK-010', creado: '2026-05-04', origen: 'Buenos Aires', origenPais: 'Argentina', destino: 'Madrid', destinoPais: 'España', estado: 'ENTREGADO', prioridad: 'NORMAL', peso: 5500.0, volumen: 26.0, costo: 3996.0, contenedor: 'TEST-HIST-CONT-04'},
  {id: 'TEST-HIST-011', cliente: 9003, tracking: 'TEST-HTRACK-011', creado: '2026-02-02', origen: 'Buenos Aires', origenPais: 'Argentina', destino: 'Paris', destinoPais: 'Francia', estado: 'ENTREGADO', prioridad: 'NORMAL', peso: 3750.0, volumen: 17.0, costo: 5069.25, contenedor: 'TEST-HIST-CONT-05'},
  {id: 'TEST-HIST-012', cliente: 9003, tracking: 'TEST-HTRACK-012', creado: '2026-06-15', origen: 'Buenos Aires', origenPais: 'Argentina', destino: 'Paris', destinoPais: 'Francia', estado: 'ENTREGADO', prioridad: 'NORMAL', peso: 1500.0, volumen: 9.0, costo: 5170.5, contenedor: 'TEST-HIST-CONT-04'},
  {id: 'TEST-HIST-013', cliente: 9003, tracking: 'TEST-HTRACK-013', creado: '2026-08-03', origen: 'Buenos Aires', origenPais: 'Argentina', destino: 'Miami', destinoPais: 'Estados Unidos', estado: 'ENTREGADO', prioridad: 'URGENTE', peso: 2250.0, volumen: 13.0, costo: 5035.5, contenedor: 'TEST-HIST-CONT-04'},
  {id: 'TEST-HIST-014', cliente: 9004, tracking: 'TEST-HTRACK-014', creado: '2026-01-19', origen: 'Mendoza', origenPais: 'Argentina', destino: 'Santiago', destinoPais: 'Chile', estado: 'ENTREGADO', prioridad: 'NORMAL', peso: 8000.0, volumen: 38.0, costo: 864.0, contenedor: 'TEST-HIST-CONT-03'},
  {id: 'TEST-HIST-015', cliente: 9004, tracking: 'TEST-HTRACK-015', creado: '2026-03-16', origen: 'Mendoza', origenPais: 'Argentina', destino: 'Santiago', destinoPais: 'Chile', estado: 'ENTREGADO', prioridad: 'NORMAL', peso: 8750.0, volumen: 30.0, costo: 729.0, contenedor: 'TEST-HIST-CONT-01'},
  {id: 'TEST-HIST-016', cliente: 9004, tracking: 'TEST-HTRACK-016', creado: '2026-05-18', origen: 'Mendoza', origenPais: 'Argentina', destino: 'Santiago', destinoPais: 'Chile', estado: 'ENTREGADO', prioridad: 'NORMAL', peso: 6500.0, volumen: 34.0, costo: 762.75, contenedor: 'TEST-HIST-CONT-02'},
  {id: 'TEST-HIST-017', cliente: 9004, tracking: 'TEST-HTRACK-017', creado: '2026-08-17', origen: 'Mendoza', origenPais: 'Argentina', destino: 'Santiago', destinoPais: 'Chile', estado: 'ENTREGADO', prioridad: 'NORMAL', peso: 7250.0, volumen: 38.0, costo: 796.5, contenedor: 'TEST-HIST-CONT-04'},
  {id: 'TEST-HIST-018', cliente: 9004, tracking: 'TEST-HTRACK-018', creado: '2026-09-07', origen: 'Rosario', origenPais: 'Argentina', destino: 'Santos', destinoPais: 'Brasil', estado: 'ENTREGADO', prioridad: 'NORMAL', peso: 8000.0, volumen: 30.0, costo: 3334.5, contenedor: 'TEST-HIST-CONT-02'},
  {id: 'TEST-HIST-019', cliente: 9003, tracking: 'TEST-HTRACK-019', creado: '2026-09-21', origen: 'Rosario', origenPais: 'Argentina', destino: 'Santos', destinoPais: 'Brasil', estado: 'ENTREGADO', prioridad: 'ALTA', peso: 3750.0, volumen: 13.0, costo: 3402.0, contenedor: 'TEST-HIST-CONT-01'},
  {id: 'TEST-HIST-020', cliente: 9001, tracking: 'TEST-HTRACK-020', creado: '2026-09-14', origen: 'Buenos Aires', origenPais: 'Argentina', destino: 'Madrid', destinoPais: 'España', estado: 'ENTREGADO', prioridad: 'NORMAL', peso: 10000.0, volumen: 48.0, costo: 3996.0, contenedor: 'TEST-HIST-CONT-04'},
  {id: 'TEST-HIST-021', cliente: 9002, tracking: 'TEST-HTRACK-021', creado: '2026-10-16', origen: 'Cordoba', origenPais: 'Argentina', destino: 'Lisboa', destinoPais: 'Portugal', estado: 'EN_TRANSITO', prioridad: 'NORMAL', peso: 4750.0, volumen: 22.0, costo: 4225.5, contenedor: 'TEST-HIST-CONT-02'},
  {id: 'TEST-HIST-022', cliente: 9001, tracking: 'TEST-HTRACK-022', creado: '2026-10-12', origen: 'Rosario', origenPais: 'Argentina', destino: 'Santos', destinoPais: 'Brasil', estado: 'DEMORADO', prioridad: 'ALTA', peso: 11500.0, volumen: 44.0, costo: 3267.0, contenedor: 'TEST-HIST-CONT-05'},
  {id: 'TEST-HIST-023', cliente: 9004, tracking: 'TEST-HTRACK-023', creado: '2026-11-01', origen: 'Mendoza', origenPais: 'Argentina', destino: 'Santiago', destinoPais: 'Chile', estado: 'EN_TRANSITO', prioridad: 'NORMAL', peso: 8750.0, volumen: 38.0, costo: 830.25, contenedor: 'TEST-HIST-CONT-04'},
  {id: 'TEST-HIST-024', cliente: 9003, tracking: 'TEST-HTRACK-024', creado: '2026-05-25', origen: 'Buenos Aires', origenPais: 'Argentina', destino: 'Miami', destinoPais: 'Estados Unidos', estado: 'CANCELADO', prioridad: 'NORMAL', peso: 1500.0, volumen: 9.0, costo: 5103.0, contenedor: 'TEST-HIST-CONT-02'}
] AS dato
MERGE (e:Envio {id_envio: dato.id})
SET e.codigo_seguimiento = dato.tracking, e.id_cliente = dato.cliente,
    e.fecha_creacion = dato.creado, e.origen = dato.origen, e.origen_pais = dato.origenPais,
    e.destino = dato.destino, e.destino_pais = dato.destinoPais, e.estado = dato.estado,
    e.prioridad = dato.prioridad, e.peso = dato.peso, e.volumen = dato.volumen,
    e.costo_total = dato.costo
WITH e, dato
MATCH (c:Cliente {id_cliente: dato.cliente})
MERGE (c)-[:SOLICITA]->(e)
WITH e, dato
MATCH (contenedor:Contenedor {id_contenedor: dato.contenedor})
MERGE (e)-[:USA]->(contenedor);

// Tramos con lugares, países y costo de cada tercero, iguales a PostgreSQL.
UNWIND [
  {id: 'TEST-HIST-001-T1', envio: 'TEST-HIST-001', orden: 1, medio: 'CAMION', estado: 'COMPLETADO', origen: 'Buenos Aires', origenPais: 'Argentina', destino: 'Puerto de Buenos Aires', destinoPais: 'Argentina', costo: 405.0, costoOperador: 243.0, costoProveedor: 162.0, operador: 9102, proveedor: 9101},
  {id: 'TEST-HIST-001-T2', envio: 'TEST-HIST-001', orden: 2, medio: 'BARCO', estado: 'COMPLETADO', origen: 'Puerto de Buenos Aires', origenPais: 'Argentina', destino: 'Madrid', destinoPais: 'España', costo: 2605.0, costoOperador: 1563.0, costoProveedor: 1042.0, operador: 9104, proveedor: 9103},
  {id: 'TEST-HIST-002-T1', envio: 'TEST-HIST-002', orden: 1, medio: 'CAMION', estado: 'COMPLETADO', origen: 'Buenos Aires', origenPais: 'Argentina', destino: 'Puerto de Buenos Aires', destinoPais: 'Argentina', costo: 430.0, costoOperador: 258.0, costoProveedor: 172.0, operador: 9102, proveedor: 9101},
  {id: 'TEST-HIST-002-T2', envio: 'TEST-HIST-002', orden: 2, medio: 'BARCO', estado: 'COMPLETADO', origen: 'Puerto de Buenos Aires', origenPais: 'Argentina', destino: 'Madrid', destinoPais: 'España', costo: 2630.0, costoOperador: 1578.0, costoProveedor: 1052.0, operador: 9104, proveedor: 9103},
  {id: 'TEST-HIST-003-T1', envio: 'TEST-HIST-003', orden: 1, medio: 'CAMION', estado: 'COMPLETADO', origen: 'Rosario', origenPais: 'Argentina', destino: 'Puerto de Rosario', destinoPais: 'Argentina', costo: 535.0, costoOperador: 321.0, costoProveedor: 214.0, operador: 9102, proveedor: 9101},
  {id: 'TEST-HIST-003-T2', envio: 'TEST-HIST-003', orden: 2, medio: 'BARCO', estado: 'COMPLETADO', origen: 'Puerto de Rosario', origenPais: 'Argentina', destino: 'Santos', destinoPais: 'Brasil', costo: 1935.0, costoOperador: 1161.0, costoProveedor: 774.0, operador: 9104, proveedor: 9103},
  {id: 'TEST-HIST-004-T1', envio: 'TEST-HIST-004', orden: 1, medio: 'CAMION', estado: 'COMPLETADO', origen: 'Buenos Aires', origenPais: 'Argentina', destino: 'Aeropuerto de Buenos Aires', destinoPais: 'Argentina', costo: 480.0, costoOperador: 288.0, costoProveedor: 192.0, operador: 9102, proveedor: 9101},
  {id: 'TEST-HIST-004-T2', envio: 'TEST-HIST-004', orden: 2, medio: 'AVION', estado: 'COMPLETADO', origen: 'Aeropuerto de Buenos Aires', origenPais: 'Argentina', destino: 'Miami', destinoPais: 'Estados Unidos', costo: 3300.0, costoOperador: 1980.0, costoProveedor: 1320.0, operador: 9106, proveedor: 9105},
  {id: 'TEST-HIST-005-T1', envio: 'TEST-HIST-005', orden: 1, medio: 'CAMION', estado: 'COMPLETADO', origen: 'Buenos Aires', origenPais: 'Argentina', destino: 'Puerto de Buenos Aires', destinoPais: 'Argentina', costo: 380.0, costoOperador: 228.0, costoProveedor: 152.0, operador: 9102, proveedor: 9101},
  {id: 'TEST-HIST-005-T2', envio: 'TEST-HIST-005', orden: 2, medio: 'BARCO', estado: 'COMPLETADO', origen: 'Puerto de Buenos Aires', origenPais: 'Argentina', destino: 'Madrid', destinoPais: 'España', costo: 2580.0, costoOperador: 1548.0, costoProveedor: 1032.0, operador: 9104, proveedor: 9103},
  {id: 'TEST-HIST-006-T1', envio: 'TEST-HIST-006', orden: 1, medio: 'CAMION', estado: 'COMPLETADO', origen: 'Rosario', origenPais: 'Argentina', destino: 'Puerto de Rosario', destinoPais: 'Argentina', costo: 485.0, costoOperador: 291.0, costoProveedor: 194.0, operador: 9102, proveedor: 9101},
  {id: 'TEST-HIST-006-T2', envio: 'TEST-HIST-006', orden: 2, medio: 'BARCO', estado: 'COMPLETADO', origen: 'Puerto de Rosario', origenPais: 'Argentina', destino: 'Santos', destinoPais: 'Brasil', costo: 1885.0, costoOperador: 1131.0, costoProveedor: 754.0, operador: 9104, proveedor: 9103},
  {id: 'TEST-HIST-007-T1', envio: 'TEST-HIST-007', orden: 1, medio: 'CAMION', estado: 'COMPLETADO', origen: 'Cordoba', origenPais: 'Argentina', destino: 'Puerto de Rosario', destinoPais: 'Argentina', costo: 430.0, costoOperador: 258.0, costoProveedor: 172.0, operador: 9102, proveedor: 9101},
  {id: 'TEST-HIST-007-T2', envio: 'TEST-HIST-007', orden: 2, medio: 'BARCO', estado: 'COMPLETADO', origen: 'Puerto de Rosario', origenPais: 'Argentina', destino: 'Lisboa', destinoPais: 'Portugal', costo: 2750.0, costoOperador: 1650.0, costoProveedor: 1100.0, operador: 9104, proveedor: 9103},
  {id: 'TEST-HIST-008-T1', envio: 'TEST-HIST-008', orden: 1, medio: 'CAMION', estado: 'COMPLETADO', origen: 'Cordoba', origenPais: 'Argentina', destino: 'Puerto de Rosario', destinoPais: 'Argentina', costo: 455.0, costoOperador: 273.0, costoProveedor: 182.0, operador: 9102, proveedor: 9101},
  {id: 'TEST-HIST-008-T2', envio: 'TEST-HIST-008', orden: 2, medio: 'BARCO', estado: 'COMPLETADO', origen: 'Puerto de Rosario', origenPais: 'Argentina', destino: 'Lisboa', destinoPais: 'Portugal', costo: 2775.0, costoOperador: 1665.0, costoProveedor: 1110.0, operador: 9104, proveedor: 9103},
  {id: 'TEST-HIST-009-T1', envio: 'TEST-HIST-009', orden: 1, medio: 'CAMION', estado: 'COMPLETADO', origen: 'Cordoba', origenPais: 'Argentina', destino: 'Puerto de Rosario', destinoPais: 'Argentina', costo: 480.0, costoOperador: 288.0, costoProveedor: 192.0, operador: 9102, proveedor: 9101},
  {id: 'TEST-HIST-009-T2', envio: 'TEST-HIST-009', orden: 2, medio: 'BARCO', estado: 'COMPLETADO', origen: 'Puerto de Rosario', origenPais: 'Argentina', destino: 'Lisboa', destinoPais: 'Portugal', costo: 2800.0, costoOperador: 1680.0, costoProveedor: 1120.0, operador: 9104, proveedor: 9103},
  {id: 'TEST-HIST-010-T1', envio: 'TEST-HIST-010', orden: 1, medio: 'CAMION', estado: 'COMPLETADO', origen: 'Buenos Aires', origenPais: 'Argentina', destino: 'Puerto de Buenos Aires', destinoPais: 'Argentina', costo: 380.0, costoOperador: 228.0, costoProveedor: 152.0, operador: 9102, proveedor: 9101},
  {id: 'TEST-HIST-010-T2', envio: 'TEST-HIST-010', orden: 2, medio: 'BARCO', estado: 'COMPLETADO', origen: 'Puerto de Buenos Aires', origenPais: 'Argentina', destino: 'Madrid', destinoPais: 'España', costo: 2580.0, costoOperador: 1548.0, costoProveedor: 1032.0, operador: 9104, proveedor: 9103},
  {id: 'TEST-HIST-011-T1', envio: 'TEST-HIST-011', orden: 1, medio: 'CAMION', estado: 'COMPLETADO', origen: 'Buenos Aires', origenPais: 'Argentina', destino: 'Puerto de Buenos Aires', destinoPais: 'Argentina', costo: 405.0, costoOperador: 243.0, costoProveedor: 162.0, operador: 9102, proveedor: 9101},
  {id: 'TEST-HIST-011-T2', envio: 'TEST-HIST-011', orden: 2, medio: 'BARCO', estado: 'COMPLETADO', origen: 'Puerto de Buenos Aires', origenPais: 'Argentina', destino: 'Puerto de Le Havre', destinoPais: 'Francia', costo: 2725.0, costoOperador: 1635.0, costoProveedor: 1090.0, operador: 9104, proveedor: 9103},
  {id: 'TEST-HIST-011-T3', envio: 'TEST-HIST-011', orden: 3, medio: 'TREN', estado: 'COMPLETADO', origen: 'Puerto de Le Havre', origenPais: 'Francia', destino: 'Paris', destinoPais: 'Francia', costo: 625.0, costoOperador: 375.0, costoProveedor: 250.0, operador: 9106, proveedor: 9107},
  {id: 'TEST-HIST-012-T1', envio: 'TEST-HIST-012', orden: 1, medio: 'CAMION', estado: 'COMPLETADO', origen: 'Buenos Aires', origenPais: 'Argentina', destino: 'Puerto de Buenos Aires', destinoPais: 'Argentina', costo: 430.0, costoOperador: 258.0, costoProveedor: 172.0, operador: 9102, proveedor: 9101},
  {id: 'TEST-HIST-012-T2', envio: 'TEST-HIST-012', orden: 2, medio: 'BARCO', estado: 'COMPLETADO', origen: 'Puerto de Buenos Aires', origenPais: 'Argentina', destino: 'Puerto de Le Havre', destinoPais: 'Francia', costo: 2750.0, costoOperador: 1650.0, costoProveedor: 1100.0, operador: 9104, proveedor: 9103},
  {id: 'TEST-HIST-012-T3', envio: 'TEST-HIST-012', orden: 3, medio: 'TREN', estado: 'COMPLETADO', origen: 'Puerto de Le Havre', origenPais: 'Francia', destino: 'Paris', destinoPais: 'Francia', costo: 650.0, costoOperador: 390.0, costoProveedor: 260.0, operador: 9106, proveedor: 9107},
  {id: 'TEST-HIST-013-T1', envio: 'TEST-HIST-013', orden: 1, medio: 'CAMION', estado: 'COMPLETADO', origen: 'Buenos Aires', origenPais: 'Argentina', destino: 'Aeropuerto de Buenos Aires', destinoPais: 'Argentina', costo: 455.0, costoOperador: 273.0, costoProveedor: 182.0, operador: 9102, proveedor: 9101},
  {id: 'TEST-HIST-013-T2', envio: 'TEST-HIST-013', orden: 2, medio: 'AVION', estado: 'COMPLETADO', origen: 'Aeropuerto de Buenos Aires', origenPais: 'Argentina', destino: 'Miami', destinoPais: 'Estados Unidos', costo: 3275.0, costoOperador: 1965.0, costoProveedor: 1310.0, operador: 9106, proveedor: 9105},
  {id: 'TEST-HIST-014-T1', envio: 'TEST-HIST-014', orden: 1, medio: 'CAMION', estado: 'COMPLETADO', origen: 'Mendoza', origenPais: 'Argentina', destino: 'Santiago', destinoPais: 'Chile', costo: 640.0, costoOperador: 384.0, costoProveedor: 256.0, operador: 9106, proveedor: 9101},
  {id: 'TEST-HIST-015-T1', envio: 'TEST-HIST-015', orden: 1, medio: 'CAMION', estado: 'COMPLETADO', origen: 'Mendoza', origenPais: 'Argentina', destino: 'Santiago', destinoPais: 'Chile', costo: 540.0, costoOperador: 324.0, costoProveedor: 216.0, operador: 9106, proveedor: 9101},
  {id: 'TEST-HIST-016-T1', envio: 'TEST-HIST-016', orden: 1, medio: 'CAMION', estado: 'COMPLETADO', origen: 'Mendoza', origenPais: 'Argentina', destino: 'Santiago', destinoPais: 'Chile', costo: 565.0, costoOperador: 339.0, costoProveedor: 226.0, operador: 9106, proveedor: 9101},
  {id: 'TEST-HIST-017-T1', envio: 'TEST-HIST-017', orden: 1, medio: 'CAMION', estado: 'COMPLETADO', origen: 'Mendoza', origenPais: 'Argentina', destino: 'Santiago', destinoPais: 'Chile', costo: 590.0, costoOperador: 354.0, costoProveedor: 236.0, operador: 9106, proveedor: 9101},
  {id: 'TEST-HIST-018-T1', envio: 'TEST-HIST-018', orden: 1, medio: 'CAMION', estado: 'COMPLETADO', origen: 'Rosario', origenPais: 'Argentina', destino: 'Puerto de Rosario', destinoPais: 'Argentina', costo: 535.0, costoOperador: 321.0, costoProveedor: 214.0, operador: 9102, proveedor: 9101},
  {id: 'TEST-HIST-018-T2', envio: 'TEST-HIST-018', orden: 2, medio: 'BARCO', estado: 'COMPLETADO', origen: 'Puerto de Rosario', origenPais: 'Argentina', destino: 'Santos', destinoPais: 'Brasil', costo: 1935.0, costoOperador: 1161.0, costoProveedor: 774.0, operador: 9104, proveedor: 9103},
  {id: 'TEST-HIST-019-T1', envio: 'TEST-HIST-019', orden: 1, medio: 'CAMION', estado: 'COMPLETADO', origen: 'Rosario', origenPais: 'Argentina', destino: 'Puerto de Rosario', destinoPais: 'Argentina', costo: 560.0, costoOperador: 336.0, costoProveedor: 224.0, operador: 9102, proveedor: 9101},
  {id: 'TEST-HIST-019-T2', envio: 'TEST-HIST-019', orden: 2, medio: 'BARCO', estado: 'COMPLETADO', origen: 'Puerto de Rosario', origenPais: 'Argentina', destino: 'Santos', destinoPais: 'Brasil', costo: 1960.0, costoOperador: 1176.0, costoProveedor: 784.0, operador: 9104, proveedor: 9103},
  {id: 'TEST-HIST-020-T1', envio: 'TEST-HIST-020', orden: 1, medio: 'CAMION', estado: 'COMPLETADO', origen: 'Buenos Aires', origenPais: 'Argentina', destino: 'Puerto de Buenos Aires', destinoPais: 'Argentina', costo: 380.0, costoOperador: 228.0, costoProveedor: 152.0, operador: 9102, proveedor: 9101},
  {id: 'TEST-HIST-020-T2', envio: 'TEST-HIST-020', orden: 2, medio: 'BARCO', estado: 'COMPLETADO', origen: 'Puerto de Buenos Aires', origenPais: 'Argentina', destino: 'Madrid', destinoPais: 'España', costo: 2580.0, costoOperador: 1548.0, costoProveedor: 1032.0, operador: 9104, proveedor: 9103},
  {id: 'TEST-HIST-021-T1', envio: 'TEST-HIST-021', orden: 1, medio: 'CAMION', estado: 'COMPLETADO', origen: 'Cordoba', origenPais: 'Argentina', destino: 'Puerto de Rosario', destinoPais: 'Argentina', costo: 405.0, costoOperador: 243.0, costoProveedor: 162.0, operador: 9102, proveedor: 9101},
  {id: 'TEST-HIST-021-T2', envio: 'TEST-HIST-021', orden: 2, medio: 'BARCO', estado: 'EN_CURSO', origen: 'Puerto de Rosario', origenPais: 'Argentina', destino: 'Lisboa', destinoPais: 'Portugal', costo: 2725.0, costoOperador: 1635.0, costoProveedor: 1090.0, operador: 9104, proveedor: 9103},
  {id: 'TEST-HIST-022-T1', envio: 'TEST-HIST-022', orden: 1, medio: 'CAMION', estado: 'COMPLETADO', origen: 'Rosario', origenPais: 'Argentina', destino: 'Puerto de Rosario', destinoPais: 'Argentina', costo: 510.0, costoOperador: 306.0, costoProveedor: 204.0, operador: 9102, proveedor: 9101},
  {id: 'TEST-HIST-022-T2', envio: 'TEST-HIST-022', orden: 2, medio: 'BARCO', estado: 'EN_CURSO', origen: 'Puerto de Rosario', origenPais: 'Argentina', destino: 'Santos', destinoPais: 'Brasil', costo: 1910.0, costoOperador: 1146.0, costoProveedor: 764.0, operador: 9104, proveedor: 9103},
  {id: 'TEST-HIST-023-T1', envio: 'TEST-HIST-023', orden: 1, medio: 'CAMION', estado: 'EN_CURSO', origen: 'Mendoza', origenPais: 'Argentina', destino: 'Santiago', destinoPais: 'Chile', costo: 615.0, costoOperador: 369.0, costoProveedor: 246.0, operador: 9106, proveedor: 9101},
  {id: 'TEST-HIST-024-T1', envio: 'TEST-HIST-024', orden: 1, medio: 'CAMION', estado: 'CANCELADO', origen: 'Buenos Aires', origenPais: 'Argentina', destino: 'Aeropuerto de Buenos Aires', destinoPais: 'Argentina', costo: 480.0, costoOperador: 288.0, costoProveedor: 192.0, operador: 9102, proveedor: 9101},
  {id: 'TEST-HIST-024-T2', envio: 'TEST-HIST-024', orden: 2, medio: 'AVION', estado: 'CANCELADO', origen: 'Aeropuerto de Buenos Aires', origenPais: 'Argentina', destino: 'Miami', destinoPais: 'Estados Unidos', costo: 3300.0, costoOperador: 1980.0, costoProveedor: 1320.0, operador: 9106, proveedor: 9105}
] AS dato
MERGE (t:Tramo {id_tramo: dato.id})
SET t.id_envio = dato.envio, t.orden = dato.orden, t.medio_transporte = dato.medio,
    t.estado = dato.estado, t.origen = dato.origen, t.origen_pais = dato.origenPais,
    t.destino = dato.destino, t.destino_pais = dato.destinoPais, t.costo = dato.costo,
    t.costo_operador = dato.costoOperador, t.costo_proveedor = dato.costoProveedor
WITH t, dato
MATCH (e:Envio {id_envio: dato.envio})
MERGE (e)-[:TIENE_TRAMO {orden: dato.orden}]->(t)
WITH t, dato
MATCH (o:Tercero {id_tercero: dato.operador})
MERGE (t)-[:REALIZADO_POR]->(o)
WITH t, dato
MATCH (p:Tercero {id_tercero: dato.proveedor})
MERGE (t)-[:PROVISTO_POR]->(p);
