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
| **MongoDB** | Documental | `mongodb_nosql` | `27017` | Configuradas mediante `.env` | Lecturas IoT de sensores, Eventos logísticos, Incidentes, Alertas, Chats |
| **Neo4j** | Grafos | `neo4j_nosql` | `7474` (HTTP), `7687` (Bolt) | Configuradas mediante `.env` | Trazabilidad y ruteo (Cliente, Envío, Contenedor, Vehículo, Ubicación) |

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

### Dependencias Python (Opcional / Multilenguaje)
- **Python:** Python 3.12 instalado localmente.
- **Librerías instaladas vía `pip`:**
  - `markitdown[pdf]` (Procesador oficial de Microsoft para conversión de documentos a Markdown)
  - `psycopg2-binary` (Driver de PostgreSQL)
  - `pymongo` (Driver de MongoDB)
  - `neo4j` (Driver de Neo4j)

---

## 📁 3. Estructura de Archivos del Proyecto

```text
├── docker-compose.yml              # Definición de contenedores (PostgreSQL, MongoDB, Neo4j)
├── Dockerfile                      # Imagen multi-stage para empaquetado y variables de entorno
├── pom.xml                         # Configuración de dependencias Maven Java 21
├── requirements.txt                # Dependencias para Python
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
telemetría, eventos, incidentes, alertas, reportes y mensajería.

El caso de uso se obtiene con `AbmMaestrosService.fromDatabase()`. Las bajas
son lógicas (`estado = INACTIVO`) para preservar referencias históricas.
Cada operación que modifica PostgreSQL debe completarse antes de actualizar la
proyección Neo4j, sin implementar una arquitectura de eventos.

El ABM de contenedores se ejecuta desde `ABM > Contenedores` y administra el
contenedor junto con sus sensores y asociaciones. PostgreSQL persiste ese
agregado y Neo4j proyecta las relaciones `Contenedor-Sensor`.

El ABM de envíos se ejecuta desde `ABM > Envios`. El alta de un envío solamente
selecciona uno o más contenedores existentes, carga los tramos y asigna
opcionalmente proveedores y operadores logísticos. No crea ni modifica
contenedores o sensores. PostgreSQL persiste las asignaciones y Neo4j proyecta
las relaciones `Cliente-Envio`, `Envio-Contenedor` y `Envio-Tramo`. La baja es
lógica y marca el envío como `CANCELADO`.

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

El script es idempotente para las tablas e índices del modelo actual y aplica
también las columnas adicionales mediante `ALTER TABLE ... IF NOT EXISTS`.

### Pruebas automatizadas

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
