// Conversaciones de demostración para la mensajería (colección Mensajes).
// Texto fijo, escrito a mano. Idempotente: elimina y recrea los mensajes MSG-2026-*
// (los que envía la aplicación tienen la forma MSG-XXXXXXXX y no se tocan).
// Requiere que existan en PostgreSQL los clientes 9001, 9002, 9005 y 9006, el
// proveedor 9103, el operador logístico 9104 (cargados por seed-envio-prueba.sql),
// el proveedor 9110 y el operador logístico 9111 (cargados por seed-analitica.sql).
//
// Ejecución: .\scripts\seed-mensajes.ps1
//
// direccion: ENVIADO = la empresa le escribe a la parte; RECIBIDO = la parte responde.

const database = db.getSiblingDB("tpo_logistica");
database.Mensajes.createIndex({ tipo_parte: 1, id_parte: 1, fecha: 1 });
database.Mensajes.deleteMany({ id_mensaje: /^MSG-2026-/ });

function mensaje(id, tipo, parte, direccion, fecha, texto) {
  return {
    id_mensaje: id,
    tipo_parte: tipo,
    id_parte: parte,
    direccion: direccion,
    texto: texto,
    fecha: new Date(fecha)
  };
}

database.Mensajes.insertMany([
  // Bodegas Altos de Córdoba (9002): atrasos hacia Lisboa.
  mensaje("MSG-2026-0001", "CLIENTE", 9002, "RECIBIDO", "2026-10-20T13:05:00Z",
    "Buenas tardes. El envío ENV-2026-0056 a Lisboa todavía no tiene fecha de arribo. ¿Pueden confirmarla?"),
  mensaje("MSG-2026-0002", "CLIENTE", 9002, "ENVIADO", "2026-10-20T14:30:00Z",
    "Hola. El buque zarpó de Rosario el 20/10; el arribo estimado a Lisboa es el 09/11."),
  mensaje("MSG-2026-0003", "CLIENTE", 9002, "RECIBIDO", "2026-10-28T09:12:00Z",
    "Vimos que hay un temporal en el Atlántico. Los últimos envíos a Portugal llegaron tarde; necesitamos previsibilidad."),
  mensaje("MSG-2026-0004", "CLIENTE", 9002, "ENVIADO", "2026-10-28T10:00:00Z",
    "Entendemos la preocupación. Abrimos un incidente por condiciones climáticas y les enviaremos un parte diario hasta el arribo."),

  // Frigorífico La Pampeana (9001): envío demorado en Santos.
  mensaje("MSG-2026-0011", "CLIENTE", 9001, "ENVIADO", "2026-10-24T11:00:00Z",
    "Les informamos que el envío ENV-2026-0053 está demorado: el buque no tiene turno de descarga en Santos."),
  mensaje("MSG-2026-0012", "CLIENTE", 9001, "RECIBIDO", "2026-10-24T11:45:00Z",
    "Es carga refrigerada. ¿Pueden garantizar la cadena de frío mientras espera?"),
  mensaje("MSG-2026-0013", "CLIENTE", 9001, "ENVIADO", "2026-10-25T13:20:00Z",
    "El contenedor registró un pico de temperatura y ya está en revisión. Les compartimos el registro de lecturas apenas esté disponible."),

  // Naviera Atlántico Sur (9103, proveedor marítimo): congestión en Santos.
  mensaje("MSG-2026-0021", "PROVEEDOR", 9103, "ENVIADO", "2026-10-23T15:00:00Z",
    "¿Tienen novedades sobre el turno de descarga del envío ENV-2026-0053 en Santos?"),
  mensaje("MSG-2026-0022", "PROVEEDOR", 9103, "RECIBIDO", "2026-10-23T18:10:00Z",
    "La terminal sigue congestionada. Estimamos descarga entre el 06/11 y el 08/11."),
  mensaje("MSG-2026-0023", "PROVEEDOR", 9103, "ENVIADO", "2026-10-31T12:00:00Z",
    "Recibimos la factura de octubre. Se abonará con el cierre mensual de proveedores."),

  // Agencia Marítima del Sur (9104, operador logístico): coordinación de tramos marítimos.
  mensaje("MSG-2026-0031", "OPERADOR_LOGISTICO", 9104, "RECIBIDO", "2026-10-29T08:30:00Z",
    "Parte de situación: ENV-2026-0056 detenido por temporal, ENV-2026-0053 en espera de turno en Santos."),
  mensaje("MSG-2026-0032", "OPERADOR_LOGISTICO", 9104, "ENVIADO", "2026-10-29T09:15:00Z",
    "Gracias. Por favor prioricen la descarga del contenedor refrigerado de ENV-2026-0053."),
  mensaje("MSG-2026-0033", "OPERADOR_LOGISTICO", 9104, "RECIBIDO", "2026-10-29T16:40:00Z",
    "Confirmado. Pedimos prioridad a la terminal por tratarse de carga refrigerada."),

  // Agroexportadora del Litoral (9005): paro portuario en Santos.
  mensaje("MSG-2026-0041", "CLIENTE", 9005, "ENVIADO", "2026-10-28T12:10:00Z",
    "Les avisamos que el envío ENV-2026-0057 quedó detenido en Santos por un paro de estibadores."),
  mensaje("MSG-2026-0042", "CLIENTE", 9005, "RECIBIDO", "2026-10-28T13:02:00Z",
    "Tenemos un compromiso de entrega con el comprador para el 05/11. ¿Hay alguna alternativa de descarga?"),
  mensaje("MSG-2026-0043", "CLIENTE", 9005, "ENVIADO", "2026-10-29T10:25:00Z",
    "Consultamos la terminal de Guarujá, pero no tiene ventanas libres esta semana. Seguimos el caso como incidente prioritario."),
  mensaje("MSG-2026-0044", "CLIENTE", 9005, "RECIBIDO", "2026-11-03T16:40:00Z",
    "Entendido. Por favor envíennos la nueva fecha estimada apenas se normalice la terminal."),

  // Laboratorios Farmacéuticos Tandil (9006): cadena de frío en envíos aéreos.
  mensaje("MSG-2026-0051", "CLIENTE", 9006, "RECIBIDO", "2026-11-04T10:15:00Z",
    "Necesitamos que el envío ENV-2026-0067 a Miami viaje entre 2 y 8 °C durante todo el trayecto."),
  mensaje("MSG-2026-0052", "CLIENTE", 9006, "ENVIADO", "2026-11-04T11:00:00Z",
    "Asignamos un contenedor refrigerado con sensor de temperatura; las lecturas quedan registradas cada 6 horas."),
  mensaje("MSG-2026-0053", "CLIENTE", 9006, "RECIBIDO", "2026-11-04T11:20:00Z",
    "Perfecto. Les pedimos el registro de temperaturas al momento de la entrega."),

  // Línea Naviera Cruz del Sur (9110, proveedor marítimo): reservas a Europa del Norte.
  mensaje("MSG-2026-0061", "PROVEEDOR", 9110, "ENVIADO", "2026-10-21T14:00:00Z",
    "Solicitamos confirmar la reserva de bodega para los envíos ENV-2026-0058 (Rotterdam) y ENV-2026-0059 (Hamburgo)."),
  mensaje("MSG-2026-0062", "PROVEEDOR", 9110, "RECIBIDO", "2026-10-21T17:35:00Z",
    "Reservas confirmadas en el mismo buque, con conexión eléctrica para los dos contenedores refrigerados."),
  mensaje("MSG-2026-0063", "PROVEEDOR", 9110, "ENVIADO", "2026-10-22T09:00:00Z",
    "Gracias. Les enviamos la documentación de embarque antes del cierre de recepción."),

  // Ultramar Logística (9111, operador logístico): seguimiento de los tramos marítimos.
  mensaje("MSG-2026-0071", "OPERADOR_LOGISTICO", 9111, "RECIBIDO", "2026-10-26T18:45:00Z",
    "Zarpe confirmado. ETA Rotterdam 16/11 y Hamburgo 19/11, sin novedades a bordo."),
  mensaje("MSG-2026-0072", "OPERADOR_LOGISTICO", 9111, "ENVIADO", "2026-10-26T19:30:00Z",
    "Recibido. Por favor avisen si el buque modifica la rotación de puertos."),
  mensaje("MSG-2026-0073", "OPERADOR_LOGISTICO", 9111, "RECIBIDO", "2026-11-02T15:10:00Z",
    "Rotación sin cambios. Los contenedores refrigerados mantienen la temperatura programada.")
]);

print("Mensajes de demostración: " + database.Mensajes.countDocuments({ id_mensaje: /^MSG-2026-/ }));
