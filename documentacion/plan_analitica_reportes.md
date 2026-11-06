# Plan de trabajo: Analítica, Reportes y Predicciones

Fecha: 2026-11-04. Alcance: sección 4 de `condiciones_necesarias_para_promocionar.md`
y la "Solicitud de reportes" pendiente de la sección 2.

Principios (según `AGENTS.md`): cada reporte se resuelve desde la terminal; cuando
intervienen varios motores se consultan uno tras otro y se combinan en Java (sin
eventos, sin sagas). PostgreSQL sigue siendo la fuente de verdad; MongoDB aporta
telemetría/alertas/incidentes y guarda reportes y predicciones generadas; Neo4j
resuelve la red de relaciones.

---

## 1. Inventario de reportes y datos que necesitan

Leyenda de viabilidad:
- **Viable hoy**: el modelo y los datos actuales alcanzan.
- **Viable con datos**: el modelo alcanza, pero el seed no produce resultados.
- **Requiere cambio**: falta un campo o una relación.

### A. Análisis y predicciones

| # | Reporte | Motores | Datos | Viabilidad |
|---|---------|---------|-------|------------|
| A1 | Ranking de rutas con más incidentes | Mongo → PG | `Incidentes` agrupados por `id_envio` (`$group`); PG `envio.origen/origen_pais/destino/destino_pais`; se agrupa por ruta = origen→destino | Viable con datos. Los incidentes con `id_envio = null` se informan aparte como "sin envío". Con 3 envíos de rutas distintas el ranking es trivial |
| A2 | Ranking de clientes por volumen transportado | PG | `envio.peso`, `envio.volumen`, cantidad de envíos y de contenedores (`envio_contenedor`), `cliente.razon_social`; excluye `CANCELADO` | Viable hoy |
| A3 | Predicción de atrasos (modelo fijo) | PG → Mongo → Mongo (escritura) | Histórico PG: envíos `ENTREGADO` con `fecha_entrega_real > fecha_entrega_planificada`, agrupados por (`destino_pais`, `id_cliente`); Mongo: incidentes abiertos del envío. Resultado en `PrediccionesRiesgo` | Viable con datos. Hoy no hay ningún envío entregado ni con `fecha_entrega_real` |
| A4 | Red de relaciones cliente–envío–operador/proveedor | Neo4j (+ PG para nombres si faltan) | `(:Cliente)-[:SOLICITA]->(:Envio)-[:TIENE_TRAMO]->(:Tramo)-[:REALIZADO_POR\|PROVISTO_POR]->(:Tercero)` | Viable hoy, pero el grafo de demo de `init-neo4j.cypher` lo ensucia (ver G5) |
| A5 | Análisis histórico de desempeño (operadores/proveedores, por mes) | PG → Mongo | PG `tramo`: `fecha_llegada_real` vs `fecha_llegada_estimada`, `costo`, `id_operador_logistico`, `id_proveedor`; Mongo: incidentes por envío del tramo | Viable con datos. Ningún tramo tiene fechas reales. Atribuir un incidente a un tramo requiere ventana temporal (ver G10) |
| A6 | Detección de anomalías de temperatura | Mongo → PG | `LecturasIoT` con `tipo_sensor IN (TEMP, TEMPERATURA)`: media y desvío por sensor (`$group` + `$stdDevPop`), marca lecturas con \|z\| > 2; PG enriquece con contenedor (tipo `REFRIGERADO`), envío y cliente | Viable hoy (el simulador ya genera picos). Se diferencia de las reglas: regla = umbral absoluto; anomalía = desvío estadístico |

### B. Generación de reportes

