# Análisis del modelo de datos sin uso

Fecha: 2026-11-05. El proyecto se toma como completo; el objetivo es reducir
tamaño sin perder ningún requisito de `condiciones_necesarias_para_promocionar.md`.

Método: se cruzaron los esquemas (`init-postgres.sql`, `init-mongodb.js`,
`init-neo4j.cypher`), las bases en ejecución y el código de `src/main/java`
(SQL, filtros de MongoDB y Cypher). Para las clases Java se calculó la
alcanzabilidad desde `Main`, sin contar comentarios, textos ni `import`, y
descartando las referencias que solo vienen de otras clases muertas.

Categorías:

- **A. Sin uso:** nada lo lee ni lo escribe. Se puede borrar sin cambiar el
  comportamiento.
- **B. Solo escritura:** la aplicación lo guarda, pero ninguna consulta lo lee.
  Borrarlo es una decisión de diseño.
- **C. Redundante:** el mismo dato se guarda dos veces.

---

## 1. PostgreSQL

### A. Tablas sin uso

| Tabla | Filas | Motivo |
|---|---|---|
| `ubicacion` | 0 | Ningún SQL la usa. Origen y destino son texto en `envio`. |
| `vehiculo` | 0 | Ningún SQL la usa. |
| `tramo_vehiculo` | 0 | Ningún SQL la usa. |
| `sensor_estado_historial` | 0 | Ningún SQL la usa. El estado vive solo en `sensor.estado_actual`. |
| `solicitud_reporte` | 1 (`SOL-7C3DE733`) | Quedó sin uso al retirar los reportes facturables. Hay que borrar con ella sus columnas agregadas, las restricciones `solicitud_reporte_*` y el índice `idx_solicitud_reporte_cliente`. |
| `rol` | 2 | Ningún SQL la consulta: el catálogo lo da el enum `RolUsuario`. Solo sirve como destino de la FK `usuario.id_rol`. Opción: reemplazar la FK por `CHECK (id_rol IN (1, 2))` y borrar la tabla. |

Al borrar `solicitud_reporte` queda la factura 168 (200,00 debitados al
cliente 9002). Hay que decidir si se borra junto con su movimiento de cuenta.

### A. Columnas sin uso o con valor fijo

| Columna | Situación |
|---|---|
| `factura.estado` | Siempre vale `'Pendiente'`: no existe un flujo de cobro que la cambie. Tiene un CHECK propio. |
| `usuario.id_cliente` | Nunca tiene valor (0 filas): la aplicación no tiene usuarios de cliente. El ABM lo pide igual. |
| `factura_2027`, `pago_2027` | Su comentario dice "reportes facturables", pero siguen siendo necesarias para fechas de 2027. **Hay que mantenerlas** y corregir el comentario. |

### B. Solo escritura

| Elemento | Situación |
|---|---|
| `cierre_mensual_proveedor` | Se hace un upsert, pero nadie la lee: el menú muestra el resultado calculado en memoria. Si se quiere conservar, falta una opción "ver cierres guardados". Si no, se puede borrar y el cierre queda como cálculo. |
| `pago` | Solo `INSERT`. Lo que se consulta es el crédito en `movimiento_cuenta`. Cumple el requisito "Registro de pagos", así que conviene mantenerla. |
| `factura_detalle` | Solo `INSERT` (y un `NOT EXISTS` para idempotencia). Tiene una sola línea por factura y repite `factura.importe_total`. |
| `pago.id_factura`, `pago.fecha_emision_factura` | Los pagos son a terceros y nunca llevan factura (las facturas son solo de clientes). Siempre quedan nulos. |
| `factura.periodo` | Se deriva de `fecha_emision`. Los reportes usan la fecha. |

### C. Redundancias

| Redundancia | Detalle |
|---|---|
| `cliente` ↔ `tercero` + `tercero_rol` | Cada cliente se guarda dos veces (`JdbcClienteRepository` escribe en las dos tablas). `init-postgres.sql` incluso trae un `UPDATE` que repara los desfasajes. Unificar en `tercero` es el recorte más grande del modelo relacional, pero toca ABM, finanzas, analítica, seeds y FKs (`envio.id_cliente`, `usuario.id_cliente`). |
| `cuenta_corriente.id_cliente` ↔ `id_tercero` | Todas las consultas usan `COALESCE(id_tercero, id_cliente)`. `id_cliente` es heredada; habría que migrar las 17 filas y borrarla. |
| `factura.id_cliente` ↔ `factura.id_tercero` | Se escribe el mismo valor en las dos. Las facturas solo se emiten a clientes. |

### Scripts redundantes

`migrate-postgres.ps1` aplica `init-postgres.sql` completo, que ya contiene
todo lo que hacen estas migraciones:

