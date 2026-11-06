// Proyección idempotente de los envíos ENV-2026-0062 a ENV-2026-0067 cargados en
// PostgreSQL. Se ejecuta después de seed-envio-prueba.sql.

MATCH (e:Envio)
WHERE e.id_envio >= 'ENV-2026-0062' AND e.id_envio <= 'ENV-2026-0067'
DETACH DELETE e;
MATCH (t:Tramo)
WHERE t.id_envio >= 'ENV-2026-0062' AND t.id_envio <= 'ENV-2026-0067'
DETACH DELETE t;

UNWIND [
  {id: 9001, razon: 'Frigorífico La Pampeana S.A.', cuit: '30-70845123-8'},
  {id: 9002, razon: 'Bodegas Altos de Córdoba S.A.', cuit: '30-71230456-8'},
  {id: 9003, razon: 'Textil Río de la Plata S.R.L.', cuit: '30-70518392-5'},
  {id: 9004, razon: 'Frutas del Valle de Uco S.A.', cuit: '30-71654208-0'},
  {id: 9005, razon: 'Agroexportadora del Litoral S.A.', cuit: '30-70992374-5'},
  {id: 9006, razon: 'Laboratorios Farmacéuticos Tandil S.A.', cuit: '30-71388015-5'}
] AS cliente
MERGE (c:Cliente {id_cliente: cliente.id})
SET c.razon_social = cliente.razon, c.cuit = cliente.cuit, c.estado = 'ACTIVO';

UNWIND [
  {id: 9101, razon: 'Transportes Ruta 9 S.R.L.'},
  {id: 9102, razon: 'Rioplatense Operaciones Logísticas S.A.'},
  {id: 9103, razon: 'Naviera Atlántico Sur S.A.'},
  {id: 9104, razon: 'Agencia Marítima del Sur S.A.'},
  {id: 9105, razon: 'Aerocargas Pampa S.A.'},
  {id: 9106, razon: 'Cordillera Logística Integral S.A.'},
  {id: 9108, razon: 'Camiones del Litoral S.R.L.'},
  {id: 9109, razon: 'Puerto Nuevo Operadores S.A.'},
  {id: 9110, razon: 'Línea Naviera Cruz del Sur S.A.'},
  {id: 9111, razon: 'Ultramar Logística S.A.'},
  {id: 9112, razon: 'Transportes Frigoríficos Patagonia S.R.L.'},
  {id: 9113, razon: 'Andes Air Cargo S.A.'},
  {id: 9114, razon: 'Transglobal Forwarding S.A.'}
] AS tercero
MERGE (t:Tercero {id_tercero: tercero.id})
SET t.razon_social = tercero.razon, t.estado = 'ACTIVO';

UNWIND [
  {id: 'CNT-0011', codigo: 'PLGU7318400', tipo: 'REFRIGERADO', capacidad: '20T'},
  {id: 'CNT-0012', codigo: 'PLGU7318571', tipo: 'SECO', capacidad: '40T'},
  {id: 'CNT-0013', codigo: 'PLGU7318632', tipo: 'REFRIGERADO', capacidad: '20T'},
  {id: 'CNT-0014', codigo: 'PLGU7318798', tipo: 'SECO', capacidad: '40T'},
  {id: 'CNT-0015', codigo: 'PLGU7318822', tipo: 'SECO', capacidad: '40T'},
  {id: 'CNT-0016', codigo: 'PLGU7318967', tipo: 'REFRIGERADO', capacidad: '20T'}
] AS contenedor
MERGE (c:Contenedor {id_contenedor: contenedor.id})
SET c.codigo_internacional = contenedor.codigo, c.tipo = contenedor.tipo,
    c.capacidad = contenedor.capacidad, c.estado = 'ACTIVO';