| # | Reporte | Motores | Datos | Viabilidad |
|---|---------|---------|-------|------------|
| B1 | Reporte operativo/analítico parametrizado **facturable** | PG → Mongo → PG (factura) → Mongo (reporte) | Parámetros: cliente, país destino, rango de fechas. PG: envíos y costos; Mongo: envíos con incidentes. Se registra `solicitud_reporte`, se guarda el resultado en `Reportes` y se factura al cliente (factura `EMITIDA` sin `id_envio` + débito en su cuenta corriente) | Requiere cambio (G7): `solicitud_reporte` no tiene `id_cliente` ni `id_factura` |
| B2 | Reporte de análisis predictivo (atrasos y riesgos) | Mongo (+ PG) | Lee `PrediccionesRiesgo` generadas por A3; muestra "viajes a X con cliente Y se atrasan N%" y riesgo de envíos activos | Viable con datos (depende de A3) |
| B3 | Reporte de envíos (país – estado – cliente – demorados – incidentes abiertos) | PG → Mongo | PG `envio` filtrado; "demorado" = `estado = DEMORADO` o `fecha_entrega_planificada < ahora` sin entregar; Mongo `Incidentes` con `estado = ABIERTO` por `id_envio` | Viable hoy |
| B4 | Tiempos máximos y mínimos de envío por cliente | PG | `fecha_entrega_real - fecha_despacho_real` de envíos `ENTREGADO`, `MIN/MAX` por cliente | Viable con datos |
| B5 | Promedio de incidentes por país / estado / cliente | Mongo → PG | Conteo de incidentes por `id_envio` (Mongo) / cantidad de envíos del grupo (PG, incluye envíos sin incidentes). "Estado" = estado del envío | Viable hoy (pocos datos) |
| B6 | Tiempos promedio de entrega | PG | `AVG(fecha_entrega_real - fecha_despacho_real)`, global y por ruta/prioridad; opcional demora promedio vs planificada | Viable con datos |
| B7 | Costos por tipo de transporte | PG | `tramo.costo` agrupado por `medio_transporte` (total, promedio, cantidad) | Viable hoy |
| B8 | Gasto por mes del cliente (pendiente de Finanzas) | PG | `factura` (`EMITIDA`) agrupada por `periodo` e `id_tercero` | Viable hoy |

Cobertura cross-db: Mongo+PG en A1, A3, A5, A6, B1, B2, B3, B5; Neo4j en A4.
PG puro en A2, B4, B6, B7, B8 (correcto: son datos relacionales).

---

## 2. Fallas de diseño y de datos detectadas

- **G1 – No hay histórico de envíos.** Ningún envío está `ENTREGADO` y el seed no
  carga `fecha_despacho_real`, `fecha_entrega_real` ni fechas reales de tramos.
  Sin esto A3, A5, B4 y B6 no tienen resultado, y la condición de promoción exige
  datos operativos. **Acción:** `scripts/seed-analitica.sql` con ~20 envíos
  históricos (`TEST-HIST-*`) repartidos en 3–4 clientes, 4–5 países destino,
  los 4 medios de transporte, con atrasos deliberados en una combinación fija
  (p. ej. cliente 9002 → Portugal siempre se atrasa) para que la predicción
  fija tenga algo que detectar.
- **G2 – Incidentes solo del simulador.** Solo hay incidentes para contenedores
  activos actuales, todos cerca de Buenos Aires. **Acción:**
  `scripts/seed-analitica-mongodb.js` idempotente con incidentes (abiertos y
  resueltos) y lecturas de temperatura para los envíos históricos.
- **G3 – `envio_contenedor` nunca se cierra.** Al entregar o cancelar no se
  setea `fecha_desasignacion`; la resolución temporal de `id_envio` puede
  atribuir lecturas nuevas a un envío terminado. Relacionado con el pendiente de
  disponibilidad de contenedores. **Acción:** cerrar la asignación al pasar a
  `ENTREGADO`/`CANCELADO`.
- **G4 – Seed inválido respecto de los enums.** `seed-envio-prueba.sql` usa
  prioridades `MEDIA` y `BAJA`, que no existen en `PrioridadEnvio`
  (`NORMAL`, `ALTA`, `URGENTE`). Modificar `TEST-ENV-002/003` por la terminal
  falla en `EnvioValidator`. **Acción:** corregir el seed.
- **G5 – Grafo de demo inconsistente en `init-neo4j.cypher`.** Crea `ENV-450`,
  `Cliente {id_cliente: 1}`, relación `ASIGNADO_A` (el modelo usa `USA`) y
  `REALIZADO_POR` hacia `Vehiculo` (el modelo lo usa hacia `Tercero`).
  Contamina A4. **Acción:** quitar los `MERGE` de demo y dejar solo
  constraints/índices.
- **G6 – Índice huérfano.** `Incidentes` tiene índice `{pais, estado}` pero el
  documento no guarda `pais` (por diseño se resuelve en PG). **Acción:** quitar
  el índice o documentarlo; no duplicar el país.
- **G7 – Facturación de reportes sin modelo.** `solicitud_reporte` solo tiene
  `id_usuario`. **Acción:** agregar `id_cliente`, `id_factura`,
  `fecha_emision_factura`, `costo` (migración + `init-postgres.sql`). La factura
  de reporte usa `id_envio = NULL` (permitido por el índice parcial).
