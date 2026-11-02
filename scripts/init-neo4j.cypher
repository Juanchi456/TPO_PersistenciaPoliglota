CREATE CONSTRAINT cliente_unique_id IF NOT EXISTS
FOR (c:Cliente) REQUIRE c.id_cliente IS UNIQUE;
CREATE CONSTRAINT envio_unique_id IF NOT EXISTS
FOR (e:Envio) REQUIRE e.id_envio IS UNIQUE;
CREATE CONSTRAINT vehiculo_unique_id IF NOT EXISTS
FOR (v:Vehiculo) REQUIRE v.id_vehiculo IS UNIQUE;
CREATE CONSTRAINT contenedor_unique_id IF NOT EXISTS
FOR (c:Contenedor) REQUIRE c.id_contenedor IS UNIQUE;
CREATE CONSTRAINT contenedor_unique_codigo IF NOT EXISTS
FOR (c:Contenedor) REQUIRE c.codigo_internacional IS UNIQUE;
CREATE CONSTRAINT tramo_unique_id IF NOT EXISTS
FOR (t:Tramo) REQUIRE t.id_tramo IS UNIQUE;
CREATE INDEX ubicacion_nombre_pais_idx IF NOT EXISTS
FOR (u:Ubicacion) ON (u.nombre, u.pais);

MERGE (cliente:Cliente {id_cliente: 1})
SET cliente.razon_social = 'Logística Global SA',
    cliente.cuit = '30-12345678-9';
MERGE (envio:Envio {id_envio: 'ENV-450'})
SET envio.fecha_creacion = date('2026-10-19'),
    envio.estado = 'En tránsito',
    envio.prioridad = 'Alta';
MERGE (contenedor:Contenedor {id_contenedor: 'C-200'})
SET contenedor.codigo_internacional = 'HLXU 123456-7',
    contenedor.tipo = 'Refrigerado',
    contenedor.capacidad = '40ft',
    contenedor.estado = 'En tránsito';
MERGE (vehiculo:Vehiculo {id_vehiculo: 'V-100'})
SET vehiculo.tipo = 'Camión Articulado',
    vehiculo.identificacion = 'AB 123 CD',
    vehiculo.empresa_operadora = 'Transportes Sur',
    vehiculo.estado = 'Activo';
MERGE (tramo:Tramo {id_tramo: 'TR-001'})
SET tramo.medio_transporte = 'Terrestre',
    tramo.fecha_salida = datetime('2026-10-19T08:00:00'),
    tramo.fecha_llegada_estimada = datetime('2026-10-19T08:30:00');
MERGE (origen:Ubicacion {nombre: 'Puerto de Buenos Aires', pais: 'Argentina'});
MERGE (destino:Ubicacion {nombre: 'Puerto de Santos', pais: 'Brasil'});

MERGE (cliente)-[:SOLICITA]->(envio);
MERGE (envio)-[:ASIGNADO_A]->(contenedor);
MERGE (contenedor)-[:TRANSPORTADO_POR]->(vehiculo);
MERGE (envio)-[:TIENE_TRAMO {orden: 1}]->(tramo);
MERGE (tramo)-[:SALE_DE]->(origen);
MERGE (tramo)-[:LLEGA_A]->(destino);
MERGE (tramo)-[:REALIZADO_POR]->(vehiculo);

CREATE CONSTRAINT sensor_unique_id IF NOT EXISTS
FOR (s:Sensor) REQUIRE s.id_sensor IS UNIQUE;
CREATE CONSTRAINT tercero_unique_id IF NOT EXISTS
FOR (t:Tercero) REQUIRE t.id_tercero IS UNIQUE;
CREATE CONSTRAINT incidente_unique_id IF NOT EXISTS
FOR (i:Incidente) REQUIRE i.id_incidente IS UNIQUE;
CREATE INDEX envio_estado_idx IF NOT EXISTS
FOR (e:Envio) ON (e.estado);
CREATE INDEX tramo_medio_idx IF NOT EXISTS
FOR (t:Tramo) ON (t.medio_transporte);
