# Persistencia Políglota en Plataforma de Logística mediante IoT

**UADE – Facultad de Ingeniería y Ciencias Exactas**
**Materia:** Ingeniería de Datos II – 2° cuatrimestre 2026
**Trabajo Práctico Obligatorio**

Aplicación de terminal para una empresa de logística internacional que
administra envíos monitoreados con sensores IoT. Combina tres motores de base
de datos, cada uno usado para lo que mejor resuelve: PostgreSQL para la
operación transaccional y financiera, MongoDB para la telemetría y los
documentos de alto volumen, y Neo4j para la red de relaciones entre clientes,
envíos y terceros.

---

## Funcionalidades

La aplicación se maneja desde un menú principal con siete módulos:

| Menú | Módulo | Qué permite |
|---|---|---|
| `[1]` / `[2]` | Conectividad y configuración | Verificar la conexión con los tres motores y ver los parámetros en uso. |
| `[3]` | ABM | Clientes, proveedores, operadores logísticos, usuarios (roles `EMPLEADO` y `ADMINISTRADOR`), sesiones activas, contenedores con sus sensores y envíos con sus contenedores y tramos. |
| `[4]` | Cuentas corrientes y finanzas | Cuentas corrientes con saldo con signo (+ a favor, - en contra), cuenta propia (suma de clientes, proveedores y operadores), movimientos, cobros a clientes, pagos a proveedores y operadores, y cierre mensual con el total adeudado. |
| `[5]` | Monitoreo e IoT | Simulación de lecturas de sensores, ABM de reglas de monitoreo, alertas por reglas, incidentes por sensores en ERROR o INACTIVO, resolución de alertas, gestión de incidentes, consultas por contenedor (sensores, lecturas históricas, alertas, incidentes y recorrido GPS) y seguimiento de cada envío por tramos. |
| `[6]` | Analítica, reportes y predicciones | Rankings de clientes por volumen y de rutas por incidentes, anomalías de temperatura, red de relaciones, desempeño histórico, predicción de atrasos por envío, riesgos por tramo entre países (atrasos, alertas e incidentes) y reportes de envíos, tiempos, incidentes y costos. Cada opción muestra un resumen de qué representan los datos. |
| `[7]` | Mensajería | Conversaciones con cada cliente, proveedor u operador, historial de mensajes y envío masivo a todos los de un tipo. |

### Generación de un envío

Es la operación principal del negocio. Al dar de alta un envío, en una única
transacción de PostgreSQL se:

1. registra el envío con sus contenedores y tramos;
2. emite la factura al cliente;
3. carga la factura en la cuenta corriente del cliente (saldo a favor);
4. registra el servicio contratado a cada operador y proveedor de los tramos,
   cada uno por su propio costo (`costo_operador`, `costo_proveedor`), como
   saldo en contra.

Los saldos se expresan desde el punto de vista de la empresa: positivo = a favor
(el tercero nos debe), negativo = en contra (le debemos).

Una vez confirmada la transacción, el envío se proyecta en Neo4j.

### Monitoreo

Las lecturas de los sensores (temperatura, humedad, vibración, batería y
posición GPS) se guardan en MongoDB, junto con el estado del sensor.

- **Alertas**: cada lectura de un sensor que funciona se evalúa contra las
  reglas de monitoreo vigentes; las que superan un umbral generan una alerta.
- **Incidentes**: no se derivan de las alertas. Una lectura que informa el
  sensor en `ERROR` o `INACTIVO` abre un incidente (`SENSOR_EN_ERROR` o
  `SENSOR_INACTIVO`); las lecturas siguientes con la misma falla se asocian al
  incidente sin resolver de ese sensor. Los incidentes operativos (demoras,
  daños, clima) vienen cargados en la base.

El procesamiento no duplica alertas ni incidentes.

---

## Arquitectura

### Motores de base de datos

| Motor | Tipo | Responsabilidad |
|---|---|---|
| **PostgreSQL 16** | Relacional | Fuente de verdad de terceros (clientes, proveedores y operadores), usuarios, sesiones, envíos, contenedores, sensores, tramos y reglas de monitoreo. Facturación, pagos y cuentas corrientes con garantías ACID. Facturas y pagos particionados por año. |
| **MongoDB** | Documental | Lecturas IoT (con posición GeoJSON e índice geoespacial), alertas, incidentes, predicciones de riesgo y mensajes. |
| **Neo4j** | Grafos | Proyección de la red `Cliente → Envío → Tramo → Operador/Proveedor` y de contenedores y sensores, para analizar relaciones. |

