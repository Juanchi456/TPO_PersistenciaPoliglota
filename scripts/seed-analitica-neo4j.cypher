// Proyección idempotente de los envíos ENV-2026-0001 a ENV-2026-0061 cargados por
// seed-analitica.sql. Se ejecuta después del seed de PostgreSQL. Mismas
// propiedades y relaciones que Neo4jShipmentProjectionRepositoryImpl y
// Neo4jPartyProjectionRepositoryImpl.

MATCH (t:Tramo)
WHERE t.id_envio >= 'ENV-2026-0001' AND t.id_envio <= 'ENV-2026-0061'
DETACH DELETE t;
MATCH (e:Envio)
WHERE e.id_envio >= 'ENV-2026-0001' AND e.id_envio <= 'ENV-2026-0061'
DETACH DELETE e;
MATCH (c:Contenedor)
WHERE c.id_contenedor IN ['CNT-0001', 'CNT-0002', 'CNT-0003', 'CNT-0004', 'CNT-0005', 'CNT-0006', 'CNT-0007', 'CNT-0008', 'CNT-0009', 'CNT-0010', 'CNT-0017', 'CNT-0018', 'CNT-0019', 'CNT-0020']
OPTIONAL MATCH (c)-[r:TIENE_SENSOR]->()
DELETE r;

UNWIND [
  {id: 9001, razon: 'Frigorífico La Pampeana S.A.', cuit: '30-70845123-8', email: 'comex@lapampeana.com.ar'},
  {id: 9002, razon: 'Bodegas Altos de Córdoba S.A.', cuit: '30-71230456-8', email: 'exportaciones@altosdecordoba.com.ar'},
  {id: 9003, razon: 'Textil Río de la Plata S.R.L.', cuit: '30-70518392-5', email: 'logistica@textilrdp.com.ar'},
  {id: 9004, razon: 'Frutas del Valle de Uco S.A.', cuit: '30-71654208-0', email: 'despachos@frutasdeuco.com.ar'},
  {id: 9005, razon: 'Agroexportadora del Litoral S.A.', cuit: '30-70992374-5', email: 'embarques@agrolitoral.com.ar'},
  {id: 9006, razon: 'Laboratorios Farmacéuticos Tandil S.A.', cuit: '30-71388015-5', email: 'supplychain@labtandil.com.ar'},
  {id: 9007, razon: 'Pesquera Bahía Blanca S.A.', cuit: '30-70763241-7', email: 'operaciones@pesquerabb.com.ar'},
  {id: 9008, razon: 'Citrícola del Tucumán S.A.', cuit: '30-71102987-3', email: 'comercioexterior@citricolatucuman.com.ar'},
  {id: 9009, razon: 'Molinos Harineros del Sur S.A.', cuit: '30-70218845-4', email: 'ventas.exterior@molinosdelsur.com.ar'},
  {id: 9010, razon: 'Cooperativa Láctea Santafesina Ltda.', cuit: '30-71593307-8', email: 'exportaciones@lacteasantafesina.com.ar'},
  {id: 9011, razon: 'Aceites del Centro S.A.', cuit: '30-70847160-3', email: 'logistica@aceitesdelcentro.com.ar'},
  {id: 9012, razon: 'Vinícola Andina S.A.', cuit: '30-71320764-7', email: 'export@vinicolaandina.com.ar'},
  {id: 9013, razon: 'Yerbatera Misionera S.A.', cuit: '30-70672418-0', email: 'despachos@yerbateramisionera.com.ar'},
  {id: 9014, razon: 'Autopartes Rosario S.A.', cuit: '30-71038527-7', email: 'comex@autopartesrosario.com.ar'}
] AS dato
// ON CREATE: igual que seed-analitica.sql (ON CONFLICT DO NOTHING), no pisa
// los datos de maestros que ya existen y pudieron modificarse desde la terminal.
MERGE (c:Cliente {id_cliente: dato.id})
ON CREATE SET c.razon_social = dato.razon, c.cuit = dato.cuit, c.email = dato.email,
    c.pais = 'Argentina', c.estado = 'ACTIVO';

UNWIND [
  {id: 9101, razon: 'Transportes Ruta 9 S.R.L.', cuit: '30-70415566-9', rol: 'PROVEEDOR'},
  {id: 9102, razon: 'Rioplatense Operaciones Logísticas S.A.', cuit: '30-70630918-3', rol: 'OPERADOR_LOGISTICO'},
  {id: 9103, razon: 'Naviera Atlántico Sur S.A.', cuit: '30-70288143-5', rol: 'PROVEEDOR'},
  {id: 9104, razon: 'Agencia Marítima del Sur S.A.', cuit: '30-70857702-9', rol: 'OPERADOR_LOGISTICO'},
  {id: 9105, razon: 'Aerocargas Pampa S.A.', cuit: '30-71047736-8', rol: 'PROVEEDOR'},
  {id: 9106, razon: 'Cordillera Logística Integral S.A.', cuit: '30-71519284-1', rol: 'OPERADOR_LOGISTICO'},
  {id: 9107, razon: 'EuroRail Cargo Argentina S.A.', cuit: '30-71736451-8', rol: 'PROVEEDOR'},
  {id: 9108, razon: 'Camiones del Litoral S.R.L.', cuit: '30-70376829-2', rol: 'PROVEEDOR'},
  {id: 9109, razon: 'Puerto Nuevo Operadores S.A.', cuit: '30-70944512-6', rol: 'OPERADOR_LOGISTICO'},
  {id: 9110, razon: 'Línea Naviera Cruz del Sur S.A.', cuit: '30-71285604-8', rol: 'PROVEEDOR'},
  {id: 9111, razon: 'Ultramar Logística S.A.', cuit: '30-70511299-8', rol: 'OPERADOR_LOGISTICO'},
  {id: 9112, razon: 'Transportes Frigoríficos Patagonia S.R.L.', cuit: '30-71450877-2', rol: 'PROVEEDOR'},
  {id: 9113, razon: 'Andes Air Cargo S.A.', cuit: '30-71862034-8', rol: 'PROVEEDOR'},
  {id: 9114, razon: 'Transglobal Forwarding S.A.', cuit: '30-70693442-8', rol: 'OPERADOR_LOGISTICO'},
  {id: 9115, razon: 'Expreso Mercosur S.R.L.', cuit: '30-70925183-6', rol: 'PROVEEDOR'},
  {id: 9116, razon: 'Naviera Interoceánica S.A.', cuit: '30-71467290-4', rol: 'PROVEEDOR'},
  {id: 9117, razon: 'Fletes Andinos S.R.L.', cuit: '30-70584631-2', rol: 'PROVEEDOR'},
  {id: 9118, razon: 'Aerolíneas de Carga del Sur S.A.', cuit: '30-71209845-3', rol: 'PROVEEDOR'},
  {id: 9119, razon: 'Mercosur Cargo Operaciones S.A.', cuit: '30-70753963-8', rol: 'OPERADOR_LOGISTICO'},
  {id: 9120, razon: 'Logística Litoral Norte S.A.', cuit: '30-71136478-8', rol: 'OPERADOR_LOGISTICO'},
  {id: 9121, razon: 'Andes Freight S.A.', cuit: '30-70461927-4', rol: 'OPERADOR_LOGISTICO'},
  {id: 9122, razon: 'Atlántica Shipping Agency S.A.', cuit: '30-71582036-2', rol: 'OPERADOR_LOGISTICO'}
] AS dato
MERGE (t:Tercero {id_tercero: dato.id})
ON CREATE SET t.razon_social = dato.razon, t.cuit = dato.cuit, t.tipo_persona = 'JURIDICA',
    t.pais = 'Argentina', t.estado = 'ACTIVO';

UNWIND [
  {id: 'CNT-0001', codigo: 'PLGU4136790', tipo: 'REFRIGERADO', capacidad: '40T'},
  {id: 'CNT-0002', codigo: 'PLGU4150587', tipo: 'SECO', capacidad: '40T'},
  {id: 'CNT-0003', codigo: 'PLGU4164370', tipo: 'REFRIGERADO', capacidad: '20T'},
  {id: 'CNT-0004', codigo: 'PLGU4178162', tipo: 'SECO', capacidad: '20T'},
  {id: 'CNT-0005', codigo: 'PLGU4191950', tipo: 'REFRIGERADO', capacidad: '40T'},
  {id: 'CNT-0006', codigo: 'PLGU4205740', tipo: 'REFRIGERADO', capacidad: '40T'},
  {id: 'CNT-0007', codigo: 'PLGU4219533', tipo: 'SECO', capacidad: '40T'},
  {id: 'CNT-0008', codigo: 'PLGU4233320', tipo: 'REFRIGERADO', capacidad: '20T'},
  {id: 'CNT-0009', codigo: 'PLGU4247113', tipo: 'SECO', capacidad: '40T'},
  {id: 'CNT-0010', codigo: 'PLGU4260901', tipo: 'REFRIGERADO', capacidad: '40T'},
  {id: 'CNT-0017', codigo: 'PLGU4357430', tipo: 'SECO', capacidad: '40T'},
  {id: 'CNT-0018', codigo: 'PLGU4371227', tipo: 'REFRIGERADO', capacidad: '40T'},
  {id: 'CNT-0019', codigo: 'PLGU4385010', tipo: 'SECO', capacidad: '20T'},
  {id: 'CNT-0020', codigo: 'PLGU4398803', tipo: 'REFRIGERADO', capacidad: '20T'}
] AS dato
MERGE (c:Contenedor {id_contenedor: dato.id})
SET c.codigo_internacional = dato.codigo, c.tipo = dato.tipo,
    c.capacidad = dato.capacidad, c.estado = 'ACTIVO';

