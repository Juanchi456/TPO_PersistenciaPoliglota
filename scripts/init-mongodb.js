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
database.LecturasIoT.createIndex({ "sensor.id_sensor": 1, "fecha_y_hora": -1 });
database.LecturasIoT.createIndex({ posicion_gps: "2dsphere" });

ensureCollection("Chats");
ensureCollection("EventosLogisticos");
database.EventosLogisticos.createIndex(
  { fecha: 1 },
  {
    expireAfterSeconds: 2592000,
    partialFilterExpression: { tipo_registro: "Alerta" }
  }
);
database.EventosLogisticos.createIndex({ id_envio: 1 });

ensureCollection("Reportes");
ensureCollection("PrediccionesRiesgo");
database.PrediccionesRiesgo.createIndex({ id_envio: 1 });