Cuando una operación involucra más de un motor, los accesos se hacen uno
después del otro: primero el motor que es fuente de verdad y después las
proyecciones o consultas complementarias. Por ejemplo, el seguimiento de un
envío lee los tramos de PostgreSQL y luego los incidentes y la última posición
GPS de MongoDB.

### Aplicación

Java 21 con Maven, organizada en capas:

```text
cli  ──►  service  ──►  repository (interfaces)
                              │
                ┌─────────────┼─────────────┐
           repository/jdbc  repository/mongo  repository/neo4j
                │              │               │
           PostgreSQL       MongoDB          Neo4j
```

- **`cli`**: menús de la terminal y formato de salida.
- **`service`**: lógica de negocio, un servicio por módulo; coordina los
  motores cuando una operación los combina.
- **`repository`**: interfaces de acceso a datos y una implementación por motor.
- **`model`**: entidades relacionales, enums de dominio y DTO de resultados.
- **`config`**: lectura de configuración y conexiones (pool HikariCP para
  PostgreSQL y clientes de MongoDB y Neo4j).

### Estructura del repositorio

```text
├── docker-compose.yml        # PostgreSQL, MongoDB y Neo4j (y la app, opcional)
├── Dockerfile                # Imagen de la aplicación
├── pom.xml                   # Dependencias y build (Java 21)
├── mvnw / mvnw.cmd           # Maven Wrapper
├── run.ps1 / run.bat         # Levanta los motores, compila y ejecuta
├── scripts/                  # Esquemas (init-*) y datos de prueba (seed-*)
├── documentacion/            # Enunciado, requisitos y documentos de diseño
└── src/
    ├── main/java/com/uade/tpo/
    │   ├── cli/              # Menú de la terminal
    │   ├── config/           # Configuración y conexiones
    │   ├── model/            # Entidades y DTO
    │   ├── repository/       # Interfaces + jdbc/, mongo/, neo4j/
    │   ├── seguridad/        # Hash de contraseñas
    │   └── service/          # Lógica de negocio
    ├── main/resources/       # application.properties y logback.xml
    └── test/                 # Pruebas unitarias y de integración
```

---

## Requisitos

- **Docker** con Docker Compose.
- **JDK 21**. Maven no hace falta: el proyecto incluye el Maven Wrapper.
- **PowerShell** para los scripts de datos de prueba.

Dependencias principales: drivers oficiales de PostgreSQL (42.7), MongoDB
(5.1) y Neo4j (5.20), HikariCP, Jackson, SLF4J + Logback y JUnit 5.

---

## Instalación y ejecución

### 1. Configuración

Copiar los archivos de ejemplo y completar las credenciales:

```powershell
Copy-Item .env.example .env
Copy-Item src\main\resources\application.properties.example src\main\resources\application.properties
```

`.env` lo usa Docker Compose y `application.properties` lo usa la aplicación.
Las credenciales de ambos deben coincidir. Los scripts de datos de prueba
asumen el usuario `postgres` y la base `tpo_logistica`, que son los valores
del ejemplo.

### 2. Motores de base de datos

```powershell
docker compose up -d postgres mongodb neo4j
docker compose --profile init up neo4j-init
```

PostgreSQL y MongoDB crean su esquema automáticamente la primera vez que se
levantan. El segundo comando crea las restricciones e índices de Neo4j.

Los scripts de inicialización solo crean lo que no existe: después de cambiar
el esquema hay que recrear las bases desde cero (borra todos los datos) y
volver a cargar los datos de prueba:

```powershell
docker compose --profile init down -v
docker compose up -d postgres mongodb neo4j
docker compose --profile init up --force-recreate neo4j-init
```

`--profile init` en el `down` también elimina el contenedor `neo4j-init`; sin
eso, queda apuntando a la red borrada y el último comando falla.

Todas las fechas se manejan en hora de Argentina (`config/Fechas`):
PostgreSQL guarda `TIMESTAMP` sin zona en esa hora y MongoDB guarda instantes
que se convierten a ella al leerlos.

