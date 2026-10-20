# Documentación de Entidades y Comandos por Motor de Base de Datos

Este documento detalla las entidades implementadas en la solución de persistencia políglota, divididas por motor de base de datos junto con los comandos utilizados para su creación.

---

## 1. Motor Relacional (PostgreSQL)

Utilizado para la gestión comercial, administrativa y de usuarios garantizando integridad transaccional.

**Entidades creadas:** `Rol`, `Cliente`, `Usuario`, `Sesion`, `Cuenta_Corriente`, `Factura`, `Pago`.

### Comandos SQL

```sql
-- Gestión de Roles, Clientes y Usuarios
CREATE TABLE Rol (
    id_rol SERIAL PRIMARY KEY,
    descripcion VARCHAR(255) NOT NULL,
    nivel_permisos INT NOT NULL,
    estado VARCHAR(50) NOT NULL
);

CREATE TABLE Cliente (
    id_cliente SERIAL PRIMARY KEY,
    razon_social VARCHAR(255) NOT NULL,
    cuit VARCHAR(20) UNIQUE NOT NULL,
    email VARCHAR(255) UNIQUE NOT NULL,
    telefono VARCHAR(50),
    direccion TEXT,
    pais VARCHAR(100),
    estado VARCHAR(50) NOT NULL
);

CREATE TABLE Usuario (
    id_usuario SERIAL PRIMARY KEY,
    id_cliente INT REFERENCES Cliente(id_cliente) ON DELETE CASCADE,
    id_rol INT REFERENCES Rol(id_rol) ON DELETE RESTRICT,
    nombre VARCHAR(100) NOT NULL,
    apellido VARCHAR(100) NOT NULL,
    email VARCHAR(255) UNIQUE NOT NULL,
    contrasena_encriptada VARCHAR(255) NOT NULL,
    fecha_registro TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    estado VARCHAR(50) NOT NULL
);

CREATE TABLE Sesion (
    id_sesion SERIAL PRIMARY KEY,
    id_usuario INT REFERENCES Usuario(id_usuario) ON DELETE CASCADE,
    fecha_inicio TIMESTAMP NOT NULL,
    fecha_fin TIMESTAMP,
    estado VARCHAR(50) NOT NULL
);

-- Gestión Financiera
CREATE TABLE Cuenta_Corriente (
    id_cuenta SERIAL PRIMARY KEY,
    id_cliente INT UNIQUE REFERENCES Cliente(id_cliente) ON DELETE CASCADE,
    saldo DECIMAL(15, 2) NOT NULL,
    fecha_actualizacion TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE Factura (
    id_factura SERIAL,
    id_cliente INT REFERENCES Cliente(id_cliente) ON DELETE RESTRICT,
    fecha_emision DATE NOT NULL,
    importe_total DECIMAL(15, 2) NOT NULL CHECK (importe_total > 0),
    estado VARCHAR(50) NOT NULL CHECK (estado IN ('Pendiente', 'Pagado')),
    PRIMARY KEY (id_factura, fecha_emision)
) PARTITION BY RANGE (fecha_emision);

CREATE TABLE Pago (
    id_pago SERIAL,
    id_factura INT,
    fecha_emision_factura DATE,
    fecha_pago DATE NOT NULL,
    monto DECIMAL(15, 2) NOT NULL CHECK (monto > 0),
    medio_pago VARCHAR(100) NOT NULL,
    PRIMARY KEY (id_pago, fecha_pago),
    FOREIGN KEY (id_factura, fecha_emision_factura) REFERENCES Factura(id_factura, fecha_emision) ON DELETE RESTRICT
) PARTITION BY RANGE (fecha_pago);
```

---

## 2. Motor Documental (MongoDB)

Utilizado para datos de alto volumen, series temporales, eventos logísticos y mensajería.

**Colecciones creadas:** `LecturasIoT`, `Chats`, `EventosLogisticos`, `Reportes`, `PrediccionesRiesgo`.

### Comandos de MongoDB Shell

