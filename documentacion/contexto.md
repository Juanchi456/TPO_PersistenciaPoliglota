# Contexto para retomar el trabajo

Proyecto académico de persistencia políglota para logística e IoT, con
interfaz de terminal, en `C:\Proyectos UADE\TPO Ing Datos II`.

Última actualización: 2026-11-06. Están implementadas todas las correcciones
de `correcciones.md` (finanzas, monitoreo y analítica) y la revisión de cabos
sueltos posterior. Nada de lo hecho desde el commit `f33d5d5` está commiteado
(ver "Estado del repositorio").

## Reglas del proyecto (ver `AGENTS.md`)

- Todo se resuelve desde la terminal (`MenuPrincipal.java`).
- Sin arquitectura de eventos ni manejo de idempotencia ni sagas: cuando una
  operación usa varios motores, se ejecutan uno tras otro y se combinan en
  memoria.
- Debe cumplir cada requisito de `documentacion/Requerimientos.md` (antes
  `condiciones_necesarias_para_promocionar.md`; `AGENTS.md` todavía usa el
  nombre viejo).
- Si se detecta una falla de diseño, se comunica (se identifican como G1..G20;
  las abiertas están en "Pendientes y fallas de diseño abiertas").
- No imprimir ni copiar credenciales del `.env`.
- Preferencias del usuario: decisiones de diseño con recomendación y
  confirmación antes de cambios de alcance; tablas legibles en la terminal
  (nunca imprimir documentos JSON ni `toString` de objetos); bases locales solo
  con datos de los seeds (las pruebas borran lo que crean).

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
- **Zona horaria única** (`config/Fechas`, G14): PostgreSQL guarda `TIMESTAMP`
  sin zona en hora de Argentina; MongoDB guarda instantes y toda conversión
  pasa por `Fechas.local(Date)` / `Fechas.instante(LocalDateTime)`. `Main` fija
  `America/Argentina/Buenos_Aires` como zona de la JVM y `pom.xml` la pasa a
  las pruebas (`-Duser.timezone`). Los seeds de MongoDB escriben fechas con
  `-03:00`. En pantalla no se muestra "(UTC)".

## Documentación

- `Requerimientos.md`: requisitos y estado de implementación por sección.
- `correcciones.md`: correcciones pedidas el 2026-11-06, con una nota de estado
  al principio (todas implementadas; el detalle está en este documento).
- `flujo_generacion_envio.md`: flujo detallado de alta de envíos.
- `README.md`: arquitectura, inicialización, seeds y pruebas.
- `implementacion_pol_glota.md`: entidades y comandos por motor.
- Históricos, superados por el modelo actual: `requerimientos_tp.md`, el
  enunciado (`.pdf` y `.md`) y un `.docx` de condiciones agregado por el
  usuario. Las fórmulas de analítica y el análisis del recorte del modelo
  (antes en documentos aparte, ya borrados) quedan resumidos acá.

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
salir del menú (los ABM usan `repetirCrud`, que acepta opciones extra). Los
valores categóricos se eligen de listas numeradas (enums). Fechas en formato
`AAAA-MM-DD`. Todos los listados son tablas (`ConsoleUtils.printTable`): los
de MongoDB (alertas, incidentes, lecturas, posiciones GPS) y los de entidades
relacionales (clientes, terceros, usuarios, reglas, contenedores con sus
sensores, envíos y, a pedido, sus tramos).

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
  sus sesiones en la misma transacción. Fechas con `LOCALTIMESTAMP`.
- Contenedores con sus sensores (`AbmContenedoresService`), separado del ABM de
  envíos. Cada contenedor debe tener un sensor GPS. `[3] > [5] > [5]` retira
  un sensor: cierra su vínculo (`contenedor_sensor.fecha_hasta`, motivo), lo
  deja `INACTIVO` y el simulador deja de generar sus lecturas (solo usa
  sensores vinculados), así que no abre incidentes; no se puede retirar el
  único GPS. Modificar un contenedor reemplaza solo los vínculos vigentes y
  conserva el historial.
- Envíos: alta con `GenerarEnvioService` (finanzas en la misma transacción de
  PostgreSQL y luego proyección en Neo4j); modificación y baja lógica en
  `AbmEnviosService`. Cada tramo pide origen y destino **con su país**
  (`tramo.origen_pais`, `destino_pais`; el formulario propone el país del
  envío y el destino del tramo anterior) y el **costo del operador y del
  proveedor** (`costo_operador`, `costo_proveedor`; `tramo.costo` es la suma,
  con CHECK). `EnvioValidator` exige países y que cada tercero asignado tenga
  costo > 0 (y que no haya costo sin tercero).
