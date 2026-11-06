// =============================================================================
// Neo4j: creación de la base de grafos.
// El grafo es una proyección de PostgreSQL: la aplicación crea los nodos y
// relaciones después de confirmar cada operación en la base relacional.
//
// Nodos:      Cliente, Tercero (proveedor u operador), Envio, Tramo,
//             Contenedor, Sensor.
// Relaciones: (Cliente)-[:SOLICITA]->(Envio)
//             (Envio)-[:TIENE_TRAMO {orden}]->(Tramo)
//             (Tramo)-[:REALIZADO_POR]->(Tercero)   operador logístico
//             (Tramo)-[:PROVISTO_POR]->(Tercero)    proveedor
//             (Envio)-[:USA]->(Contenedor)
//             (Contenedor)-[:TIENE_SENSOR {fecha_desde}]->(Sensor)
// Idempotente: puede ejecutarse sobre una base vacía o ya creada.
// =============================================================================

// Unicidad de los identificadores (cada restricción crea además su índice).
CREATE CONSTRAINT cliente_unique_id IF NOT EXISTS
FOR (c:Cliente) REQUIRE c.id_cliente IS UNIQUE;
CREATE CONSTRAINT tercero_unique_id IF NOT EXISTS
FOR (t:Tercero) REQUIRE t.id_tercero IS UNIQUE;
CREATE CONSTRAINT envio_unique_id IF NOT EXISTS
FOR (e:Envio) REQUIRE e.id_envio IS UNIQUE;
CREATE CONSTRAINT tramo_unique_id IF NOT EXISTS
FOR (t:Tramo) REQUIRE t.id_tramo IS UNIQUE;
CREATE CONSTRAINT contenedor_unique_id IF NOT EXISTS
FOR (c:Contenedor) REQUIRE c.id_contenedor IS UNIQUE;
CREATE CONSTRAINT contenedor_unique_codigo IF NOT EXISTS
FOR (c:Contenedor) REQUIRE c.codigo_internacional IS UNIQUE;
CREATE CONSTRAINT sensor_unique_id IF NOT EXISTS
FOR (s:Sensor) REQUIRE s.id_sensor IS UNIQUE;

// Filtro de envíos por estado en la red de relaciones.
CREATE INDEX envio_estado_idx IF NOT EXISTS
FOR (e:Envio) ON (e.estado);
