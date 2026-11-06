ESTADO: IMPLEMENTADAS (2026-11-06). Detalle en contexto.md.

- Finanzas: saldos con signo (+ a favor, - en contra), cobros a clientes sin superar la deuda,
  pagos a proveedores y operadores, costo de cada tercero por tramo, cuenta propia como suma de todas.
- Monitoreo: alertas solo por reglas; incidentes cuando una lectura informa el sensor en ERROR o INACTIVO;
  incidentes operativos cargados en los seeds.
- Analítica: resumen de cada opción; [6] predicción por envío; [7] riesgos por tramo entre países
  con sus alertas e incidentes.

---

CUENTAS CORRIENTES FACTURACION Y FINANZAS

Hay que arreglar y hacer más comprensivo el la parte financiera de la aplicación.
Para cada servicio que contrata un cliente, tengo que generar una factura.
Cuando el cliente me paga, registro ese pago y lo guardo.
Esas dos operaciones serán reflejadas en la cuenta corriente, con saldo a favor (para nosotros) cuando facturamos, y saldo en contra cuando nos pagan.
Para los proveedores y operadores, será el caso inverso.
Cuando yo contrato un servicio, se registrará un saldo en contra, y cuando salde ese servicio, sera a favor.

Al revisar mi propia cuenta corriente, será una sumatoria de todas las cuentas de mis clientes, proveedores y operadores.
En caso de que el número de cada cuenta sea negativo, que sea claro y se refleje en los datos.

MONITOREO E IOT

Las alertas serán dadas por las reglas, cuando se generan lecturas.
Por otro lado, los incidentes serán generados por ejemplo, cuando un sensor deje de funcionar.
Estos incidentes estarán generados por default en la base de datos.




ANALITICA, REPORTES Y PREDICCIONES.

Cuando selecciono una opción, dame un resumen pequeño de texto de qué representan los datos que estamos viendo.
No queda clara la diferencia entre prediccion de atrasos, y reporte predictivo de atrasos y riesgos.
Lo que tiene que mostrar es por cada tramo (argentina - brasil, etc.) que incidentes y que alertas hubo.