- Reglas de monitoreo: ABM en `[5] > [2]`.

### 2. Cuentas corrientes, facturación y finanzas — menú `[4]`

`[1]` listar cuentas, `[2]` mi cuenta corriente, `[3]` movimientos, `[4]`
registrar cobro de un cliente, `[5]` registrar pago a proveedor/operador,
`[6]` cierre mensual de proveedores y operadores (`FinanzasService`,
`JdbcFinanzasRepository`, DTOs en `model/dto/finanzas`).

- **Saldos con signo** desde el punto de vista de la empresa: positivo = a
  favor (nos deben), negativo = en contra (debemos). `DEBITO` suma y `CREDITO`
  resta. Cliente: factura = DEBITO, cobro = CREDITO. Proveedor / operador:
  servicio contratado = CREDITO, pago = DEBITO. No hay `CHECK (saldo >= 0)`.
  Las pantallas muestran `+1500.00` / `-200.00` y "A FAVOR / EN CONTRA /
  SALDADA".
- **Costos por tramo (G17)**: cada tercero recibe solo su parte del tramo. El
  desempeño de terceros también usa la parte de cada uno. Los seeds reparten
  60 % operador / 40 % proveedor.
- **Cobros**: `pago.tipo_pago = 'COBRO'`, opcionalmente imputados a una factura
  (la pantalla lista las pendientes). No pueden superar lo que debe el cliente
  ni lo pendiente de la factura; la factura pasa a `Pagado` al quedar saldada.
  Los pagos a terceros piden el tipo (proveedor u operador) y no pueden superar
  lo adeudado.
- **Cuenta propia** = suma de todas las cuentas, por tipo y neta (aviso si es
  negativa).
- **Cierre mensual**: por proveedor y operador, contratado, pagado, saldo del
  período y saldo al cierre; se calcula sobre `movimiento_cuenta` y no se
  guarda.
- La **solicitud de reportes facturables** se retiró del alcance a pedido del
  usuario.

### 3. Monitoreo, IoT y seguimiento — menú `[5]`

`[1]` simular lecturas, `[2]` ABM de reglas, `[3]` procesar lecturas, `[4]`
gestionar alertas activas, `[5]` gestionar incidentes sin resolver (`ABIERTO`
y `EN_TRATAMIENTO`), `[6]` consultas por contenedor (sensores, lecturas,
alertas, incidentes, recorrido GPS), `[7]` seguimiento de envío por tramos.

- Lecturas en `LecturasIoT` con GeoJSON `Point`; `id_envio` se resuelve por
  fecha en `envio_contenedor`. Cada lectura guarda el estado del sensor
  (`sensor.estado`, tomado de PostgreSQL).
- **Simulador** (`SimuladorIoTService`): genera N rondas, 1 minuto entre
  rondas, para los sensores vinculados a contenedores activos; continúa desde
  la última posición GPS conocida del contenedor. Las lecturas de sensores en
  `ERROR`/`INACTIVO` llevan calidad `SENSOR_CON_FALLA`. Después de guardar en
  MongoDB registra en PostgreSQL la última lectura de cada sensor
  (`sensor.fecha_ultima_lectura`, `bateria_actual`; solo si es más reciente) y
  procesa las lecturas.
- **Alertas**: las generan solo las reglas, una por lectura y regla (índice
  único `Alertas.id_alerta`), solo para lecturas de sensores que funcionan.
  Guardan `id_envio`.
- **Incidentes**: no salen de las alertas. Una lectura con el sensor en
  `ERROR` o `INACTIVO` abre un incidente `SENSOR_EN_ERROR` / `SENSOR_INACTIVO`
  (severidad `ALTA`, `id_lectura_origen`); las lecturas siguientes con la misma
  falla se asocian al incidente sin resolver del sensor
  (`LecturasIoT.id_incidente`). Si se resuelve y la falla sigue, se abre otro.
  Los incidentes operativos (demoras, daños, clima) vienen de los seeds.
- **Recorrido y última posición**: usan solo lecturas de sensores GPS.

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
- `[7]` mira **hacia atrás, por tramo**: agrupa los tramos por
  `origen_pais -> destino_pais` del tramo (por ejemplo Argentina -> Brasil) y
  muestra tramos atrasados, alertas e incidentes ocurridos mientras un envío
  los recorría; permite ver el detalle de una ruta.
  `puntaje = 0,6 x tasa de atraso + 0,4 x min(1, eventos graves por tramo
  iniciado)`, con los cortes de nivel de `[6]`. Con los seeds, Argentina ->
  Brasil queda primero (ALTO).

