# Contexto para retomar el trabajo

Estoy desarrollando un proyecto académico de persistencia políglota para logística e IoT en:

`C:\Proyectos UADE\TPO Ing Datos II`

El proyecto utiliza:

- PostgreSQL como fuente principal de verdad.
- Neo4j como proyección de relaciones.
- MongoDB para telemetría, eventos, alertas, incidentes, reportes y mensajería.
- Java 21.
- Maven Wrapper.
- JUnit 5.
- Docker para las bases de datos.
- Última actualización de este contexto: 2026-11-03.

## Documentación principal

- `condiciones_necesarias_para_promocionar.md`
  - Requisitos funcionales necesarios para promocionar.
  - Actualmente conserva solamente los requisitos originales.

- `flujo_generacion_envio.md`
  - Documento separado con el flujo detallado de generación de envíos.
  - Contiene preparación de contenedores, sensores, selección de cliente, tramos, operadores, proveedores, validaciones, persistencia, Neo4j, finanzas y ciclo de vida.

- `README.md`
  - Explica la arquitectura, fuentes de verdad, migraciones y ejecución de pruebas.

## Estado funcional actual

### ABM de maestros

Implementado:

- Clientes.
- Proveedores.
- Operadores logísticos.
- Usuarios.

Archivos principales:

- `AbmMaestrosService.java`
- `MenuPrincipal.java`

Reglas:

- PostgreSQL guarda los datos principales.
- Clientes, proveedores y operadores se proyectan en Neo4j.
- Usuarios solamente permanecen en PostgreSQL.
- Las bajas son lógicas.
- Los usuarios usan hash SHA-256 para la contraseña.

### ABM de contenedores

Implementado como módulo separado del ABM de envíos.

El contenedor se crea y administra independientemente:

- Alta.
- Listado.
- Modificación.
- Baja lógica.
- Asociación de sensores.
- Modificación de sensores asociados.
- Proyección independiente en Neo4j.

Archivos principales:

- `AbmContenedoresService.java`
- `ContenedorAggregate.java`
- `ContenedorRepository.java`
- `JdbcContenedorRepository.java`
- `Neo4jContainerProjectionRepository.java`
- `Neo4jContainerProjectionRepositoryImpl.java`

### Generación y ABM de envíos

La generación del envío está encapsulada en el caso de uso
`GenerarEnvioService`. El ABM conserva la consulta, modificación y baja
lógica de envíos.

Al generar un envío:

1. Se selecciona un cliente activo.
2. Se cargan los datos generales del envío.
3. Se seleccionan contenedores existentes.
4. Se crean las relaciones `envio_contenedor`.
5. Se cargan los tramos.
6. Se asignan proveedores y operadores logísticos a los tramos.
7. Se valida el agregado.
8. Se persiste en PostgreSQL.
9. Se confirma la transacción de PostgreSQL, incluyendo finanzas.
10. Se proyecta en Neo4j.

La terminal utiliza explícitamente `GenerarEnvioService` para el alta. La
operación persiste primero el agregado y sus efectos financieros en
PostgreSQL, confirma la transacción y luego actualiza la proyección de Neo4j.

Para probar el flujo desde la terminal se puede cargar el conjunto
reproducible de datos de `scripts/seed-envio-prueba.sql`. El script crea tres
clientes, dos proveedores, dos operadores, tres contenedores con sensores,
seis tramos y los envíos `TEST-ENV-001`, `TEST-ENV-002` y `TEST-ENV-003`.
También carga las facturas, cuentas corrientes, débitos, un pago de prueba y
su crédito para validar el circuito financiero.

Las fechas ingresadas por la terminal utilizan el formato `AAAA-MM-DD`. Ante
un error de formato o de validación, se informa el problema y se ofrece
reintentar la operación sin salir de la aplicación.

Importante:

- El ABM de envíos no crea contenedores.
- El ABM de envíos no crea sensores.
- El ABM de envíos no modifica sensores.
- Los sensores pertenecen al contenedor.
- Los contenedores deben existir previamente.

Archivos principales:

- `AbmEnviosService.java`
- `EnvioAggregate.java`
- `EnvioRepository.java`
- `JdbcEnvioRepository.java`
- `Neo4jShipmentProjectionRepository.java`
- `Neo4jShipmentProjectionRepositoryImpl.java`

## Modelo conceptual actual

```text
Cliente
   |
   | SOLICITA
   v
Envío
   |
   | USA
   v
Contenedor
   |
   | TIENE_SENSOR
   v
Sensor
```

Además:

```text
Envío
   |
   | TIENE_TRAMO
   v
Tramo
   | \
   |  \
   |   +-- REALIZADO_POR --> Operador logístico
   |
   +------ PROVISTO_POR --> Proveedor
```

