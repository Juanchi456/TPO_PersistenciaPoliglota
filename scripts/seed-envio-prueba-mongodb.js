// Lecturas IoT de los envíos ENV-2026-0062 a ENV-2026-0067 (después de
// seed-envio-prueba.sql). Idempotente: elimina y recrea solo los documentos de
// esos envíos.
//
// Lecturas cada 6 horas por sensor, desde la asignación del contenedor al envío
// hasta 2026-11-06 00:00 (hora de Argentina, -03:00, igual que PostgreSQL).
// Cada contenedor tiene un sensor GPS (G18).
//
// Posiciones: los envíos PREPARANDO y PENDIENTE siguen en su ciudad de origen;
// ENV-2026-0063 (EN_TRANSITO) va de Córdoba al aeropuerto entre el 2026-11-04 y el
// 2026-11-05, y ENV-2026-0066 (EN_TRANSITO) va de Rosario al puerto el 2026-11-05.
//
// Falla de sensor: SNS-0032 (HUMEDAD, CNT-0013) informa ERROR desde
// 2026-11-05 12:00; la primera de esas lecturas abre el incidente INC-2026-0023 y las
// siguientes quedan asociadas, como lo hace MonitoreoService.procesarEstadoSensores.
// Los valores no superan las reglas de monitoreo: no hay alertas.

const database = db.getSiblingDB("tpo_logistica");

const SEIS_HORAS = 6 * 60 * 60 * 1000;
const FIN = new Date("2026-11-06T00:00:00-03:00").getTime();

const contenedores = [
  {
    "id_envio": "ENV-2026-0062",
    "id_contenedor": "CNT-0011",
    "desde": "2026-11-01T00:00:00-03:00",
    "refrigerado": true,
    "origen": [
      -58.3816,
      -34.6037
    ],
    "destino": null,
    "sensores": [
      {
        "id": "SNS-0029",
        "tipo": "TEMPERATURA",
        "bateria": 95.0
      },
      {
        "id": "SNS-0030",
        "tipo": "GPS",
        "bateria": 92.0
      }
    ]
  },
  {
    "id_envio": "ENV-2026-0063",
    "id_contenedor": "CNT-0012",
    "desde": "2026-11-02T00:00:00-03:00",
    "refrigerado": false,
    "origen": [
      -64.1888,
      -31.4201
    ],
    "destino": [
      -64.2081,
      -31.3236
    ],
    "salida": "2026-11-04T00:00:00-03:00",
    "llegada": "2026-11-05T00:00:00-03:00",
    "sensores": [
      {
        "id": "SNS-0031",
        "tipo": "GPS",
        "bateria": 95.0
      }
    ]
  },
  {
    "id_envio": "ENV-2026-0064",
    "id_contenedor": "CNT-0013",
    "desde": "2026-11-03T00:00:00-03:00",
    "refrigerado": true,
    "origen": [
      -60.6393,
      -32.9442
    ],
    "destino": null,
    "sensores": [
      {
        "id": "SNS-0032",
        "tipo": "HUMEDAD",
        "bateria": 88.0,
        "errorDesde": "2026-11-05T12:00:00-03:00"
      },
      {
        "id": "SNS-0033",
        "tipo": "GPS",
        "bateria": 92.0
      }
    ]
  },
  {
    "id_envio": "ENV-2026-0065",
    "id_contenedor": "CNT-0014",
    "desde": "2026-11-03T00:00:00-03:00",
    "refrigerado": false,
    "origen": [
      -68.8458,
      -32.8895
    ],
    "destino": null,
    "sensores": [
      {
        "id": "SNS-0034",
        "tipo": "GPS",
        "bateria": 95.0
      }
    ]
  },
  {
    "id_envio": "ENV-2026-0066",
    "id_contenedor": "CNT-0015",
    "desde": "2026-11-04T00:00:00-03:00",
    "refrigerado": false,
    "origen": [
      -60.6393,
      -32.9442
    ],
    "destino": [
      -60.6286,
      -32.9701
    ],
    "salida": "2026-11-05T00:00:00-03:00",
    "llegada": "2026-11-06T00:00:00-03:00",
    "sensores": [
      {
        "id": "SNS-0035",
        "tipo": "HUMEDAD",
        "bateria": 95.0
      },
      {
        "id": "SNS-0036",
        "tipo": "GPS",
        "bateria": 92.0
      }
    ]
  },
  {
    "id_envio": "ENV-2026-0067",
    "id_contenedor": "CNT-0016",
    "desde": "2026-11-04T00:00:00-03:00",
    "refrigerado": true,
    "origen": [
      -58.3816,
      -34.6037
    ],
    "destino": null,
    "sensores": [
      {
        "id": "SNS-0037",
        "tipo": "TEMPERATURA",
        "bateria": 95.0
      },
      {
        "id": "SNS-0038",
        "tipo": "GPS",
        "bateria": 92.0
      }
    ]
  }
];

