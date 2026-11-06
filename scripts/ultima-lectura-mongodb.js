// Genera /tmp/ultima-lectura.sql con la última lectura de cada sensor (fecha en
// hora de Argentina y batería), para registrarla en sensor de PostgreSQL. Lo usa
// sincronizar-ultima-lectura.ps1 después de cargar lecturas de prueba.
const fs = require("fs");
const database = db.getSiblingDB("tpo_logistica");
const ARGENTINA_MS = -3 * 60 * 60 * 1000;

const ultimas = database.LecturasIoT.aggregate([
  { $sort: { fecha_y_hora: -1 } },
  { $group: { _id: "$id_sensor", fecha: { $first: "$fecha_y_hora" }, bateria: { $first: "$nivel_de_bateria" } } },
  { $sort: { _id: 1 } }
]).toArray();

const sql = ultimas
  .filter(u => u._id && /^[A-Za-z0-9_-]+$/.test(u._id))
  .map(u => {
    const local = new Date(u.fecha.getTime() + ARGENTINA_MS).toISOString().slice(0, 19).replace("T", " ");
    const bateria = typeof u.bateria === "number" ? u.bateria : "bateria_actual";
    return `UPDATE sensor SET fecha_ultima_lectura = TIMESTAMP '${local}', bateria_actual = ${bateria} ` +
           `WHERE id_sensor = '${u._id}';`;
  });

fs.writeFileSync("/tmp/ultima-lectura.sql", sql.join("\n") + "\n");
print(`Sensores con última lectura: ${sql.length}`);