- `migrate-analitica.sql` + `.ps1`
- `migrate-finanzas-cierre-proveedores.sql` + `.ps1` (salvo los `DROP` de las
  tablas `cierre_mensual*` viejas, que ya se aplicaron)
- `migrate-monitoreo-sensores.sql` + `.ps1`
- `migrate-reglas-prueba.sql` + `.ps1`

Además, `init-postgres.sql` acumula reparaciones de un solo uso que pueden
salir en un esquema limpio:

- el `UPDATE` de prioridades;
- el cierre de `envio_contenedor`;
- la reparación de `tercero`;
- la conversión `FALLA`/`BATERIA_BAJA` de sensores.

---

## 2. MongoDB

### A. Colecciones sin uso

| Colección | Documentos | Motivo |
|---|---|---|
| `Chats` | 0 | La mensajería usa `Mensajes`. |
| `EventosLogisticos` | 0 | Ningún código la usa. Tiene 2 índices, uno de ellos TTL. |
| `Reportes` | 1 | Quedó sin uso al retirar los reportes facturables (documento de `SOL-7C3DE733`). |

### A. Índices declarados sobre campos que no existen

| Índice | Problema |
|---|---|
| `Mensajes {id_remitente, id_destinatario, fecha}` | Esos campos no existen. El modelo usa `tipo_parte` e `id_parte`. |
| `Mensajes {id_envio, fecha}` | Los mensajes no tienen `id_envio`. |
| `Incidentes {pais, estado}` | Los incidentes no tienen `pais` (falla G6). |
| `LecturasIoT {sensor.id_sensor, fecha_y_hora}` | Ninguna consulta filtra por `sensor.id_sensor`. |

**Falla detectada:** en la base actual **no existen** la mayoría de los
índices de `init-mongodb.js`:

- `Alertas` e `Incidentes` solo tienen `_id`;
- `LecturasIoT` no tiene `id_contenedor`, `id_envio` ni `id_sensor`.

El script corre una sola vez, cuando se crea el volumen
(`docker-entrypoint-initdb.d`), y los índices se agregaron después. Faltan
también los índices únicos `Alertas.id_alerta` e
`Incidentes.id_alerta_origen`, que respaldarían la regla de no duplicar
alertas. Hoy eso depende solo de un `find` previo en `MonitoreoService`. Hace
falta un script de migración para MongoDB, o reaplicar `init-mongodb.js` a
mano.

### C. Campos redundantes

| Campo | Detalle |
|---|---|
| `LecturasIoT.sensor` (`id_sensor`, `tipo`, `estado`) | Repite `id_sensor` y `tipo_sensor` en la raíz. Ningún código lee el subdocumento, pero el validador de `init-mongodb.js` lo exige: habría que cambiar el validador, `SimuladorIoTService` y `seed-analitica-mongodb.js`. |
| `LecturasIoT.calidad` | Solo se muestra al listar lecturas. Ninguna regla ni reporte lo usa. |

---

## 3. Neo4j

Neo4j **solo se lee** desde `Neo4jRedRelacionesRepositoryImpl` (opción `[6] > [4]`),
con este único camino:

```text
(Cliente)-[:SOLICITA]->(Envio)-[:TIENE_TRAMO]->(Tramo)-[:REALIZADO_POR|PROVISTO_POR]->(Tercero)
```

y solo con estas propiedades: `Cliente.id_cliente`, `razon_social`, `estado`;
`Envio.id_envio`, `estado`; `Tercero.id_tercero`, `razon_social`.

### A. Restricciones e índices de etiquetas que no existen

No hay nodos `Vehiculo`, `Incidente` ni `Ubicacion`, y ningún código los
crea. Sobran:

- `vehiculo_unique_id`;
- `incidente_unique_id`;
- `ubicacion_nombre_pais_idx`;
- `tramo_medio_idx` (ninguna consulta filtra por `medio_transporte`).

El bloque de limpieza del grafo de demostración viejo en `init-neo4j.cypher`
(`ENV-450`, `ASIGNADO_A`, nodos vacíos) es de un solo uso.

### B. Proyecciones que nadie lee

