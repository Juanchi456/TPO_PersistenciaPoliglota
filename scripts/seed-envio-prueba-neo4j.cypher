// Proyección idempotente de los mismos datos TEST-* cargados en PostgreSQL.
// Se ejecuta después de seed-envio-prueba.sql.

MATCH (e:Envio)
WHERE e.id_envio STARTS WITH 'TEST-ENV-'
DETACH DELETE e;
MATCH (t:Tramo)
WHERE t.id_tramo STARTS WITH 'TEST-TRAMO-'
DETACH DELETE t;

UNWIND [
  {id: 9001, razon: 'Cliente de Prueba Logistica 1', cuit: '20-90010001-7'},
  {id: 9002, razon: 'Cliente de Prueba Logistica 2', cuit: '20-90010002-6'},
  {id: 9003, razon: 'Cliente de Prueba Logistica 3', cuit: '20-90010003-5'}
] AS cliente
MERGE (c:Cliente {id_cliente: cliente.id})
SET c.razon_social = cliente.razon, c.cuit = cliente.cuit, c.estado = 'ACTIVO';

UNWIND [
  {id: 9101, razon: 'Proveedor de Transporte Test 1'},
  {id: 9102, razon: 'Operador Logistico Test 1'},
  {id: 9103, razon: 'Proveedor de Transporte Test 2'},
  {id: 9104, razon: 'Operador Logistico Test 2'}
] AS tercero
MERGE (t:Tercero {id_tercero: tercero.id})
SET t.razon_social = tercero.razon, t.estado = 'ACTIVO';

UNWIND [
  {id: 'TEST-CONT-001', codigo: 'TSTU9001001', tipo: 'REFRIGERADO', capacidad: '20T'},
  {id: 'TEST-CONT-002', codigo: 'TSTU9002002', tipo: 'SECO', capacidad: '40T'},
  {id: 'TEST-CONT-003', codigo: 'TSTU9003003', tipo: 'REFRIGERADO', capacidad: '20T'}
] AS contenedor
MERGE (c:Contenedor {id_contenedor: contenedor.id})
SET c.codigo_internacional = contenedor.codigo, c.tipo = contenedor.tipo,
    c.capacidad = contenedor.capacidad, c.estado = 'ACTIVO';

UNWIND [
  {id: 'TEST-SENS-001', serie: 'TEST-SER-001', tipo: 'TEMPERATURA', estado: 'ACTIVO'},
  {id: 'TEST-SENS-002', serie: 'TEST-SER-002', tipo: 'GPS', estado: 'ACTIVO'},
  {id: 'TEST-SENS-003', serie: 'TEST-SER-003', tipo: 'HUMEDAD', estado: 'ERROR'},
  {id: 'TEST-SENS-004', serie: 'TEST-SER-004', tipo: 'GPS', estado: 'ACTIVO'},
  {id: 'TEST-SENS-005', serie: 'TEST-SER-005', tipo: 'GPS', estado: 'ACTIVO'}
] AS sensor
MERGE (s:Sensor {id_sensor: sensor.id})
SET s.numero_serie = sensor.serie, s.tipo = sensor.tipo,
    s.estado_actual = sensor.estado, s.bateria_actual = 95.0;

