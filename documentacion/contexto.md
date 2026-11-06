# Contexto para retomar el trabajo

Proyecto académico de persistencia políglota para logística e IoT, con
interfaz de terminal, en `C:\Proyectos UADE\TPO Ing Datos II`.

Última actualización: 2026-11-05.

## Reglas del proyecto (ver `AGENTS.md`)

- Todo se resuelve desde la terminal (`MenuPrincipal.java`).
- Sin arquitectura de eventos ni manejo de idempotencia ni sagas: cuando una
  operación usa varios motores, se ejecutan uno tras otro y se combinan en
  memoria.
- Debe cumplir cada requisito de `condiciones_necesarias_para_promocionar.md`.
- Si se detecta una falla de diseño, se comunica (se registran como G1..G20 en
  `plan_analitica_reportes.md`).
- No imprimir ni copiar credenciales del `.env`.

## Tecnología

- PostgreSQL: fuente de verdad (maestros, envíos, tramos, finanzas, reglas).
- Neo4j: proyección de relaciones (clientes, terceros, envíos, tramos,
  contenedores, sensores).
- MongoDB: lecturas IoT, alertas, incidentes, predicciones, reportes y mensajes.
- Java 21, Maven Wrapper, JUnit 5, Docker (contenedores `postgres_relacional`,
  `mongodb_nosql`, `neo4j_nosql`). Docker Desktop está en
  `%LOCALAPPDATA%\Programs\DockerDesktop\Docker Desktop.exe`.

## Documentación

- `condiciones_necesarias_para_promocionar.md`: requisitos y, por sección, su
  estado de implementación (tablas de las secciones 4 y 5).
- `plan_analitica_reportes.md`: plan de Analítica, Reportes y Predicciones,
  fórmulas, decisiones y fallas de diseño G1..G20.
- `flujo_generacion_envio.md`: flujo detallado de alta de envíos.
- `README.md`: arquitectura, migraciones, seeds y pruebas.

## Menú principal

```text
[1] Verificar conectividad
[2] Ver configuracion
[3] ABM de clientes, proveedores, operadores, usuarios y sesiones
[4] Cuentas corrientes, facturacion y finanzas
[5] Monitoreo e IoT
[6] Analitica, reportes y predicciones
[7] Mensajeria con clientes, proveedores y operadores
[0] Salir
```

Todos los submenús se repiten hasta elegir `[0]` y muestran los errores sin
salir del menú (los ABM usan `repetirCrud`). Los valores categóricos se eligen
de listas numeradas (enums). Fechas en formato `AAAA-MM-DD`.

## Estado por sección de requisitos

### 1. Gestión y configuración (ABM)

- Clientes, proveedores, operadores logísticos y usuarios
  (`AbmMaestrosService`). Bajas lógicas; clientes y terceros se proyectan en
  Neo4j; usuarios solo en PostgreSQL con hash SHA-256.
- Contenedores con sus sensores (`AbmContenedoresService`), separado del ABM de
  envíos. Cada contenedor debe tener un sensor GPS.
- Envíos: alta con `GenerarEnvioService` (cliente, contenedores existentes,
  tramos con operador y proveedor, finanzas en la misma transacción de
  PostgreSQL y luego proyección en Neo4j); modificación y baja lógica en
  `AbmEnviosService`. Al pasar a `ENTREGADO` o `CANCELADO` se cierra
  `envio_contenedor.fecha_desasignacion`.
- Reglas de monitoreo (ABM en `[5] Monitoreo e IoT > [2]`).
- Sesiones activas (`[3] > [7]`, `SesionService`, `JdbcSesionRepository`, solo
  PostgreSQL): alta = iniciar sesión con email y contraseña (solo usuarios
  `ACTIVO`); listar activas e historial por usuario; baja = cerrar una sesión o
  todas las de un usuario; modificación = expirar las abiertas hace más de N
  horas. Estados `ACTIVA`, `CERRADA`, `EXPIRADA` (`EstadoSesion`, CHECK en la
  base). Como máximo una sesión activa por usuario (índice único parcial
  `ux_sesion_activa_usuario`). La baja o desactivación de un usuario cierra sus
  sesiones en la misma transacción. Las fechas las pone PostgreSQL
  (`LOCALTIMESTAMP` en la zona de la sesión JDBC).