- **G8 – Particiones de 2026 únicamente.** `factura` y `pago` solo tienen
  partición 2026; cualquier factura de reporte desde 2027-01-01 falla.
  **Acción:** agregar `factura_2027`/`pago_2027` o una partición `DEFAULT`.
- **G9 – "Ruta" no está modelada.** `tramo` no tiene origen/destino propio.
  **Decisión:** ruta = `envio.origen → envio.destino` (con países). Suficiente
  para el TP.
- **G10 – Incidente sin tramo.** Para desempeño por operador/proveedor se
  atribuye el incidente al tramo cuya ventana `[salida_real, llegada_real]`
  contiene `fecha_inicio`, consultando PG después de Mongo. Alternativa más
  simple: guardar `id_tramo` al crear el incidente.

---

### Encontradas durante el paso 1

- **G11 – Modificar un cliente corrompía su tercero.**
  `JdbcClienteRepository.update` reutilizaba el binder del alta (que empieza
  por `tipo_persona`), desplazando todos los campos: la razón social quedaba en
  `tercero.cuit` y el país en `estado`. **Resuelto:** binder corregido y
  reparación de datos en `migrate-analitica.sql`.
- **G12 – Restos de pruebas de integración.** La limpieza de
  `AbmEnviosIntegrationTest` no borraba facturas/movimientos ni tramos de
  Neo4j, por lo que fallaba y dejaba datos `IT-ENV-*`. **Resuelto** en la
  prueba; quedan nodos `Tramo` huérfanos de ejecuciones anteriores (10 nodos,
  6 `TIENE_TRAMO`) y el tercero 4 sin cliente.
- **G13 – `tipo_persona = 'NATURAL'`.** El alta de clientes guarda
  `NATURAL`, que no pertenece a `TipoPersona` (`FISICA`, `JURIDICA`).
  **Resuelto el 2026-11-05** al unificar `cliente` en `tercero`: `NATURAL`
  pasó a `FISICA` y hay un CHECK sobre `tercero.tipo_persona`.
- **G14 – Zonas horarias mixtas.** El simulador resuelve envíos con hora UTC,
  mientras que las asignaciones creadas desde la terminal usan la hora local.
  Pendiente; afecta la atribución de lecturas cercanas a la asignación.

### Encontradas durante el paso 2

- **G15 – Los `.ps1` corrompían acentos.** `Get-Content | docker exec psql`
  recodifica el texto en Windows PowerShell 5.1: `TEST-ENV-001` tenía
  destino `Esp??a`, que habría partido en dos el país en los reportes.
  **Resuelto:** todos los scripts usan `docker cp` + `psql -f`; nuevo
  `seed-envio-prueba.ps1` para el seed base.
- **G16 – Saldos fijos en el seed base.** `seed-envio-prueba.sql` fijaba los
  saldos con valores literales y pisaba cualquier otro movimiento.
  **Resuelto:** ambos seeds recalculan el saldo como débitos menos créditos.
- **G17 – Doble obligación por tramo.** `registrarGeneracion` debita el costo
  completo del tramo tanto al proveedor como al operador, por lo que la deuda
  con terceros es el doble del costo de los tramos. El seed replica ese
  comportamiento. Pendiente de decisión: repartir el costo o separar
  honorario del operador.
- **G18 – Contenedores base sin GPS.** `TEST-CONT-001` y `TEST-CONT-003` no
  tienen sensor GPS, lo que contradice la regla del módulo de monitoreo. Los
  contenedores `TEST-HIST-*` sí lo tienen. Pendiente.
- **G19 – Reglas de prueba vigentes desde la carga.** Las reglas `TEST-REGLA-*`
  empiezan a regir al ejecutar `init-postgres.sql`, por lo que
  `Procesar alertas` no evalúa lecturas históricas. Las alertas históricas
  vienen precargadas por el seed.

### Encontradas durante el paso 5

- **G20 – El seed de Neo4j pisaba maestros.** `seed-analitica-neo4j.cypher`
  usaba `SET` sobre clientes y terceros existentes, mientras que el seed de
  PostgreSQL usa `ON CONFLICT DO NOTHING`: el cliente 9001 quedó con nombres
  distintos en cada motor. **Resuelto:** `ON CREATE SET` y resincronización
  del nodo 9001 con PostgreSQL.

## 3. Diseño de implementación

Nuevos componentes (mismo estilo que `MonitoreoService`/`FinanzasService`):