UNWIND [
  {id: 'SNS-0029', serie: 'TL420-26-30952', tipo: 'TEMPERATURA', estado: 'ACTIVO'},
  {id: 'SNS-0030', serie: 'GT900-26-38871', tipo: 'GPS', estado: 'ACTIVO'},
  {id: 'SNS-0031', serie: 'GT900-26-46790', tipo: 'GPS', estado: 'ACTIVO'},
  {id: 'SNS-0032', serie: 'HS310-26-54709', tipo: 'HUMEDAD', estado: 'ERROR'},
  {id: 'SNS-0033', serie: 'GT900-26-62628', tipo: 'GPS', estado: 'ACTIVO'},
  {id: 'SNS-0034', serie: 'GT900-26-70547', tipo: 'GPS', estado: 'ACTIVO'},
  {id: 'SNS-0035', serie: 'HS310-26-78466', tipo: 'HUMEDAD', estado: 'ACTIVO'},
  {id: 'SNS-0036', serie: 'GT900-26-86385', tipo: 'GPS', estado: 'ACTIVO'},
  {id: 'SNS-0037', serie: 'TL420-26-94304', tipo: 'TEMPERATURA', estado: 'ACTIVO'},
  {id: 'SNS-0038', serie: 'GT900-26-02223', tipo: 'GPS', estado: 'ACTIVO'}
] AS sensor
MERGE (s:Sensor {id_sensor: sensor.id})
SET s.numero_serie = sensor.serie, s.tipo = sensor.tipo,
    s.estado_actual = sensor.estado, s.bateria_actual = 95.0;