| Elemento | Detalle |
|---|---|
| Nodos `Contenedor` (12) y `Sensor` (18), relaciones `USA` y `TIENE_SENSOR` | Se escriben desde `Neo4jContainerProjectionRepository(Impl)` y `Neo4jShipmentProjectionRepositoryImpl`, pero ninguna consulta los lee. Las consultas de monitoreo salen de PostgreSQL. **Ojo:** `condiciones_necesarias_para_promocionar.md` (sección 2, "Estado de implementación") pide que la proyección incluya "los nodos maestros y las relaciones operativas del envío". Borrarlos implica cambiar esa definición. |
| Propiedades sin lectura | `Cliente`: `cuit`, `email`, `telefono`, `direccion`, `pais`. `Envio`: `fecha_creacion`, `prioridad`, `peso`, `volumen`, `costo_total`, `origen*`, `destino*`, `codigo_seguimiento`. `Tramo`: todas (`costo`, `estado`, `medio_transporte`, `orden`). `Tercero`: `tipo_persona`, `cuit`, `pais`, `rol`. |
| `Envio.id_cliente`, `Tramo.id_envio` | Repiten lo que ya expresan `SOLICITA` y `TIENE_TRAMO`. |

### Restos en el grafo

- 21 de los 25 nodos `Cliente` no tienen relaciones. Algunos son clientes sin
  envíos y otros, restos de pruebas.
- 5 nodos `Tramo` huérfanos (pendiente ya conocido).

---

## 4. Clases Java sin uso (32 clases, unas 2.170 líneas)

Ninguna es alcanzable desde `Main` y ninguna prueba las usa.

| Paquete | Clases |
|---|---|
| `model/documental` (10, el paquete completo) | `Alerta`, `EventoLogistico`, `GrupoDeTrabajo`, `Incidente`, `LecturaSensor`, `Mensaje`, `PosicionGps`, `PrediccionRiesgo`, `Reporte`, `SensorIoT` |
| `model/grafo` (9, el paquete completo) | `NodoCliente`, `NodoContenedor`, `NodoEnvio`, `NodoIncidente`, `NodoSensor`, `NodoTercero`, `NodoTramo`, `NodoUbicacion`, `NodoVehiculo` |
| `model/dto` | `EnvioIntegralDTO`, `ReporteRutaIncidentesDTO` |
| `model/relacional` (11) | `CierreMensual`, `Factura`, `FacturaDetalle`, `MovimientoCuentaCorriente`, `Rol`, `SensorEstadoHistorial`, `Sesion`, `SolicitudReporte`, `TerceroRol`, `TramoVehiculo`, `Vehiculo` |

Notas:

- MongoDB y Neo4j se manejan con `Document` y mapas, así que sus paquetes de
  modelo nunca se usaron.
- `Factura` solo aparece en un `import` sin uso de `JdbcFinanzasRepository`.
- `Sesion` quedó reemplazada por `SesionDetalle`.
- Métodos sin llamadas: en `CuentaCorriente`, los setters y
  `getFechaActualizacion`; en `Pago`, `getIdPago`, `setIdPago`, `setIdFactura`
  y `setFechaEmisionFactura`.

---

## 5. Otros archivos

| Archivo | Situación |
|---|---|
| `requirements.txt` | Dependencias de Python. El proyecto no tiene archivos `.py`. |
| `documentacion/correciones.md`, `implementaci_n_pol_glota.md`, `entidades_originales_tp.md` | Diagnósticos y diseños previos, ya superados por el modelo actual. Sirven como historia, pero `correciones.md` describe un modelo (Vehiculo, Ubicacion, Incidente en grafo) que no se implementó. |
| `documentacion/TPO Ingeniería de Datos II.pdf` + `TPO_Ingenieria_de_Datos_II.md` | El mismo enunciado en dos formatos. |

---

## Orden sugerido de recorte

1. **Sin riesgo, solo borrar** (**aplicado el 2026-11-05**: esquemas, bases
   locales y código; 82 pruebas en verde):
   - las 32 clases Java;
   - las tablas `ubicacion`, `vehiculo`, `tramo_vehiculo`,
     `sensor_estado_historial` y `solicitud_reporte`, con sus restricciones e
     índices;
   - las colecciones `Chats`, `EventosLogisticos` y `Reportes`;
   - los índices de MongoDB sobre campos inexistentes;
   - las restricciones de Neo4j sin nodos;
   - las 4 migraciones redundantes y `requirements.txt`.
2. **Decisiones chicas** (el resto se mantiene como está, por decisión del usuario):
   - tabla `rol` → CHECK;
   - `factura.estado`, `factura.periodo`, `pago.id_factura/fecha_emision_factura`;
   - ~~`cierre_mensual_proveedor`~~ **borrada el 2026-11-05**: el cierre queda como cálculo;
   - `factura_detalle`;
   - subdocumento `LecturasIoT.sensor`.
3. **Decisiones grandes:**
   - ~~unificar `cliente` en `tercero`~~ **aplicado el 2026-11-05** (se agregó
     además la FK `envio.id_cliente` y se resolvió G13);
   - quitar `Contenedor`/`Sensor` del grafo y recortar propiedades de Neo4j
     (cambia la definición de la sección 2).
4. **Corrección, no recorte:** crear de verdad en MongoDB los índices que el
   script declara.