function redondear(valor, decimales) {
  const factor = Math.pow(10, decimales);
  return Math.round(valor * factor) / factor;
}

function posicion(contenedor, momento, i) {
  let avance = 0;
  if (contenedor.destino) {
    const salida = new Date(contenedor.salida).getTime();
    const llegada = new Date(contenedor.llegada).getTime();
    avance = Math.min(1, Math.max(0, (momento - salida) / (llegada - salida)));
  }
  const base = contenedor.destino
    ? [contenedor.origen[0] + (contenedor.destino[0] - contenedor.origen[0]) * avance,
       contenedor.origen[1] + (contenedor.destino[1] - contenedor.origen[1]) * avance]
    : contenedor.origen;
  // Pequeña variación de la señal GPS (unos metros).
  return { type: "Point", coordinates: [redondear(base[0] + Math.sin(i) * 0.0004, 5),
                                         redondear(base[1] + Math.cos(i) * 0.0004, 5)] };
}

const DE_LA_SEMILLA = { id_envio: { $gte: "ENV-2026-0062", $lte: "ENV-2026-0067" } };
database.LecturasIoT.deleteMany(DE_LA_SEMILLA);
database.Incidentes.deleteMany(DE_LA_SEMILLA);

const lecturas = [];
const incidentes = [];

contenedores.forEach((contenedor, c) => {
  const desde = new Date(contenedor.desde).getTime();
  contenedor.sensores.forEach(sensor => {
    const errorDesde = sensor.errorDesde ? new Date(sensor.errorDesde).getTime() : null;
    for (let i = 0, momento = desde; momento <= FIN; i++, momento += SEIS_HORAS) {
      const fecha = new Date(momento);
      const ruido = Math.sin((c + 1) * 3 + i * 1.1);
      const enError = errorDesde !== null && momento >= errorDesde;
      const idLectura = `LECT-${contenedor.id_envio}-${sensor.id}-${String(i).padStart(3, "0")}`;
      const lectura = {
        id_lectura: idLectura,
        fecha_y_hora: fecha,
        id_sensor: sensor.id,
        id_contenedor: contenedor.id_contenedor,
        id_envio: contenedor.id_envio,
        tipo_sensor: sensor.tipo,
        temperatura: redondear(contenedor.refrigerado ? 4.0 + ruido * 0.4 : 19.0 + ruido * 2, 2),
        humedad: redondear((contenedor.refrigerado ? 68 : 55) + ruido * 4, 2),
        vibracion: redondear(1.0 + Math.abs(ruido) * 0.5, 2),
        nivel_de_bateria: redondear(sensor.bateria - i * 0.1, 2),
        posicion_gps: posicion(contenedor, momento, i),
        sensor: { id_sensor: sensor.id, tipo: sensor.tipo, estado: enError ? "ERROR" : "ACTIVO" },
        calidad: enError ? "SENSOR_CON_FALLA" : "VALIDA"
      };
      if (enError) {
        const idIncidente = "INC-2026-0023";
        if (incidentes.length === 0) {
          incidentes.push({
            id_incidente: idIncidente,
            id_lectura_origen: idLectura,
            id_sensor: sensor.id,
            id_contenedor: contenedor.id_contenedor,
            id_envio: contenedor.id_envio,
            tipo: "SENSOR_EN_ERROR",
            severidad: "ALTA",
            estado: "ABIERTO",
            descripcion: `El sensor ${sensor.id} (${sensor.tipo}) informó estado ERROR`,
            fecha_inicio: fecha,
            ubicacion: lectura.posicion_gps
          });
        }
        lectura.id_incidente = idIncidente;
      }
      lecturas.push(lectura);
    }
  });
});

database.LecturasIoT.insertMany(lecturas);
database.Incidentes.insertMany(incidentes);

print(`Lecturas: ${lecturas.length} | Incidentes: ${incidentes.length}`);
