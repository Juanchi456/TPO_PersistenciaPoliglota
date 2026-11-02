Read skill `mongodb-schema-design`


La implementación actual tiene las entidades principales, pero están distribuidas de forma incompleta. El problema no es solamente agregar consultas: falta definir **qué base es dueña de cada dato**, qué información debe mantenerse histórica y cómo se relacionan los datos entre motores.

La documentación actual puede consultarse en `implementaci_n_pol_glota.md`, las condiciones en `condiciones_necesarias_para_promocionar.md` y la estructura Java en `src/main/java/com/uade/tpo`.

## 1. Problemas principales del modelado actual

### PostgreSQL

Actualmente contiene:

- Clientes.
- Usuarios y roles.
- Sesiones.
- Cuentas corrientes.
- Facturas.
- Pagos.

Pero faltan entidades necesarias para:

- Proveedores.
- Operadores logísticos.
- Envíos como entidad transaccional.
- Contenedores.
- Sensores asociados a contenedores.
- Tramos.
- Costos de transporte.
- Reglas de monitoreo.
- Historial de estados.
- Facturación de proveedores y operadores.

Además, `Cuenta_Corriente` solamente puede asociarse a un cliente mediante `id_cliente`. No permite representar cuentas corrientes de proveedores u operadores.

### MongoDB

Se creó la colección de lecturas, pero existen inconsistencias:

- Las clases `Alerta`, `Incidente`, `Reporte`, `Mensaje` y `GrupoDeTrabajo` existen, pero no todas tienen una colección correctamente inicializada.
- La colección `LecturasIoT` contiene `sensor`, pero no exige explícitamente `id_sensor`, `id_contenedor` ni `id_envio`.
- No existe un modelo histórico del estado de un sensor.
- No existe una relación clara entre una alerta, un incidente, un sensor, un contenedor y un envío.
- No hay índices suficientes para consultas por envío, contenedor, sensor, estado o rango temporal.
- Las lecturas se modelan como una colección normal, aunque representan una serie temporal de alta frecuencia.

### Neo4j

El grafo actual permite recorrer:

```text
Cliente -> Envío -> Contenedor -> Vehículo
                     |
                     -> Tramo -> Ubicación
```

Pero no permite responder completamente:

- Qué operador logístico realiza el envío.
- Qué proveedor participa.
- Qué transportista ejecuta cada tramo.
- Cuánto cuesta cada tramo.
- Cuándo comenzó y terminó realmente cada tramo.
- Qué país corresponde al origen, destino o escala.
- Qué sensores tiene cada contenedor.
- Cómo se relacionan los incidentes con las rutas.
- Cómo calcular rankings por ruta y cantidad de incidentes.

Además, el nodo `Envio` solamente posee fecha de creación, origen, destino, estado y prioridad. No tiene fechas planificadas y reales de despacho y entrega, peso, volumen, costo, país ni cliente de forma suficiente para los reportes analíticos.

---

# 2. Modelo recomendado por motor

## PostgreSQL: sistema transaccional principal

PostgreSQL debería ser la fuente de verdad para los datos administrativos y operativos relativamente estables.

### Entidades recomendadas

```text
Tercero
  - cliente
  - proveedor
  - operador logístico

Usuario
Rol
Sesion

Envio
Contenedor
Sensor
EnvioContenedor
ContenedorSensor

Tramo
Vehiculo
TramoVehiculo

ReglaMonitoreo
CuentaCorriente
MovimientoCuentaCorriente
Factura
FacturaDetalle
Pago
CierreMensual
```

### Unificación de clientes, proveedores y operadores

Una solución más flexible es crear una tabla general `tercero`:

```sql
tercero (
    id_tercero,
    tipo_persona,
    razon_social,
    cuit,
    email,
    telefono,
    direccion,
    pais,
    estado
)
```

Y una tabla de roles comerciales:

```sql
tercero_rol (
    id_tercero,
    rol -- CLIENTE, PROVEEDOR, OPERADOR_LOGISTICO
)
```

De esta forma, un mismo tercero puede actuar como cliente y proveedor sin duplicar información.

La cuenta corriente debería referenciar a `id_tercero`, no exclusivamente a `id_cliente`:

```sql
cuenta_corriente (
    id_cuenta,
    id_tercero,
    tipo_cuenta, -- CLIENTE, PROVEEDOR, OPERADOR
    moneda,
    saldo_actual,
    fecha_actualizacion
)
```

También conviene reemplazar el saldo como único dato por movimientos:

```sql
movimiento_cuenta (
    id_movimiento,
    id_cuenta,
    fecha,
    tipo, -- DEBITO, CREDITO
    concepto,
    importe,
    id_factura,
    saldo_resultante
)
```