- `repository/jdbc/JdbcAnaliticaRepository.java`: consultas SQL de agregación
  (A2, A5, B3, B4, B6, B7, B8 y la parte PG de A1, A3, B5). Devuelve records.
- `repository/MongoAnaliticaRepository.java` (o métodos en el servicio, como
  `MonitoreoService`): aggregations sobre `Incidentes` y `LecturasIoT`;
  lectura/escritura de `Reportes` y `PrediccionesRiesgo`.
- `repository/neo4j/Neo4jAnaliticaRepositoryImpl.java`: consulta de la red (A4),
  con filtro opcional por cliente u operador.
- `service/AnaliticaService.java`: A1–A6, combinando los resultados en memoria
  (`Map<id_envio, cantidad>` de Mongo + filas PG).
- `service/ReportesService.java`: B1–B8; registra `solicitud_reporte`
  (`PENDIENTE` → `GENERADO`), persiste el contenido en `Reportes` y, si es
  facturable, llama a `FinanzasService`/`JdbcFinanzasRepository` para la factura
  y el débito, en ese orden.
- `model/dto/`: records de resultado (`RankingRutaDTO`, `RankingClienteDTO`,
  `TiempoEntregaDTO`, `AnomaliaTemperaturaDTO`, `PrediccionAtrasoDTO`, etc.).
- `MenuPrincipal`: nueva opción `[6] Analítica, reportes y predicciones` con
  submenús "Análisis" y "Reportes", parámetros numerados (cliente, país, rango
  de fechas) y salida tabular en consola.

### Modelo de predicción fijo (A3)

Una sola fórmula, documentada:

```text
tasa_historica = atrasados / entregados   para (destino_pais, id_cliente)
                 (si hay < 2 casos, usar solo destino_pais; si no hay, 0)
riesgo_operativo = min(1, incidentes_abiertos_del_envio * 0.2)
probabilidad_demora = min(1, 0.7 * tasa_historica + 0.3 * riesgo_operativo)
```

Se calcula para envíos no entregados ni cancelados y se guarda en
`PrediccionesRiesgo` (`riesgo_climatico` = 0 o se elimina del modelo).

---

## 4. Orden de trabajo

1. ~~**Corregir el modelo y los datos base**: G4 (seed), G5 (Neo4j demo),
   G7 + G8 (migración `migrate-analitica.sql/.ps1` e `init-postgres.sql`),
   G3 (cerrar `envio_contenedor`).~~ Completado el 2026-11-04, junto con G11
   y G12.
2. ~~**Seeds analíticos**: `seed-analitica.sql`, su proyección
   `seed-analitica-neo4j.cypher` y `seed-analitica-mongodb.js`, idempotentes
   sobre `TEST-HIST-*`.~~ Completado el 2026-11-04 (`seed-analitica.ps1`),
   junto con G15 y G16.
3. ~~**Reportes PG puros**: A2, B4, B6, B7, B8 (repositorio + servicio + menú).~~
   Completado el 2026-11-04: `AnaliticaRepository`/`JdbcAnaliticaRepository`,
   `AnaliticaService` (A2), `ReportesService` (B4, B6, B7, B8), DTOs en
   `model/dto/analitica` y opción `[6]` del menú principal. Criterios: A2
   ordena por peso, volumen o cantidad de envíos; B6 agrupa global, por ruta,
   país de destino o prioridad; B7 y A2 excluyen envíos cancelados.
4. ~~**Reportes cross-db Mongo → PG**: A1, B3, B5, A6.~~ Completado el
   2026-11-04: `TelemetriaAnaliticaRepository`/`MongoTelemetriaAnaliticaRepository`
   (agregaciones de `Incidentes`, `LecturasIoT` con `$setWindowFields` y
   `Alertas`) y consultas de envíos en `JdbcAnaliticaRepository`. Decisiones:
   - A1, B3 y B5 leen primero PostgreSQL (envíos creados en el período) y
     luego MongoDB solo para esos IDs; se combinan en memoria.
   - "Sin resolver" = `ABIERTO` o `EN_TRATAMIENTO`; "graves" = `ALTA` o
     `CRITICA`. Los incidentes sin envío se informan aparte en A1.
   - "Demorado" = estado `DEMORADO`, entregado después de lo planificado o
     activo con la entrega planificada vencida (con días de atraso).
   - B5 incluye en el denominador los envíos sin incidentes; "estado" se
     interpreta como estado del envío.
   - A6 calcula media y desvío por sensor de temperatura dentro del período,
     marca |z| >= umbral (2 por defecto) y cruza con `Alertas` para mostrar
     qué anomalías no detectaron las reglas de umbral fijo.