```javascript
use logistica_iot;

// Colección LecturasIoT con validación y sharding
db.createCollection("LecturasIoT", {
   validator: {
      $jsonSchema: {
         bsonType: "object",
         required: ["fecha_y_hora", "temperatura", "humedad", "posicion_gps", "sensor"],
         properties: {
            humedad: { bsonType: "number" },
            nivel_de_bateria: { bsonType: "number" },
            posicion_gps: {
               bsonType: "object",
               required: ["type", "coordinates"]
            }
         }
      }
   }
});
db.LecturasIoT.createIndex({ "sensor.id_sensor": 1, "fecha_y_hora": -1 });
db.LecturasIoT.createIndex({ "posicion_gps": "2dsphere" });

// Otras colecciones
db.createCollection("Chats");
db.createCollection("Reportes");

db.createCollection("EventosLogisticos");
db.EventosLogisticos.createIndex(
    { "fecha": 1 },
    { expireAfterSeconds: 2592000, partialFilterExpression: { tipo_registro: "Alerta" } }
);
db.EventosLogisticos.createIndex({ "id_envio": 1 });

db.createCollection("PrediccionesRiesgo");
db.PrediccionesRiesgo.createIndex({ "id_envio": 1 });
```

---

## 3. Motor de Grafos (Neo4j)

Utilizado para la trazabilidad, análisis de redes complejas y rutas.

**Nodos creados:** `Cliente`, `Envio`, `Contenedor`, `Vehiculo`, `Tramo`, `Ubicacion`.
**Relaciones creadas:** `SOLICITA`, `ASIGNADO_A`, `TRANSPORTADO_POR`, `TIENE_TRAMO`,
`SALE_DE`, `LLEGA_A`, `REALIZADO_POR`.

`Tramo` se modela como nodo porque tiene identidad (`id_tramo`), propiedades
temporales y medio de transporte. Sus extremos y el vehículo que lo realiza se
representan mediante relaciones, evitando duplicar origen y destino como texto
dentro del tramo.

### Comandos Cypher

```cypher
// Restricciones e Índices
CREATE CONSTRAINT vehiculo_unique_id IF NOT EXISTS FOR (v:Vehiculo) REQUIRE v.id_vehiculo IS UNIQUE;
CREATE CONSTRAINT contenedor_unique_codigo IF NOT EXISTS FOR (c:Contenedor) REQUIRE c.codigo_internacional IS UNIQUE;
CREATE CONSTRAINT tramo_unique_id IF NOT EXISTS FOR (t:Tramo) REQUIRE t.id_tramo IS UNIQUE;
CREATE INDEX envio_id_idx IF NOT EXISTS FOR (e:Envio) ON (e.id_envio);
CREATE INDEX contenedor_id_idx IF NOT EXISTS FOR (c:Contenedor) ON (c.id_contenedor);
CREATE INDEX ubicacion_nombre_pais_idx IF NOT EXISTS FOR (u:Ubicacion) ON (u.nombre, u.pais);

// Creación de Nodos (Ejemplo Dataset)
CREATE (cliente1:Cliente { id_cliente: 1, razon_social: "Logística Global SA", cuit: "30-12345678-9" })
CREATE (envio1:Envio { id_envio: "ENV-450", fecha_creacion: "2026-10-19", origen: "Buenos Aires", destino: "Santos", estado: "En tránsito", prioridad: "Alta" })
CREATE (contenedor1:Contenedor { id_contenedor: "C-200", codigo_internacional: "HLXU 123456-7", tipo: "Refrigerado", capacidad: "40ft", estado: "En tránsito" })
CREATE (vehiculo1:Vehiculo { id_vehiculo: "V-100", tipo: "Camión Articulado", identificacion: "AB 123 CD", empresa_operadora: "Transportes Sur", estado: "Activo" })
CREATE (tramo1:Tramo { id_tramo: "TR-001", medio_transporte: "Terrestre", fecha_salida: "2026-10-19T08:00:00", fecha_llegada_estimada: "2026-10-19T08:30:00" })
CREATE (ubicacion_origen:Ubicacion { nombre: "Puerto de Buenos Aires", pais: "Argentina" })
CREATE (ubicacion_destino:Ubicacion { nombre: "Puerto de Santos", pais: "Brasil" })

// Creación de Relaciones
CREATE (cliente1)-[:SOLICITA]->(envio1)
CREATE (envio1)-[:ASIGNADO_A]->(contenedor1)
CREATE (contenedor1)-[:TRANSPORTADO_POR]->(vehiculo1)
CREATE (envio1)-[:TIENE_TRAMO {orden: 1}]->(tramo1)
CREATE (tramo1)-[:SALE_DE]->(ubicacion_origen)
CREATE (tramo1)-[:LLEGA_A]->(ubicacion_destino)
CREATE (tramo1)-[:REALIZADO_POR]->(vehiculo1);
```