Definiciones acordadas:

- **Ruta** en `[2]`, `[8]` y `[11]` = `origen (pais) -> destino (pais)` del
  envío; en `[7]`, la de cada tramo.
- **Incidente sin resolver** = `ABIERTO` o `EN_TRATAMIENTO`; **grave** =
  severidad `ALTA` o `CRITICA`.
- **Demorado** = estado `DEMORADO`, entregado después de lo planificado o
  activo con la entrega planificada vencida.
- **Estado** en el promedio de incidentes = estado del envío.
- **Anomalía de temperatura** = |z| >= umbral (2 por defecto) respecto de la
  media y el desvío de cada sensor en el período (`$setWindowFields`); se cruza
  con `Alertas` para mostrar lo que las reglas fijas no detectaron.
- **Atribución de eventos a tramos** (`[5]` y `[7]`): cada incidente o alerta
  cuenta para el tramo de su envío cuya ventana [salida real, llegada real]
  (abierta si sigue en viaje) contiene su fecha; los demás se informan como
  "sin tramo".
- **Desempeño**: un tramo está a tiempo si llega antes o en la fecha estimada.
- **Predicción fija `FIJO-v1`**:
  `probabilidad = 0,7 x tasa histórica de atraso + 0,3 x riesgo operativo`.
  Tasa por cliente y país (o solo país si el cliente tiene menos de 2
  entregas); riesgo operativo 0,2 por incidente sin resolver (máx. 1); envío ya
  demorado = 1. Niveles: BAJO < 0,30 <= MEDIO < 0,60 <= ALTO.

Código: `AnaliticaService`, `ReportesService`, `RedRelacionesService`,
`PrediccionService`; repositorios `JdbcAnaliticaRepository`,
`MongoTelemetriaAnaliticaRepository`, `Neo4jRedRelacionesRepositoryImpl`,
`MongoPrediccionRepository`; DTOs en `model/dto/analitica`. `tramosConRuta` y
`eventosDeEnvios` son métodos `default` de las interfaces (lanzan
`UnsupportedOperationException` en los fakes de prueba que no los usan).

### 5. Comunicación (mensajería) — menú `[7]`

`[1]` conversaciones existentes; `[2]` elegir tipo de parte e ID, ver el
historial y escribir; `[3]` envío masivo a todos los de un tipo. Lo escrito se
guarda como `ENVIADO`; los `RECIBIDO` solo vienen del seed. `MensajeriaService`
valida en PostgreSQL que la parte exista con ese rol y esté activa; los
mensajes van a MongoDB `Mensajes`.

## Modelo de datos

```text
Neo4j:
(:Cliente)-[:SOLICITA]->(:Envio)-[:USA]->(:Contenedor)-[:TIENE_SENSOR]->(:Sensor)
(:Envio)-[:TIENE_TRAMO {orden}]->(:Tramo)-[:REALIZADO_POR]->(:Tercero)   operador
                                         -[:PROVISTO_POR]->(:Tercero)    proveedor
```

Los nodos `Tramo` tienen origen, destino, países, `costo`, `costo_operador` y
`costo_proveedor` (en la aplicación y en los seeds).

PostgreSQL (21 tablas con particiones): `rol`, `tercero`, `tercero_rol`,
`usuario`, `sesion`, `envio`, `envio_contenedor`, `contenedor`,
`contenedor_sensor`, `sensor`, `tramo`, `regla_monitoreo`, `cuenta_corriente`,
`movimiento_cuenta`, `factura` y `pago` (particiones 2026 y 2027),
`factura_detalle`.

MongoDB: `LecturasIoT`, `Alertas`, `Incidentes`, `PrediccionesRiesgo`,
`Mensajes`.

Catálogos (enums): `TipoContenedor`, `EstadoContenedor`, `TipoSensor`,
`EstadoSensor` (`ACTIVO`, `INACTIVO`, `ALERTA`, `ERROR`), `EstadoEnvio`
(`PENDIENTE`, `PREPARANDO`, `EN_TRANSITO`, `DEMORADO`, `ENTREGADO`,
`CANCELADO`), `PrioridadEnvio` (`NORMAL`, `ALTA`, `URGENTE`), `MedioTransporte`
(`CAMION`, `BARCO`, `AVION`, `TREN`), `Estado`, `TipoPersona`, `RolUsuario`,
`EstadoSesion`.

### Recorte del modelo (2026-11-05)

