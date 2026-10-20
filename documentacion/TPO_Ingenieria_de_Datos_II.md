UNIVERSIDAD ARGENTINA DE LA EMPRESA
FACULTAD DE INGENIERÍA Y CIENCIAS EXACTAS

Ingeniería de Datos II
2° CUATRIMESTRE – 2026

TRABAJO PRÁCTICO OBLIGATORIO

Persistencia Políglota en Plataforma
de logística mediante IoT

Alumno:
●  Juan Cruz Ordoñez  - Legajo 1140882

Docente:
●  Claudio José Godio

1. Informe Técnico de Motores de Bases de Datos

Para la consigna dada, se implementarán los siguientes motores de bases de datos:

1. Motor Relacional

●  Tipo de base de datos: Relacional (PostgreSQL).
●  Casos de uso: Administración de facturación, pagos y cuentas corrientes de los

clientes, proveedores y operadores logísticos. También es ideal para gestionar los datos
estructurados y críticos de Clientes, Usuarios y Roles.

●  Ventajas: Garantiza las propiedades ACID (Atomicidad, Consistencia, Aislamiento,

Durabilidad), lo cual es crítico para que el saldo de las cuentas corrientes y los pagos no
tengan inconsistencias. Modelado fuertemente estructurado.

●  Desventajas: Rigidez en el esquema (es difícil cambiar la estructura de las tablas en
producción) y mayor complejidad para escalar horizontalmente frente a grandes
volúmenes de datos en tiempo real.

●  Justificación técnica: Las operaciones financieras (facturas, pagos, saldos) y la

gestión administrativa requieren consistencia transaccional estricta, siendo el modelo
relacional el estándar indiscutido para este propósito.

2. Motor Documental

●  Tipo de base de datos: Documental (MongoDB)
●  Casos de uso:

○  Gestión de comunicaciones, incluyendo el historial de conversaciones y

mensajería del chat privado/público (entidades Mensaje y Grupo de Trabajo).

○  Registro de Eventos Logísticos, Incidentes y Alertas.
○  Almacenamiento del contenido de los Reportes operativos y analíticos.
○  Registro continuo de las lecturas de los sensores IoT (temperatura, humedad,

vibración, posición GPS).

●  Ventajas: Alta flexibilidad de esquema (schema-less), excelente rendimiento de

escritura y facilidad para escalar horizontalmente distribuyendo documentos en distintos
nodos.

●  Desventajas: Falta de soporte nativo para uniones (JOINs) complejas entre colecciones
y la falta de transacciones ACID en operaciones que involucren múltiples documentos
(dependiendo de la tecnología específica).

●  Justificación técnica: Las lecturas de los sensores IoT y los eventos logísticos

generan un altísimo volumen de datos. Los mensajes de chat y el contenido de los
reportes tienen formatos variables que se benefician de la flexibilidad de un JSON.
Almacenar esto en una base de datos relacional generaría cuellos de botella.

3. Motor de Grafos

●  Tipo de base de datos: Grafos (Neo4j)
●  Casos de uso:

○  Consultas avanzadas para descubrir la "red de relaciones entre clientes,

operadores y envíos".

○  Obtener la "ruta completa de un envío" y la "reconstrucción del recorrido de un

contenedor".

●  Ventajas: Extremadamente eficiente para recorrer relaciones directas e indirectas entre

entidades. El modelado es muy intuitivo para representar redes y trayectos.

●  Desventajas: No es eficiente para almacenar grandes volúmenes de texto o datos

binarios extensos, ni para procesar datos transaccionales. Tampoco es adecuada para
realizar escaneos masivos de entidades enteras (como generar un reporte que incluya
todas las facturas).

●  Justificación técnica: La consigna exige específicamente trazar redes de relaciones y
rutas complejas. En una base relacional, esto requeriría múltiples y costosos JOIN
recursivos. En un motor de grafos, las entidades (Cliente, Vehículo, Tramo, Envío) son
Nodos, y sus interacciones son Aristas (relaciones), permitiendo consultas algorítmicas
de ruteo de manera casi instantánea.

2. Modelado

1. Motor Relacional (PostgreSQL)

Se utilizará para la gestión comercial, administrativa y de usuarios.

●  Entidades involucradas: Cliente, Usuario, Factura, Pago, Cuenta Corriente.
●  Modelo físico y Relaciones: Se modelará mediante tablas interconectadas con claves

primarias (PK) y foráneas (FK).