UNWIND [
  {id: 'SNS-0001', serie: 'TL420-25-09220', tipo: 'TEMPERATURA', fabricante: 'Termolog Instruments', contenedor: 'CNT-0001'},
  {id: 'SNS-0002', serie: 'GT900-25-17139', tipo: 'GPS', fabricante: 'Geotrack Systems', contenedor: 'CNT-0001'},
  {id: 'SNS-0003', serie: 'HS310-25-25058', tipo: 'HUMEDAD', fabricante: 'Hygrosense', contenedor: 'CNT-0002'},
  {id: 'SNS-0004', serie: 'GT900-25-32977', tipo: 'GPS', fabricante: 'Geotrack Systems', contenedor: 'CNT-0002'},
  {id: 'SNS-0005', serie: 'TL420-25-40896', tipo: 'TEMPERATURA', fabricante: 'Termolog Instruments', contenedor: 'CNT-0003'},
  {id: 'SNS-0006', serie: 'GT900-25-48815', tipo: 'GPS', fabricante: 'Geotrack Systems', contenedor: 'CNT-0003'},
  {id: 'SNS-0007', serie: 'HS310-25-56734', tipo: 'HUMEDAD', fabricante: 'Hygrosense', contenedor: 'CNT-0004'},
  {id: 'SNS-0008', serie: 'GT900-25-64653', tipo: 'GPS', fabricante: 'Geotrack Systems', contenedor: 'CNT-0004'},
  {id: 'SNS-0009', serie: 'TL420-25-72572', tipo: 'TEMPERATURA', fabricante: 'Termolog Instruments', contenedor: 'CNT-0005'},
  {id: 'SNS-0010', serie: 'GT900-25-80491', tipo: 'GPS', fabricante: 'Geotrack Systems', contenedor: 'CNT-0005'},
  {id: 'SNS-0011', serie: 'TL420-25-88410', tipo: 'TEMPERATURA', fabricante: 'Termolog Instruments', contenedor: 'CNT-0006'},
  {id: 'SNS-0012', serie: 'GT900-25-96329', tipo: 'GPS', fabricante: 'Geotrack Systems', contenedor: 'CNT-0006'},
  {id: 'SNS-0013', serie: 'HS310-25-04248', tipo: 'HUMEDAD', fabricante: 'Hygrosense', contenedor: 'CNT-0007'},
  {id: 'SNS-0014', serie: 'GT900-25-12167', tipo: 'GPS', fabricante: 'Geotrack Systems', contenedor: 'CNT-0007'},
  {id: 'SNS-0015', serie: 'TL420-25-20086', tipo: 'TEMPERATURA', fabricante: 'Termolog Instruments', contenedor: 'CNT-0008'},
  {id: 'SNS-0016', serie: 'GT900-25-28005', tipo: 'GPS', fabricante: 'Geotrack Systems', contenedor: 'CNT-0008'},
  {id: 'SNS-0017', serie: 'HS310-25-35924', tipo: 'HUMEDAD', fabricante: 'Hygrosense', contenedor: 'CNT-0009'},
  {id: 'SNS-0018', serie: 'GT900-25-43843', tipo: 'GPS', fabricante: 'Geotrack Systems', contenedor: 'CNT-0009'},
  {id: 'SNS-0019', serie: 'TL420-25-51762', tipo: 'TEMPERATURA', fabricante: 'Termolog Instruments', contenedor: 'CNT-0010'},
  {id: 'SNS-0020', serie: 'GT900-25-59681', tipo: 'GPS', fabricante: 'Geotrack Systems', contenedor: 'CNT-0010'},
  {id: 'SNS-0021', serie: 'HS310-25-67600', tipo: 'HUMEDAD', fabricante: 'Hygrosense', contenedor: 'CNT-0017'},
  {id: 'SNS-0022', serie: 'GT900-25-75519', tipo: 'GPS', fabricante: 'Geotrack Systems', contenedor: 'CNT-0017'},
  {id: 'SNS-0023', serie: 'TL420-25-83438', tipo: 'TEMPERATURA', fabricante: 'Termolog Instruments', contenedor: 'CNT-0018'},
  {id: 'SNS-0024', serie: 'GT900-25-91357', tipo: 'GPS', fabricante: 'Geotrack Systems', contenedor: 'CNT-0018'},
  {id: 'SNS-0025', serie: 'HS310-25-99276', tipo: 'HUMEDAD', fabricante: 'Hygrosense', contenedor: 'CNT-0019'},
  {id: 'SNS-0026', serie: 'GT900-25-07195', tipo: 'GPS', fabricante: 'Geotrack Systems', contenedor: 'CNT-0019'},
  {id: 'SNS-0027', serie: 'TL420-25-15114', tipo: 'TEMPERATURA', fabricante: 'Termolog Instruments', contenedor: 'CNT-0020'},
  {id: 'SNS-0028', serie: 'GT900-25-23033', tipo: 'GPS', fabricante: 'Geotrack Systems', contenedor: 'CNT-0020'}
] AS dato
MERGE (s:Sensor {id_sensor: dato.id})
SET s.numero_serie = dato.serie, s.tipo = dato.tipo, s.fabricante = dato.fabricante,
    s.estado_actual = 'ACTIVO', s.bateria_actual = 80.0
WITH s, dato
MATCH (c:Contenedor {id_contenedor: dato.contenedor})
MERGE (c)-[:TIENE_SENSOR {fecha_desde: '2025-12-01T00:00'}]->(s);