5. ~~**Red de relaciones** en Neo4j: A4.~~ Completado el 2026-11-05:
   `RedRelacionesRepository`/`Neo4jRedRelacionesRepositoryImpl` y
   `RedRelacionesService`. Cuatro vistas: terceros de un cliente, clientes de
   un tercero, mapa completo y clientes conectados por operadores o
   proveedores en común (camino de dos saltos). Por defecto excluye envíos
   cancelados. Se agregó G20.
6. ~~**Desempeño histórico**: A5 (con la atribución de G10).~~ Completado el
   2026-11-05: `AnaliticaService.desempenoHistorico`, con
   `tramosCompletados` (PostgreSQL) e `incidentesConFecha` (MongoDB).
   - Un tramo está a tiempo si su llegada real no supera la estimada; la
     demora promedio promedia la diferencia positiva en días.
   - G10 resuelto por ventana temporal: cada incidente se atribuye al tramo de
     su envío cuya ventana [salida real, llegada real] contiene la fecha de
     inicio, y cuenta para el operador y el proveedor de ese tramo. Los
     incidentes de tramos todavía en curso o en transbordos se informan como
     no atribuidos.
   - Vista total (ordenada de mejor a peor por % a tiempo) o por mes de llegada.
7. ~~**Predicción fija**: A3 y su reporte B2.~~ Completado el 2026-11-05:
   `PrediccionService` (modelo `FIJO-v1`), `MongoPrediccionRepository` e
   `historialAtrasos` en PostgreSQL. Ajustes respecto de la fórmula original:
   - Un envío ya demorado (estado `DEMORADO` o entrega planificada vencida)
     tiene probabilidad 1 (base `YA_DEMORADO`).
   - "Incidentes abiertos" se toma como sin resolver (`ABIERTO` o
     `EN_TRATAMIENTO`), igual que en los demás reportes.
   - Se guarda una predicción vigente por envío (reemplaza la anterior) en
     `PrediccionesRiesgo`. No se modela riesgo climático: la clase legada
     `PrediccionRiesgo` queda sin uso.
   - El reporte B2 muestra los patrones cliente -> país (al menos 2 entregas
     y tasa >= 50 %) y las predicciones guardadas cruzadas con el estado
     actual del envío en PostgreSQL.
8. ~~**Reporte parametrizado facturable**: B1 con `solicitud_reporte`,
   `Reportes`, factura y débito.~~ **Retirado del alcance el 2026-11-06**: se
   eliminaron las opciones de menú, el servicio, los repositorios y sus
   pruebas. Las columnas de `solicitud_reporte` (G7) y las particiones 2027
   (G8) quedan en el esquema sin uso. Lo que sigue describe la
   implementación retirada, completada el 2026-11-05:
   `SolicitudReporteService`, `GeneradorReportesFacturables`,
   `JdbcSolicitudReporteRepository`, `MongoReporteRepository` y
   `JdbcFinanzasRepository.facturarReporte`.
   - Tipos con tarifa fija: `OPERATIVO_ENVIOS` (150), `GASTO_MENSUAL` (50) y
     `PREDICTIVO_ATRASOS` (200). El reporte siempre se restringe al cliente
     que lo paga.
   - Orden sin sagas: generación en memoria -> solicitud PENDIENTE ->
     documento en MongoDB -> factura + débito + GENERADO en una transacción.
     Una falla deja la solicitud en ERROR; si falla la facturación, el
     documento queda en MongoDB sin factura (se informa).
   - Un reporte sin datos no se registra ni se factura.
   - La factura de un reporte no tiene `id_envio`; su detalle lleva el
     concepto con el ID de la solicitud.
9. ~~**Pruebas**:~~ Hechas en cada paso (72 pruebas en total tras
   retirar los reportes facturables, todas en verde con
   `-DrunIntegrationTests=true`). Detalle original: unitarias de la fórmula de predicción, del z-score y de la
   combinación Mongo+PG (con mapas en memoria); integración opt-in
   (`-DrunIntegrationTests=true`) que valide cada reporte contra los seeds.
10. ~~**Documentación**:~~ Actualizada en cada paso. Detalle original: actualizar `contexto.md`, `README.md` y el estado de la
    sección 4 en `condiciones_necesarias_para_promocionar.md`.
