// Conversaciones de demostración para la mensajería (colección Mensajes).
// Texto fijo, escrito a mano. Idempotente: elimina y recrea los mensajes TEST-MSG-*.
// Requiere que existan en PostgreSQL las partes 9001, 9002 (clientes), 9103
// (proveedor) y 9104 (operador logístico), cargadas por seed-envio-prueba.sql.
//
// Ejecución: .\scripts\seed-mensajes.ps1
//
// direccion: ENVIADO = la empresa le escribe a la parte; RECIBIDO = la parte responde.

const database = db.getSiblingDB("tpo_logistica");
database.Mensajes.createIndex({ tipo_parte: 1, id_parte: 1, fecha: 1 });
database.Mensajes.deleteMany({ id_mensaje: /^TEST-MSG-/ });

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
  // Cliente 9002: atrasos hacia Lisboa.
  mensaje("TEST-MSG-001", "CLIENTE", 9002, "RECIBIDO", "2026-10-20T13:05:00Z",
    "Buenas tardes. El envío TEST-HIST-021 a Lisboa todavía no tiene fecha de arribo. ¿Pueden confirmarla?"),
  mensaje("TEST-MSG-002", "CLIENTE", 9002, "ENVIADO", "2026-10-20T14:30:00Z",
    "Hola. El buque salió de Buenos Aires el 20/10; el arribo estimado a Lisboa es el 09/11."),
  mensaje("TEST-MSG-003", "CLIENTE", 9002, "RECIBIDO", "2026-10-28T09:12:00Z",
    "Vimos que hay un temporal en el Atlántico. Los últimos tres envíos a Portugal llegaron tarde; necesitamos previsibilidad."),
  mensaje("TEST-MSG-004", "CLIENTE", 9002, "ENVIADO", "2026-10-28T10:00:00Z",
    "Entendemos la preocupación. Abrimos un incidente por condiciones climáticas y les enviaremos un parte diario hasta el arribo."),

  // Cliente 9001: envío demorado en Santos.
  mensaje("TEST-MSG-011", "CLIENTE", 9001, "ENVIADO", "2026-10-24T11:00:00Z",
    "Les informamos que el envío TEST-HIST-022 está demorado: el buque no tiene turno de descarga en Santos."),
  mensaje("TEST-MSG-012", "CLIENTE", 9001, "RECIBIDO", "2026-10-24T11:45:00Z",
    "Es carga refrigerada. ¿Pueden garantizar la cadena de frío mientras espera?"),
  mensaje("TEST-MSG-013", "CLIENTE", 9001, "ENVIADO", "2026-10-25T13:20:00Z",
    "El contenedor registró un pico de temperatura y ya está en revisión. Les compartimos el registro de lecturas apenas esté disponible."),

  // Proveedor 9103 (transporte marítimo): congestión en Santos.
  mensaje("TEST-MSG-021", "PROVEEDOR", 9103, "ENVIADO", "2026-10-23T15:00:00Z",
    "¿Tienen novedades sobre el turno de descarga del envío TEST-HIST-022 en Santos?"),
  mensaje("TEST-MSG-022", "PROVEEDOR", 9103, "RECIBIDO", "2026-10-23T18:10:00Z",
    "La terminal sigue congestionada. Estimamos descarga entre el 06/11 y el 08/11."),
  mensaje("TEST-MSG-023", "PROVEEDOR", 9103, "ENVIADO", "2026-10-31T12:00:00Z",
    "Recibimos la factura de octubre. Se abonará con el cierre mensual de proveedores."),

  // Operador logístico 9104: coordinación de tramos marítimos.
  mensaje("TEST-MSG-031", "OPERADOR_LOGISTICO", 9104, "RECIBIDO", "2026-10-29T08:30:00Z",
    "Parte de situación: TEST-HIST-021 detenido por temporal, TEST-HIST-022 en espera de turno en Santos."),
  mensaje("TEST-MSG-032", "OPERADOR_LOGISTICO", 9104, "ENVIADO", "2026-10-29T09:15:00Z",
    "Gracias. Por favor prioricen la descarga del contenedor refrigerado de TEST-HIST-022."),
  mensaje("TEST-MSG-033", "OPERADOR_LOGISTICO", 9104, "RECIBIDO", "2026-10-29T16:40:00Z",
    "Confirmado. Pedimos prioridad a la terminal por tratarse de carga refrigerada.")
]);

print("Mensajes de demostración: " + database.Mensajes.countDocuments({ id_mensaje: /^TEST-MSG-/ }));