Esto permite reconstruir saldos, generar cierres mensuales y auditar pagos.

---

## 3. Entidad `envio`

Es necesario incorporarla formalmente a PostgreSQL o, al menos, definirla como entidad transaccional principal.

```text
Envio
- id_envio
- id_cliente
- codigo_seguimiento
- fecha_creacion
- fecha_despacho_planificada
- fecha_despacho_real
- fecha_entrega_planificada
- fecha_entrega_real
- origen
- origen_pais
- destino
- destino_pais
- estado
- prioridad
- peso
- volumen
- costo_total
- fecha_ultima_actualizacion
```

Los estados deben estar normalizados, por ejemplo:

```text
PENDIENTE
PREPARANDO
EN_TRANSITO
DEMORADO
ENTREGADO
CANCELADO
```

No se debería depender exclusivamente del texto `"En tránsito"` o `"Demorado"` para generar reportes.

### Relación con contenedores

Como un envío puede tener uno o varios contenedores, conviene utilizar una tabla intermedia:

```text
envio_contenedor
- id_envio
- id_contenedor
- fecha_asignacion
- fecha_desasignacion
```

Esto permite responder:

- Qué contenedores pertenecen a un envío.
- Qué envíos transportó un contenedor.
- Historial de reutilización de contenedores.
- Reconstrucción del recorrido de un contenedor.

---

## 4. Sensores y estados

El sensor no debería existir únicamente embebido dentro de una lectura. La entidad `SensorIoT` debe tener identidad propia:

```text
sensor
- id_sensor
- numero_serie
- tipo
- fabricante
- modelo
- fecha_instalacion
- fecha_ultima_lectura
- estado_actual
- bateria_actual
```

La relación con el contenedor debe conservar historial:

```text
contenedor_sensor
- id_contenedor
- id_sensor
- fecha_desde
- fecha_hasta
- motivo_desvinculacion
```

Para responder consultas como “sensores inactivos” o “alertas de estado”, es necesario guardar cambios de estado:

```text
sensor_estado_historial
- id_sensor
- estado
- fecha_desde
- fecha_hasta
- motivo
```

De lo contrario solamente se conoce el estado actual, pero no cuándo ni por qué cambió.

---

# 5. MongoDB: telemetría, eventos y documentos de consulta

MongoDB debería manejar información de alta frecuencia y documentos que no necesitan transacciones relacionales complejas.

## Colección de lecturas

Conviene utilizar una colección temporal o, como mínimo, reforzar el documento:

```json
{
  "_id": "...",
  "fecha_hora": ISODate("2026-10-23T15:00:00Z"),
  "id_sensor": "S-001",
  "id_contenedor": "C-200",
  "id_envio": "ENV-450",
  "temperatura": 4.8,
  "humedad": 72.4,
  "vibracion": 0.2,
  "nivel_bateria": 85.0,
  "posicion": {
    "type": "Point",
    "coordinates": [-58.3816, -34.6037]
  },
  "calidad": "VALIDA"
}
```

Es importante que los identificadores estén directamente en el documento. No conviene depender de un objeto `sensor` completo embebido en cada lectura porque:

- Duplica información.
- Puede quedar desactualizado.
- Aumenta el tamaño de la colección.
- Complica las consultas.

### Índices mínimos

```javascript
db.LecturasIoT.createIndex({
  id_sensor: 1,
  fecha_hora: -1
});

db.LecturasIoT.createIndex({
  id_contenedor: 1,
  fecha_hora: -1
});

db.LecturasIoT.createIndex({
  id_envio: 1,
  fecha_hora: -1
});

db.LecturasIoT.createIndex({
  posicion: "2dsphere"
});
```

Si la versión de MongoDB lo permite, sería conveniente usar una colección time series con:

```text
timeField: fecha_hora
metaField: metadata
```

donde `metadata` contenga `id_sensor`, `id_contenedor` e `id_envio`.

---

## Colección de incidentes

Los incidentes deberían almacenarse en una colección propia o separarse claramente de los eventos generales:

```json
{
  "_id": "INC-001",
  "id_envio": "ENV-450",
  "id_contenedor": "C-200",
  "id_sensor": "S-001",
  "tipo": "CADENA_DE_FRIO",
  "severidad": "ALTA",
  "estado": "ABIERTO",
  "fecha_inicio": ISODate("2026-10-23T12:00:00Z"),
  "fecha_resolucion": null,
  "pais": "Brasil",
  "ubicacion": {
    "type": "Point",
    "coordinates": [-46.6333, -23.5505]
  },
  "descripcion": "Temperatura superior al umbral"
}
```

Índices:

