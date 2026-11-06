# Contexto para retomar el trabajo

Proyecto académico de persistencia políglota para logística e IoT, con
interfaz de terminal, en `C:\Proyectos UADE\TPO Ing Datos II`.

Última actualización: 2026-11-05. El usuario considera el proyecto
**completo**; el trabajo reciente fue de recorte y limpieza del modelo.

## Reglas del proyecto (ver `AGENTS.md`)

- Todo se resuelve desde la terminal (`MenuPrincipal.java`).
- Sin arquitectura de eventos ni manejo de idempotencia ni sagas: cuando una
  operación usa varios motores, se ejecutan uno tras otro y se combinan en
  memoria.
- Debe cumplir cada requisito de `documentacion/Requerimientos.md` (antes
  `condiciones_necesarias_para_promocionar.md`; `AGENTS.md`, README y otros
  documentos todavía usan el nombre viejo).
- Si se detecta una falla de diseño, se comunica (se registran como G1..G20 en
  `plan_analitica_reportes.md`).
- No imprimir ni copiar credenciales del `.env`.

## Tecnología

- PostgreSQL: fuente de verdad (terceros, usuarios, sesiones, envíos, tramos,
  contenedores, sensores, reglas, finanzas).
- Neo4j: proyección de relaciones. Solo la lee la red de relaciones
  (`[6] > [4]`): `Cliente -> Envio -> Tramo -> Tercero`.
- MongoDB: lecturas IoT, alertas, incidentes, predicciones y mensajes.
- Java 21, Maven Wrapper, JUnit 5, Docker (contenedores `postgres_relacional`,
  `mongodb_nosql`, `neo4j_nosql`; imágenes `postgres:16-alpine`,
  `mongo:latest`, `neo4j:latest`). Docker Desktop está en
  `%LOCALAPPDATA%\Programs\DockerDesktop\Docker Desktop.exe` y a veces no está
  iniciado: `docker info` falla con `dockerDesktopLinuxEngine`.

## Documentación

- `Requerimientos.md`: requisitos y estado de implementación por sección.
- `plan_analitica_reportes.md`: fórmulas, decisiones de analítica y fallas
  G1..G20.
- `analisis_modelo_sin_uso.md`: análisis del modelo sin uso y del recorte
  (qué se aplicó y qué se decidió mantener).
- `flujo_generacion_envio.md`: flujo detallado de alta de envíos.
- `README.md`: arquitectura, inicialización, seeds y pruebas.
- Históricos, superados por el modelo actual: `correciones.md`,
  `implementaci_n_pol_glota.md`, `entidades_originales_tp.md`,
  `requerimientos_tp.md`, el enunciado (`.pdf` y `.md`) y un `.docx` de
  condiciones agregado por el usuario.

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

### 1. Gestión y configuración (ABM) — menú `[3]`

- Clientes, proveedores y operadores (`AbmMaestrosService`): bajas lógicas,
  proyección en Neo4j. **Los tres son `tercero`** con su rol en `tercero_rol`
  (`CLIENTE`, `PROVEEDOR`, `OPERADOR_LOGISTICO`). La tabla `cliente` se eliminó:
  `JdbcClienteRepository` adapta `Cliente` sobre
  `JdbcTerceroRepository("CLIENTE")`. `id_cliente` de `usuario`,
  `cuenta_corriente`, `factura` y `envio` es FK a `tercero(id_tercero)`. El ABM
  de clientes pide el tipo de persona (`FISICA`/`JURIDICA`, CHECK en la base).
- Usuarios: solo PostgreSQL, contraseña SHA-256 (`seguridad/ContrasenaHasher`),
  roles `EMPLEADO`/`ADMINISTRADOR` (enum `RolUsuario`, tabla `rol` como destino
  de la FK). Modificar un usuario obliga a reingresar la contraseña.
- Sesiones activas (`[3] > [7]`, `SesionService`, `JdbcSesionRepository`):
  alta = iniciar sesión con email y contraseña (solo usuarios `ACTIVO`);
  listar activas e historial por usuario; baja = cerrar una o todas las de un
  usuario; modificación = expirar las abiertas hace más de N horas (8 por
  defecto). Estados `ACTIVA`/`CERRADA`/`EXPIRADA`. Máximo una activa por
  usuario (índice único parcial). Dar de baja o desactivar un usuario cierra
  sus sesiones en la misma transacción. Fechas con `LOCALTIMESTAMP` de
  PostgreSQL (zona de la sesión JDBC = hora de Argentina).