Eliminado: 32 clases Java sin uso; tablas `ubicacion`, `vehiculo`,
`tramo_vehiculo`, `sensor_estado_historial`, `solicitud_reporte`,
`cierre_mensual_proveedor` y `cliente` (unificada en `tercero`); colecciones
`Chats`, `EventosLogisticos` y `Reportes`; restricciones e índices de Neo4j
sin nodos; migraciones sueltas y `requirements.txt`.

Decidido **mantener como está** (no reabrir sin que lo pida el usuario):

- tabla `rol`;
- `factura.estado` (`Pendiente`, o `Pagado` cuando los cobros imputados la
  saldan) y `factura.periodo`;
- `pago.id_factura`/`fecha_emision_factura` (solo en cobros imputados a una
  factura);
- `factura_detalle`;
- subdocumento `LecturasIoT.sensor`;
- `cuenta_corriente.id_cliente` y `factura.id_cliente` (repiten `id_tercero`);
- nodos `Contenedor`/`Sensor` en Neo4j: nadie los lee, pero los requisitos
  piden proyectar los nodos maestros y las relaciones operativas.

Al unificar `cliente` se perdió la restricción de email único y obligatorio
que tenía esa tabla (`tercero.email` es opcional y no es único).

## Inicialización, scripts y seeds

Recrear desde cero (borra todos los datos; probado el 2026-11-06):

```powershell
docker compose --profile init down -v          # borra volúmenes tpoingdatosii_* y el contenedor neo4j-init
docker compose up -d postgres mongodb neo4j     # PG y Mongo corren sus init en volúmenes nuevos
docker compose --profile init up --force-recreate neo4j-init  # Neo4j NO se inicializa en un up común
.\scripts\seed-envio-prueba.ps1   # TEST-ENV-001..003, clientes 9001-9003, terceros 9101-9104 (PG + Neo4j + MongoDB)
.\scripts\seed-analitica.ps1      # 24 envíos TEST-HIST-*, cliente 9004, terceros 9105-9107 (PG + Neo4j + MongoDB)
.\scripts\seed-mensajes.ps1       # 13 mensajes TEST-MSG-* (MongoDB)
.\scripts\seed-usuarios-sesiones.ps1  # usuarios 9201-9204 y sesiones 9001-9005 (PostgreSQL)
```

- Sin `--profile init` en el `down`, el contenedor `neo4j-init` queda
  apuntando a la red borrada y el `up` siguiente falla.
- `init-postgres.sql` solo crea lo que no existe. `migrate-postgres.ps1`
  actualiza una base existente: aplica `init-postgres.sql` y luego
  `migrate-postgres.sql` (costos y países por tramo, saldos con signo; reparte
  costos viejos 60/40). Ambos idempotentes. Los movimientos anteriores usaban
  otra convención de signos: después de migrar, volver a cargar los seeds.
- `init-mongodb.js` corre solo al crear el volumen (índices de incidentes por
  sensor y de lecturas pendientes de asociar).
- **Seeds de envíos actuales**: 5 sensores TEST-SENS-* (cada contenedor con su
  GPS: `TEST-SENS-002`, `-004`, `-005`; G18 resuelto). `TEST-SENS-003`
  (HUMEDAD) está en `ERROR`: `seed-envio-prueba-mongodb.js` carga 85 lecturas
  cada 6 horas y el incidente abierto `TEST-ENV-INC-003-SENSOR`; al simular, sus
  lecturas nuevas se asocian a ese incidente. Hay dos cobros de prueba
  (parcial de TEST-ENV-001 y total de TEST-ENV-003, que queda `Pagado`) y un
  pago de 200 al proveedor 9101.
- **Seed histórico**: tramos con países (la escala antes de un barco o avión
  queda en el país de origen) y costos 60/40. Tres envíos tienen una falla del
  sensor GPS (`ERROR` resuelta en TEST-HIST-006 y -008, `INACTIVO` abierta en
  -022) que abre sus incidentes; los picos de temperatura generan alertas.
  Patrones deliberados: el cliente 9002 siempre se atrasa hacia Portugal;
  Rosario -> Santos concentra atrasos e incidentes; Chile y Miami son
  puntuales; el operador 9104 acumula demoras; un pico de 7,5 °C en
  `TEST-HIST-015` no supera la regla pero es anomalía.
- `sincronizar-ultima-lectura.ps1` (lo llaman los dos seeds con lecturas)
  registra en `sensor` la última lectura de cada sensor según MongoDB.
- Los `.ps1` tienen fijos el usuario `postgres` y la base `tpo_logistica`
  (coinciden con el `.env`). Copian con `docker cp` y usan `psql -f` /
  `cypher-shell -f` / `mongosh --file` porque canalizar `Get-Content` en
  PowerShell 5.1 corrompe acentos.