```javascript
db.Incidentes.createIndex({ id_envio: 1, estado: 1 });
db.Incidentes.createIndex({ pais: 1, estado: 1 });
db.Incidentes.createIndex({ fecha_inicio: -1 });
db.Incidentes.createIndex({ tipo: 1, severidad: 1 });
```

Esto permite obtener:

- Incidentes abiertos.
- Promedio de incidentes por país.
- Incidentes por cliente, luego de resolver el envío.
- Ranking de rutas con más incidentes.
- Historial de incidentes de un contenedor.

---

## Colección de alertas

Las alertas deberían referenciar explícitamente todos los objetos involucrados:

```json
{
  "_id": "ALT-001",
  "id_envio": "ENV-450",
  "id_contenedor": "C-200",
  "id_sensor": "S-001",
  "id_incidente": "INC-001",
  "tipo": "TEMPERATURA_EXCEDIDA",
  "fecha": ISODate("2026-10-23T12:00:00Z"),
  "estado": "ACTIVA",
  "valor_observado": 9.4,
  "umbral": 8.0,
  "regla_version": 3
}
```

Índices:

```javascript
db.Alertas.createIndex({ id_envio: 1, estado: 1 });
db.Alertas.createIndex({ id_sensor: 1, estado: 1 });
db.Alertas.createIndex({ fecha: -1 });
```

La alerta no debería reemplazar al incidente. Una alerta es una notificación automática; un incidente es un problema operativo que puede tener tratamiento y resolución.

---

## Reglas de monitoreo

La clase `ReglaMonitoreo` debe indicar:

```text
- id_regla
- tipo_sensor
- variable
- operador
- valor_umbral
- unidad
- severidad
- estado
- fecha_vigencia_desde
- fecha_vigencia_hasta
```

Ejemplo:

```json
{
  "variable": "temperatura",
  "operador": ">",
  "umbral": 8.0,
  "unidad": "C",
  "severidad": "ALTA"
}
```

Sin estos datos, no es posible justificar cómo se detectan anomalías de temperatura.

---

# 6. Neo4j: relaciones y recorridos

Neo4j debe representar relaciones y caminos, no reemplazar a PostgreSQL ni almacenar todas las lecturas IoT.

## Nodos que faltan

Además de los actuales, deberían existir:

```text
Cliente
Proveedor
OperadorLogistico
Envio
Contenedor
Sensor
Vehiculo
Tramo
Ubicacion
Incidente
```

## Relaciones recomendadas

```text
(Cliente)-[:SOLICITA]->(Envio)
(Envio)-[:USA]->(Contenedor)
(Contenedor)-[:TIENE_SENSOR]->(Sensor)
(Envio)-[:TIENE_TRAMO]->(Tramo)
(Tramo)-[:SALE_DE]->(Ubicacion)
(Tramo)-[:LLEGA_A]->(Ubicacion)
(Tramo)-[:REALIZADO_POR]->(OperadorLogistico)
(Tramo)-[:UTILIZA]->(Vehiculo)
(Envio)-[:TIENE_INCIDENTE]->(Incidente)
(Proveedor)-[:PARTICIPA_EN]->(Envio)
```

Las relaciones entre `Envio` y `Tramo` deben conservar propiedades:

```text
[:TIENE_TRAMO {
    orden: 1,
    fecha_salida_real: ...,
    fecha_llegada_real: ...,
    costo: 1500,
    estado: "COMPLETADO"
}]
```

### Propiedades necesarias en `Envio`

```text
id_envio
fecha_creacion
fecha_despacho_planificada
fecha_despacho_real
fecha_entrega_planificada
fecha_entrega_real
estado
prioridad
peso
volumen
```

### Propiedades necesarias en `Ubicacion`

```text
id_ubicacion
nombre
ciudad
provincia
pais
latitud
longitud
```

El modelo actual usa principalmente textos como `origen` y `destino`. Para agrupar por país o calcular rutas, es necesario utilizar nodos o propiedades estructuradas de ubicación.

---

# 7. Cómo responder cada consulta requerida