- Contenedores con sus sensores (`AbmContenedoresService`), separado del ABM de
  envíos. Cada contenedor debe tener un sensor GPS. `[3] > [5] > [5]` retira
  un sensor (2026-11-06): cierra su vínculo (`fecha_hasta`, motivo), lo deja
  `INACTIVO` y el simulador deja de generar sus lecturas, así que no abre
  incidentes; no se puede retirar el único GPS. Modificar un contenedor
  reemplaza solo los vínculos vigentes y conserva el historial.
- Envíos: alta con `GenerarEnvioService` (finanzas en la misma transacción de
  PostgreSQL y luego proyección en Neo4j); modificación y baja lógica en
  `AbmEnviosService`.
- Reglas de monitoreo: ABM en `[5] > [2]`.

### 2. Cuentas corrientes, facturación y finanzas — menú `[4]`

Listar cuentas, cuenta propia, movimientos, registrar cobro de un cliente,
registrar pago a proveedor u operador, cierre mensual de proveedores y
operadores.

- **Saldos con signo** desde el punto de vista de la empresa: positivo = a
  favor (nos deben), negativo = en contra (debemos). `DEBITO` suma y `CREDITO`
  resta. Cliente: factura = DEBITO, cobro = CREDITO. Proveedor / operador:
  servicio contratado = CREDITO, pago = DEBITO. Se quitó `CHECK (saldo >= 0)`.
- **Costos por tramo (G17 resuelto, 2026-11-06)**: `tramo.costo_operador` y
  `tramo.costo_proveedor`; `tramo.costo` es la suma (CHECK). El alta pide ambos
  y cada tercero recibe solo su parte. El desempeño de terceros también usa la
  parte de cada uno. Los seeds reparten 60 % operador / 40 % proveedor.
- **Cobros**: `pago.tipo_pago = 'COBRO'`, opcionalmente imputado a una factura.
  No pueden superar lo que debe el cliente ni lo pendiente de la factura; la
  factura pasa a `Pagado` al quedar saldada. Los pagos a terceros no pueden
  superar lo adeudado.
- **Cuenta propia** = suma de todas las cuentas, por tipo y neta.

- El **cierre mensual** (proveedores y operadores: contratado, pagado, saldo
  del período y saldo al cierre) se calcula sobre `movimiento_cuenta` cada vez
  que se pide y **no se guarda**.
- La **solicitud de reportes facturables** se retiró del alcance a pedido del
  usuario; no quedan restos en el modelo.

### 3. Monitoreo, IoT y seguimiento — menú `[5]`

Simular lecturas, ABM de reglas, procesar lecturas, gestionar
alertas activas (resolverlas), gestionar incidentes sin resolver, consultas por contenedor
(sensores, lecturas, alertas, incidentes, posiciones GPS) y seguimiento de
envío por tramos.

- Lecturas en `LecturasIoT` con GeoJSON `Point`; `id_envio` se resuelve por
  fecha en `envio_contenedor`.
- Cada lectura guarda el estado del sensor (`sensor.estado`, tomado de
  PostgreSQL). El simulador genera lecturas para todos los sensores de
  contenedores activos; las de sensores en `ERROR`/`INACTIVO` llevan calidad
  `SENSOR_CON_FALLA`.
- **Alertas**: una por lectura y regla (índice único `Alertas.id_alerta`), solo
  para lecturas de sensores que funcionan.
- **Incidentes (2026-11-06)**: ya no salen de las alertas. Una lectura con el
  sensor en `ERROR` o `INACTIVO` abre un incidente `SENSOR_EN_ERROR` /
  `SENSOR_INACTIVO` (severidad `ALTA`, `id_lectura_origen`); las lecturas
  siguientes con la misma falla se asocian al incidente sin resolver del
  sensor (`LecturasIoT.id_incidente`). Si el incidente se resuelve y la falla
  sigue, se abre otro. Los operativos (demoras, daños, clima) vienen del seed.
  `TEST-SENS-003` está en `ERROR` en el seed para demostrarlo al simular.
- Estados de incidente: `ABIERTO`, `EN_TRATAMIENTO`, `RESUELTO`, `CERRADO`.
  "Gestionar incidentes" lista los sin resolver (`ABIERTO` y `EN_TRATAMIENTO`).