| Motor | Puertos |
|---|---|
| PostgreSQL | `5432` |
| MongoDB | `27017` |
| Neo4j | `7474` (navegador), `7687` (Bolt) |

### 3. Datos de prueba

```powershell
.\scripts\seed-usuarios-sesiones.ps1
.\scripts\seed-envio-prueba.ps1
.\scripts\seed-analitica.ps1
.\scripts\seed-mensajes.ps1
```

Cada script carga sus datos en los motores que correspondan, uno después del
otro, y puede volver a ejecutarse sin duplicar información. Los que cargan
lecturas registran después la última lectura de cada sensor en PostgreSQL
(`sincronizar-ultima-lectura.ps1`). Juntos dejan:

| Datos | Cantidad | Identificadores |
|---|---|---|
| Usuarios (roles `ADMINISTRADOR` y `EMPLEADO`, uno inactivo) | 8 | 9201 a 9208 |
| Sesiones activas, cerradas y expiradas | 10 | 9001 a 9010 |
| Clientes | 14 | 9001 a 9014 |
| Proveedores y operadores logísticos | 22 | 9101 a 9122 |
| Envíos históricos de 2026 (entregados, en tránsito, demorados y cancelados) | 61 | `ENV-2026-0001` a `ENV-2026-0061` |
| Envíos recientes para probar la generación y las finanzas | 6 | `ENV-2026-0062` a `ENV-2026-0067` |
| Tramos | 121 | `<envío>-T1`, `<envío>-T2`, ... |
| Contenedores con sus sensores (cada uno con GPS) | 20 / 38 | `CNT-0001`, `SNS-0001`, ... |
| Lecturas IoT, alertas e incidentes | ~3.570 / 15 / 23 | |
| Mensajes de demostración | 26 | `MSG-2026-0001`, ... |

Además, cada envío tiene su factura y sus movimientos de cuenta corriente, y
hay cobros y pagos de ejemplo. Las reglas de monitoreo iniciales
(`RM-TEMP-001`, `RM-TEMP-002` y `RM-HUM-001`) las crea el script de
inicialización de PostgreSQL.

El historial tiene patrones deliberados para que la analítica y las
predicciones den resultados significativos:

- los envíos de Bodegas Altos de Córdoba (9002) a Lisboa siempre se atrasan;
- las rutas a Santos (Brasil) concentran atrasos, alertas e incidentes;
- los envíos a Chile, los vuelos y las rutas regionales (Montevideo, Asunción)
  son puntuales;
- el operador marítimo Agencia Marítima del Sur (9104) concentra las demoras.

Todos los usuarios de prueba tienen la contraseña `Demo-2026`; por ejemplo,
`mariana.gomez@polilog.com.ar` (administradora) o
`javier.romero@polilog.com.ar` (empleado).

### 4. Ejecutar la aplicación

```powershell
.\run.ps1
```

O doble clic en `run.bat`. El script levanta los motores si no están
corriendo, compila y abre el menú. También puede ejecutarse directamente:

```powershell
.\mvnw.cmd compile exec:java
```

Las fechas se ingresan con el formato `AAAA-MM-DD`. Si una entrada es inválida
o falla una validación, la terminal informa el error y permite seguir
operando.

---

## Pruebas

```powershell
.\mvnw.cmd test
```

Ejecuta las pruebas unitarias de los servicios. No requieren Docker: usan
implementaciones en memoria de los repositorios.

```powershell
.\mvnw.cmd -DrunIntegrationTests=true test
```

Ejecuta además las pruebas de integración contra los motores reales. Requieren
los motores levantados y los datos de prueba cargados. Los datos temporales
que crean se eliminan al finalizar.

---

## Logs

La aplicación registra su actividad en `logs/tpo.log`, con un archivo por día
y 14 días de historia:

- `INFO`: inicio y fin de la aplicación, y cada operación que modifica datos;
- `WARN`: operaciones rechazadas por validación o reglas de negocio;
- `ERROR`: fallas inesperadas o de base de datos, con su traza.

Por consola solo se muestran los errores, para no interferir con el menú.

---

## Documentación

En `documentacion/` se encuentran el enunciado del trabajo práctico
(`TPO Ingeniería de Datos II.pdf`), los requisitos de promoción con la opción
del menú que cubre cada uno (`Requerimientos.md`) y los documentos de diseño
de los módulos.
