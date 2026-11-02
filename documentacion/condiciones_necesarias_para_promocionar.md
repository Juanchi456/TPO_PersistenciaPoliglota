# Condiciones necesarias para Promocionar

**Puntos Necesarios que deben estar presentes y operativos** (es decir, que tienen datos para dar un resultado) para promocionar:

## 1. Módulo de Gestión y Configuración (ABM)
* ABM Clientes
* ABM Usuarios y Roles
* ABM Sesiones activas  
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
  * Solicitud de reportes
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
  * Cierre mensual de cuentas corrientes  
  registro de cuanto le debemos a los proveedores por mes
* **Cuenta Corriente - Facturación y Pagos (proveedores y operadores logísticos)**
  mi cuenta corriente, cambia cuando yo contrato un servicio


## 3. Monitoreo, IoT y Seguimiento
* **Monitorear envíos - sensores - contenedores - Eventos:**
  * Registro continuo de lecturas IoT  preguntar
  un registro automático cada x minutos, por ejemplo
  * Consulta histórica de lecturas (contenedor / sensores)
  * Reconstrucción del recorrido de un contenedor
 no queremos un mapa, solo coordenadas
  * Visualización geográfica de posiciones GPS (contenedor)
   un contenedor tiene sensores
  * Control de estado de sensores
  verificar estado de sensores
  * Alertas de estado de los sensores preguntar
  si un sensor esta en un estado que represente una alerta, generarla
  * Generación de alertas
  * Gestión de trayectos de cada envío (seguimiento)
  * Detección de incidentes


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

## 5. Comunicación
* Servicio de Mensajería con las partes (Cliente - Proveedores - Operadores Logísticos)
yo me comunico con cada uno de las partes, no entre si
tengo que poder seleccionar una de las partes, escribirle un mensaje y ver un historial de respuestas ficticias y mensajes que yo envié