### 4. Analítica, reportes y predicciones — menú `[6]`

Todas las opciones aceptan un período opcional y, al elegirlas, muestran un
resumen corto de qué representan los datos (`DESCRIPCIONES_ANALITICA` en
`MenuPrincipal`).

```text
ANALISIS
[1]  Ranking de clientes por volumen transportado            (PostgreSQL)
[2]  Ranking de rutas con mas incidentes                     (PostgreSQL + MongoDB)
[3]  Deteccion de anomalias de temperatura                   (MongoDB + PostgreSQL)
[4]  Red de relaciones clientes - operadores - envios        (Neo4j)
[5]  Desempeno historico de operadores y proveedores         (PostgreSQL + MongoDB)
PREDICCIONES Y RIESGOS
[6]  Prediccion de atrasos por envio (calcula y guarda)      (PostgreSQL + MongoDB)
[7]  Riesgos por tramo: atrasos, alertas e incidentes        (PostgreSQL + MongoDB)
REPORTES
[8]  Envios por pais, estado, cliente, demoras e incidentes  (PostgreSQL + MongoDB)
[9]  Tiempos maximos y minimos de envio por cliente          (PostgreSQL)
[10] Tiempos promedio de entrega                             (PostgreSQL)
[11] Promedio de incidentes por pais / estado / cliente      (PostgreSQL + MongoDB)
[12] Costos por tipo de transporte                           (PostgreSQL)
[13] Gasto mensual por cliente                               (PostgreSQL)
```

- `[6]` mira **hacia adelante, por envío**: recalcula la predicción de cada
  envío activo, la guarda en `PrediccionesRiesgo`, la muestra con el estado
  actual y lista los patrones cliente -> país que la sustentan.
- `[7]` mira **hacia atrás, por tramo** (2026-11-06): agrupa los tramos por
  `tramo.origen_pais -> tramo.destino_pais` (por ejemplo Argentina -> Brasil) y
  muestra tramos atrasados, alertas e incidentes ocurridos mientras un envío
  los recorría; permite ver el detalle de una ruta. Cada evento se atribuye al
  tramo cuya ventana [salida real, llegada real] (abierta si sigue en viaje)
  contiene su fecha. `puntaje = 0,6 x tasa de atraso + 0,4 x min(1, eventos
  graves por tramo iniciado)`, con los mismos cortes de nivel que `[6]`.
- `tramo.origen_pais` y `tramo.destino_pais` son nuevos; el alta de envíos los
  pide (por defecto, el país del envío y el destino del tramo anterior). Las
  alertas ahora guardan `id_envio` (antes solo las del seed).

Definiciones acordadas:

- **Ruta** = `origen (pais) -> destino (pais)` del envío.
- **Incidente sin resolver** = `ABIERTO` o `EN_TRATAMIENTO`; **grave** =
  severidad `ALTA` o `CRITICA`.
- **Demorado** = estado `DEMORADO`, entregado después de lo planificado o
  activo con la entrega planificada vencida.
- **Estado** en el promedio de incidentes = estado del envío.
- **Anomalía de temperatura** = |z| >= umbral (2 por defecto) respecto de la
  media y el desvío de cada sensor en el período (`$setWindowFields`); se cruza
  con `Alertas` para mostrar lo que las reglas fijas no detectaron.
- **Desempeño**: un tramo está a tiempo si llega antes o en la fecha estimada;
  cada incidente se atribuye al tramo cuya ventana real contiene su fecha y
  cuenta para su operador y su proveedor.
- **Predicción fija `FIJO-v1`**:
  `probabilidad = 0,7 x tasa histórica de atraso + 0,3 x riesgo operativo`.
  Tasa por cliente y país (o solo país si el cliente tiene menos de 2
  entregas); riesgo operativo 0,2 por incidente sin resolver (máx. 1); envío ya
  demorado = 1. Niveles: BAJO < 0,30 <= MEDIO < 0,60 <= ALTO.

Código: `AnaliticaService`, `ReportesService`, `RedRelacionesService`,
`PrediccionService`; repositorios `JdbcAnaliticaRepository` (une envíos con
`tercero`), `MongoTelemetriaAnaliticaRepository`,
`Neo4jRedRelacionesRepositoryImpl`, `MongoPrediccionRepository`; DTOs en
`model/dto/analitica`; tablas con `ConsoleUtils.printTable`.

