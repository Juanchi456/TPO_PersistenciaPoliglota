// =============================================================================
// MongoDB: creación de la base documental (tpo_logistica).
// Colecciones:
//   LecturasIoT        lecturas de sensores (serie temporal, posición GeoJSON)
//   Alertas            lecturas fuera de rango según las reglas de monitoreo
//   Incidentes         fallas de sensor (una lectura informa el sensor en ERROR o
//                      INACTIVO) e incidentes operativos (demoras, daños, clima);
//                      estados ABIERTO, EN_TRATAMIENTO, RESUELTO, CERRADO.
//                      No se generan a partir de las alertas.
//   PrediccionesRiesgo predicciones de atraso por envío
//   Mensajes           mensajería de la empresa con clientes, proveedores y
//                      operadores logísticos
// Idempotente: puede ejecutarse sobre una base vacía o ya creada.
// =============================================================================
const database = db.getSiblingDB("tpo_logistica");

const lecturaValidator = {
  $jsonSchema: {
    bsonType: "object",
    required: ["fecha_y_hora", "temperatura", "humedad", "posicion_gps", "sensor"],
    properties: {
      fecha_y_hora: { bsonType: ["date", "string"] },
      temperatura: { bsonType: "number" },
      humedad: { bsonType: "number" },
      vibracion: { bsonType: "number" },
      nivel_de_bateria: { bsonType: "number" },
      posicion_gps: {
        bsonType: "object",
        required: ["type", "coordinates"],
        properties: {
          type: { enum: ["Point"] },
          coordinates: {
            bsonType: "array",
            minItems: 2,
            maxItems: 2,
            items: { bsonType: "number" }
          }
        }
      },
      sensor: { bsonType: "object" }
    }
  }
};

function ensureCollection(name, options) {
  if (!database.getCollectionNames().includes(name)) {
    database.createCollection(name, options || {});
  } else if (options && options.validator) {
    database.runCommand({
      collMod: name,
      validator: options.validator,
      validationLevel: options.validationLevel || "moderate",
      validationAction: options.validationAction || "error"
    });
  }
}

ensureCollection("LecturasIoT", {
  validator: lecturaValidator,
  validationLevel: "moderate",
  validationAction: "error"
});
database.LecturasIoT.createIndex({ id_sensor: 1, fecha_y_hora: -1 });
database.LecturasIoT.createIndex({ id_contenedor: 1, fecha_y_hora: -1 });
database.LecturasIoT.createIndex({ id_envio: 1, fecha_y_hora: -1 });
database.LecturasIoT.createIndex({ posicion_gps: "2dsphere" });
// Lecturas de sensores con falla pendientes de asociar a un incidente.
database.LecturasIoT.createIndex({ "sensor.estado": 1, id_incidente: 1, fecha_y_hora: 1 });

ensureCollection("PrediccionesRiesgo");
database.PrediccionesRiesgo.createIndex({ id_envio: 1 });
ensureCollection("Incidentes");
ensureCollection("Alertas");
ensureCollection("Mensajes");
database.Incidentes.createIndex({ id_envio: 1, estado: 1 });
database.Incidentes.createIndex({ fecha_inicio: -1 });
database.Incidentes.createIndex({ id_sensor: 1, tipo: 1, estado: 1 });
database.Alertas.createIndex({ id_envio: 1, estado: 1 });
database.Alertas.createIndex({ id_sensor: 1, estado: 1 });
database.Alertas.createIndex({ fecha: -1 });
database.Alertas.createIndex({ id_alerta: 1 }, { unique: true });
database.Mensajes.createIndex({ tipo_parte: 1, id_parte: 1, fecha: 1 });
database.Mensajes.createIndex({ id_difusion: 1 }, { sparse: true });