### 2. Cuentas corrientes, facturación y finanzas

Menú `[4]`: listar cuentas, cuenta propia (obligaciones con terceros),
movimientos, registrar pago a proveedor u operador, cierre mensual de
proveedores. El alta de un envío emite factura al cliente y debita al cliente,
al proveedor y al operador de cada tramo.

- La **solicitud de reportes facturables** se implementó y se **retiró del
  alcance el 2026-11-06** a pedido del usuario (servicio, menús y pruebas
  eliminados). Quedan sin uso las columnas `id_cliente`, `costo`, `id_factura`,
  `fecha_emision_factura` de `solicitud_reporte`.

### 3. Monitoreo, IoT y seguimiento

Menú `[5]`: simular lecturas, ABM de reglas, procesar alertas e incidentes,
alertas activas, gestionar incidentes, consultas por contenedor (sensores,
lecturas, alertas, incidentes, posiciones GPS), limpieza `DEBUG`.

- Lecturas en `LecturasIoT` con GeoJSON `Point`; `id_envio` se resuelve por
  fecha en `envio_contenedor`.
- Alertas idempotentes por lectura y regla; incidente si la severidad es
  `ALTA` o `CRITICA`. Estados de incidente: `ABIERTO`, `EN_TRATAMIENTO`,
  `RESUELTO`, `CERRADO`.

### 4. Analítica, reportes y predicciones

Menú `[6]`. Todas las opciones aceptan un período opcional.

```text
ANALISIS
[1]  Ranking de clientes por volumen transportado            (PostgreSQL)
[2]  Ranking de rutas con mas incidentes                     (PostgreSQL + MongoDB)
[3]  Deteccion de anomalias de temperatura                   (MongoDB + PostgreSQL)
[4]  Red de relaciones clientes - operadores - envios        (Neo4j)
[5]  Desempeno historico de operadores y proveedores         (PostgreSQL + MongoDB)
[6]  Prediccion de atrasos: calcular y guardar               (PostgreSQL + MongoDB)
REPORTES
[7]  Reporte predictivo de atrasos y riesgos                 (MongoDB + PostgreSQL)
[8]  Envios por pais, estado, cliente, demoras e incidentes  (PostgreSQL + MongoDB)
[9]  Tiempos maximos y minimos de envio por cliente          (PostgreSQL)
[10] Tiempos promedio de entrega                             (PostgreSQL)
[11] Promedio de incidentes por pais / estado / cliente      (PostgreSQL + MongoDB)
[12] Costos por tipo de transporte                           (PostgreSQL)
[13] Gasto mensual por cliente                               (PostgreSQL)
```

Definiciones acordadas:

- **Ruta** = `origen (pais) -> destino (pais)` del envío (los tramos no tienen
  origen ni destino propios).
- **Incidente sin resolver** = `ABIERTO` o `EN_TRATAMIENTO`; **grave** =
  severidad `ALTA` o `CRITICA`.
- **Demorado** = estado `DEMORADO`, entregado después de lo planificado o
  activo con la entrega planificada vencida (se informan los días de atraso).
- **Estado** en el promedio de incidentes = estado del envío.
- **Anomalía de temperatura** = |z| >= umbral (2 por defecto) respecto de la
  media y el desvío de cada sensor en el período (`$setWindowFields` en
  MongoDB); se cruza con `Alertas` para mostrar lo que las reglas fijas no
  detectaron.
- **Desempeño**: un tramo está a tiempo si llega antes o en la fecha estimada;
  cada incidente se atribuye al tramo de su envío cuya ventana real
  `[salida, llegada]` contiene la fecha del incidente, y cuenta para su
  operador y su proveedor.
- **Predicción fija `FIJO-v1`**:
  `probabilidad = 0,7 x tasa histórica de atraso + 0,3 x riesgo operativo`.
  Tasa por cliente y país (o solo país si el cliente tiene menos de 2
  entregas); riesgo operativo 0,2 por incidente sin resolver (máx. 1); envío ya
  demorado = 1. Niveles: BAJO < 0,30 <= MEDIO < 0,60 <= ALTO. Se guarda una
  predicción por envío en `PrediccionesRiesgo`.