### 5. Comunicación (mensajería) — menú `[7]`

`[1]` conversaciones existentes; `[2]` elegir tipo de parte e ID, ver el
historial y escribir. Lo escrito se guarda como `ENVIADO`; los `RECIBIDO` solo
vienen del seed. `MensajeriaService` valida en PostgreSQL que la parte exista
con ese rol y esté activa; los mensajes van a MongoDB `Mensajes`.

## Modelo de datos

```text
Neo4j:
(:Cliente)-[:SOLICITA]->(:Envio)-[:USA]->(:Contenedor)-[:TIENE_SENSOR]->(:Sensor)
(:Envio)-[:TIENE_TRAMO {orden}]->(:Tramo)-[:REALIZADO_POR]->(:Tercero)   operador
                                         -[:PROVISTO_POR]->(:Tercero)    proveedor
```

PostgreSQL (21 tablas con particiones): `rol`, `tercero`, `tercero_rol`,
`usuario`, `sesion`, `envio`, `envio_contenedor`, `contenedor`,
`contenedor_sensor`, `sensor`, `tramo`, `regla_monitoreo`, `cuenta_corriente`,
`movimiento_cuenta`, `factura` y `pago` (particiones 2026 y 2027),
`factura_detalle`.

MongoDB: `LecturasIoT`, `Alertas`, `Incidentes`, `PrediccionesRiesgo`,
`Mensajes`.

Catálogos (enums): `TipoContenedor`, `EstadoContenedor`, `TipoSensor`,
`EstadoSensor`, `EstadoEnvio` (`PENDIENTE`, `PREPARANDO`, `EN_TRANSITO`,
`DEMORADO`, `ENTREGADO`, `CANCELADO`), `PrioridadEnvio` (`NORMAL`, `ALTA`,
`URGENTE`), `MedioTransporte` (`CAMION`, `BARCO`, `AVION`, `TREN`), `Estado`,
`TipoPersona`, `RolUsuario`, `EstadoSesion`.

### Recorte del modelo (2026-11-05, ver `analisis_modelo_sin_uso.md`)

Eliminado:

- 32 clases Java sin uso (`model/documental`, `model/grafo`,
  `EnvioIntegralDTO`, entidades relacionales muertas);
- tablas `ubicacion`, `vehiculo`, `tramo_vehiculo`, `sensor_estado_historial`,
  `solicitud_reporte`, `cierre_mensual_proveedor` y `cliente` (unificada en
  `tercero`);
- colecciones `Chats`, `EventosLogisticos` y `Reportes`, más índices de MongoDB
  sobre campos inexistentes;
- restricciones e índices de Neo4j sin nodos;
- las migraciones sueltas y `requirements.txt`.

Decidido **mantener como está** (no reabrir sin que lo pida el usuario):

- tabla `rol`;
- `factura.estado` (siempre `Pendiente`) y `factura.periodo`;
- `pago.id_factura`/`fecha_emision_factura` (siempre nulos);
- `factura_detalle`;
- subdocumento `LecturasIoT.sensor`;
- `cuenta_corriente.id_cliente` y `factura.id_cliente` (repiten `id_tercero`);
- nodos `Contenedor`/`Sensor` en Neo4j: nadie los lee, pero los requisitos
  piden proyectar los nodos maestros y las relaciones operativas.

Al unificar `cliente` se perdió la restricción de email único y obligatorio
que tenía esa tabla (`tercero.email` es opcional y no es único).

## Inicialización, scripts y seeds

Las bases se reinicializaron desde cero el 2026-11-05 y no tienen datos
viejos. Secuencia (probada):

```powershell
docker compose --profile init down -v          # borra volúmenes tpoingdatosii_* y el contenedor neo4j-init
docker compose up -d postgres mongodb neo4j     # PG y Mongo corren sus init en volúmenes nuevos
docker compose --profile init up --force-recreate neo4j-init  # Neo4j NO se inicializa en un up común
.\scripts\seed-envio-prueba.ps1   # TEST-ENV-001..003, clientes 9001-9003, terceros 9101-9104 (PG + Neo4j)
.\scripts\seed-analitica.ps1      # 24 envíos TEST-HIST-*, cliente 9004, terceros 9105-9107 (PG + Neo4j + MongoDB)
.\scripts\seed-mensajes.ps1       # 13 mensajes TEST-MSG-* (MongoDB)
.\scripts\seed-usuarios-sesiones.ps1  # usuarios 9201-9204 y sesiones 9001-9005 (PostgreSQL)
```