- Contraseña de prueba de los usuarios del seed: comentario en
  `seed-usuarios-sesiones.sql`.
- Solo hay particiones de `factura`/`pago` para 2026 y 2027.

Notas para trabajar en este entorno (Windows):

- En Git Bash, `docker exec` con rutas `/tmp/...` necesita
  `MSYS_NO_PATHCONV=1`.
- Consultas de mongosh o Cypher con `$` o paréntesis: escribirlas en un archivo
  y ejecutarlas con `--file` / `-f`; pasadas por `--eval` desde PowerShell o
  `sh -c` se rompen las comillas.
- `Set-Content` de PowerShell 5.1 agrega BOM y rompe la compilación de Java.
- Ejecutar la aplicación con entrada por tubería desde PowerShell: la primera
  línea llega con BOM, así que conviene empezar con una línea descartable.

## Pruebas

```powershell
.\mvnw.cmd test                                  # unitarias (sin Docker)
.\mvnw.cmd -DrunIntegrationTests=true test       # con las tres bases y los seeds cargados
```

Última validación (2026-11-06, bases con los cuatro seeds): 111 pruebas, 0
fallos, 0 errores, 0 omitidas. Las de integración se omiten solas si falta su
seed y borran lo que crean (incluida `PrediccionIntegrationTest`, que borra
las predicciones que guarda). Pruebas nuevas del 2026-11-06:
`FinanzasServiceTest`, `FinanzasIntegrationTest` (saldos, cobros, pagos y
cierre mensual), `MonitoreoIncidentesIntegrationTest`,
`RetiroSensorIntegrationTest` (retiro y última lectura) y riesgos por tramo en
`AnaliticaCrossDbServiceTest` y `AnaliticaIntegrationTest`.
`dependency-reduced-pom.xml` (de `mvnw package`) está en `.gitignore`.

## Pendientes y fallas de diseño abiertas

1. Estado de sensor `ALERTA`: el requisito "Alertas de estado de los
   sensores" pide generar una alerta cuando un sensor está en un estado de
   alerta; hoy `ALERTA` no genera nada (solo `ERROR`/`INACTIVO` abren
   incidentes).
2. Lecturas "cada X minutos": el plan de `Requerimientos.md` pide simular a
   intervalo configurable; el simulador usa 1 minuto fijo entre rondas y las
   genera todas juntas.
3. Historial de estados de envíos.
4. Validar disponibilidad de contenedores para no asignarlos a dos envíos
   activos (hoy no hay casos en los datos).
5. G19: las reglas de prueba rigen desde que se cargan, por lo que procesar
   lecturas no evalúa lecturas históricas.
6. Requisitos sin cubrir tras el retiro de los facturables: "Solicitud de
   reportes" (sección 2) y "Reportes operativos y analíticos parametrizados
   (facturables)" (sección 4).
7. `AGENTS.md` usa el nombre viejo `condiciones_necesarias_para_promocionar`.

Resueltos el 2026-11-06: correcciones de finanzas, monitoreo y analítica; G14
(zona horaria única); G17 (costos por tramo separados); G18 (sensores GPS y
lecturas de los envíos TEST-ENV-*); última lectura de los sensores; retiro de
sensores; listados en tablas; recorrido GPS solo con sensores GPS; seeds de
Neo4j con costos y países; migración de PostgreSQL. Resueltos el 2026-11-05:
ABM de sesiones; G6; G13.

## Estado del repositorio

- Rama `main`. Último commit: `f33d5d5` (logging de la aplicación).
- Sin commitear: el recorte del modelo y la documentación del 2026-11-05 (con
  documentos borrados por el usuario y cambios suyos en `.gitignore`,
  `AGENTS.md` y `README.md`), y todo lo del 2026-11-06. Conviene decidir con el
  usuario si va en uno o varios commits.

## Al retomar

1. Iniciar Docker Desktop y verificar los tres contenedores (`docker ps`).
2. Ejecutar `.\mvnw.cmd -DrunIntegrationTests=true test` (111 pruebas).
3. Mantener PostgreSQL como fuente de verdad y Neo4j como proyección.
4. No mezclar la administración de contenedores y sensores con el ABM de envíos.
5. Antes de cambiar lógica de negocio, revisar `Requerimientos.md` y confirmar
   si el cambio afecta el alcance.
6. Después de probar en la aplicación (simulaciones, altas), dejar las bases
   solo con datos de los seeds.