Código: `AnaliticaService`, `ReportesService`, `RedRelacionesService`,
`PrediccionService`; repositorios `JdbcAnaliticaRepository`,
`MongoTelemetriaAnaliticaRepository`, `Neo4jRedRelacionesRepositoryImpl`,
`MongoPrediccionRepository`; DTOs en `model/dto/analitica`; tablas de terminal
con `ConsoleUtils.printTable`.

### 5. Comunicación (mensajería)

Menú `[7]`: `[1]` conversaciones existentes con su último mensaje; `[2]` elegir
tipo de parte e ID, ver el historial y escribir mensajes (vacío = volver).

- Sin respuestas automáticas: lo que escribe el usuario se guarda como
  `ENVIADO`. Los mensajes `RECIBIDO` solo existen en las conversaciones fijas
  del seed.
- `MensajeriaService` valida en PostgreSQL que la parte exista con ese rol y
  esté activa; los mensajes van a MongoDB `Mensajes` (`tipo_parte`,
  `id_parte`, `direccion`, `texto`, `fecha` UTC), sin duplicar el nombre.
- Código: `MensajeriaService`, `MongoMensajeRepository`, DTOs en
  `model/dto/mensajeria`.

## Modelo de datos (resumen)

```text
Neo4j:
(:Cliente)-[:SOLICITA]->(:Envio)-[:USA]->(:Contenedor)-[:TIENE_SENSOR]->(:Sensor)
(:Envio)-[:TIENE_TRAMO {orden}]->(:Tramo)-[:REALIZADO_POR]->(:Tercero)   operador
                                         -[:PROVISTO_POR]->(:Tercero)    proveedor
```

PostgreSQL: `cliente`, `tercero`, `tercero_rol`, `usuario`, `rol`, `sesion`,
`envio`, `envio_contenedor`, `contenedor`, `contenedor_sensor`, `sensor`,
`sensor_estado_historial`, `tramo`, `regla_monitoreo`, `cuenta_corriente`,
`movimiento_cuenta`, `factura` y `pago` (particionadas 2026 y 2027),
`factura_detalle`, `cierre_mensual_proveedor`, `solicitud_reporte`.

MongoDB: `LecturasIoT`, `Alertas`, `Incidentes`, `PrediccionesRiesgo`,
`Mensajes`, `Reportes` (sin uso tras el retiro de los facturables). Las clases
legadas `Mensaje`, `PrediccionRiesgo`, `ReporteRutaIncidentesDTO` y la colección
`Chats` no se usan.

Catálogos (enums): `TipoContenedor`, `EstadoContenedor`, `TipoSensor`,
`EstadoSensor`, `EstadoEnvio` (`PENDIENTE`, `PREPARANDO`, `EN_TRANSITO`,
`DEMORADO`, `ENTREGADO`, `CANCELADO`), `PrioridadEnvio` (`NORMAL`, `ALTA`,
`URGENTE`), `MedioTransporte` (`CAMION`, `BARCO`, `AVION`, `TREN`), `Estado`,
`TipoPersona`.

## Scripts

Migraciones (idempotentes):

```powershell
.\scripts\migrate-postgres.ps1        # aplica init-postgres.sql completo
.\scripts\migrate-analitica.ps1       # particiones 2027, solicitud_reporte, reparaciones
```

`init-neo4j.cypher` (ejecutado por `neo4j-init` en cada `docker compose up`)
solo crea constraints e índices y limpia el grafo de demostración antiguo.

Seeds, en este orden:

```powershell
.\scripts\seed-envio-prueba.ps1   # TEST-ENV-001..003, clientes 9001-9003, terceros 9101-9104 (PG + Neo4j)
.\scripts\seed-analitica.ps1      # 24 envíos TEST-HIST-*, cliente 9004, terceros 9105-9107 (PG + Neo4j + MongoDB)
.\scripts\seed-mensajes.ps1       # 13 mensajes TEST-MSG-* con 9001, 9002, 9103 y 9104 (MongoDB)
.\scripts\seed-usuarios-sesiones.ps1  # usuarios 9201-9204 y sesiones 9001-9005 (PostgreSQL)
```

