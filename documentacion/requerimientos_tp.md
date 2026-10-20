# Requerimientos del Trabajo Práctico: Persistencia Políglota

## 1. Objetivo General
Construir una plataforma integral de gestión de logística internacional y monitoreo de cargas inteligentes, destinada al seguimiento de envíos terrestres, marítimos y aéreos mediante dispositivos IoT[cite: 2].

## 2. Persistencia y Modelado
- **Elección de Motores:** Utilizar obligatoriamente al menos tres paradigmas distintos de base de datos entre: Relacional, Documental, Objetos, Clave-Valor, Grafos o Tabular[cite: 2].
- **Justificación:** Para cada motor elegido se debe indicar el tipo, casos de uso, ventajas, desventajas y la justificación técnica[cite: 2].
- **Modelado Físico:** Entregar para cada tecnología utilizada el modelo físico, las relaciones, índices, restricciones y estrategias de particionamiento (cuando corresponda)[cite: 3].

## 3. Desarrollo de la Aplicación
- **Tipo de Aplicación:** Implementar una aplicación funcional (no una API Rest, página web, etc.) en Java o Python[cite: 3].
- **Buenas Prácticas:** Aplicar patrones y buenas prácticas vistas en la carrera[cite: 3].
- **Entidades Principales a modelar:** Cliente, Usuario, Rol, Contenedor, SensorIoT, LecturaSensor, Envío, Tramo, Vehículo, Evento Logístico, Incidente, Alerta, Mensaje, Grupo DeTrabajo, Reporte, Factura, Pago, Cuenta Corriente y Predicción de Riesgo[cite: 3, 4, 5, 6].

## 4. Requisitos Funcionales
- **Gestión Operativa:** Alta, baja y modificación de clientes; administración de usuarios/roles; gestión de sesiones, contenedores y asociación de sensores; registro de envíos y seguimiento de trayectos[cite: 7].
- **Monitoreo:** Registro continuo y consulta histórica de lecturas IoT, visualización de posiciones GPS y control de estado de sensores[cite: 7].
- **Trazabilidad:** Historial de eventos, seguimiento temporal de envíos y reconstrucción del recorrido de contenedores[cite: 7].
- **Comunicación:** Mensajería privada y grupal, incluyendo historial de conversaciones[cite: 7].
- **Gestión Comercial:** Reportes, facturación automática, registro de pagos y gestión de cuentas corrientes[cite: 7].
- **Inteligencia Analítica:** Ranking de rutas con incidentes, ranking de clientes por volumen, predicción de atrasos, análisis de desempeño y detección de anomalías de temperatura[cite: 7, 8].

## 5. Procesos a Implementar
- **Reportes Operativos:** Envíos por país, estado, cliente y demorados; incidentes abiertos[cite: 8].
- **Reportes Analíticos:** Tiempos (máximos, mínimos y promedio) de envío/entrega, promedio de incidentes por país/estado/cliente y costos por tipo de transporte[cite: 8].
- **Consultas Avanzadas:** Ruta completa de envíos, red de relaciones entre actores y el historial de movimientos de los contenedores[cite: 8].
- **Procesos Periódicos:** Facturación automática, detección de sensores inactivos, cierre mensual de cuentas y predicción diaria de riesgos[cite: 8].

## 6. Desafío de Complejidad Adicional
- Justificar detalladamente qué información se almacena en las bases relacional, documental y de grafos[cite: 8].
- Explicar cómo se sincronizan los datos entre las distintas bases[cite: 8].
- Identificar posibles problemas de consistencia y detallar las estrategias implementadas para resolverlos[cite: 8].

## 7. Restricciones Técnicas y Calidad
- **Arquitectura:** Debe contemplar separación por capas, patrones, manejo de errores y registro de logs[cite: 9].
- **Calidad:** Implementar casos de prueba, datos de prueba, controles de integridad y documentación técnica[cite: 9].

## 8. Entregables y Condiciones de Presentación
- **Entregables:** Informe técnico, justificación políglota, modelos físicos, scripts de bases de datos y el código fuente completo[cite: 9].
- **Condiciones:** Trabajo grupal (hasta 4 integrantes) con defensa individual; la aplicación debe estar funcionando durante la defensa; todos los miembros deben conocer la arquitectura y la inasistencia injustificada implica la desaprobación[cite: 9].