| Consulta | Datos que deben existir |
|---|---|
| Envíos por país | `Envio.origen_pais`, `Envio.destino_pais` o ubicaciones normalizadas |
| Envíos por estado | Estado controlado de `Envio` |
| Envíos por cliente | Relación `Cliente -> Envio` y `id_cliente` |
| Envíos demorados | Fecha estimada, fecha real o estado `DEMORADO` |
| Incidentes abiertos | Colección `Incidentes` con `estado` e `id_envio` |
| Ranking de rutas con incidentes | Ruta identificable por origen/destino o conjunto ordenado de tramos |
| Ranking de clientes por volumen | Cliente + peso/volumen/cantidad de envíos |
| Predicción de atrasos | Fechas planificadas, fechas reales, eventos y predicciones históricas |
| Red de relaciones | Clientes, proveedores, operadores, vehículos, envíos y tramos en Neo4j |
| Historial de sensores | Lecturas por sensor/contenedor con timestamp |
| Reconstrucción del recorrido | Lecturas GPS o eventos ordenados temporalmente |
| Estado de sensores | Estado actual + historial de cambios |
| Anomalías de temperatura | Lecturas + reglas + umbrales + alertas |
| Tiempo máximo/mínimo por cliente | Fecha de creación y entrega real |
| Tiempo promedio de entrega | Fecha de despacho/entrega por envío |
| Promedio de incidentes por país | Incidente asociado a ubicación o país |
| Promedio de incidentes por estado | Incidente + estado del envío |
| Costos por tipo de transporte | Costo por tramo y `medio_transporte` |
| Facturación automática | Envío, cliente, tarifa, factura y período |
| Cuentas corrientes | Tercero, movimientos, facturas, pagos y cierres |
| Mensajería | Mensaje, remitente, destinatario/grupo, envío relacionado y fecha |

Actualmente varias de esas columnas o relaciones no existen, por lo que no podrían calcularse de forma confiable.

---

# 8. Sincronización entre bases

Se debería definir una única fuente de verdad para cada tipo de dato:

| Información | Fuente principal | Proyecciones |
|---|---|---|
| Clientes y usuarios | PostgreSQL | Neo4j |
| Envíos y contenedores | PostgreSQL | Neo4j |
| Relaciones de rutas | Neo4j | Reportes |
| Lecturas IoT | MongoDB | Alertas y reportes |
| Incidentes y alertas | MongoDB | Neo4j opcionalmente |
| Facturas y pagos | PostgreSQL | Reportes |
| Predicciones | MongoDB | Reportes |
| Mensajes | MongoDB | Ninguna |

El flujo recomendado sería:

```text
Alta o modificación transaccional
        |
        v
PostgreSQL
        |
        v
Actualización de proyección en Neo4j
```

Para telemetría:

```text
Sensor
  |
  v
MongoDB LecturasIoT
  |
  +--> evaluación de reglas
  |
  +--> Alerta
  |
  +--> Incidente
```

No conviene escribir manualmente los mismos datos completos en los tres motores. Neo4j y algunas estructuras de MongoDB deben considerarse proyecciones o vistas materializadas.

También es recomendable agregar:

```text
version
fecha_actualizacion
origen_evento
```

a los documentos y nodos proyectados. Esto permite detectar modificaciones fuera de orden y reprocesar eventos.

---

# 9. Aplicación de terminal

La aplicación no necesita una API REST. Debe organizarse por comandos de consola, por ejemplo:

```text
1. Gestión de clientes
2. Gestión de usuarios y roles
3. Gestión de proveedores
4. Gestión de operadores logísticos
5. Gestión de envíos
6. Gestión de contenedores y sensores
7. Registrar lectura IoT
8. Consultar historial de lecturas
9. Consultar seguimiento de envío
10. Consultar incidentes y alertas
11. Gestión de facturas y pagos
12. Consultar cuentas corrientes
13. Generar reportes
14. Ejecutar procesos periódicos
0. Salir
```

La implementación actual solo tiene conectividad y un menú básico; las opciones de consultas y procesos aparecen explícitamente como pendientes en `MenuPrincipal.java`.

Cada opción debería tener:

- Validación de entradas.
- Repositorio específico por motor.
- Servicio de aplicación.
- Manejo explícito de errores.
- Paginación para lecturas y mensajes.
- Salida tabular para terminal.
- Exportación opcional a CSV o JSON.
- Logs de operaciones y errores.
- Transacciones en PostgreSQL.
- Reintentos controlados para operaciones de sincronización.

## Conclusión

Los cambios mínimos necesarios son:

1. Incorporar `Envio`, `Contenedor`, `Sensor`, `Tramo`, `Proveedor` y `OperadorLogistico` al modelo persistente.
2. Convertir clientes, proveedores y operadores en terceros con roles comerciales.
3. Agregar fechas planificadas y reales, países, costos, pesos y volúmenes.
4. Separar lecturas, eventos, incidentes y alertas en MongoDB.
5. Mantener historial de estados de sensores y envíos.
6. Completar el grafo con operadores, proveedores, sensores, incidentes y costos.
7. Agregar índices para todas las consultas solicitadas.
8. Definir fuentes de verdad y sincronización entre motores.
9. Implementar en la terminal comandos para ABM, monitoreo, reportes, finanzas y procesos periódicos.

Con el modelo actual se puede demostrar conectividad y algunas estructuras aisladas, pero no se pueden responder de forma completa y consistente todas las condiciones necesarias para promocionar.