Todos son idempotentes y recalculan los saldos de cuentas como débitos menos
créditos. Patrones deliberados del seed histórico: el cliente 9002 siempre se
atrasa hacia Portugal; Rosario -> Santos concentra atrasos e incidentes; Chile
y Miami son puntuales; el operador 9104 (tramos marítimos) acumula demoras; un
pico leve de 7,5 °C en `TEST-HIST-015` no supera la regla pero es anomalía.

Los `.ps1` copian los archivos con `docker cp` y usan `psql -f` /
`cypher-shell -f` / `mongosh --file`: canalizar `Get-Content` hacia
`docker exec` en PowerShell 5.1 corrompía acentos y eñes.

## Pruebas

```powershell
.\mvnw.cmd test                                  # unitarias (sin Docker)
.\mvnw.cmd -DrunIntegrationTests=true test       # con las tres bases y los seeds cargados
```

Última validación (2026-11-05): 82 pruebas, 0 fallos, 0 errores, 0 omitidas
con `-DrunIntegrationTests=true`. Las pruebas de integración de analítica,
red, predicción, mensajería y sesiones se omiten solas si falta su seed, y borran lo que
crean. Al contar resultados en `target/surefire-reports`, ignorar informes
viejos de clases eliminadas.

## Pendientes y fallas de diseño abiertas

1. (Resuelto 2026-11-05) ABM de sesiones activas. Antes no había usuarios ni
   sesiones en la base: el requisito de "tener datos" no se cumplía tampoco
   para el ABM de usuarios; ahora los carga `seed-usuarios-sesiones.ps1`.
2. Historial de estados de envíos.
3. Validar disponibilidad de contenedores para no asignarlos a dos envíos activos.
4. G13: el alta de clientes guarda `tipo_persona = 'NATURAL'`, que no está en
   `TipoPersona` (`FISICA`, `JURIDICA`).
5. G14: el simulador resuelve envíos con hora UTC y la terminal crea
   asignaciones con hora local.
6. G17: el costo de cada tramo se debita completo al proveedor y al operador
   (la deuda con terceros es el doble del costo de los tramos). Requiere
   decisión.
7. G18: `TEST-CONT-001` y `TEST-CONT-003` no tienen sensor GPS.
8. G19: las reglas de prueba rigen desde que se cargan, por lo que
   `Procesar alertas` no evalúa lecturas históricas (las alertas históricas
   vienen del seed).
9. G6: índice `{pais, estado}` en `Incidentes` sin campo `pais`.
10. Restos en la base local: nodos `Tramo` huérfanos y el tercero 4 de pruebas
    viejas; la solicitud `SOL-7C3DE733` con la factura 168 (200,00 debitados al
    cliente 9002) y su documento en `Reportes`, creados por los reportes
    facturables retirados. El usuario todavía no decidió si se eliminan.
11. Requisitos sin cubrir tras el retiro: "Solicitud de reportes" (sección 2) y
    "Reportes operativos y analíticos parametrizados (facturables)"
    (sección 4).

## Estado del repositorio

- Commits: `c4dd889` (analítica), `167d5a6` (mensajería).
- Sin commitear: el retiro de los reportes facturables (archivos eliminados,
  `MenuPrincipal.java`, `JdbcFinanzasRepository.java` y documentación) y el ABM
  de sesiones (código, pruebas, `init-postgres.sql`, seed y documentación).

## Al retomar

1. Iniciar Docker Desktop y verificar los tres contenedores (`docker ps`).
2. Ejecutar `.\mvnw.cmd -DrunIntegrationTests=true test`.
3. Mantener PostgreSQL como fuente de verdad y Neo4j como proyección.
4. No mezclar la administración de contenedores y sensores con el ABM de envíos.
5. Antes de cambiar lógica de negocio, revisar la documentación funcional y
   confirmar si el cambio afecta el alcance.
