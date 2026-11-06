# Condiciones necesarias para Promocionar

**Puntos Necesarios que deben estar presentes y operativos** (es decir, que tienen datos para dar un resultado) para promocionar:

## 1. Módulo de Gestión y Configuración (ABM)
* ABM Clientes
* ABM Usuarios y Roles
  * Roles disponibles: `EMPLEADO` y `ADMINISTRADOR`
  * Todo usuario debe tener uno de esos roles asignado
* ABM Sesiones activas (implementado: `[3] > [7]`, `SesionService`; datos en `seed-usuarios-sesiones.ps1`)
* ABM Proveedores
* ABM Operadores Logísticos preguntar
* ABM Envíos -> contenedores -> sensores
  * ABM de contenedores de un envío
  * ABM de sensores de un contenedor
  cuando yo genero un envío, tiene n contenedores, y puede tener n sensores, dependiendo de lo que se necesite
  (cadenas de frío, humedad, posicion, etc.)
* ABM Reglas y Alertas TODO !!!
(tienen que haber datos y tengo que poder verlos, y cuando corresponde, modificarlos)


## 2. Cuentas Corrientes, Facturación y Finanzas
* **Cuenta Corriente - Facturación y Cobros (clientes):**
  la cuenta cte del cliente cambia cuando un cliente me contrata un servicio
  * Solicitud de reportes (retirada del alcance el 2026-11-06)
  gasto por mes, etc.
  * Facturación automática
  cuando yo genero un envío (la operación principal de negocio) pasara lo siguiente:
    - Creo el envío
    - Genero una factura
    - Actualizo las cuentas corrientes 
    - Registro pago correspondiente a los proveedores y operadores logisticos
  (la única factura que me interesa generar es la que yo le hago al cliente)
  * Registro de pagos
  el registro de pagos son los pagos a los proveedores, operadores logísticos
  * Gestión de cuentas corrientes
  poder ver las cuentas corrientes que tengo de los clientes y la mia
    incluyendo el saldo pendiente consolidado de proveedores y operadores.
  * Cierre mensual de cuentas corrientes  
  registro de cuanto le debemos a los proveedores por mes
* **Cuenta Corriente - Facturación y Pagos (proveedores y operadores logísticos)**
  mi cuenta corriente, cambia cuando yo contrato un servicio

### Estado de implementación

Los datos de prueba de los envíos deben estar disponibles tanto en PostgreSQL
como en Neo4j. El seed relacional se encuentra en
`scripts/seed-envio-prueba.sql` y su proyección idempotente en
`scripts/seed-envio-prueba-neo4j.cypher`. La proyección debe incluir los nodos
maestros y las relaciones operativas del envío, no solamente el nodo
`Envio`.

El alta de un envío ejecuta estos efectos financieros en una única transacción
de PostgreSQL:

* factura emitida y detalle para el cliente;
* factura cargada en la cuenta corriente del cliente (saldo a favor);
* servicio contratado a cada operador y proveedor de un tramo, cada uno por su
  propio costo (`costo_operador`, `costo_proveedor`), como saldo en contra;
* cuentas corrientes creadas automáticamente por tercero y tipo.

Fuera del alta (menú `[4]`):

* cobros a clientes, opcionalmente imputados a una factura, sin superar lo que
  debe el cliente;
* pagos a proveedores u operadores, sin superar lo adeudado;
* consulta de cuentas corrientes y movimientos con saldo con signo
  (+ a favor, - en contra) y cuenta propia como suma de todas las cuentas;
* cierre mensual de proveedores y operadores por período, con el total
  adeudado, calculado sobre los movimientos de cuenta (no se guarda);
* solicitud de reportes facturables: retirada del alcance (2026-11-06).

La proyección en Neo4j se realiza después de confirmar esa transacción. Si
falla la facturación o una cuenta corriente, el envío tampoco se confirma.


## 3. Monitoreo, IoT y Seguimiento
* **Monitorear envíos - sensores - contenedores - Eventos:**
  * Registro continuo de lecturas IoT
  un registro automático cada x minutos, por ejemplo
  * Consulta histórica de lecturas (contenedor / sensores)
  * Reconstrucción del recorrido de un contenedor
 no queremos un mapa, solo coordenadas
  * Visualización geográfica de posiciones GPS (contenedor)
   un contenedor tiene sensores
  * Control de estado de sensores
  verificar estado de sensores
  * Alertas de estado de los sensores
  si un sensor esta en un estado que represente una alerta, generarla
  * Generación de alertas
  * Gestión de trayectos de cada envío (seguimiento)
  * Detección de incidentes

### Plan de acción del módulo

1. **Normalizar el modelo de sensores**
   - Definir los estados `ACTIVO`, `INACTIVO`, `ALERTA` y `ERROR`.
   - Garantizar que cada contenedor tenga un sensor GPS.
   - Mantener la relación contenedor-sensor en PostgreSQL.

2. **Definir y persistir las lecturas IoT**
   - Simular lecturas automáticamente cada intervalo configurable.
   - Usar MongoDB para las lecturas de alta frecuencia.
   - Identificar cada lectura con sensor, contenedor, envío y fecha/hora.
   - Soportar variables como temperatura, humedad, vibración y posición GPS.
   - Guardar las coordenadas GPS como GeoJSON `Point`, en orden longitud/latitud.

3. **Implementar el ABM de reglas de monitoreo**
   - Crear, listar, modificar y desactivar reglas.
   - Configurar tipo de sensor, variable, operador, umbral, unidad y severidad.
   - Validar operadores (`>`, `>=`, `<`, `<=`, `=`) y vigencia.
   - Persistir la configuración en la tabla `regla_monitoreo` de PostgreSQL.

