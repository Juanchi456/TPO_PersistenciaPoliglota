---

# Flujo de generación de un envío

El envío es la operación principal del negocio. Su generación debe separar la
preparación previa de los contenedores y sensores de la creación de la
operación logística.

## 1. Preparación previa de contenedores y sensores

Los contenedores no se crean dentro del ABM de envíos. Se administran desde su
propio ABM:

* Alta, listado, modificación y baja lógica de contenedores.
* Alta, listado, modificación y baja de sensores asociados.
* Asociación de sensores a contenedores.
* Verificación del estado y batería de los sensores.
* Proyección del contenedor, sus sensores y sus relaciones en Neo4j.

Un contenedor debe existir y estar disponible antes de ser asignado a un envío.
Los sensores pertenecen al contenedor y no se crean ni se modifican desde el
ABM de envíos.

Ejemplo:

```text
Contenedor C-001
  - Sensor S-001: temperatura
  - Sensor S-002: humedad
  - Sensor S-003: GPS
```

Los sensores necesarios dependen del tipo de carga y del monitoreo requerido:

* Carga refrigerada: sensor de temperatura.
* Carga sensible a la humedad: sensor de humedad.
* Seguimiento geográfico: sensor GPS.

## 2. Selección del cliente

El usuario debe seleccionar un cliente existente. El sistema valida que:

* El cliente exista.
* El cliente esté activo.
* El cliente no esté dado de baja.
* El cliente tenga la información comercial necesaria.

No se permite generar un envío para un cliente inexistente o inactivo.

## 3. Carga de los datos generales del envío

Se deben ingresar los datos propios de la operación:

* Código de seguimiento único.
* Origen y país de origen.
* Destino y país de destino.
* Prioridad.
* Peso y volumen.
* Fecha de creación.
* Fecha estimada de despacho.
* Fecha estimada de entrega.
* Estado inicial.

El estado inicial debe ser `PENDIENTE` o `PREPARANDO`.

En esta etapa no se crean contenedores ni sensores.

## 4. Selección de contenedores existentes

El usuario selecciona uno o más contenedores previamente registrados en el ABM
de contenedores.

El sistema debe mostrar:

* Identificador, código internacional, tipo, capacidad y estado.
* Sensores asociados.
* Disponibilidad actual.

Validaciones:

* El contenedor debe existir y estar activo.
* No debe estar asignado a otro envío activo, salvo que el modelo permita
  reutilización.
* No debe repetirse dentro del mismo envío.
* Debe ser compatible con la carga.
* Debe contar con los sensores requeridos por el monitoreo.

La selección crea la relación `envio_contenedor`, pero no modifica los datos
maestros del contenedor ni de sus sensores:

```text
envio_contenedor
  - id_envio
  - id_contenedor
  - fecha_asignacion
  - fecha_desasignacion
```

## 5. Verificación de sensores

Como los sensores pertenecen al contenedor, el alta del envío solamente
consulta y valida los sensores ya asociados.

Se debe verificar:

* Que los sensores estén activos.
* Que tengan batería suficiente.
* Que no estén en un estado de alerta incompatible con el envío.
* Que existan los sensores necesarios para la carga.
* Que las reglas de monitoreo requeridas puedan aplicarse.

Si falta un sensor necesario, el envío no debe confirmarse. Primero se debe
modificar el contenedor desde su ABM.

## 6. Definición de los tramos

El recorrido se divide en uno o más tramos ordenados:

```text
Tramo 1: Planta Buenos Aires -> Puerto de Buenos Aires
Tramo 2: Puerto de Buenos Aires -> Puerto de Valencia
Tramo 3: Puerto de Valencia -> Depósito Madrid
```

Cada tramo puede contener:

* Orden.
* Origen y destino, con su país (por ejemplo Argentina -> Brasil). El
  formulario propone el país de origen del envío para el primer tramo y el
  país de destino del tramo anterior para los siguientes; el último propone el
  país de destino del envío.
* Medio de transporte.
* Fechas de salida y llegada planificadas y reales.
* Estado.
* Operador logístico y su costo.
* Proveedor y su costo.
* Costo total (suma de ambos).
* Vehículo, si corresponde.

Los órdenes deben ser consecutivos (`1, 2, 3, ...`), sin faltantes ni
repeticiones.

## 7. Asignación del operador logístico

El operador logístico es el tercero que coordina o administra la operación.
Puede coordinar el recorrido completo o un tramo, supervisar prestadores,
informar estados y demoras, reportar incidentes y coordinar vehículos,
documentación y entregas.

Debe existir previamente, tener el rol `OPERADOR_LOGISTICO` y estar activo.
Puede asignarse por tramo cuando se requiere distinguir distintos
responsables durante el recorrido.

## 8. Asignación del proveedor

El proveedor es el tercero que presta un servicio concreto utilizado en un
tramo. Puede ser una empresa de transporte terrestre, una naviera, una
aerolínea, un depósito, un proveedor aduanero o un proveedor de entrega final.