- `migrate-postgres.ps1` reaplica `init-postgres.sql` completo sobre una base
  existente (es la única migración; idempotente, incluye los `DROP` de las
  tablas retiradas y la unificación de clientes).
- `init-mongodb.js` corre solo al crear el volumen.
- Los `.ps1` tienen fijos el usuario `postgres` y la base `tpo_logistica`
  (coinciden con el `.env`). Copian con `docker cp` y usan `psql -f` /
  `cypher-shell -f` / `mongosh --file` porque canalizar `Get-Content` en
  PowerShell 5.1 corrompía acentos.
- En Git Bash, `docker exec` con rutas `/tmp/...` necesita
  `MSYS_NO_PATHCONV=1`.
- Contraseña de prueba de los usuarios del seed: comentario en
  `seed-usuarios-sesiones.sql`.
- Patrones deliberados del seed histórico: el cliente 9002 siempre se atrasa
  hacia Portugal; Rosario -> Santos concentra atrasos e incidentes; Chile y
  Miami son puntuales; el operador 9104 acumula demoras; un pico de 7,5 °C en
  `TEST-HIST-015` no supera la regla pero es anomalía.
- Solo hay particiones de `factura`/`pago` para 2026 y 2027.

## Pruebas

```powershell
.\mvnw.cmd test                                  # unitarias (sin Docker)
.\mvnw.cmd -DrunIntegrationTests=true test       # con las tres bases y los seeds cargados
```

Última validación (2026-11-06, sobre las bases recreadas desde cero con los
scripts de init y los cuatro seeds): 110 pruebas, 0 fallos, 0 errores, 0
omitidas. Las de integración se omiten solas si falta su seed y borran lo que
crean. El cierre mensual se prueba en `FinanzasIntegrationTest`. `mvnw package` genera
`dependency-reduced-pom.xml`, que no se versiona.

## Pendientes y fallas de diseño abiertas

1. Historial de estados de envíos.
2. Validar disponibilidad de contenedores para no asignarlos a dos envíos
   activos.
3. G18: `TEST-CONT-001` y `TEST-CONT-003` no tienen sensor GPS.
4. G19: las reglas de prueba rigen desde que se cargan, por lo que
   `Procesar alertas` no evalúa lecturas históricas.
5. Requisitos sin cubrir tras el retiro de los facturables: "Solicitud de
   reportes" (sección 2) y "Reportes operativos y analíticos parametrizados
   (facturables)" (sección 4).
6. Referencias al nombre viejo `condiciones_necesarias_para_promocionar.md` en
   `AGENTS.md`, README y otros documentos.

Resueltos el 2026-11-06: G14 (zona horaria única, `config/Fechas`:
PostgreSQL en hora de Argentina, MongoDB convertido a esa hora; seeds de
MongoDB con `-03:00`; JVM y pruebas con `America/Argentina/Buenos_Aires`) y G17
(costos por tramo separados). Resueltos el 2026-11-05: ABM de sesiones; G6 (índice sin campo `pais`); G13
(`tipo_persona = 'NATURAL'`); restos en la base local (factura 168, tercero 4,
nodos huérfanos), eliminados al reinicializar.

## Estado del repositorio

- Último commit: `d502471` (ABM de sesiones y retiro de los facturables).
- Sin commitear: todo el recorte del modelo (clases, tablas, colecciones,
  migraciones, `requirements.txt`), la unificación de `cliente` en `tercero`,
  el cierre mensual sin tabla, `analisis_modelo_sin_uso.md` y la
  documentación. También el renombre de los requisitos a `Requerimientos.md` y
  el `.docx` agregado por el usuario.

## Al retomar

1. Iniciar Docker Desktop y verificar los tres contenedores (`docker ps`).
2. Ejecutar `.\mvnw.cmd -DrunIntegrationTests=true test`.
3. Mantener PostgreSQL como fuente de verdad y Neo4j como proyección.
4. No mezclar la administración de contenedores y sensores con el ABM de envíos.
5. Antes de cambiar lógica de negocio, revisar `Requerimientos.md` y confirmar
   si el cambio afecta el alcance.