4. **Evaluar lecturas y generar alertas**
   - Buscar reglas vigentes compatibles con cada lectura.
   - Comparar el valor observado contra el umbral configurado.
   - Crear alertas con la lectura, regla, valor, umbral, severidad y ubicación.
   - Evitar alertas duplicadas para el mismo evento.

5. **Generar y administrar incidentes**
   - Las alertas no generan incidentes. Un incidente se crea cuando una lectura
     informa que el sensor está en `ERROR` o `INACTIVO`
     (`SENSOR_EN_ERROR` / `SENSOR_INACTIVO`). Los incidentes operativos
     (demoras, daños, clima) vienen cargados en la base.
   - Asociarlo con la lectura de origen, sensor, contenedor, envío y coordenadas.
   - Evitar duplicar incidentes: mientras el incidente del sensor siga sin
     resolver, las lecturas con la misma falla se asocian a él.
   - Permitir estados `ABIERTO`, `EN_TRATAMIENTO`, `RESUELTO` y `CERRADO`.
   - Listar incidentes sin resolver (`ABIERTO`, `EN_TRATAMIENTO`) y actualizar
     su estado desde la terminal.

6. **Implementar las consultas operativas**
   - Seleccionar primero un contenedor.
   - Consultar sus sensores y estados.
   - Consultar lecturas históricas por sensor o contenedor.
   - Consultar alertas e incidentes de sus sensores.
   - Consultar el recorrido mediante coordenadas ordenadas por fecha, sin mapa.

7. **Preparar analítica y predicciones**
   - Conservar país, cliente, envío, sensor, contenedor, severidad y fechas.
   - Permitir análisis de incidentes por país, estado, cliente y ruta.
   - Permitir detectar anomalías de temperatura y otros valores.

8. **Validar el módulo**
   - Probar lecturas normales y fuera de rango.
   - Probar generación y no duplicación de alertas.
   - Probar creación y resolución de incidentes.
   - Probar consultas jerárquicas contenedor → sensores → lecturas/alertas.
   - Probar la reconstrucción de posiciones GPS.


## 4. Analítica, Reportes y Predicciones
* **Análisis y Predicciones:**
  * Ranking de rutas con mayor cantidad de incidentes
  * Ranking de clientes por volumen transportado
  * Predicción de atrasos
  * Red de relaciones entre clientes, operadores y envíos
  este cliente se maneja con estos operadores, por ejemplo
  * Análisis histórico de desempeño
  * Detección de anomalías de temperatura
* **Generación de Reportes:**
  * Creación de reportes operativos y analíticos parametrizados (facturables)
  reporte operativo: cuántos envíos hice a un país, cuantos tuvieron incidentes, y consultas agregadas
  * Creación de reportes de análisis predictivos (atrasos y riesgos)
  cada vez que hago un viaje a x, con y cliente, siempre hay un atraso
  para el tp, crear una predicción fija, no hacer múltiples
  * Creación de reportes de Envíos (país - estado – cliente - demorados - incidentes abiertos)
  * Reporte analítico de Tiempos máximos y mínimos de envío por cliente
  * Reporte analítico de Promedio de incidentes por país / estado / cliente
  * Reporte analítico de Tiempos promedio de entrega
  * Reporte analítico de Costos por tipo de transporte

### Estado de implementación

Implementado en el menú `[6] Analitica, reportes y predicciones` (detalle en
`plan_analitica_reportes.md`), con datos históricos de
`scripts/seed-analitica.ps1`:

| Requisito | Opción | Motores |
|---|---|---|
| Ranking de rutas con mayor cantidad de incidentes | [2] | PostgreSQL + MongoDB |
| Ranking de clientes por volumen transportado | [1] | PostgreSQL |
| Predicción de atrasos (predicción fija) | [6] | PostgreSQL + MongoDB |
| Red de relaciones entre clientes, operadores y envíos | [4] | Neo4j |
| Análisis histórico de desempeño | [5] | PostgreSQL + MongoDB |
| Detección de anomalías de temperatura | [3] | MongoDB + PostgreSQL |
| Reportes operativos y analíticos parametrizados (facturables) | Retirado del alcance | - |
| Reportes de análisis predictivos (atrasos y riesgos) | [6] por envío y [7] por tramo entre países | PostgreSQL + MongoDB |
| Reporte de envíos (país - estado - cliente - demorados - incidentes abiertos) | [8] | PostgreSQL + MongoDB |
| Tiempos máximos y mínimos de envío por cliente | [9] | PostgreSQL |
| Promedio de incidentes por país / estado / cliente | [11] | PostgreSQL + MongoDB |
| Tiempos promedio de entrega | [10] | PostgreSQL |
| Costos por tipo de transporte | [12] | PostgreSQL |

## 5. Comunicación
* Servicio de Mensajería con las partes (Cliente - Proveedores - Operadores Logísticos)
yo me comunico con cada uno de las partes, no entre si
tengo que poder seleccionar una de las partes, escribirle un mensaje y ver un historial de respuestas ficticias y mensajes que yo envié

### Estado de implementación

Menú principal `[7] Mensajeria con clientes, proveedores y operadores`:

* `[1]` lista las conversaciones existentes con su último mensaje;
* `[2]` permite elegir el tipo de parte y el ID, ver el historial completo y
  escribir mensajes nuevos, que se agregan al historial.

Las partes se validan en PostgreSQL (deben existir con ese rol y estar
activas) y los mensajes se guardan en MongoDB (colección `Mensajes`). No hay
respuestas automáticas: las respuestas ficticias de las partes son
conversaciones fijas cargadas con `scripts/seed-mensajes.ps1` para los
clientes 9001 y 9002, el proveedor 9103 y el operador 9104.