Debe existir previamente, tener el rol `PROVEEDOR` y estar activo. También debe
ser compatible con el servicio del tramo.

```text
Operador logístico = coordina y administra.
Proveedor           = ejecuta o presta un servicio concreto.
```

Una misma empresa puede tener ambos roles, pero las responsabilidades deben
mantenerse diferenciadas.

## 9. Validación integral

## 10. Efectos financieros de la confirmación

La confirmación del envío y sus efectos financieros se ejecutan dentro de la
misma transacción de PostgreSQL. Si falla la factura, una cuenta corriente o
un movimiento, tampoco se confirma el envío.

Al confirmar:

* Se crea una factura emitida al cliente, una sola vez por envío y período.
* Se crea el detalle de la factura asociado al envío.
* Se registra un DEBITO en la cuenta corriente del cliente por el costo total
  del envío (saldo a favor de la empresa).
* Cada tramo genera un CREDITO (servicio contratado, saldo en contra) en la
  cuenta del operador por `costo_operador` y en la del proveedor por
  `costo_proveedor`.
* Neo4j se actualiza después del `commit` de PostgreSQL.

Los pagos a proveedores y operadores se registran como DEBITO en sus cuentas
y no pueden superar lo adeudado. Los cobros a clientes se registran como
CREDITO y no pueden superar lo que debe el cliente. Los saldos se expresan desde el punto de vista de la empresa: positivo = a favor (el tercero nos debe), negativo = en contra (le debemos).

La gestión financiera permite consultar las cuentas corrientes y su historial
de movimientos. La cuenta propia suma las cuentas de clientes, proveedores y
operadores. El cierre mensual muestra, por proveedor y operador, lo contratado,
lo pagado y el saldo al cierre del período. La solicitud de
reportes queda fuera de este alcance y se implementará junto con el módulo de
analítica, reportes y predicciones.

Antes de confirmar el envío, el sistema debe validar:

### Datos generales

* Cliente activo.
* Código de seguimiento único.
* Origen, destino y países completos.
* Fechas coherentes.
* Peso y volumen no negativos.
* Prioridad y estado válidos.

### Contenedores y sensores

* Los contenedores existen, están activos y disponibles.
* No hay contenedores duplicados.
* Son compatibles con la carga.
* Los sensores asociados están activos.
* La batería es suficiente.
* Están presentes los sensores requeridos.
* Las reglas de monitoreo son aplicables.

### Tramos

* Los órdenes son consecutivos.
* Las fechas son coherentes.
* El proveedor y el operador son válidos y están activos.
* Los costos son válidos.

Si una validación falla, no se debe persistir parcialmente el envío.

## 10. Persistencia transaccional en PostgreSQL

La confirmación debe ejecutarse dentro de una única transacción:

```text
BEGIN

1. Insertar el envío.
2. Insertar las relaciones envio_contenedor.
3. Insertar los tramos.
4. Asociar proveedores y operadores a los tramos.
5. Confirmar la transacción.

COMMIT
```

Los contenedores y sensores no se insertan ni actualizan durante esta
transacción porque fueron administrados previamente por sus propios ABM.

Si ocurre un error se ejecuta `ROLLBACK`, evitando un envío sin asignaciones o
tramos.

## 11. Proyección en Neo4j

La proyección en Neo4j se ejecuta después de confirmar PostgreSQL:

```text
(:Cliente)-[:SOLICITA]->(:Envio)
(:Envio)-[:USA]->(:Contenedor)
(:Contenedor)-[:TIENE_SENSOR]->(:Sensor)
(:Envio)-[:TIENE_TRAMO]->(:Tramo)
(:Tramo)-[:REALIZADO_POR]->(:Tercero)
(:Tramo)-[:PROVISTO_POR]->(:Tercero)
```

El ABM de contenedores proyecta el contenedor, sus sensores y la relación
`Contenedor -> Sensor`. El ABM de envíos proyecta las relaciones del cliente,
envío, contenedores, tramos, operadores y proveedores. El envío no crea ni
modifica nodos de sensores.

## 12. Efectos financieros

La generación del envío debe iniciar los efectos financieros:

```text
Crear envío
    -> Generar factura al cliente
    -> Actualizar cuenta corriente del cliente
    -> Registrar obligaciones con proveedores
    -> Registrar obligaciones con operadores
```

La empresa emite una factura al cliente, que queda a favor en su cuenta
corriente hasta que se cobra. Los servicios contratados generan saldos en
contra con proveedores y operadores, que se cancelan al registrar los pagos.

La única factura comercial que se requiere generar es la factura emitida al
cliente. Los pagos a proveedores y operadores se registran como obligaciones y
movimientos de sus cuentas corrientes.

## 13. Ciclo de vida del envío

El envío puede recorrer los siguientes estados:

```text
PENDIENTE -> PREPARANDO -> EN_TRANSITO -> DEMORADO -> ENTREGADO
```

Desde los estados previos a la entrega puede cancelarse:

```text
PENDIENTE / PREPARANDO / EN_TRANSITO / DEMORADO -> CANCELADO
```