UNWIND [
  {envio: 'ENV-2026-0062', cliente: 9001, tracking: 'CX481653227AR', creado: '2026-11-01', origen: 'Buenos Aires', origenPais: 'Argentina', destino: 'Valencia', destinoPais: 'España', estado: 'PREPARANDO', prioridad: 'ALTA', peso: 100.0, volumen: 10.0, costo: 1500.0, contenedor: 'CNT-0011'},
  {envio: 'ENV-2026-0063', cliente: 9002, tracking: 'CX481660537AR', creado: '2026-11-02', origen: 'Córdoba', origenPais: 'Argentina', destino: 'Lisboa', destinoPais: 'Portugal', estado: 'EN_TRANSITO', prioridad: 'NORMAL', peso: 250.0, volumen: 20.0, costo: 2200.0, contenedor: 'CNT-0012'},
  {envio: 'ENV-2026-0064', cliente: 9003, tracking: 'CX481667844AR', creado: '2026-11-03', origen: 'Rosario', origenPais: 'Argentina', destino: 'Le Havre', destinoPais: 'Francia', estado: 'PENDIENTE', prioridad: 'NORMAL', peso: 80.0, volumen: 8.0, costo: 1100.0, contenedor: 'CNT-0013'},
  {envio: 'ENV-2026-0065', cliente: 9004, tracking: 'CX481675151AR', creado: '2026-11-03', origen: 'Mendoza', origenPais: 'Argentina', destino: 'Santiago', destinoPais: 'Chile', estado: 'PENDIENTE', prioridad: 'NORMAL', peso: 7400.0, volumen: 34.0, costo: 950.0, contenedor: 'CNT-0014'},
  {envio: 'ENV-2026-0066', cliente: 9005, tracking: 'CX481682461AR', creado: '2026-11-04', origen: 'Rosario', origenPais: 'Argentina', destino: 'Santos', destinoPais: 'Brasil', estado: 'EN_TRANSITO', prioridad: 'ALTA', peso: 21500.0, volumen: 55.0, costo: 3200.0, contenedor: 'CNT-0015'},
  {envio: 'ENV-2026-0067', cliente: 9006, tracking: 'CX481689779AR', creado: '2026-11-04', origen: 'Buenos Aires', origenPais: 'Argentina', destino: 'Miami', destinoPais: 'Estados Unidos', estado: 'PREPARANDO', prioridad: 'URGENTE', peso: 1700.0, volumen: 8.0, costo: 4900.0, contenedor: 'CNT-0016'}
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
  {id: 'ENV-2026-0062-T1', envio: 'ENV-2026-0062', orden: 1, medio: 'CAMION', estado: 'PENDIENTE', origen: 'Buenos Aires', origenPais: 'Argentina', destino: 'Puerto de Buenos Aires', destinoPais: 'Argentina', costo: 500.0, costoOperador: 300.0, costoProveedor: 200.0, operador: 9102, proveedor: 9101},
  {id: 'ENV-2026-0062-T2', envio: 'ENV-2026-0062', orden: 2, medio: 'BARCO', estado: 'PENDIENTE', origen: 'Puerto de Buenos Aires', origenPais: 'Argentina', destino: 'Valencia', destinoPais: 'España', costo: 700.0, costoOperador: 420.0, costoProveedor: 280.0, operador: 9104, proveedor: 9103},
  {id: 'ENV-2026-0063-T1', envio: 'ENV-2026-0063', orden: 1, medio: 'CAMION', estado: 'EN_CURSO', origen: 'Córdoba', origenPais: 'Argentina', destino: 'Aeropuerto de Córdoba', destinoPais: 'Argentina', costo: 800.0, costoOperador: 480.0, costoProveedor: 320.0, operador: 9102, proveedor: 9101},
  {id: 'ENV-2026-0063-T2', envio: 'ENV-2026-0063', orden: 2, medio: 'AVION', estado: 'PENDIENTE', origen: 'Aeropuerto de Córdoba', origenPais: 'Argentina', destino: 'Lisboa', destinoPais: 'Portugal', costo: 900.0, costoOperador: 540.0, costoProveedor: 360.0, operador: 9106, proveedor: 9105},
  {id: 'ENV-2026-0064-T1', envio: 'ENV-2026-0064', orden: 1, medio: 'CAMION', estado: 'PENDIENTE', origen: 'Rosario', origenPais: 'Argentina', destino: 'Puerto de Rosario', destinoPais: 'Argentina', costo: 400.0, costoOperador: 240.0, costoProveedor: 160.0, operador: 9102, proveedor: 9101},
  {id: 'ENV-2026-0064-T2', envio: 'ENV-2026-0064', orden: 2, medio: 'BARCO', estado: 'PENDIENTE', origen: 'Puerto de Rosario', origenPais: 'Argentina', destino: 'Le Havre', destinoPais: 'Francia', costo: 500.0, costoOperador: 300.0, costoProveedor: 200.0, operador: 9104, proveedor: 9103},
  {id: 'ENV-2026-0065-T1', envio: 'ENV-2026-0065', orden: 1, medio: 'CAMION', estado: 'PENDIENTE', origen: 'Mendoza', origenPais: 'Argentina', destino: 'Santiago', destinoPais: 'Chile', costo: 700.0, costoOperador: 420.0, costoProveedor: 280.0, operador: 9106, proveedor: 9101},
  {id: 'ENV-2026-0066-T1', envio: 'ENV-2026-0066', orden: 1, medio: 'CAMION', estado: 'EN_CURSO', origen: 'Rosario', origenPais: 'Argentina', destino: 'Puerto de Rosario', destinoPais: 'Argentina', costo: 600.0, costoOperador: 360.0, costoProveedor: 240.0, operador: 9109, proveedor: 9108},
  {id: 'ENV-2026-0066-T2', envio: 'ENV-2026-0066', orden: 2, medio: 'BARCO', estado: 'PENDIENTE', origen: 'Puerto de Rosario', origenPais: 'Argentina', destino: 'Santos', destinoPais: 'Brasil', costo: 1800.0, costoOperador: 1080.0, costoProveedor: 720.0, operador: 9111, proveedor: 9110},
  {id: 'ENV-2026-0067-T1', envio: 'ENV-2026-0067', orden: 1, medio: 'CAMION', estado: 'PENDIENTE', origen: 'Buenos Aires', origenPais: 'Argentina', destino: 'Aeropuerto de Buenos Aires', destinoPais: 'Argentina', costo: 450.0, costoOperador: 270.0, costoProveedor: 180.0, operador: 9109, proveedor: 9112},
  {id: 'ENV-2026-0067-T2', envio: 'ENV-2026-0067', orden: 2, medio: 'AVION', estado: 'PENDIENTE', origen: 'Aeropuerto de Buenos Aires', origenPais: 'Argentina', destino: 'Miami', destinoPais: 'Estados Unidos', costo: 3200.0, costoOperador: 1920.0, costoProveedor: 1280.0, operador: 9114, proveedor: 9113}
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
  {contenedor: 'CNT-0011', sensor: 'SNS-0029'},
  {contenedor: 'CNT-0011', sensor: 'SNS-0030'},
  {contenedor: 'CNT-0012', sensor: 'SNS-0031'},
  {contenedor: 'CNT-0013', sensor: 'SNS-0032'},
  {contenedor: 'CNT-0013', sensor: 'SNS-0033'},
  {contenedor: 'CNT-0014', sensor: 'SNS-0034'},
  {contenedor: 'CNT-0015', sensor: 'SNS-0035'},
  {contenedor: 'CNT-0015', sensor: 'SNS-0036'},
  {contenedor: 'CNT-0016', sensor: 'SNS-0037'},
  {contenedor: 'CNT-0016', sensor: 'SNS-0038'}
] AS dato
MATCH (c:Contenedor {id_contenedor: dato.contenedor})
MATCH (s:Sensor {id_sensor: dato.sensor})
MERGE (c)-[:TIENE_SENSOR]->(s);