En Neo4j, proveedores y operadores se representan como:

```text
(:Tercero)
```

Y se distinguen por sus roles en PostgreSQL y por las relaciones que tienen con los tramos.

## Diferencia entre operador y proveedor

- Operador logístico:
  - Coordina o administra la operación.
  - Supervisa tramos.
  - Gestiona demoras, incidentes y seguimiento.
  - Puede coordinar a otros proveedores.

- Proveedor:
  - Presta un servicio concreto.
  - Puede ser transportista terrestre, naviera, aerolínea, depósito, proveedor aduanero o proveedor de entrega final.
  - Genera un costo u obligación de pago.

En PostgreSQL:

```text
tercero
tercero_rol
```

En cada tramo:

```text
id_operador_logistico
id_proveedor
```

## Catálogos acotados implementados

Para reducir el alcance y evitar carga libre de valores categóricos, se agregaron enums.

### Contenedores

`TipoContenedor.java`

Valores:

```text
DRY
SECO
REFRIGERADO
TANQUE
```

`EstadoContenedor.java`

Valores:

```text
ACTIVO
INACTIVO
ASIGNADO
EN_TRANSITO
EN_PUERTO
```

### Sensores

`TipoSensor.java`

Valores:

```text
TEMP
TEMPERATURA
HUMEDAD
GPS
```

`EstadoSensor.java`

Valores:

```text
ACTIVO
INACTIVO
ALERTA
ERROR
```

### Envíos

`EstadoEnvio.java`

Valores:

```text
PENDIENTE
PREPARANDO
EN_TRANSITO
DEMORADO
ENTREGADO
CANCELADO
```

`PrioridadEnvio.java`

Valores:

```text
NORMAL
ALTA
URGENTE
```

### Tramos

`MedioTransporte.java`

Valores:

```text
CAMION
BARCO
AVION
TREN
```

### Maestros

`Estado.java`

Valores:

```text
ACTIVO
INACTIVO
```

`TipoPersona.java`

Valores:

```text
FISICA
JURIDICA
```

Estos catálogos se usan tanto en la terminal como en los servicios para evitar que se puedan ingresar valores inválidos por otra vía.

## Terminal

El menú principal se encuentra en `MenuPrincipal.java`.

Actualmente contiene:

```text
[1] Diagnóstico de conexiones
[2] Configuración
[3] ABM
[4] Procesos periódicos
[0] Salir
```

Dentro de ABM:

```text
[1] Clientes
[2] Proveedores
[3] Operadores logísticos
[4] Usuarios
[5] Contenedores (sensores)
[6] Envíos (asignación y tramos)
[0] Volver
```

Al crear o modificar datos categóricos, se presentan opciones numeradas en vez de pedir texto libre.

## Flujo documentado de generación de envíos

El flujo completo está en `flujo_generacion_envio.md`.

Resumen:

```text
1. Crear o verificar contenedor desde su ABM.
2. Crear o asociar sensores al contenedor.
3. Seleccionar cliente activo.
4. Cargar datos generales del envío.
5. Seleccionar contenedores existentes.
6. Verificar sensores y compatibilidad.
7. Crear relaciones envio_contenedor.
8. Definir tramos ordenados.
9. Asignar operadores logísticos.
10. Asignar proveedores.
11. Validar operación completa.
12. Persistir envío en PostgreSQL.
13. Persistir asignaciones y tramos.
14. Confirmar transacción.
15. Proyectar relaciones en Neo4j.
16. Generar factura al cliente dentro de la transacción relacional.
17. Actualizar cuentas corrientes y obligaciones.
18. Registrar pagos como créditos cuando corresponda.
19. Iniciar seguimiento.
```

## Persistencia

PostgreSQL contiene, entre otras, estas tablas:

```text
tercero
tercero_rol
cliente
usuario
envio
contenedor
sensor
envio_contenedor
contenedor_sensor
tramo
vehiculo
tramo_vehiculo
regla_monitoreo
sensor_estado_historial
movimiento_cuenta
factura
factura_detalle
pago
cierre_mensual_proveedor
solicitud_reporte
```

El script de esquema está en:

`scripts/init-postgres.sql`

La opción financiera de cierre mensual solicita un período y muestra cuánto se
debe a cada proveedor en ese período, con sus débitos, créditos y saldo
pendiente, además del total a pagar a proveedores.

Para actualizar un volumen PostgreSQL existente:

```powershell
.\scripts\migrate-postgres.ps1
```

Después de actualizar el modelo de cierres, ejecutar también:

```powershell
.\scripts\migrate-finanzas-cierre-proveedores.ps1
```

## Pruebas existentes

Pruebas unitarias de maestros:

`AbmMaestrosServiceTest.java`

Pruebas unitarias de envíos:

`AbmEnviosServiceTest.java`

Pruebas de integración de maestros:

`AbmMaestrosIntegrationTest.java`

Pruebas de integración de envíos:

`AbmEnviosIntegrationTest.java`

Suite normal:

```powershell
.\mvnw.cmd test
```

La suite normal no requiere Docker para las pruebas unitarias. Las pruebas de integración se omiten mediante `@EnabledIfSystemProperty`.

Suite completa con PostgreSQL y Neo4j:

```powershell
.\mvnw.cmd -DrunIntegrationTests=true test
```

## Última validación

Las últimas validaciones realizadas el 2026-11-03 fueron:

```powershell
.\mvnw.cmd test
```

Terminó correctamente:

- 19 pruebas procesadas.
- 14 ejecutadas exitosamente.
- 5 pruebas de integración omitidas por ser opt-in.
- 0 fallos.
- 0 errores.

También se verificó:

- `.\mvnw.cmd -DskipTests compile`: compilación exitosa.
- `git diff --check`: sin errores de formato.
- Seed PostgreSQL ejecutado dos veces sin duplicar facturas ni pagos.
- Neo4j con 3 envíos, 3 relaciones `SOLICITA`, 3 `USA`, 6
  `TIENE_TRAMO`, 6 `REALIZADO_POR` y 6 `PROVISTO_POR`.
- Neo4j con 3 relaciones `TIENE_SENSOR`.

## Seeds reproducibles

El seed relacional se encuentra en:

```text
scripts/seed-envio-prueba.sql
```

Carga los datos `TEST-*` en PostgreSQL: tres clientes, dos proveedores, dos
operadores, tres contenedores, tres sensores, tres envíos, seis tramos,
facturas, cuentas corrientes, movimientos y un pago de prueba.

La proyección equivalente para Neo4j se encuentra en:

```text
scripts/seed-envio-prueba-neo4j.cypher
```

Debe ejecutarse después del seed de PostgreSQL. Es idempotente para los datos
de prueba, elimina previamente los envíos y tramos `TEST-*` de Neo4j y vuelve
a crear los nodos y relaciones operativas. La ejecución manual documentada es:

```powershell
Get-Content .\scripts\seed-envio-prueba-neo4j.cypher -Raw |
  docker compose exec -T neo4j cypher-shell -u <usuario-neo4j> -p <password-neo4j>
```

## Pendientes o posibles mejoras

1. Revisar si conviene eliminar los alias duplicados `DRY/SECO` y `TEMP/TEMPERATURA` para dejar un único valor canónico.
2. Aplicar catálogos cerrados también a tipos de alerta, eventos, monedas, tipos de cuenta y estados de alerta si esos módulos se implementan.
3. Implementar el plan de acción documentado para Monitoreo, IoT y
   Seguimiento, comenzando por el ABM de reglas de monitoreo.
4. Completar sesiones activas.
5. Implementar historial de estados de envíos.
6. Implementar telemetría MongoDB y el simulador de lecturas desde la
   terminal. Esta primera versión genera una cantidad configurable de rondas
   para todos los sensores activos y crea algunas alertas simuladas de
   temperatura para probar el flujo.
7. Implementar reglas de monitoreo, evaluación de umbrales y reemplazar las
   alertas simuladas por alertas derivadas de reglas configurables.

El ABM de reglas de monitoreo ya está disponible desde `Monitoreo e IoT`. Las
reglas se persisten en PostgreSQL y soportan alta, listado, modificación y
desactivación lógica, con validación de operador, severidad, estado y vigencia.
8. Implementar reportes y predicciones.
9. Implementar mensajería con clientes, proveedores y operadores.
10. Agregar validación de disponibilidad de contenedores para impedir asignar un
   contenedor a dos envíos activos.
11. Agregar pruebas específicas para los catálogos y las opciones de la
   terminal.
12. Verificar y ampliar las proyecciones Neo4j cuando cambien relaciones.

## Instrucción para continuar

Al retomar el trabajo:

1. Revisar primero `flujo_generacion_envio.md`.
2. Revisar `README.md`.
3. Ejecutar:

```powershell
Set-Location 'C:\Proyectos UADE\TPO Ing Datos II'
.\mvnw.cmd test
```

4. No mezclar nuevamente la administración de sensores y contenedores dentro del ABM de envíos.
5. Mantener PostgreSQL como fuente de verdad.
6. Mantener Neo4j como proyección.
7. No imprimir ni copiar credenciales del archivo `.env`.
8. Antes de cambiar la lógica de negocio, revisar la documentación funcional y confirmar si el cambio afecta el alcance del proyecto.
9. La solicitud de reportes queda deliberadamente pendiente hasta el módulo de
   Analítica, Reportes y Predicciones.