# Entidades Definidas en el Trabajo Práctico

A continuación se listan todas las entidades y sus atributos extraídos del documento original "TP_Persistencia_Poliglota.pdf".

## Gestión de Usuarios y Clientes
*   **Cliente:** ID Cliente, Razón Social, CUIT, Email, Teléfono, Dirección, País, Estado.
*   **Usuario:** ID Usuario, Cliente, Nombre, Apellido, Rol, Email, Contraseña encriptada, Estado, Fecha de registro.
*   **Rol:** ID Rol, Descripción, Nivel de permisos, Estado.
*   **Sesión:** ID Sesión, Usuario, Fecha inicio, Fecha fin, Estado.

## Logística y Transporte
*   **Contenedor:** ID Contenedor, Código internacional, Tipo, Capacidad, Estado.
*   **Envío:** ID Envío, Cliente, Fecha de creación, Origen, Destino, Estado, Prioridad.
*   **Tramo:** ID Tramo, Envío, Medio de transporte, Origen, Destino, Fecha de salida, Fecha de llegada estimada.
*   **Vehículo:** ID Vehículo, Tipo, Identificación, Empresa operadora, Estado.

## IoT y Monitoreo
*   **SensorIoT:** ID Sensor, Tipo, Fabricante, Fecha de instalación, Estado, Contenedor asociado.
*   **LecturaSensor:** ID Lectura, Sensor, Fecha y hora, Temperatura, Humedad, Vibración, Posición GPS, Nivel de batería.

## Trazabilidad y Eventos
*   **Evento Logístico:** ID Evento, Envío, Fecha y hora, Tipo de evento, Ubicación, Descripción, Retraso.
*   **Incidente:** ID Incidente, Envío, Tipo, Severidad, Estado, Descripción, Fecha.
*   **Alerta:** ID Alerta, Sensor, Evento, Tipo, Fecha, Estado.

## Comunicación
*   **Mensaje:** ID Mensaje, Remitente, Destinatario, Tipo, Fecha, Contenido, Estado.
*   **Grupo DeTrabajo:** ID Grupo, Nombre, Tipo, Integrantes, Fecha de creación.

## Analítica y Reportes
*   **Reporte:** ID Reporte, Usuario, Tipo, Fecha y hora, Fecha de generación, Formato, Estado, Contenido.
*   **Predicción de Riesgo:** ID Predicción, Envío, Riesgo climático, Riesgo operativo, Fecha de cálculo, Probabilidad de demora.

## Facturación y Finanzas
*   **Factura:** ID Factura, Cliente, Fecha de emisión, Importe total, Estado.
*   **Pago:** ID Pago, Factura, Fecha, Monto, Medio de pago.
*   **Cuenta Corriente:** ID Cuenta, Cliente, Saldo, Fecha de actualización.