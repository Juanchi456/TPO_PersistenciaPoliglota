# Persistencia Políglota en Plataforma de Logística mediante IoT
**UADE - Facultad de Ingeniería y Ciencias Exactas**  
**Materia:** Ingeniería de Datos II (2° Cuatrimestre)  
**Documento base:** [TPO_Ingenieria_de_Datos_II.md](file:///c:/Proyectos%20UADE/TPO%20Ing%20Datos%20II/TPO_Ingenieria_de_Datos_II.md) (procesado a partir del PDF original mediante la skill `markitdown`).

---

## 🏗️ 1. Motores de Bases de Datos (Docker)

Siguiendo el diseño del documento técnico del TPO, los tres motores se ejecutan en Docker sobre los puertos estándar:

| Motor | Tipo | Contenedor | Puerto(s) | Credenciales por defecto | Caso de uso principal |
|---|---|---|---|---|---|
| **PostgreSQL** | Relacional | `postgres_relacional` | `5432` | Configuradas mediante `.env` (DB: `tpo_logistica`) | Clientes, Usuarios, Facturación, Pagos, Cuentas Corrientes (ACID) |
| **MongoDB** | Documental | `mongodb_nosql` | `27017` | Configuradas mediante `.env` | Lecturas IoT de sensores, Alertas, Incidentes, Predicciones de riesgo, Mensajes |
| **Neo4j** | Grafos | `neo4j_nosql` | `7474` (HTTP), `7687` (Bolt) | Configuradas mediante `.env` | Red de relaciones (Cliente, Envío, Tramo, Tercero, Contenedor, Sensor) |

> Todos los motores ya se encuentran levantados y verificados con conectividad activa.

---

## 💻 2. Entorno y Dependencias Locales (Instaladas en la Computadora)

A diferencia de los motores de bases de datos, **las dependencias y paquetes para compilar y ejecutar la aplicación están instaladas 100% en la computadora local**, sin utilizar contenedores para la app:

### Dependencias Java (Maven)
- **Java Runtime & SDK:** OpenJDK 21 (`C:\Users\Juanchi\.jdks\jbr-21.0.11`).
- **Maven Wrapper:** Apache Maven 3.9.6 portable incluido en el proyecto (`mvnw.cmd` / `mvnw`).
- **Librerías instaladas en `.m2` local:**
  - `org.postgresql:postgresql:42.7.3` (Driver JDBC oficial de PostgreSQL)
  - `org.mongodb:mongodb-driver-sync:5.1.1` (Driver oficial síncrono de MongoDB)
  - `org.neo4j.driver:neo4j-java-driver:5.20.0` (Driver oficial Bolt de Neo4j)
  - `com.fasterxml.jackson.core:jackson-databind:2.17.1` (Serialización / parsing JSON)
  - `ch.qos.logback:logback-classic:1.5.6` y `org.slf4j:slf4j-api` (Logging profesional en consola)

El proyecto no tiene código Python. `TPO_Ingenieria_de_Datos_II.md` se generó
una sola vez desde el PDF con `markitdown`.

---

## 📁 3. Estructura de Archivos del Proyecto

```text
├── docker-compose.yml              # Definición de contenedores (PostgreSQL, MongoDB, Neo4j)
├── Dockerfile                      # Imagen multi-stage para empaquetado y variables de entorno
├── pom.xml                         # Configuración de dependencias Maven Java 21
├── mvnw.cmd / mvnw                 # Maven Wrapper (ejecución sin requerir Maven global)
├── run.ps1 / run.bat               # Scripts de ejecución rápida en terminal
├── TPO Ingeniería de Datos II.pdf  # PDF original de la consigna
├── TPO_Ingenieria_de_Datos_II.md   # Especificación en Markdown generada con markitdown
├── src/
│   └── main/
│       ├── java/com/uade/tpo/
│       │   └── Main.java           # Esqueleto base de entrada
│       └── resources/
│           ├── application.properties # Parámetros de conexión a localhost
│           └── logback.xml            # Configuración de salida limpia de logs
```

---

## 🚀 4. Formas de Ejecutar la Base

## 🧩 5. ABM de maestros y fuentes de verdad

Los ABM de clientes, usuarios, proveedores y operadores logísticos utilizan
repositorios JDBC sobre PostgreSQL como fuente de verdad. Los clientes,
proveedores y operadores se proyectan secuencialmente en Neo4j para consultas
de relaciones; usuarios permanecen exclusivamente en PostgreSQL por tratarse
de datos administrativos y credenciales. MongoDB queda reservado para
telemetría, alertas, incidentes, predicciones y mensajería.

Clientes, proveedores y operadores comparten la tabla `tercero`; el rol
comercial está en `tercero_rol` (`CLIENTE`, `PROVEEDOR`,
`OPERADOR_LOGISTICO`). `id_cliente` en `usuario`, `cuenta_corriente`, `factura`
y `envio` es una FK a `tercero(id_tercero)`.

El caso de uso se obtiene con `AbmMaestrosService.fromDatabase()`. Las bajas
son lógicas (`estado = INACTIVO`) para preservar referencias históricas.

### Sesiones activas

`[3] ABM > [7] Sesiones activas` (`SesionService`, solo PostgreSQL, tabla
`sesion`):

- Alta: iniciar sesión con email y contraseña (SHA-256). Solo usuarios
  `ACTIVO`, y como máximo una sesión `ACTIVA` por usuario (también lo garantiza
  el índice único parcial `ux_sesion_activa_usuario`).
- Listado de sesiones activas e historial por usuario, con su duración.
- Baja: cerrar una sesión (`CERRADA`) o todas las de un usuario.
- Modificación: expirar las sesiones abiertas hace más de N horas
  (`EXPIRADA`, 8 h por defecto).
- Dar de baja o desactivar un usuario cierra sus sesiones activas en la misma
  transacción.

Las fechas de inicio y fin las pone PostgreSQL (`LOCALTIMESTAMP`, en la zona
horaria de la sesión JDBC).
Cada operación que modifica PostgreSQL debe completarse antes de actualizar la
proyección Neo4j, sin implementar una arquitectura de eventos.

El ABM de contenedores se ejecuta desde `ABM > Contenedores` y administra el
contenedor junto con sus sensores y asociaciones. PostgreSQL persiste ese
agregado y Neo4j proyecta las relaciones `Contenedor-Sensor`.

La generación de envíos se ejecuta mediante el caso de uso
`GenerarEnvioService`, accesible desde `ABM > Envios` únicamente como punto de
entrada de la terminal. El caso de uso valida el cliente, los contenedores,
los tramos y las asignaciones opcionales de proveedores y operadores
logísticos; luego persiste el agregado operativo en PostgreSQL y actualiza la
proyección en Neo4j. No crea ni modifica contenedores o sensores. El
`AbmEnviosService` conserva las operaciones de consulta, modificación y baja
lógica (`CANCELADO`).

Antes de iniciar Docker, copiar `.env.example` como `.env` y reemplazar los
valores de ejemplo por credenciales locales:

```powershell
Copy-Item .env.example .env
```

Los scripts de esquema se encuentran en `scripts/`. PostgreSQL y MongoDB los
ejecutan automáticamente la primera vez que se crean sus volúmenes. Neo4j se
inicializa mediante el perfil `init`:

```powershell
docker compose --profile init up neo4j-init
```

Si los volúmenes ya existían, los scripts automáticos de PostgreSQL y MongoDB
no se vuelven a ejecutar; en ese caso deben aplicarse con sus clientes o
recrear únicamente los volúmenes de desarrollo.

Para actualizar una instalación existente sin perder datos, ejecutar:

```powershell
.\scripts\migrate-postgres.ps1
```

El script aplica `init-postgres.sql` completo. Es idempotente: crea lo que
falta (tablas, columnas, restricciones, índices, particiones 2027 y reglas de
prueba), repara datos de versiones anteriores y borra las tablas retiradas del
modelo. Es la única migración de PostgreSQL.

En MongoDB, `init-mongodb.js` solo corre al crear el volumen. Las colecciones
retiradas (`Chats`, `EventosLogisticos`, `Reportes`) deben borrarse a mano en
volúmenes existentes.

En Neo4j, `scripts/init-neo4j.cypher` ya no crea un grafo de demostración y
elimina el que crearon versiones anteriores. Lo aplica el servicio
`neo4j-init`, que solo corre con `docker compose --profile init up neo4j-init`
(no en un `docker compose up` común).

### Datos de prueba para generar un envío

Para cargar un cliente, un proveedor, un operador, un contenedor refrigerado y
un sensor de temperatura en PostgreSQL y proyectarlos en Neo4j, ejecutar desde
PowerShell:

```powershell
.\scripts\seed-envio-prueba.ps1
```

El script usa las credenciales de los contenedores y copia los archivos con
`docker cp`: canalizar `Get-Content` hacia `docker exec` en Windows PowerShell
5.1 recodifica el texto y corrompe acentos y eñes (por ejemplo, `España`).

El script es idempotente y carga tres envíos completos con sus efectos
financieros. Utiliza estos datos:

| Dato | Valor |
|---|---|
| Clientes | `9001`, `9002`, `9003` |
| Envíos | `TEST-ENV-001`, `TEST-ENV-002`, `TEST-ENV-003` |
| Contenedores | `TEST-CONT-001`, `TEST-CONT-002`, `TEST-CONT-003` |
| Proveedores | `9101`, `9103` |
| Operadores logísticos | `9102`, `9104` |
| Sensores | `TEST-SENS-001`, `TEST-SENS-002`, `TEST-SENS-003` |

Además, crea seis tramos, tres facturas, detalles de factura, cuentas
corrientes, débitos por envío/tramo y un pago de prueba con su crédito.

La proyección en Neo4j (`seed-envio-prueba-neo4j.cypher`) se ejecuta en el
mismo script, después del seed de PostgreSQL.

La proyección es idempotente y crea los clientes, terceros, contenedores,
sensores, envíos, tramos y relaciones `SOLICITA`, `USA`, `TIENE_SENSOR`,
`TIENE_TRAMO`, `REALIZADO_POR` y `PROVISTO_POR`.

### Usuarios y sesiones de demostración

```powershell
.\scripts\seed-usuarios-sesiones.ps1
```

Crea los usuarios 9201 (ADMINISTRADOR), 9202 y 9203 (EMPLEADO) y 9204
(EMPLEADO inactivo), todos con la contraseña de prueba indicada en
`seed-usuarios-sesiones.sql`, y las sesiones 9001-9005: dos activas (la 9002
lleva 30 h abierta, para probar la expiración) y tres cerradas o expiradas.
Es idempotente: restaura esas sesiones y cierra las que se hayan abierto desde
la terminal para esos usuarios. Requiere el esquema actualizado
(`migrate-postgres.ps1`).

### Conversaciones de demostración (mensajería)

```powershell
.\scripts\seed-mensajes.ps1
```

Carga en MongoDB (`Mensajes`) conversaciones fijas con los clientes 9001 y
9002, el proveedor 9103 y el operador 9104 (requiere los datos de
`seed-envio-prueba.ps1`). Es idempotente para los mensajes `TEST-MSG-*`.
En la terminal, `[7] Mensajeria` permite ver esas conversaciones y escribir
mensajes nuevos a cualquier cliente, proveedor u operador activo.

### Datos históricos para Analítica, Reportes y Predicciones

```powershell
.\scripts\seed-analitica.ps1
```

Carga en los tres motores, uno tras otro, 24 envíos `TEST-HIST-001` a
`TEST-HIST-024` (enero a noviembre de 2026): 20 entregados con fechas reales,
2 en tránsito, 1 demorado y 1 cancelado. Incluye 45 tramos con los cuatro
medios de transporte, el cliente `9004`, los proveedores `9105` y `9107`, el
operador `9106`, cinco contenedores `TEST-HIST-CONT-*` con sensores de
temperatura/humedad y GPS, facturas y movimientos de cuenta corriente.
En MongoDB genera 1404 lecturas cada 12 horas con posiciones interpoladas
entre origen y destino, 9 alertas y 11 incidentes.

Patrones deliberados: el cliente `9002` siempre se atrasa hacia Portugal, la
ruta Rosario → Santos concentra atrasos e incidentes, Chile y Miami son
puntuales, el operador `9104` (tramos marítimos) acumula las demoras y hay un
pico leve de temperatura (7,5 °C) que no supera la regla pero es una anomalía
estadística. Es idempotente y puede ejecutarse antes o después de
`seed-envio-prueba.ps1`: los saldos se recalculan a partir de los movimientos.

Luego, en `ABM > Envios`, seleccionar alta y completar, por ejemplo:

```text
ID envío: TEST-ENV-001
ID cliente: 9001
Código de seguimiento: TEST-TRACK-001
Cantidad de contenedores: 1
ID de contenedor existente: TEST-CONT-001
Cantidad de tramos: 2

Tramo 1:
  ID: TEST-TRAMO-001
  Medio: CAMION
  Operador: 9102
  Proveedor: 9101

Tramo 2:
  ID: TEST-TRAMO-002
  Medio: CAMION
  Operador: 9102
  Proveedor: 9101
```

Las fechas deben ingresarse siempre con el formato `AAAA-MM-DD`; la aplicación
las convierte internamente al inicio del día para los campos que requieren
fecha y hora. Los importes pueden completarse según las indicaciones que
muestre la terminal. Si se ingresa un valor inválido o falla una validación,
la terminal informa el error y ofrece reintentar la operación sin cerrar la
aplicación.

### Finanzas asociadas al alta

El alta del envío también ejecuta la facturación y las cuentas corrientes en
la misma transacción de PostgreSQL:

* factura emitida y detalle para el cliente por el costo total del envío;
* débito en la cuenta corriente del cliente;
* débito por obligación en la cuenta del proveedor y del operador de cada
  tramo con costo;
* registro posterior de pagos como créditos contra cuentas de proveedores u
  operadores;
* consulta de cuentas y movimientos;
* cierre mensual por proveedor y período, calculado sobre `movimiento_cuenta`
  cada vez que se pide (no se guarda);
* consulta del cierre mensual de la cuenta propia por período, con el importe
  adeudado a cada proveedor y el total a pagar.
* consulta consolidada de la cuenta corriente propia, con el saldo pendiente
  por proveedor u operador y el total adeudado.

La factura se identifica por envío y fecha de emisión, por lo que un reintento
no duplica el registro. Neo4j se actualiza únicamente después de confirmar
PostgreSQL. Las operaciones de consulta, pago y cierre están disponibles
mediante `FinanzasService`.

La solicitud de reportes facturables se implementó y luego se retiró del
alcance; la tabla `solicitud_reporte` y la colección `Reportes` se eliminaron
el 2026-11-05.

El plan de implementación del módulo de Monitoreo, IoT y Seguimiento está
documentado en
[condiciones_necesarias_para_promocionar.md](documentacion/condiciones_necesarias_para_promocionar.md),
incluyendo el formato de lecturas, el simulador automático, el ABM de reglas,
la generación de alertas e incidentes y las consultas por contenedor.
Como primer paso del plan, los estados de sensores fueron normalizados a
`ACTIVO`, `INACTIVO`, `ALERTA` y `ERROR`, y cada contenedor nuevo o modificado
debe tener al menos un sensor GPS.

La simulación inicial de lecturas IoT está disponible desde
`Menú principal > Monitoreo e IoT`. La cantidad ingresada representa rondas:
cada ronda genera una lectura para cada sensor activo de cada contenedor
activo. Algunas rondas generan alertas de temperatura simuladas para validar
el flujo; serán reemplazadas por la evaluación del ABM de reglas en el paso
siguiente.

El ABM de reglas de monitoreo está disponible desde
`Menú principal > Monitoreo e IoT > ABM reglas de monitoreo`. Permite crear,
listar, modificar y desactivar reglas con tipo de sensor, variable, operador,
umbral, unidad, severidad y vigencia.

La simulación evalúa las lecturas contra las reglas activas y vigentes. Las
lecturas que superan un umbral generan alertas idempotentes en MongoDB; las
alertas de severidad `ALTA` o `CRITICA` generan un incidente abierto. Las
consultas operativas se realizan desde `Monitoreo e IoT`: las opciones de
listado de alertas activas e incidentes activos muestran todos los registros
globales, mientras que `Consultas por contenedor` permite seleccionar primero
el contenedor y luego sensores, lecturas, alertas, incidentes o posiciones
GPS. La opción de procesar puede informar cero registros nuevos cuando las
lecturas ya fueron evaluadas; el procesamiento es idempotente y no duplica
alertas ni incidentes existentes.

La opción `Gestionar incidentes abiertos` lista los incidentes en estado
`ABIERTO` y permite cambiar su estado a `ABIERTO`, `EN_TRATAMIENTO`, `RESUELTO`
o `CERRADO`.

La opción `[4] Gestionar alertas activas` lista las alertas en estado `ACTIVA`
y permite resolverlas por ID: pasan a `RESUELTA` con `fecha_resolucion`. El
incidente que la alerta haya originado no cambia; se gestiona en `[5]`.

La opción `[7] Seguimiento de envio por tramos` lista los envíos y, para el
elegido, muestra cada tramo con origen, destino, situación, tiempos, demora e
incidentes, más la última posición GPS.

El esquema de PostgreSQL carga automáticamente reglas de prueba idempotentes de
temperatura y humedad con umbrales compatibles con la simulación. Para una
instalación existente se cargan con `.\scripts\migrate-postgres.ps1`.

### Logs

La aplicación registra con SLF4J + Logback (`src/main/resources/logback.xml`)
en `logs/tpo.log`, con un archivo por día y 14 días de historia (la carpeta se
cambia con `-Dlog.dir=...`). Por consola solo salen los errores, para no mezclar
logs con el menú.

- `INFO`: inicio y fin de la aplicación, y cada operación que escribe datos
  (ABM de clientes, proveedores, operadores y usuarios; alta, modificación y
  cancelación de envíos; pagos y cierre mensual; sesiones; mensajes y envíos
  masivos; simulación IoT, alertas e incidentes).
- `WARN`: operaciones rechazadas por validación o regla de negocio.
- `ERROR`: fallas inesperadas o de base de datos, con la traza completa.

Las pruebas usan `src/test/resources/logback-test.xml` y no escriben en
`logs/`.

### Pruebas automatizadas

Los usuarios solo pueden tener uno de estos roles:

```text
1 - EMPLEADO
2 - ADMINISTRADOR
```

La asignación del rol es obligatoria al crear o modificar un usuario. La
terminal muestra el catálogo como opciones numeradas y no permite ingresar un
ID de rol arbitrario.

Los casos unitarios del ABM se encuentran en `src/test/java`. No requieren
Docker ni conexión a bases de datos: utilizan repositories en memoria y una
proyección Neo4j espía para verificar altas, listados, modificaciones, bajas
lógicas y sincronización. Se ejecutan con:

```powershell
.\mvnw.cmd test
```

Las pruebas de integración contra los contenedores reales se ejecutan
explícitamente para no hacer depender la suite unitaria de Docker:

```powershell
.\mvnw.cmd -DrunIntegrationTests=true test
```

Estas pruebas verifican la escritura y baja lógica en PostgreSQL, la
proyección de clientes, proveedores, operadores y envíos en Neo4j, y que los
usuarios no se proyecten en Neo4j. Usan datos temporales identificables y los
eliminan al finalizar. La prueba de envíos también verifica las relaciones
entre envío, contenedor y sensor.

Para ejecutar la aplicación localmente, copiar también
`src/main/resources/application.properties.example` como
`src/main/resources/application.properties` y completar sus valores. Ambos
archivos con credenciales reales están excluidos por `.gitignore`.

### Opción 1: Con el script `run.ps1` o `run.bat`
En PowerShell:
```powershell
.\run.ps1
```
O haciendo doble clic en `run.bat`.

### Opción 2: Usando Maven Wrapper directamente
1. Iniciar los contenedores si estuvieran apagados:
   ```powershell
   docker compose up -d postgres mongodb neo4j
   ```
2. Compilar y ejecutar:
   ```powershell
   .\mvnw.cmd compile
   .\mvnw.cmd exec:java
   ```