No se debe permitir cancelar un envío ya entregado. Cada cambio de estado
debería registrar el estado anterior, el nuevo estado, fecha y hora, usuario
o proceso y motivo.

## 14. Flujo completo resumido

```text
1. Crear o verificar el contenedor desde su ABM.
2. Crear o asociar los sensores al contenedor.
3. Seleccionar un cliente activo.
4. Cargar los datos generales del envío.
5. Seleccionar contenedores existentes.
6. Verificar sensores y compatibilidad.
7. Crear las asignaciones envio_contenedor.
8. Definir los tramos ordenados.
9. Asignar operadores logísticos.
10. Asignar proveedores.
11. Validar la operación completa.
12. Persistir el envío en PostgreSQL.
13. Persistir asignaciones y tramos.
14. Confirmar la transacción.
15. Proyectar las relaciones en Neo4j.
16. Generar la factura al cliente.
17. Actualizar cuentas corrientes y obligaciones.
18. Iniciar el seguimiento del envío.
```

## 15. División de responsabilidades

```text
ABM de contenedores
    - Crear y modificar contenedores.
    - Crear y modificar sensores.
    - Asociar sensores a contenedores.
    - Mantener disponibilidad y estado.

ABM de envíos
    - Crear el envío.
    - Seleccionar contenedores existentes.
    - Definir tramos.
    - Asignar proveedores y operadores.
    - Validar la operación.
    - Iniciar facturación y seguimiento.
```

---

# Catálogos acotados para reducir el alcance

Para evitar que los datos operativos se carguen como texto libre, el ABM
utiliza una cantidad limitada de opciones predefinidas.

## Tipos de contenedor

El usuario debe elegir uno de los tipos disponibles:

* `DRY` / `SECO`: carga general.
* `REFRIGERADO`: cadena de frío.
* `TANQUE`: líquidos o sustancias que requieren un contenedor especializado.

El tipo se selecciona desde el menú y no se escribe manualmente. El código
internacional, la capacidad y el estado continúan siendo datos propios de cada
contenedor.

## Tipos de sensor

Al agregar un sensor a un contenedor, el usuario debe elegir una opción:

* `TEMP` / `TEMPERATURA`.
* `HUMEDAD`.
* `GPS`.

El sensor sigue teniendo datos identificatorios, como número de serie,
fabricante y modelo, pero su función queda limitada a este catálogo.

## Otros aspectos que conviene acotar

La misma estrategia puede aplicarse a otros valores que actualmente podrían
cargarse como texto libre:

| Área | Opciones sugeridas |
|---|---|
| Estado del contenedor | `ACTIVO`, `INACTIVO`, `ASIGNADO`, `EN_TRANSITO`, `EN_PUERTO` |
| Estado del sensor | `ACTIVO`, `INACTIVO`, `ALERTA`, `ERROR` |
| Estado del envío | `PENDIENTE`, `PREPARANDO`, `EN_TRANSITO`, `DEMORADO`, `ENTREGADO`, `CANCELADO` |
| Prioridad | `NORMAL`, `ALTA`, `URGENTE` |
| Medio de transporte | `CAMION`, `BARCO`, `AVION`, `TREN` |
| Tipo de persona | `FISICA`, `JURIDICA` |
| Rol de tercero | `CLIENTE`, `PROVEEDOR`, `OPERADOR_LOGISTICO` |
| Tipo de evento | `PARTIDA`, `LLEGADA`, `TRANSBORDO`, `INSPECCION_ADUANERA`, `ENTREGA` |
| Estado de alerta | `ACTIVA`, `RECONOCIDA`, `RESUELTA`, `EXPIRADA` |
| Tipo de alerta | `TEMPERATURA_EXCEDIDA`, `BATERIA_CRITICA`, `IMPACTO_FUERTE`, `DESVIO_RUTA` |
| Tipo de cuenta | `CLIENTE`, `PROVEEDOR`, `OPERADOR` |
| Moneda | `ARS`, `USD`, `EUR` |

Para el alcance reducido del trabajo práctico, estos catálogos pueden
implementarse como enums o listas constantes en la aplicación. Si el sistema
crece y los valores deben ser administrables por usuarios, deberían migrarse
a tablas maestras en PostgreSQL.

En la implementación actual, los tipos de contenedor y sensor, los estados de
contenedores, sensores, clientes, terceros y usuarios, los estados y
prioridades de envíos, los medios de transporte y los tipos de persona ya se
validan mediante catálogos cerrados. La terminal presenta estas opciones para
seleccionarlas, en lugar de solicitar texto libre.

La regla general es:

```text
Si un valor define una categoría conocida y limitada, se selecciona de un catálogo.
Si identifica un dato propio de una entidad, se carga como dato de la entidad.
```

Por ejemplo:

* `tipo_sensor` se selecciona del catálogo.
* `numero_serie` se carga para identificar el sensor concreto.
* `prioridad` se selecciona del catálogo.
* `codigo_seguimiento` se genera o se informa como identificador de un envío.