UNWIND [
  {id: 'ENV-2026-0001', cliente: 9001, tracking: 'CX481207318AR', creado: '2026-01-05', origen: 'Buenos Aires', origenPais: 'Argentina', destino: 'Madrid', destinoPais: 'España', estado: 'ENTREGADO', prioridad: 'NORMAL', peso: 10750.0, volumen: 44.0, costo: 4063.5, contenedor: 'CNT-0001'},
  {id: 'ENV-2026-0002', cliente: 9002, tracking: 'CX481214628AR', creado: '2026-01-12', origen: 'Córdoba', origenPais: 'Argentina', destino: 'Lisboa', destinoPais: 'Portugal', estado: 'ENTREGADO', prioridad: 'NORMAL', peso: 6250.0, volumen: 26.0, costo: 4293.0, contenedor: 'CNT-0002'},
  {id: 'ENV-2026-0003', cliente: 9004, tracking: 'CX481221938AR', creado: '2026-01-19', origen: 'Mendoza', origenPais: 'Argentina', destino: 'Santiago', destinoPais: 'Chile', estado: 'ENTREGADO', prioridad: 'NORMAL', peso: 8000.0, volumen: 38.0, costo: 864.0, contenedor: 'CNT-0003'},
  {id: 'ENV-2026-0004', cliente: 9001, tracking: 'CX481229242AR', creado: '2026-01-26', origen: 'Buenos Aires', origenPais: 'Argentina', destino: 'Madrid', destinoPais: 'España', estado: 'ENTREGADO', prioridad: 'NORMAL', peso: 11000.0, volumen: 46.0, costo: 4110.75, contenedor: 'CNT-0006'},
  {id: 'ENV-2026-0005', cliente: 9003, tracking: 'CX481236552AR', creado: '2026-02-02', origen: 'Buenos Aires', origenPais: 'Argentina', destino: 'París', destinoPais: 'Francia', estado: 'ENTREGADO', prioridad: 'NORMAL', peso: 3750.0, volumen: 17.0, costo: 5069.25, contenedor: 'CNT-0005'},
  {id: 'ENV-2026-0006', cliente: 9005, tracking: 'CX481243862AR', creado: '2026-02-02', origen: 'Rosario', origenPais: 'Argentina', destino: 'Rotterdam', destinoPais: 'Países Bajos', estado: 'ENTREGADO', prioridad: 'NORMAL', peso: 24000.0, volumen: 58.0, costo: 3705.75, contenedor: 'CNT-0007'},
  {id: 'ENV-2026-0007', cliente: 9012, tracking: 'CX481251170AR', creado: '2026-02-09', origen: 'Mendoza', origenPais: 'Argentina', destino: 'Nueva York', destinoPais: 'Estados Unidos', estado: 'ENTREGADO', prioridad: 'NORMAL', peso: 16500.0, volumen: 44.0, costo: 4178.25, contenedor: 'CNT-0009'},
  {id: 'ENV-2026-0008', cliente: 9001, tracking: 'CX481258487AR', creado: '2026-02-10', origen: 'Buenos Aires', origenPais: 'Argentina', destino: 'Madrid', destinoPais: 'España', estado: 'ENTREGADO', prioridad: 'NORMAL', peso: 11500.0, volumen: 48.0, costo: 4131.0, contenedor: 'CNT-0004'},
  {id: 'ENV-2026-0009', cliente: 9006, tracking: 'CX481265797AR', creado: '2026-02-16', origen: 'Buenos Aires', origenPais: 'Argentina', destino: 'Miami', destinoPais: 'Estados Unidos', estado: 'ENTREGADO', prioridad: 'URGENTE', peso: 1800.0, volumen: 8.0, costo: 5325.75, contenedor: 'CNT-0008'},
  {id: 'ENV-2026-0010', cliente: 9002, tracking: 'CX481273100AR', creado: '2026-02-23', origen: 'Córdoba', origenPais: 'Argentina', destino: 'Lisboa', destinoPais: 'Portugal', estado: 'ENTREGADO', prioridad: 'NORMAL', peso: 5200.0, volumen: 24.0, costo: 3908.25, contenedor: 'CNT-0017'},
  {id: 'ENV-2026-0011', cliente: 9001, tracking: 'CX481280410AR', creado: '2026-03-02', origen: 'Rosario', origenPais: 'Argentina', destino: 'Santos', destinoPais: 'Brasil', estado: 'ENTREGADO', prioridad: 'ALTA', peso: 12250.0, volumen: 40.0, costo: 3334.5, contenedor: 'CNT-0003'},
  {id: 'ENV-2026-0012', cliente: 9009, tracking: 'CX481287727AR', creado: '2026-03-02', origen: 'Buenos Aires', origenPais: 'Argentina', destino: 'Montevideo', destinoPais: 'Uruguay', estado: 'ENTREGADO', prioridad: 'NORMAL', peso: 24000.0, volumen: 52.0, costo: 931.5, contenedor: 'CNT-0007'},
  {id: 'ENV-2026-0013', cliente: 9007, tracking: 'CX481295034AR', creado: '2026-03-09', origen: 'Bahía Blanca', origenPais: 'Argentina', destino: 'Hamburgo', destinoPais: 'Alemania', estado: 'ENTREGADO', prioridad: 'NORMAL', peso: 19500.0, volumen: 52.0, costo: 4178.25, contenedor: 'CNT-0006'},
  {id: 'ENV-2026-0014', cliente: 9004, tracking: 'CX481302340AR', creado: '2026-03-16', origen: 'Mendoza', origenPais: 'Argentina', destino: 'Santiago', destinoPais: 'Chile', estado: 'ENTREGADO', prioridad: 'NORMAL', peso: 8750.0, volumen: 30.0, costo: 729.0, contenedor: 'CNT-0001'},
  {id: 'ENV-2026-0015', cliente: 9014, tracking: 'CX481309657AR', creado: '2026-03-16', origen: 'Rosario', origenPais: 'Argentina', destino: 'Lima', destinoPais: 'Perú', estado: 'ENTREGADO', prioridad: 'URGENTE', peso: 1300.0, volumen: 6.0, costo: 5325.75, contenedor: 'CNT-0007'},
  {id: 'ENV-2026-0016', cliente: 9005, tracking: 'CX481316967AR', creado: '2026-03-23', origen: 'Rosario', origenPais: 'Argentina', destino: 'Santos', destinoPais: 'Brasil', estado: 'ENTREGADO', prioridad: 'ALTA', peso: 22000.0, volumen: 56.0, costo: 3908.25, contenedor: 'CNT-0007'},
  {id: 'ENV-2026-0017', cliente: 9001, tracking: 'CX481324274AR', creado: '2026-04-06', origen: 'Buenos Aires', origenPais: 'Argentina', destino: 'Miami', destinoPais: 'Estados Unidos', estado: 'ENTREGADO', prioridad: 'URGENTE', peso: 10000.0, volumen: 44.0, costo: 5103.0, contenedor: 'CNT-0002'},
  {id: 'ENV-2026-0018', cliente: 9008, tracking: 'CX481331584AR', creado: '2026-04-06', origen: 'Tucumán', origenPais: 'Argentina', destino: 'Rotterdam', destinoPais: 'Países Bajos', estado: 'ENTREGADO', prioridad: 'NORMAL', peso: 18000.0, volumen: 50.0, costo: 3975.75, contenedor: 'CNT-0006'},
  {id: 'ENV-2026-0019', cliente: 9002, tracking: 'CX481338891AR', creado: '2026-04-13', origen: 'Córdoba', origenPais: 'Argentina', destino: 'Lisboa', destinoPais: 'Portugal', estado: 'ENTREGADO', prioridad: 'NORMAL', peso: 4000.0, volumen: 30.0, costo: 4360.5, contenedor: 'CNT-0005'},
  {id: 'ENV-2026-0020', cliente: 9010, tracking: 'CX481346204AR', creado: '2026-04-13', origen: 'Rosario', origenPais: 'Argentina', destino: 'Asunción', destinoPais: 'Paraguay', estado: 'ENTREGADO', prioridad: 'NORMAL', peso: 15500.0, volumen: 38.0, costo: 1188.0, contenedor: 'CNT-0008'},
  {id: 'ENV-2026-0021', cliente: 9006, tracking: 'CX481353514AR', creado: '2026-04-20', origen: 'Buenos Aires', origenPais: 'Argentina', destino: 'Ciudad de México', destinoPais: 'México', estado: 'ENTREGADO', prioridad: 'URGENTE', peso: 1500.0, volumen: 7.0, costo: 4988.25, contenedor: 'CNT-0008'},
  {id: 'ENV-2026-0022', cliente: 9002, tracking: 'CX481360824AR', creado: '2026-05-04', origen: 'Buenos Aires', origenPais: 'Argentina', destino: 'Madrid', destinoPais: 'España', estado: 'ENTREGADO', prioridad: 'NORMAL', peso: 5500.0, volumen: 26.0, costo: 3996.0, contenedor: 'CNT-0004'},
  {id: 'ENV-2026-0023', cliente: 9011, tracking: 'CX481368139AR', creado: '2026-05-04', origen: 'Córdoba', origenPais: 'Argentina', destino: 'Santiago', destinoPais: 'Chile', estado: 'ENTREGADO', prioridad: 'NORMAL', peso: 21000.0, volumen: 40.0, costo: 1026.0, contenedor: 'CNT-0007'},
  {id: 'ENV-2026-0024', cliente: 9003, tracking: 'CX481375449AR', creado: '2026-05-11', origen: 'Buenos Aires', origenPais: 'Argentina', destino: 'París', destinoPais: 'Francia', estado: 'ENTREGADO', prioridad: 'NORMAL', peso: 3200.0, volumen: 15.0, costo: 4839.75, contenedor: 'CNT-0007'},
  {id: 'ENV-2026-0025', cliente: 9004, tracking: 'CX481382759AR', creado: '2026-05-18', origen: 'Mendoza', origenPais: 'Argentina', destino: 'Santiago', destinoPais: 'Chile', estado: 'ENTREGADO', prioridad: 'NORMAL', peso: 6500.0, volumen: 34.0, costo: 762.75, contenedor: 'CNT-0002'},
  {id: 'ENV-2026-0026', cliente: 9003, tracking: 'CX481390066AR', creado: '2026-05-25', origen: 'Buenos Aires', origenPais: 'Argentina', destino: 'Miami', destinoPais: 'Estados Unidos', estado: 'CANCELADO', prioridad: 'NORMAL', peso: 1500.0, volumen: 9.0, costo: 5103.0, contenedor: 'CNT-0002'},
  {id: 'ENV-2026-0027', cliente: 9001, tracking: 'CX481397373AR', creado: '2026-06-01', origen: 'Buenos Aires', origenPais: 'Argentina', destino: 'Madrid', destinoPais: 'España', estado: 'ENTREGADO', prioridad: 'NORMAL', peso: 10750.0, volumen: 48.0, costo: 3996.0, contenedor: 'CNT-0002'},
  {id: 'ENV-2026-0028', cliente: 9004, tracking: 'CX481404689AR', creado: '2026-06-01', origen: 'Mendoza', origenPais: 'Argentina', destino: 'Santiago', destinoPais: 'Chile', estado: 'ENTREGADO', prioridad: 'NORMAL', peso: 7800.0, volumen: 36.0, costo: 823.5, contenedor: 'CNT-0006'},
  {id: 'ENV-2026-0029', cliente: 9013, tracking: 'CX481411999AR', creado: '2026-06-08', origen: 'Posadas', origenPais: 'Argentina', destino: 'Asunción', destinoPais: 'Paraguay', estado: 'ENTREGADO', prioridad: 'NORMAL', peso: 18000.0, volumen: 45.0, costo: 553.5, contenedor: 'CNT-0007'},
  {id: 'ENV-2026-0030', cliente: 9003, tracking: 'CX481419309AR', creado: '2026-06-15', origen: 'Buenos Aires', origenPais: 'Argentina', destino: 'París', destinoPais: 'Francia', estado: 'ENTREGADO', prioridad: 'NORMAL', peso: 1500.0, volumen: 9.0, costo: 5170.5, contenedor: 'CNT-0004'},
  {id: 'ENV-2026-0031', cliente: 9001, tracking: 'CX481426619AR', creado: '2026-06-22', origen: 'Rosario', origenPais: 'Argentina', destino: 'Santos', destinoPais: 'Brasil', estado: 'ENTREGADO', prioridad: 'ALTA', peso: 11800.0, volumen: 42.0, costo: 3840.75, contenedor: 'CNT-0006'},
  {id: 'ENV-2026-0032', cliente: 9001, tracking: 'CX481433929AR', creado: '2026-07-06', origen: 'Rosario', origenPais: 'Argentina', destino: 'Santos', destinoPais: 'Brasil', estado: 'ENTREGADO', prioridad: 'ALTA', peso: 11500.0, volumen: 40.0, costo: 3199.5, contenedor: 'CNT-0003'},
  {id: 'ENV-2026-0033', cliente: 9004, tracking: 'CX481441236AR', creado: '2026-07-06', origen: 'Mendoza', origenPais: 'Argentina', destino: 'Santiago', destinoPais: 'Chile', estado: 'CANCELADO', prioridad: 'NORMAL', peso: 6900.0, volumen: 32.0, costo: 783.0, contenedor: 'CNT-0008'},
  {id: 'ENV-2026-0034', cliente: 9005, tracking: 'CX481448543AR', creado: '2026-07-06', origen: 'Rosario', origenPais: 'Argentina', destino: 'Shanghái', destinoPais: 'China', estado: 'ENTREGADO', prioridad: 'NORMAL', peso: 26000.0, volumen: 60.0, costo: 6183.0, contenedor: 'CNT-0007'},
  {id: 'ENV-2026-0035', cliente: 9002, tracking: 'CX481455853AR', creado: '2026-07-13', origen: 'Córdoba', origenPais: 'Argentina', destino: 'Lisboa', destinoPais: 'Portugal', estado: 'ENTREGADO', prioridad: 'ALTA', peso: 4750.0, volumen: 22.0, costo: 4428.0, contenedor: 'CNT-0002'},
  {id: 'ENV-2026-0036', cliente: 9012, tracking: 'CX481463165AR', creado: '2026-07-13', origen: 'Mendoza', origenPais: 'Argentina', destino: 'Nueva York', destinoPais: 'Estados Unidos', estado: 'ENTREGADO', prioridad: 'NORMAL', peso: 17200.0, volumen: 46.0, costo: 3840.75, contenedor: 'CNT-0009'},
  {id: 'ENV-2026-0037', cliente: 9002, tracking: 'CX481470475AR', creado: '2026-07-27', origen: 'Córdoba', origenPais: 'Argentina', destino: 'Madrid', destinoPais: 'España', estado: 'ENTREGADO', prioridad: 'NORMAL', peso: 4600.0, volumen: 20.0, costo: 4178.25, contenedor: 'CNT-0017'},
  {id: 'ENV-2026-0038', cliente: 9003, tracking: 'CX481477788AR', creado: '2026-08-03', origen: 'Buenos Aires', origenPais: 'Argentina', destino: 'Miami', destinoPais: 'Estados Unidos', estado: 'ENTREGADO', prioridad: 'URGENTE', peso: 2250.0, volumen: 13.0, costo: 5035.5, contenedor: 'CNT-0004'},
  {id: 'ENV-2026-0039', cliente: 9007, tracking: 'CX481485095AR', creado: '2026-08-10', origen: 'Bahía Blanca', origenPais: 'Argentina', destino: 'Santos', destinoPais: 'Brasil', estado: 'ENTREGADO', prioridad: 'ALTA', peso: 14000.0, volumen: 40.0, costo: 3942.0, contenedor: 'CNT-0006'},
  {id: 'ENV-2026-0040', cliente: 9004, tracking: 'CX481492405AR', creado: '2026-08-17', origen: 'Mendoza', origenPais: 'Argentina', destino: 'Santiago', destinoPais: 'Chile', estado: 'ENTREGADO', prioridad: 'NORMAL', peso: 7250.0, volumen: 38.0, costo: 796.5, contenedor: 'CNT-0004'},
  {id: 'ENV-2026-0041', cliente: 9009, tracking: 'CX481499718AR', creado: '2026-08-17', origen: 'Buenos Aires', origenPais: 'Argentina', destino: 'Montevideo', destinoPais: 'Uruguay', estado: 'ENTREGADO', prioridad: 'NORMAL', peso: 23500.0, volumen: 50.0, costo: 951.75, contenedor: 'CNT-0007'},
  {id: 'ENV-2026-0042', cliente: 9006, tracking: 'CX481507025AR', creado: '2026-08-24', origen: 'Buenos Aires', origenPais: 'Argentina', destino: 'Miami', destinoPais: 'Estados Unidos', estado: 'ENTREGADO', prioridad: 'URGENTE', peso: 2100.0, volumen: 9.0, costo: 5258.25, contenedor: 'CNT-0008'},
  {id: 'ENV-2026-0043', cliente: 9008, tracking: 'CX481514335AR', creado: '2026-08-31', origen: 'Tucumán', origenPais: 'Argentina', destino: 'Rotterdam', destinoPais: 'Países Bajos', estado: 'ENTREGADO', prioridad: 'NORMAL', peso: 17500.0, volumen: 48.0, costo: 3840.75, contenedor: 'CNT-0006'},
  {id: 'ENV-2026-0044', cliente: 9004, tracking: 'CX481521645AR', creado: '2026-09-07', origen: 'Rosario', origenPais: 'Argentina', destino: 'Santos', destinoPais: 'Brasil', estado: 'ENTREGADO', prioridad: 'NORMAL', peso: 8000.0, volumen: 30.0, costo: 3334.5, contenedor: 'CNT-0002'},
  {id: 'ENV-2026-0045', cliente: 9002, tracking: 'CX481528958AR', creado: '2026-09-07', origen: 'Córdoba', origenPais: 'Argentina', destino: 'Lisboa', destinoPais: 'Portugal', estado: 'ENTREGADO', prioridad: 'ALTA', peso: 4900.0, volumen: 22.0, costo: 4043.25, contenedor: 'CNT-0007'},
  {id: 'ENV-2026-0046', cliente: 9001, tracking: 'CX481536265AR', creado: '2026-09-14', origen: 'Buenos Aires', origenPais: 'Argentina', destino: 'Madrid', destinoPais: 'España', estado: 'ENTREGADO', prioridad: 'NORMAL', peso: 10000.0, volumen: 48.0, costo: 3996.0, contenedor: 'CNT-0004'},
  {id: 'ENV-2026-0047', cliente: 9010, tracking: 'CX481543575AR', creado: '2026-09-14', origen: 'Rosario', origenPais: 'Argentina', destino: 'Asunción', destinoPais: 'Paraguay', estado: 'ENTREGADO', prioridad: 'NORMAL', peso: 14800.0, volumen: 36.0, costo: 1208.25, contenedor: 'CNT-0008'},
  {id: 'ENV-2026-0048', cliente: 9003, tracking: 'CX481550885AR', creado: '2026-09-21', origen: 'Rosario', origenPais: 'Argentina', destino: 'Santos', destinoPais: 'Brasil', estado: 'ENTREGADO', prioridad: 'ALTA', peso: 3750.0, volumen: 13.0, costo: 3402.0, contenedor: 'CNT-0001'},
  {id: 'ENV-2026-0049', cliente: 9014, tracking: 'CX481558190AR', creado: '2026-09-21', origen: 'Rosario', origenPais: 'Argentina', destino: 'Lima', destinoPais: 'Perú', estado: 'ENTREGADO', prioridad: 'URGENTE', peso: 1100.0, volumen: 5.0, costo: 5055.75, contenedor: 'CNT-0009'},
  {id: 'ENV-2026-0050', cliente: 9001, tracking: 'CX481565505AR', creado: '2026-09-28', origen: 'Buenos Aires', origenPais: 'Argentina', destino: 'Madrid', destinoPais: 'España', estado: 'ENTREGADO', prioridad: 'NORMAL', peso: 10400.0, volumen: 44.0, costo: 3942.0, contenedor: 'CNT-0006'},
  {id: 'ENV-2026-0051', cliente: 9005, tracking: 'CX481572815AR', creado: '2026-10-05', origen: 'Rosario', origenPais: 'Argentina', destino: 'Rotterdam', destinoPais: 'Países Bajos', estado: 'ENTREGADO', prioridad: 'NORMAL', peso: 23500.0, volumen: 58.0, costo: 3908.25, contenedor: 'CNT-0009'},
  {id: 'ENV-2026-0052', cliente: 9011, tracking: 'CX481580122AR', creado: '2026-10-05', origen: 'Córdoba', origenPais: 'Argentina', destino: 'Santiago', destinoPais: 'Chile', estado: 'ENTREGADO', prioridad: 'NORMAL', peso: 20500.0, volumen: 40.0, costo: 1039.5, contenedor: 'CNT-0017'},
  {id: 'ENV-2026-0053', cliente: 9001, tracking: 'CX481587430AR', creado: '2026-10-12', origen: 'Rosario', origenPais: 'Argentina', destino: 'Santos', destinoPais: 'Brasil', estado: 'DEMORADO', prioridad: 'ALTA', peso: 11500.0, volumen: 44.0, costo: 3267.0, contenedor: 'CNT-0005'},
  {id: 'ENV-2026-0054', cliente: 9006, tracking: 'CX481594740AR', creado: '2026-10-12', origen: 'Buenos Aires', origenPais: 'Argentina', destino: 'Ciudad de México', destinoPais: 'México', estado: 'ENTREGADO', prioridad: 'URGENTE', peso: 1600.0, volumen: 7.0, costo: 5055.75, contenedor: 'CNT-0008'},
  {id: 'ENV-2026-0055', cliente: 9012, tracking: 'CX481602052AR', creado: '2026-10-15', origen: 'Mendoza', origenPais: 'Argentina', destino: 'Nueva York', destinoPais: 'Estados Unidos', estado: 'EN_TRANSITO', prioridad: 'NORMAL', peso: 16900.0, volumen: 45.0, costo: 3975.75, contenedor: 'CNT-0007'},
  {id: 'ENV-2026-0056', cliente: 9002, tracking: 'CX481609360AR', creado: '2026-10-16', origen: 'Córdoba', origenPais: 'Argentina', destino: 'Lisboa', destinoPais: 'Portugal', estado: 'EN_TRANSITO', prioridad: 'NORMAL', peso: 4750.0, volumen: 22.0, costo: 4225.5, contenedor: 'CNT-0002'},
  {id: 'ENV-2026-0057', cliente: 9005, tracking: 'CX481616670AR', creado: '2026-10-19', origen: 'Rosario', origenPais: 'Argentina', destino: 'Santos', destinoPais: 'Brasil', estado: 'DEMORADO', prioridad: 'ALTA', peso: 21000.0, volumen: 54.0, costo: 3942.0, contenedor: 'CNT-0017'},
  {id: 'ENV-2026-0058', cliente: 9008, tracking: 'CX481623980AR', creado: '2026-10-20', origen: 'Tucumán', origenPais: 'Argentina', destino: 'Rotterdam', destinoPais: 'Países Bajos', estado: 'EN_TRANSITO', prioridad: 'NORMAL', peso: 18200.0, volumen: 50.0, costo: 3705.75, contenedor: 'CNT-0008'},
  {id: 'ENV-2026-0059', cliente: 9007, tracking: 'CX481631297AR', creado: '2026-10-22', origen: 'Bahía Blanca', origenPais: 'Argentina', destino: 'Hamburgo', destinoPais: 'Alemania', estado: 'EN_TRANSITO', prioridad: 'NORMAL', peso: 20000.0, volumen: 52.0, costo: 3840.75, contenedor: 'CNT-0006'},
  {id: 'ENV-2026-0060', cliente: 9013, tracking: 'CX481638600AR', creado: '2026-10-26', origen: 'Posadas', origenPais: 'Argentina', destino: 'Asunción', destinoPais: 'Paraguay', estado: 'ENTREGADO', prioridad: 'NORMAL', peso: 17600.0, volumen: 44.0, costo: 573.75, contenedor: 'CNT-0019'},
  {id: 'ENV-2026-0061', cliente: 9004, tracking: 'CX481645910AR', creado: '2026-11-01', origen: 'Mendoza', origenPais: 'Argentina', destino: 'Santiago', destinoPais: 'Chile', estado: 'EN_TRANSITO', prioridad: 'NORMAL', peso: 8750.0, volumen: 38.0, costo: 830.25, contenedor: 'CNT-0004'}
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
  {id: 'ENV-2026-0001-T1', envio: 'ENV-2026-0001', orden: 1, medio: 'CAMION', estado: 'COMPLETADO', origen: 'Buenos Aires', origenPais: 'Argentina', destino: 'Puerto de Buenos Aires', destinoPais: 'Argentina', costo: 405.0, costoOperador: 243.0, costoProveedor: 162.0, operador: 9102, proveedor: 9101},
  {id: 'ENV-2026-0001-T2', envio: 'ENV-2026-0001', orden: 2, medio: 'BARCO', estado: 'COMPLETADO', origen: 'Puerto de Buenos Aires', origenPais: 'Argentina', destino: 'Madrid', destinoPais: 'España', costo: 2605.0, costoOperador: 1563.0, costoProveedor: 1042.0, operador: 9104, proveedor: 9103},
  {id: 'ENV-2026-0002-T1', envio: 'ENV-2026-0002', orden: 1, medio: 'CAMION', estado: 'COMPLETADO', origen: 'Córdoba', origenPais: 'Argentina', destino: 'Puerto de Rosario', destinoPais: 'Argentina', costo: 430.0, costoOperador: 258.0, costoProveedor: 172.0, operador: 9102, proveedor: 9101},
  {id: 'ENV-2026-0002-T2', envio: 'ENV-2026-0002', orden: 2, medio: 'BARCO', estado: 'COMPLETADO', origen: 'Puerto de Rosario', origenPais: 'Argentina', destino: 'Lisboa', destinoPais: 'Portugal', costo: 2750.0, costoOperador: 1650.0, costoProveedor: 1100.0, operador: 9104, proveedor: 9103},
  {id: 'ENV-2026-0003-T1', envio: 'ENV-2026-0003', orden: 1, medio: 'CAMION', estado: 'COMPLETADO', origen: 'Mendoza', origenPais: 'Argentina', destino: 'Santiago', destinoPais: 'Chile', costo: 640.0, costoOperador: 384.0, costoProveedor: 256.0, operador: 9106, proveedor: 9101},
  {id: 'ENV-2026-0004-T1', envio: 'ENV-2026-0004', orden: 1, medio: 'CAMION', estado: 'COMPLETADO', origen: 'Buenos Aires', origenPais: 'Argentina', destino: 'Puerto de Buenos Aires', destinoPais: 'Argentina', costo: 595.0, costoOperador: 357.0, costoProveedor: 238.0, operador: 9102, proveedor: 9101},
  {id: 'ENV-2026-0004-T2', envio: 'ENV-2026-0004', orden: 2, medio: 'BARCO', estado: 'COMPLETADO', origen: 'Puerto de Buenos Aires', origenPais: 'Argentina', destino: 'Madrid', destinoPais: 'España', costo: 2450.0, costoOperador: 1470.0, costoProveedor: 980.0, operador: 9111, proveedor: 9110},
  {id: 'ENV-2026-0005-T1', envio: 'ENV-2026-0005', orden: 1, medio: 'CAMION', estado: 'COMPLETADO', origen: 'Buenos Aires', origenPais: 'Argentina', destino: 'Puerto de Buenos Aires', destinoPais: 'Argentina', costo: 405.0, costoOperador: 243.0, costoProveedor: 162.0, operador: 9102, proveedor: 9101},
  {id: 'ENV-2026-0005-T2', envio: 'ENV-2026-0005', orden: 2, medio: 'BARCO', estado: 'COMPLETADO', origen: 'Puerto de Buenos Aires', origenPais: 'Argentina', destino: 'Puerto de Le Havre', destinoPais: 'Francia', costo: 2725.0, costoOperador: 1635.0, costoProveedor: 1090.0, operador: 9104, proveedor: 9103},
  {id: 'ENV-2026-0005-T3', envio: 'ENV-2026-0005', orden: 3, medio: 'TREN', estado: 'COMPLETADO', origen: 'Puerto de Le Havre', origenPais: 'Francia', destino: 'París', destinoPais: 'Francia', costo: 625.0, costoOperador: 375.0, costoProveedor: 250.0, operador: 9106, proveedor: 9107},
  {id: 'ENV-2026-0006-T1', envio: 'ENV-2026-0006', orden: 1, medio: 'CAMION', estado: 'COMPLETADO', origen: 'Rosario', origenPais: 'Argentina', destino: 'Puerto de Rosario', destinoPais: 'Argentina', costo: 445.0, costoOperador: 267.0, costoProveedor: 178.0, operador: 9109, proveedor: 9108},
  {id: 'ENV-2026-0006-T2', envio: 'ENV-2026-0006', orden: 2, medio: 'BARCO', estado: 'COMPLETADO', origen: 'Puerto de Rosario', origenPais: 'Argentina', destino: 'Rotterdam', destinoPais: 'Países Bajos', costo: 2300.0, costoOperador: 1380.0, costoProveedor: 920.0, operador: 9111, proveedor: 9110},
  {id: 'ENV-2026-0007-T1', envio: 'ENV-2026-0007', orden: 1, medio: 'CAMION', estado: 'COMPLETADO', origen: 'Mendoza', origenPais: 'Argentina', destino: 'Puerto de Buenos Aires', destinoPais: 'Argentina', costo: 620.0, costoOperador: 372.0, costoProveedor: 248.0, operador: 9119, proveedor: 9117},
  {id: 'ENV-2026-0007-T2', envio: 'ENV-2026-0007', orden: 2, medio: 'BARCO', estado: 'COMPLETADO', origen: 'Puerto de Buenos Aires', origenPais: 'Argentina', destino: 'Nueva York', destinoPais: 'Estados Unidos', costo: 2475.0, costoOperador: 1485.0, costoProveedor: 990.0, operador: 9122, proveedor: 9116},
  {id: 'ENV-2026-0008-T1', envio: 'ENV-2026-0008', orden: 1, medio: 'CAMION', estado: 'COMPLETADO', origen: 'Buenos Aires', origenPais: 'Argentina', destino: 'Puerto de Buenos Aires', destinoPais: 'Argentina', costo: 430.0, costoOperador: 258.0, costoProveedor: 172.0, operador: 9102, proveedor: 9101},
  {id: 'ENV-2026-0008-T2', envio: 'ENV-2026-0008', orden: 2, medio: 'BARCO', estado: 'COMPLETADO', origen: 'Puerto de Buenos Aires', origenPais: 'Argentina', destino: 'Madrid', destinoPais: 'España', costo: 2630.0, costoOperador: 1578.0, costoProveedor: 1052.0, operador: 9104, proveedor: 9103},
  {id: 'ENV-2026-0009-T1', envio: 'ENV-2026-0009', orden: 1, medio: 'CAMION', estado: 'COMPLETADO', origen: 'Buenos Aires', origenPais: 'Argentina', destino: 'Aeropuerto de Buenos Aires', destinoPais: 'Argentina', costo: 570.0, costoOperador: 342.0, costoProveedor: 228.0, operador: 9109, proveedor: 9112},
  {id: 'ENV-2026-0009-T2', envio: 'ENV-2026-0009', orden: 2, medio: 'AVION', estado: 'COMPLETADO', origen: 'Aeropuerto de Buenos Aires', origenPais: 'Argentina', destino: 'Miami', destinoPais: 'Estados Unidos', costo: 3375.0, costoOperador: 2025.0, costoProveedor: 1350.0, operador: 9114, proveedor: 9113},
  {id: 'ENV-2026-0010-T1', envio: 'ENV-2026-0010', orden: 1, medio: 'CAMION', estado: 'COMPLETADO', origen: 'Córdoba', origenPais: 'Argentina', destino: 'Puerto de Rosario', destinoPais: 'Argentina', costo: 520.0, costoOperador: 312.0, costoProveedor: 208.0, operador: 9102, proveedor: 9101},
  {id: 'ENV-2026-0010-T2', envio: 'ENV-2026-0010', orden: 2, medio: 'BARCO', estado: 'COMPLETADO', origen: 'Puerto de Rosario', origenPais: 'Argentina', destino: 'Lisboa', destinoPais: 'Portugal', costo: 2375.0, costoOperador: 1425.0, costoProveedor: 950.0, operador: 9104, proveedor: 9103},
  {id: 'ENV-2026-0011-T1', envio: 'ENV-2026-0011', orden: 1, medio: 'CAMION', estado: 'COMPLETADO', origen: 'Rosario', origenPais: 'Argentina', destino: 'Puerto de Rosario', destinoPais: 'Argentina', costo: 535.0, costoOperador: 321.0, costoProveedor: 214.0, operador: 9102, proveedor: 9101},
  {id: 'ENV-2026-0011-T2', envio: 'ENV-2026-0011', orden: 2, medio: 'BARCO', estado: 'COMPLETADO', origen: 'Puerto de Rosario', origenPais: 'Argentina', destino: 'Santos', destinoPais: 'Brasil', costo: 1935.0, costoOperador: 1161.0, costoProveedor: 774.0, operador: 9104, proveedor: 9103},
  {id: 'ENV-2026-0012-T1', envio: 'ENV-2026-0012', orden: 1, medio: 'CAMION', estado: 'COMPLETADO', origen: 'Buenos Aires', origenPais: 'Argentina', destino: 'Montevideo', destinoPais: 'Uruguay', costo: 690.0, costoOperador: 414.0, costoProveedor: 276.0, operador: 9119, proveedor: 9115},
  {id: 'ENV-2026-0013-T1', envio: 'ENV-2026-0013', orden: 1, medio: 'CAMION', estado: 'COMPLETADO', origen: 'Bahía Blanca', origenPais: 'Argentina', destino: 'Puerto de Bahía Blanca', destinoPais: 'Argentina', costo: 620.0, costoOperador: 372.0, costoProveedor: 248.0, operador: 9109, proveedor: 9112},
  {id: 'ENV-2026-0013-T2', envio: 'ENV-2026-0013', orden: 2, medio: 'BARCO', estado: 'COMPLETADO', origen: 'Puerto de Bahía Blanca', origenPais: 'Argentina', destino: 'Hamburgo', destinoPais: 'Alemania', costo: 2475.0, costoOperador: 1485.0, costoProveedor: 990.0, operador: 9111, proveedor: 9110},
  {id: 'ENV-2026-0014-T1', envio: 'ENV-2026-0014', orden: 1, medio: 'CAMION', estado: 'COMPLETADO', origen: 'Mendoza', origenPais: 'Argentina', destino: 'Santiago', destinoPais: 'Chile', costo: 540.0, costoOperador: 324.0, costoProveedor: 216.0, operador: 9106, proveedor: 9101},
  {id: 'ENV-2026-0015-T1', envio: 'ENV-2026-0015', orden: 1, medio: 'CAMION', estado: 'COMPLETADO', origen: 'Rosario', origenPais: 'Argentina', destino: 'Aeropuerto de Rosario', destinoPais: 'Argentina', costo: 570.0, costoOperador: 342.0, costoProveedor: 228.0, operador: 9119, proveedor: 9115},
  {id: 'ENV-2026-0015-T2', envio: 'ENV-2026-0015', orden: 2, medio: 'AVION', estado: 'COMPLETADO', origen: 'Aeropuerto de Rosario', origenPais: 'Argentina', destino: 'Lima', destinoPais: 'Perú', costo: 3375.0, costoOperador: 2025.0, costoProveedor: 1350.0, operador: 9121, proveedor: 9118},
  {id: 'ENV-2026-0016-T1', envio: 'ENV-2026-0016', orden: 1, medio: 'CAMION', estado: 'COMPLETADO', origen: 'Rosario', origenPais: 'Argentina', destino: 'Puerto de Rosario', destinoPais: 'Argentina', costo: 520.0, costoOperador: 312.0, costoProveedor: 208.0, operador: 9109, proveedor: 9108},
  {id: 'ENV-2026-0016-T2', envio: 'ENV-2026-0016', orden: 2, medio: 'BARCO', estado: 'COMPLETADO', origen: 'Puerto de Rosario', origenPais: 'Argentina', destino: 'Santos', destinoPais: 'Brasil', costo: 2375.0, costoOperador: 1425.0, costoProveedor: 950.0, operador: 9104, proveedor: 9103},
  {id: 'ENV-2026-0017-T1', envio: 'ENV-2026-0017', orden: 1, medio: 'CAMION', estado: 'COMPLETADO', origen: 'Buenos Aires', origenPais: 'Argentina', destino: 'Aeropuerto de Buenos Aires', destinoPais: 'Argentina', costo: 480.0, costoOperador: 288.0, costoProveedor: 192.0, operador: 9102, proveedor: 9101},
  {id: 'ENV-2026-0017-T2', envio: 'ENV-2026-0017', orden: 2, medio: 'AVION', estado: 'COMPLETADO', origen: 'Aeropuerto de Buenos Aires', origenPais: 'Argentina', destino: 'Miami', destinoPais: 'Estados Unidos', costo: 3300.0, costoOperador: 1980.0, costoProveedor: 1320.0, operador: 9106, proveedor: 9105},
  {id: 'ENV-2026-0018-T1', envio: 'ENV-2026-0018', orden: 1, medio: 'CAMION', estado: 'COMPLETADO', origen: 'Tucumán', origenPais: 'Argentina', destino: 'Puerto de Rosario', destinoPais: 'Argentina', costo: 545.0, costoOperador: 327.0, costoProveedor: 218.0, operador: 9109, proveedor: 9108},
  {id: 'ENV-2026-0018-T2', envio: 'ENV-2026-0018', orden: 2, medio: 'BARCO', estado: 'COMPLETADO', origen: 'Puerto de Rosario', origenPais: 'Argentina', destino: 'Rotterdam', destinoPais: 'Países Bajos', costo: 2400.0, costoOperador: 1440.0, costoProveedor: 960.0, operador: 9111, proveedor: 9110},
  {id: 'ENV-2026-0019-T1', envio: 'ENV-2026-0019', orden: 1, medio: 'CAMION', estado: 'COMPLETADO', origen: 'Córdoba', origenPais: 'Argentina', destino: 'Puerto de Rosario', destinoPais: 'Argentina', costo: 455.0, costoOperador: 273.0, costoProveedor: 182.0, operador: 9102, proveedor: 9101},
  {id: 'ENV-2026-0019-T2', envio: 'ENV-2026-0019', orden: 2, medio: 'BARCO', estado: 'COMPLETADO', origen: 'Puerto de Rosario', origenPais: 'Argentina', destino: 'Lisboa', destinoPais: 'Portugal', costo: 2775.0, costoOperador: 1665.0, costoProveedor: 1110.0, operador: 9104, proveedor: 9103},
  {id: 'ENV-2026-0020-T1', envio: 'ENV-2026-0020', orden: 1, medio: 'CAMION', estado: 'COMPLETADO', origen: 'Rosario', origenPais: 'Argentina', destino: 'Asunción', destinoPais: 'Paraguay', costo: 880.0, costoOperador: 528.0, costoProveedor: 352.0, operador: 9120, proveedor: 9115},
  {id: 'ENV-2026-0021-T1', envio: 'ENV-2026-0021', orden: 1, medio: 'CAMION', estado: 'COMPLETADO', origen: 'Buenos Aires', origenPais: 'Argentina', destino: 'Aeropuerto de Buenos Aires', destinoPais: 'Argentina', costo: 445.0, costoOperador: 267.0, costoProveedor: 178.0, operador: 9109, proveedor: 9112},
  {id: 'ENV-2026-0021-T2', envio: 'ENV-2026-0021', orden: 2, medio: 'AVION', estado: 'COMPLETADO', origen: 'Aeropuerto de Buenos Aires', origenPais: 'Argentina', destino: 'Ciudad de México', destinoPais: 'México', costo: 3250.0, costoOperador: 1950.0, costoProveedor: 1300.0, operador: 9114, proveedor: 9113},
  {id: 'ENV-2026-0022-T1', envio: 'ENV-2026-0022', orden: 1, medio: 'CAMION', estado: 'COMPLETADO', origen: 'Buenos Aires', origenPais: 'Argentina', destino: 'Puerto de Buenos Aires', destinoPais: 'Argentina', costo: 380.0, costoOperador: 228.0, costoProveedor: 152.0, operador: 9102, proveedor: 9101},
  {id: 'ENV-2026-0022-T2', envio: 'ENV-2026-0022', orden: 2, medio: 'BARCO', estado: 'COMPLETADO', origen: 'Puerto de Buenos Aires', origenPais: 'Argentina', destino: 'Madrid', destinoPais: 'España', costo: 2580.0, costoOperador: 1548.0, costoProveedor: 1032.0, operador: 9104, proveedor: 9103},
  {id: 'ENV-2026-0023-T1', envio: 'ENV-2026-0023', orden: 1, medio: 'CAMION', estado: 'COMPLETADO', origen: 'Córdoba', origenPais: 'Argentina', destino: 'Santiago', destinoPais: 'Chile', costo: 760.0, costoOperador: 456.0, costoProveedor: 304.0, operador: 9121, proveedor: 9117},
  {id: 'ENV-2026-0024-T1', envio: 'ENV-2026-0024', orden: 1, medio: 'CAMION', estado: 'COMPLETADO', origen: 'Buenos Aires', origenPais: 'Argentina', destino: 'Puerto de Buenos Aires', destinoPais: 'Argentina', costo: 445.0, costoOperador: 267.0, costoProveedor: 178.0, operador: 9102, proveedor: 9101},
  {id: 'ENV-2026-0024-T2', envio: 'ENV-2026-0024', orden: 2, medio: 'BARCO', estado: 'COMPLETADO', origen: 'Puerto de Buenos Aires', origenPais: 'Argentina', destino: 'Puerto de Le Havre', destinoPais: 'Francia', costo: 2300.0, costoOperador: 1380.0, costoProveedor: 920.0, operador: 9104, proveedor: 9103},
  {id: 'ENV-2026-0024-T3', envio: 'ENV-2026-0024', orden: 3, medio: 'TREN', estado: 'COMPLETADO', origen: 'Puerto de Le Havre', origenPais: 'Francia', destino: 'París', destinoPais: 'Francia', costo: 840.0, costoOperador: 504.0, costoProveedor: 336.0, operador: 9106, proveedor: 9107},
  {id: 'ENV-2026-0025-T1', envio: 'ENV-2026-0025', orden: 1, medio: 'CAMION', estado: 'COMPLETADO', origen: 'Mendoza', origenPais: 'Argentina', destino: 'Santiago', destinoPais: 'Chile', costo: 565.0, costoOperador: 339.0, costoProveedor: 226.0, operador: 9106, proveedor: 9101},
  {id: 'ENV-2026-0026-T1', envio: 'ENV-2026-0026', orden: 1, medio: 'CAMION', estado: 'CANCELADO', origen: 'Buenos Aires', origenPais: 'Argentina', destino: 'Aeropuerto de Buenos Aires', destinoPais: 'Argentina', costo: 480.0, costoOperador: 288.0, costoProveedor: 192.0, operador: 9102, proveedor: 9101},
  {id: 'ENV-2026-0026-T2', envio: 'ENV-2026-0026', orden: 2, medio: 'AVION', estado: 'CANCELADO', origen: 'Aeropuerto de Buenos Aires', origenPais: 'Argentina', destino: 'Miami', destinoPais: 'Estados Unidos', costo: 3300.0, costoOperador: 1980.0, costoProveedor: 1320.0, operador: 9106, proveedor: 9105},
  {id: 'ENV-2026-0027-T1', envio: 'ENV-2026-0027', orden: 1, medio: 'CAMION', estado: 'COMPLETADO', origen: 'Buenos Aires', origenPais: 'Argentina', destino: 'Puerto de Buenos Aires', destinoPais: 'Argentina', costo: 380.0, costoOperador: 228.0, costoProveedor: 152.0, operador: 9102, proveedor: 9101},
  {id: 'ENV-2026-0027-T2', envio: 'ENV-2026-0027', orden: 2, medio: 'BARCO', estado: 'COMPLETADO', origen: 'Puerto de Buenos Aires', origenPais: 'Argentina', destino: 'Madrid', destinoPais: 'España', costo: 2580.0, costoOperador: 1548.0, costoProveedor: 1032.0, operador: 9104, proveedor: 9103},
  {id: 'ENV-2026-0028-T1', envio: 'ENV-2026-0028', orden: 1, medio: 'CAMION', estado: 'COMPLETADO', origen: 'Mendoza', origenPais: 'Argentina', destino: 'Santiago', destinoPais: 'Chile', costo: 610.0, costoOperador: 366.0, costoProveedor: 244.0, operador: 9106, proveedor: 9101},
  {id: 'ENV-2026-0029-T1', envio: 'ENV-2026-0029', orden: 1, medio: 'CAMION', estado: 'COMPLETADO', origen: 'Posadas', origenPais: 'Argentina', destino: 'Asunción', destinoPais: 'Paraguay', costo: 410.0, costoOperador: 246.0, costoProveedor: 164.0, operador: 9120, proveedor: 9115},
  {id: 'ENV-2026-0030-T1', envio: 'ENV-2026-0030', orden: 1, medio: 'CAMION', estado: 'COMPLETADO', origen: 'Buenos Aires', origenPais: 'Argentina', destino: 'Puerto de Buenos Aires', destinoPais: 'Argentina', costo: 430.0, costoOperador: 258.0, costoProveedor: 172.0, operador: 9102, proveedor: 9101},
  {id: 'ENV-2026-0030-T2', envio: 'ENV-2026-0030', orden: 2, medio: 'BARCO', estado: 'COMPLETADO', origen: 'Puerto de Buenos Aires', origenPais: 'Argentina', destino: 'Puerto de Le Havre', destinoPais: 'Francia', costo: 2750.0, costoOperador: 1650.0, costoProveedor: 1100.0, operador: 9104, proveedor: 9103},
  {id: 'ENV-2026-0030-T3', envio: 'ENV-2026-0030', orden: 3, medio: 'TREN', estado: 'COMPLETADO', origen: 'Puerto de Le Havre', origenPais: 'Francia', destino: 'París', destinoPais: 'Francia', costo: 650.0, costoOperador: 390.0, costoProveedor: 260.0, operador: 9106, proveedor: 9107},
  {id: 'ENV-2026-0031-T1', envio: 'ENV-2026-0031', orden: 1, medio: 'CAMION', estado: 'COMPLETADO', origen: 'Rosario', origenPais: 'Argentina', destino: 'Puerto de Rosario', destinoPais: 'Argentina', costo: 495.0, costoOperador: 297.0, costoProveedor: 198.0, operador: 9102, proveedor: 9101},
  {id: 'ENV-2026-0031-T2', envio: 'ENV-2026-0031', orden: 2, medio: 'BARCO', estado: 'COMPLETADO', origen: 'Puerto de Rosario', origenPais: 'Argentina', destino: 'Santos', destinoPais: 'Brasil', costo: 2350.0, costoOperador: 1410.0, costoProveedor: 940.0, operador: 9104, proveedor: 9103},
  {id: 'ENV-2026-0032-T1', envio: 'ENV-2026-0032', orden: 1, medio: 'CAMION', estado: 'COMPLETADO', origen: 'Rosario', origenPais: 'Argentina', destino: 'Puerto de Rosario', destinoPais: 'Argentina', costo: 485.0, costoOperador: 291.0, costoProveedor: 194.0, operador: 9102, proveedor: 9101},
  {id: 'ENV-2026-0032-T2', envio: 'ENV-2026-0032', orden: 2, medio: 'BARCO', estado: 'COMPLETADO', origen: 'Puerto de Rosario', origenPais: 'Argentina', destino: 'Santos', destinoPais: 'Brasil', costo: 1885.0, costoOperador: 1131.0, costoProveedor: 754.0, operador: 9104, proveedor: 9103},
  {id: 'ENV-2026-0033-T1', envio: 'ENV-2026-0033', orden: 1, medio: 'CAMION', estado: 'CANCELADO', origen: 'Mendoza', origenPais: 'Argentina', destino: 'Santiago', destinoPais: 'Chile', costo: 580.0, costoOperador: 348.0, costoProveedor: 232.0, operador: 9106, proveedor: 9101},
  {id: 'ENV-2026-0034-T1', envio: 'ENV-2026-0034', orden: 1, medio: 'CAMION', estado: 'COMPLETADO', origen: 'Rosario', origenPais: 'Argentina', destino: 'Puerto de Rosario', destinoPais: 'Argentina', costo: 430.0, costoOperador: 258.0, costoProveedor: 172.0, operador: 9109, proveedor: 9108},
  {id: 'ENV-2026-0034-T2', envio: 'ENV-2026-0034', orden: 2, medio: 'BARCO', estado: 'COMPLETADO', origen: 'Puerto de Rosario', origenPais: 'Argentina', destino: 'Shanghái', destinoPais: 'China', costo: 4150.0, costoOperador: 2490.0, costoProveedor: 1660.0, operador: 9111, proveedor: 9110},
  {id: 'ENV-2026-0035-T1', envio: 'ENV-2026-0035', orden: 1, medio: 'CAMION', estado: 'COMPLETADO', origen: 'Córdoba', origenPais: 'Argentina', destino: 'Puerto de Rosario', destinoPais: 'Argentina', costo: 480.0, costoOperador: 288.0, costoProveedor: 192.0, operador: 9102, proveedor: 9101},
  {id: 'ENV-2026-0035-T2', envio: 'ENV-2026-0035', orden: 2, medio: 'BARCO', estado: 'COMPLETADO', origen: 'Puerto de Rosario', origenPais: 'Argentina', destino: 'Lisboa', destinoPais: 'Portugal', costo: 2800.0, costoOperador: 1680.0, costoProveedor: 1120.0, operador: 9104, proveedor: 9103},
  {id: 'ENV-2026-0036-T1', envio: 'ENV-2026-0036', orden: 1, medio: 'CAMION', estado: 'COMPLETADO', origen: 'Mendoza', origenPais: 'Argentina', destino: 'Puerto de Buenos Aires', destinoPais: 'Argentina', costo: 495.0, costoOperador: 297.0, costoProveedor: 198.0, operador: 9119, proveedor: 9117},
  {id: 'ENV-2026-0036-T2', envio: 'ENV-2026-0036', orden: 2, medio: 'BARCO', estado: 'COMPLETADO', origen: 'Puerto de Buenos Aires', origenPais: 'Argentina', destino: 'Nueva York', destinoPais: 'Estados Unidos', costo: 2350.0, costoOperador: 1410.0, costoProveedor: 940.0, operador: 9122, proveedor: 9116},
  {id: 'ENV-2026-0037-T1', envio: 'ENV-2026-0037', orden: 1, medio: 'CAMION', estado: 'COMPLETADO', origen: 'Córdoba', origenPais: 'Argentina', destino: 'Puerto de Rosario', destinoPais: 'Argentina', costo: 620.0, costoOperador: 372.0, costoProveedor: 248.0, operador: 9102, proveedor: 9101},
  {id: 'ENV-2026-0037-T2', envio: 'ENV-2026-0037', orden: 2, medio: 'BARCO', estado: 'COMPLETADO', origen: 'Puerto de Rosario', origenPais: 'Argentina', destino: 'Madrid', destinoPais: 'España', costo: 2475.0, costoOperador: 1485.0, costoProveedor: 990.0, operador: 9111, proveedor: 9110},
  {id: 'ENV-2026-0038-T1', envio: 'ENV-2026-0038', orden: 1, medio: 'CAMION', estado: 'COMPLETADO', origen: 'Buenos Aires', origenPais: 'Argentina', destino: 'Aeropuerto de Buenos Aires', destinoPais: 'Argentina', costo: 455.0, costoOperador: 273.0, costoProveedor: 182.0, operador: 9102, proveedor: 9101},
  {id: 'ENV-2026-0038-T2', envio: 'ENV-2026-0038', orden: 2, medio: 'AVION', estado: 'COMPLETADO', origen: 'Aeropuerto de Buenos Aires', origenPais: 'Argentina', destino: 'Miami', destinoPais: 'Estados Unidos', costo: 3275.0, costoOperador: 1965.0, costoProveedor: 1310.0, operador: 9106, proveedor: 9105},
  {id: 'ENV-2026-0039-T1', envio: 'ENV-2026-0039', orden: 1, medio: 'CAMION', estado: 'COMPLETADO', origen: 'Bahía Blanca', origenPais: 'Argentina', destino: 'Puerto de Bahía Blanca', destinoPais: 'Argentina', costo: 420.0, costoOperador: 252.0, costoProveedor: 168.0, operador: 9109, proveedor: 9112},
  {id: 'ENV-2026-0039-T2', envio: 'ENV-2026-0039', orden: 2, medio: 'BARCO', estado: 'COMPLETADO', origen: 'Puerto de Bahía Blanca', origenPais: 'Argentina', destino: 'Santos', destinoPais: 'Brasil', costo: 2500.0, costoOperador: 1500.0, costoProveedor: 1000.0, operador: 9104, proveedor: 9103},
  {id: 'ENV-2026-0040-T1', envio: 'ENV-2026-0040', orden: 1, medio: 'CAMION', estado: 'COMPLETADO', origen: 'Mendoza', origenPais: 'Argentina', destino: 'Santiago', destinoPais: 'Chile', costo: 590.0, costoOperador: 354.0, costoProveedor: 236.0, operador: 9106, proveedor: 9101},
  {id: 'ENV-2026-0041-T1', envio: 'ENV-2026-0041', orden: 1, medio: 'CAMION', estado: 'COMPLETADO', origen: 'Buenos Aires', origenPais: 'Argentina', destino: 'Montevideo', destinoPais: 'Uruguay', costo: 705.0, costoOperador: 423.0, costoProveedor: 282.0, operador: 9119, proveedor: 9115},
  {id: 'ENV-2026-0042-T1', envio: 'ENV-2026-0042', orden: 1, medio: 'CAMION', estado: 'COMPLETADO', origen: 'Buenos Aires', origenPais: 'Argentina', destino: 'Aeropuerto de Buenos Aires', destinoPais: 'Argentina', costo: 545.0, costoOperador: 327.0, costoProveedor: 218.0, operador: 9109, proveedor: 9112},
  {id: 'ENV-2026-0042-T2', envio: 'ENV-2026-0042', orden: 2, medio: 'AVION', estado: 'COMPLETADO', origen: 'Aeropuerto de Buenos Aires', origenPais: 'Argentina', destino: 'Miami', destinoPais: 'Estados Unidos', costo: 3350.0, costoOperador: 2010.0, costoProveedor: 1340.0, operador: 9114, proveedor: 9113},
  {id: 'ENV-2026-0043-T1', envio: 'ENV-2026-0043', orden: 1, medio: 'CAMION', estado: 'COMPLETADO', origen: 'Tucumán', origenPais: 'Argentina', destino: 'Puerto de Rosario', destinoPais: 'Argentina', costo: 495.0, costoOperador: 297.0, costoProveedor: 198.0, operador: 9109, proveedor: 9108},
  {id: 'ENV-2026-0043-T2', envio: 'ENV-2026-0043', orden: 2, medio: 'BARCO', estado: 'COMPLETADO', origen: 'Puerto de Rosario', origenPais: 'Argentina', destino: 'Rotterdam', destinoPais: 'Países Bajos', costo: 2350.0, costoOperador: 1410.0, costoProveedor: 940.0, operador: 9111, proveedor: 9110},
  {id: 'ENV-2026-0044-T1', envio: 'ENV-2026-0044', orden: 1, medio: 'CAMION', estado: 'COMPLETADO', origen: 'Rosario', origenPais: 'Argentina', destino: 'Puerto de Rosario', destinoPais: 'Argentina', costo: 535.0, costoOperador: 321.0, costoProveedor: 214.0, operador: 9102, proveedor: 9101},
  {id: 'ENV-2026-0044-T2', envio: 'ENV-2026-0044', orden: 2, medio: 'BARCO', estado: 'COMPLETADO', origen: 'Puerto de Rosario', origenPais: 'Argentina', destino: 'Santos', destinoPais: 'Brasil', costo: 1935.0, costoOperador: 1161.0, costoProveedor: 774.0, operador: 9104, proveedor: 9103},
  {id: 'ENV-2026-0045-T1', envio: 'ENV-2026-0045', orden: 1, medio: 'CAMION', estado: 'COMPLETADO', origen: 'Córdoba', origenPais: 'Argentina', destino: 'Puerto de Rosario', destinoPais: 'Argentina', costo: 570.0, costoOperador: 342.0, costoProveedor: 228.0, operador: 9102, proveedor: 9101},
  {id: 'ENV-2026-0045-T2', envio: 'ENV-2026-0045', orden: 2, medio: 'BARCO', estado: 'COMPLETADO', origen: 'Puerto de Rosario', origenPais: 'Argentina', destino: 'Lisboa', destinoPais: 'Portugal', costo: 2425.0, costoOperador: 1455.0, costoProveedor: 970.0, operador: 9104, proveedor: 9103},
  {id: 'ENV-2026-0046-T1', envio: 'ENV-2026-0046', orden: 1, medio: 'CAMION', estado: 'COMPLETADO', origen: 'Buenos Aires', origenPais: 'Argentina', destino: 'Puerto de Buenos Aires', destinoPais: 'Argentina', costo: 380.0, costoOperador: 228.0, costoProveedor: 152.0, operador: 9102, proveedor: 9101},
  {id: 'ENV-2026-0046-T2', envio: 'ENV-2026-0046', orden: 2, medio: 'BARCO', estado: 'COMPLETADO', origen: 'Puerto de Buenos Aires', origenPais: 'Argentina', destino: 'Madrid', destinoPais: 'España', costo: 2580.0, costoOperador: 1548.0, costoProveedor: 1032.0, operador: 9104, proveedor: 9103},
  {id: 'ENV-2026-0047-T1', envio: 'ENV-2026-0047', orden: 1, medio: 'CAMION', estado: 'COMPLETADO', origen: 'Rosario', origenPais: 'Argentina', destino: 'Asunción', destinoPais: 'Paraguay', costo: 895.0, costoOperador: 537.0, costoProveedor: 358.0, operador: 9120, proveedor: 9115},
  {id: 'ENV-2026-0048-T1', envio: 'ENV-2026-0048', orden: 1, medio: 'CAMION', estado: 'COMPLETADO', origen: 'Rosario', origenPais: 'Argentina', destino: 'Puerto de Rosario', destinoPais: 'Argentina', costo: 560.0, costoOperador: 336.0, costoProveedor: 224.0, operador: 9102, proveedor: 9101},
  {id: 'ENV-2026-0048-T2', envio: 'ENV-2026-0048', orden: 2, medio: 'BARCO', estado: 'COMPLETADO', origen: 'Puerto de Rosario', origenPais: 'Argentina', destino: 'Santos', destinoPais: 'Brasil', costo: 1960.0, costoOperador: 1176.0, costoProveedor: 784.0, operador: 9104, proveedor: 9103},
  {id: 'ENV-2026-0049-T1', envio: 'ENV-2026-0049', orden: 1, medio: 'CAMION', estado: 'COMPLETADO', origen: 'Rosario', origenPais: 'Argentina', destino: 'Aeropuerto de Rosario', destinoPais: 'Argentina', costo: 470.0, costoOperador: 282.0, costoProveedor: 188.0, operador: 9119, proveedor: 9115},
  {id: 'ENV-2026-0049-T2', envio: 'ENV-2026-0049', orden: 2, medio: 'AVION', estado: 'COMPLETADO', origen: 'Aeropuerto de Rosario', origenPais: 'Argentina', destino: 'Lima', destinoPais: 'Perú', costo: 3275.0, costoOperador: 1965.0, costoProveedor: 1310.0, operador: 9121, proveedor: 9118},
  {id: 'ENV-2026-0050-T1', envio: 'ENV-2026-0050', orden: 1, medio: 'CAMION', estado: 'COMPLETADO', origen: 'Buenos Aires', origenPais: 'Argentina', destino: 'Puerto de Buenos Aires', destinoPais: 'Argentina', costo: 420.0, costoOperador: 252.0, costoProveedor: 168.0, operador: 9102, proveedor: 9101},
  {id: 'ENV-2026-0050-T2', envio: 'ENV-2026-0050', orden: 2, medio: 'BARCO', estado: 'COMPLETADO', origen: 'Puerto de Buenos Aires', origenPais: 'Argentina', destino: 'Madrid', destinoPais: 'España', costo: 2500.0, costoOperador: 1500.0, costoProveedor: 1000.0, operador: 9104, proveedor: 9103},
  {id: 'ENV-2026-0051-T1', envio: 'ENV-2026-0051', orden: 1, medio: 'CAMION', estado: 'COMPLETADO', origen: 'Rosario', origenPais: 'Argentina', destino: 'Puerto de Rosario', destinoPais: 'Argentina', costo: 520.0, costoOperador: 312.0, costoProveedor: 208.0, operador: 9109, proveedor: 9108},
  {id: 'ENV-2026-0051-T2', envio: 'ENV-2026-0051', orden: 2, medio: 'BARCO', estado: 'COMPLETADO', origen: 'Puerto de Rosario', origenPais: 'Argentina', destino: 'Rotterdam', destinoPais: 'Países Bajos', costo: 2375.0, costoOperador: 1425.0, costoProveedor: 950.0, operador: 9111, proveedor: 9110},
  {id: 'ENV-2026-0052-T1', envio: 'ENV-2026-0052', orden: 1, medio: 'CAMION', estado: 'COMPLETADO', origen: 'Córdoba', origenPais: 'Argentina', destino: 'Santiago', destinoPais: 'Chile', costo: 770.0, costoOperador: 462.0, costoProveedor: 308.0, operador: 9121, proveedor: 9117},
  {id: 'ENV-2026-0053-T1', envio: 'ENV-2026-0053', orden: 1, medio: 'CAMION', estado: 'COMPLETADO', origen: 'Rosario', origenPais: 'Argentina', destino: 'Puerto de Rosario', destinoPais: 'Argentina', costo: 510.0, costoOperador: 306.0, costoProveedor: 204.0, operador: 9102, proveedor: 9101},
  {id: 'ENV-2026-0053-T2', envio: 'ENV-2026-0053', orden: 2, medio: 'BARCO', estado: 'EN_CURSO', origen: 'Puerto de Rosario', origenPais: 'Argentina', destino: 'Santos', destinoPais: 'Brasil', costo: 1910.0, costoOperador: 1146.0, costoProveedor: 764.0, operador: 9104, proveedor: 9103},
  {id: 'ENV-2026-0054-T1', envio: 'ENV-2026-0054', orden: 1, medio: 'CAMION', estado: 'COMPLETADO', origen: 'Buenos Aires', origenPais: 'Argentina', destino: 'Aeropuerto de Buenos Aires', destinoPais: 'Argentina', costo: 470.0, costoOperador: 282.0, costoProveedor: 188.0, operador: 9109, proveedor: 9112},
  {id: 'ENV-2026-0054-T2', envio: 'ENV-2026-0054', orden: 2, medio: 'AVION', estado: 'COMPLETADO', origen: 'Aeropuerto de Buenos Aires', origenPais: 'Argentina', destino: 'Ciudad de México', destinoPais: 'México', costo: 3275.0, costoOperador: 1965.0, costoProveedor: 1310.0, operador: 9114, proveedor: 9113},
  {id: 'ENV-2026-0055-T1', envio: 'ENV-2026-0055', orden: 1, medio: 'CAMION', estado: 'COMPLETADO', origen: 'Mendoza', origenPais: 'Argentina', destino: 'Puerto de Buenos Aires', destinoPais: 'Argentina', costo: 545.0, costoOperador: 327.0, costoProveedor: 218.0, operador: 9119, proveedor: 9117},
  {id: 'ENV-2026-0055-T2', envio: 'ENV-2026-0055', orden: 2, medio: 'BARCO', estado: 'EN_CURSO', origen: 'Puerto de Buenos Aires', origenPais: 'Argentina', destino: 'Nueva York', destinoPais: 'Estados Unidos', costo: 2400.0, costoOperador: 1440.0, costoProveedor: 960.0, operador: 9122, proveedor: 9116},
  {id: 'ENV-2026-0056-T1', envio: 'ENV-2026-0056', orden: 1, medio: 'CAMION', estado: 'COMPLETADO', origen: 'Córdoba', origenPais: 'Argentina', destino: 'Puerto de Rosario', destinoPais: 'Argentina', costo: 405.0, costoOperador: 243.0, costoProveedor: 162.0, operador: 9102, proveedor: 9101},
  {id: 'ENV-2026-0056-T2', envio: 'ENV-2026-0056', orden: 2, medio: 'BARCO', estado: 'EN_CURSO', origen: 'Puerto de Rosario', origenPais: 'Argentina', destino: 'Lisboa', destinoPais: 'Portugal', costo: 2725.0, costoOperador: 1635.0, costoProveedor: 1090.0, operador: 9104, proveedor: 9103},
  {id: 'ENV-2026-0057-T1', envio: 'ENV-2026-0057', orden: 1, medio: 'CAMION', estado: 'COMPLETADO', origen: 'Rosario', origenPais: 'Argentina', destino: 'Puerto de Rosario', destinoPais: 'Argentina', costo: 420.0, costoOperador: 252.0, costoProveedor: 168.0, operador: 9109, proveedor: 9108},
  {id: 'ENV-2026-0057-T2', envio: 'ENV-2026-0057', orden: 2, medio: 'BARCO', estado: 'EN_CURSO', origen: 'Puerto de Rosario', origenPais: 'Argentina', destino: 'Santos', destinoPais: 'Brasil', costo: 2500.0, costoOperador: 1500.0, costoProveedor: 1000.0, operador: 9104, proveedor: 9103},
  {id: 'ENV-2026-0058-T1', envio: 'ENV-2026-0058', orden: 1, medio: 'CAMION', estado: 'COMPLETADO', origen: 'Tucumán', origenPais: 'Argentina', destino: 'Puerto de Rosario', destinoPais: 'Argentina', costo: 445.0, costoOperador: 267.0, costoProveedor: 178.0, operador: 9109, proveedor: 9108},
  {id: 'ENV-2026-0058-T2', envio: 'ENV-2026-0058', orden: 2, medio: 'BARCO', estado: 'EN_CURSO', origen: 'Puerto de Rosario', origenPais: 'Argentina', destino: 'Rotterdam', destinoPais: 'Países Bajos', costo: 2300.0, costoOperador: 1380.0, costoProveedor: 920.0, operador: 9111, proveedor: 9110},
  {id: 'ENV-2026-0059-T1', envio: 'ENV-2026-0059', orden: 1, medio: 'CAMION', estado: 'COMPLETADO', origen: 'Bahía Blanca', origenPais: 'Argentina', destino: 'Puerto de Bahía Blanca', destinoPais: 'Argentina', costo: 495.0, costoOperador: 297.0, costoProveedor: 198.0, operador: 9109, proveedor: 9112},
  {id: 'ENV-2026-0059-T2', envio: 'ENV-2026-0059', orden: 2, medio: 'BARCO', estado: 'EN_CURSO', origen: 'Puerto de Bahía Blanca', origenPais: 'Argentina', destino: 'Hamburgo', destinoPais: 'Alemania', costo: 2350.0, costoOperador: 1410.0, costoProveedor: 940.0, operador: 9111, proveedor: 9110},
  {id: 'ENV-2026-0060-T1', envio: 'ENV-2026-0060', orden: 1, medio: 'CAMION', estado: 'COMPLETADO', origen: 'Posadas', origenPais: 'Argentina', destino: 'Asunción', destinoPais: 'Paraguay', costo: 425.0, costoOperador: 255.0, costoProveedor: 170.0, operador: 9120, proveedor: 9115},
  {id: 'ENV-2026-0061-T1', envio: 'ENV-2026-0061', orden: 1, medio: 'CAMION', estado: 'EN_CURSO', origen: 'Mendoza', origenPais: 'Argentina', destino: 'Santiago', destinoPais: 'Chile', costo: 615.0, costoOperador: 369.0, costoProveedor: 246.0, operador: 9106, proveedor: 9101}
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