UNWIND [
  {envio: 'TEST-ENV-001', cliente: 9001, tracking: 'TEST-TRACK-001', creado: '2026-11-01',
   origen: 'Buenos Aires', origenPais: 'Argentina', destino: 'Madrid', destinoPais: 'España',
   estado: 'PREPARANDO', prioridad: 'ALTA', peso: 100.0, volumen: 10.0, costo: 1500.0,
   contenedor: 'TEST-CONT-001'},
  {envio: 'TEST-ENV-002', cliente: 9002, tracking: 'TEST-TRACK-002', creado: '2026-11-02',
   origen: 'Cordoba', origenPais: 'Argentina', destino: 'Lisboa', destinoPais: 'Portugal',
   estado: 'EN_TRANSITO', prioridad: 'NORMAL', peso: 250.0, volumen: 20.0, costo: 2200.0,
   contenedor: 'TEST-CONT-002'},
  {envio: 'TEST-ENV-003', cliente: 9003, tracking: 'TEST-TRACK-003', creado: '2026-11-03',
   origen: 'Rosario', origenPais: 'Argentina', destino: 'Paris', destinoPais: 'Francia',
   estado: 'PENDIENTE', prioridad: 'NORMAL', peso: 80.0, volumen: 8.0, costo: 1100.0,
   contenedor: 'TEST-CONT-003'}
] AS dato
MERGE (e:Envio {id_envio: dato.envio})
SET e.codigo_seguimiento = dato.tracking, e.id_cliente = dato.cliente,
    e.fecha_creacion = date(dato.creado), e.origen = dato.origen,
    e.origen_pais = dato.origenPais, e.destino = dato.destino,
    e.destino_pais = dato.destinoPais, e.estado = dato.estado,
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
  {id: 'TEST-TRAMO-001-A', envio: 'TEST-ENV-001', orden: 1, medio: 'CAMION', estado: 'PENDIENTE', origen: 'Buenos Aires', origenPais: 'Argentina', destino: 'Puerto de Buenos Aires', destinoPais: 'Argentina', costo: 500.0, costoOperador: 300.0, costoProveedor: 200.0, operador: 9102, proveedor: 9101},
  {id: 'TEST-TRAMO-001-B', envio: 'TEST-ENV-001', orden: 2, medio: 'BARCO', estado: 'PENDIENTE', origen: 'Puerto de Buenos Aires', origenPais: 'Argentina', destino: 'Madrid', destinoPais: 'España', costo: 700.0, costoOperador: 420.0, costoProveedor: 280.0, operador: 9104, proveedor: 9103},
  {id: 'TEST-TRAMO-002-A', envio: 'TEST-ENV-002', orden: 1, medio: 'CAMION', estado: 'EN_CURSO', origen: 'Cordoba', origenPais: 'Argentina', destino: 'Aeropuerto de Cordoba', destinoPais: 'Argentina', costo: 800.0, costoOperador: 480.0, costoProveedor: 320.0, operador: 9102, proveedor: 9101},
  {id: 'TEST-TRAMO-002-B', envio: 'TEST-ENV-002', orden: 2, medio: 'AVION', estado: 'PENDIENTE', origen: 'Aeropuerto de Cordoba', origenPais: 'Argentina', destino: 'Lisboa', destinoPais: 'Portugal', costo: 900.0, costoOperador: 540.0, costoProveedor: 360.0, operador: 9104, proveedor: 9103},
  {id: 'TEST-TRAMO-003-A', envio: 'TEST-ENV-003', orden: 1, medio: 'CAMION', estado: 'PENDIENTE', origen: 'Rosario', origenPais: 'Argentina', destino: 'Puerto de Rosario', destinoPais: 'Argentina', costo: 400.0, costoOperador: 240.0, costoProveedor: 160.0, operador: 9102, proveedor: 9101},
  {id: 'TEST-TRAMO-003-B', envio: 'TEST-ENV-003', orden: 2, medio: 'BARCO', estado: 'PENDIENTE', origen: 'Puerto de Rosario', origenPais: 'Argentina', destino: 'Paris', destinoPais: 'Francia', costo: 500.0, costoOperador: 300.0, costoProveedor: 200.0, operador: 9104, proveedor: 9103}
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

UNWIND [
  {contenedor: 'TEST-CONT-001', sensor: 'TEST-SENS-001'},
  {contenedor: 'TEST-CONT-002', sensor: 'TEST-SENS-002'},
  {contenedor: 'TEST-CONT-003', sensor: 'TEST-SENS-003'},
  {contenedor: 'TEST-CONT-001', sensor: 'TEST-SENS-004'},
  {contenedor: 'TEST-CONT-003', sensor: 'TEST-SENS-005'}
] AS dato
MATCH (c:Contenedor {id_contenedor: dato.contenedor})
MATCH (s:Sensor {id_sensor: dato.sensor})
MERGE (c)-[:TIENE_SENSOR]->(s);