○  Cliente (1) tiene muchos (N) Usuarios.
○  Cliente (1) tiene una (1) Cuenta Corriente.
○  Cliente (1) tiene muchas (N) Facturas.
○  Factura (1) tiene muchos (N) Pagos.

●  Restricciones:

○  Claves Únicas (UNIQUE): CUIT y Email en la tabla Cliente, y Email en Usuario.
○  Controles de Dominio (CHECK): Validar que el Monto de un pago o factura sea
mayor a 0, y que el Estado de la cuenta corriente y facturas se limite a valores
permitidos (ej. 'Pendiente', 'Pagado').
Integridad Referencial: Claves foráneas (ej. ID Cliente en Factura) con reglas de
borrado en cascada o restrictivas.

○

●

Índices:
○

Índices B-Tree sobre campos de búsqueda frecuente: Razón Social, ID Cliente
(FK) y Fecha de emisión de la factura.

●  Estrategias de particionamiento:

○  Particionamiento por rango (Range Partitioning) en la tabla Factura y Pago

utilizando las fechas (Fecha de emisión y Fecha de pago) por año o mes, para
optimizar el cierre mensual de cuentas y reportes.

2. Motor Documental (MongoDB)

Se utilizará para datos de alto volumen, series temporales, eventos y mensajería.

●  Entidades involucradas: LecturaSensor, Evento Logístico, Incidente, Alerta, Mensaje,

Grupo DeTrabajo, Reporte, Predicción de Riesgo.

●  Modelo físico y Relaciones: Colecciones de documentos JSON/BSON desnormalizados.

○  Colección LecturasIoT: Cada documento tendrá la estructura de LecturaSensor
embebiendo los datos relevantes del SensorIoT y el Contenedor asociado para
evitar consultas adicionales (ej. ID Sensor, Temperatura, GPS).

○  Colección Chats: Agrupará Mensaje dentro de un documento de
GrupoDeTrabajo o almacenará mensajes referenciando a sus
destinatarios/grupos.

○  Colección EventosLogisticos: Almacenará eventos, incidentes y alertas

vinculando lógicamente un ID Envío.

●  Restricciones: Validación de esquemas a nivel de base de datos (JSON Schema

●

Validator) para asegurar tipos de datos (ej. que la Humedad y Nivel de batería sean
números).
Índices:
○

Índices compuestos: { "ID Sensor": 1, "Fecha y hora": -1 } en LecturasIoT para
consultas históricas rápidas.
Índices geoespaciales (2dsphere) sobre la Posición GPS de la lectura para
visualización geográfica.
Índices TTL (Time-To-Live) en Alerta para eliminar o archivar alertas muy
antiguas y ahorrar espacio.

○

○

●  Estrategias de particionamiento:

○  Sharding por ID Sensor (Hash) en la colección de LecturasIoT para distribuir
balanceadamente las miles de escrituras por segundo generadas por los
dispositivos de monitoreo continuo.

3. Motor de Grafos (Neo4j)

Se utilizará para la trazabilidad, análisis de redes complejas y rutas.

●  Entidades involucradas: Envío, Tramo, Vehículo, Contenedor (y nodos complementarios

como Ubicación/Puerto y Cliente).

●  Modelo físico y Relaciones: Nodos y Aristas (relaciones) con propiedades.

○  Nodos: Cliente, Contenedor, Vehículo, Tramo, Ubicación (Origen/Destino), Envío.
○  Aristas (Relaciones): Representarán acciones y la composición del recorrido. Por
ejemplo:
(Cliente) -[:SOLICITA]-> (Envío)
(Envío) -[:ASIGNADO_A]-> (Contenedor)
(Contenedor) -[:TRANSPORTADO_POR]-> (Vehículo)
(Envío) -[:TIENE_TRAMO {orden}]-> (Tramo)
(Tramo) -[:SALE_DE]-> (Ubicación)
(Tramo) -[:LLEGA_A]-> (Ubicación)
(Tramo) -[:REALIZADO_POR]-> (Vehículo)

●  Restricciones:

○  Restricciones de unicidad sobre los identificadores de los nodos para asegurar
que no se dupliquen nodos. Para Ubicación se utiliza un índice compuesto sobre
nombre y país, compatible con Neo4j Community.

(ej. ID Vehículo o Código internacional del contenedor).

●

Índices:
○

Índices exactos sobre las propiedades identificadoras de los nodos principales
(ID Envío, ID Contenedor) para iniciar rápidamente los recorridos al consultar la
"Ruta completa de un envío".
