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
CREATE CONSTRAINT sensor_unique_id IF NOT EXISTS
FOR (s:Sensor) REQUIRE s.id_sensor IS UNIQUE;
CREATE CONSTRAINT tercero_unique_id IF NOT EXISTS
FOR (t:Tercero) REQUIRE t.id_tercero IS UNIQUE;
CREATE CONSTRAINT incidente_unique_id IF NOT EXISTS
FOR (i:Incidente) REQUIRE i.id_incidente IS UNIQUE;
CREATE INDEX ubicacion_nombre_pais_idx IF NOT EXISTS
FOR (u:Ubicacion) ON (u.nombre, u.pais);
CREATE INDEX envio_estado_idx IF NOT EXISTS
FOR (e:Envio) ON (e.estado);
CREATE INDEX tramo_medio_idx IF NOT EXISTS
FOR (t:Tramo) ON (t.medio_transporte);

// Limpieza del grafo de demostración que versiones anteriores de este script
// creaban (ENV-450, C-200, V-100, TR-001). No coincidía con el modelo actual
// (USA, REALIZADO_POR -> Tercero) y contaminaba las consultas analíticas.
MATCH (n)
WHERE (n:Envio AND n.id_envio = 'ENV-450')
   OR (n:Contenedor AND n.id_contenedor = 'C-200')
   OR (n:Vehiculo AND n.id_vehiculo = 'V-100')
   OR (n:Tramo AND n.id_tramo = 'TR-001')
DETACH DELETE n;

MATCH (u:Ubicacion)
WHERE u.nombre IN ['Puerto de Buenos Aires', 'Puerto de Santos'] AND NOT (u)--()
DELETE u;

// El cliente de demostración solo se elimina si quedó aislado; un cliente real
// con id 1 proyectado desde PostgreSQL conserva sus relaciones.
MATCH (c:Cliente {id_cliente: 1, razon_social: 'Logística Global SA'})
WHERE NOT (c)--()
DELETE c;

// Cada sentencia del script anterior se ejecutaba por separado, por lo que
// `MERGE (cliente)-[:SOLICITA]->(envio);` y similares creaban pares de nodos
// vacíos (sin etiqueta ni propiedades). Las proyecciones reales siempre tienen
// etiqueta, así que se eliminan esos nodos y sus relaciones (incluida ASIGNADO_A,
// que no forma parte del modelo: el envío USA contenedores).
MATCH ()-[r:ASIGNADO_A]->()
DELETE r;

MATCH (n)
WHERE size(labels(n)) = 0 AND size(keys(n)) = 0
DETACH DELETE n;
