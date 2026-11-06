// Telemetría, alertas e incidentes históricos para los envíos TEST-HIST-*.
// Se ejecuta después de seed-analitica.sql (usa los mismos IDs de envío,
// contenedor y sensor). Idempotente: elimina y recrea solo documentos TEST-HIST-*.
//
// Ejecución:
//   .\scripts\seed-analitica.ps1  (carga los tres motores en orden)
//   o bien: mongosh -u <usuario> -p <password> --file seed-analitica-mongodb.js
//
// Fechas en hora de Argentina (-03:00), igual que los TIMESTAMP de PostgreSQL.
//
// Lecturas: cada 12 horas por sensor, desde el despacho real hasta la entrega
// (o hasta 2026-11-04 si el envío sigue activo), con la posición interpolada
// entre origen y destino. Picos de temperatura:
//   ALTO -> 11 a 13 °C durante tres lecturas (supera la regla > 8 °C: alertas).
//   LEVE -> 7.5 °C en una lectura (no supera la regla, pero es una anomalía estadística).
//
// Incidentes de sensor: los incidentes no salen de las alertas. En los envíos con
// estado_incidente_sensor, el sensor GPS informa una falla en dos lecturas a partir
// de la mitad del recorrido (ERROR si el incidente está resuelto, INACTIVO si sigue
// abierto); la primera abre el incidente y ambas quedan asociadas con id_incidente,
// como lo hace MonitoreoService.procesarEstadoSensores.

const database = db.getSiblingDB("tpo_logistica");

const envios = [
  {
    "id_envio": "TEST-HIST-001",
    "n": 1,
    "id_contenedor": "TEST-HIST-CONT-01",
    "sensores": [
      {
        "id": "TEST-HIST-SENS-011",
        "tipo": "TEMPERATURA"
      },
      {
        "id": "TEST-HIST-SENS-012",
        "tipo": "GPS"
      }
    ],
    "desde": "2026-01-07T00:00:00-03:00",
    "hasta": "2026-01-27T00:00:00-03:00",
    "refrigerado": true,
    "pico": null,
    "origen": [
      -58.3816,
      -34.6037
    ],
    "destino": [
      -3.7038,
      40.4168
    ],
    "estado_incidente_sensor": null
  },
  {
    "id_envio": "TEST-HIST-002",
    "n": 2,
    "id_contenedor": "TEST-HIST-CONT-04",
    "sensores": [
      {
        "id": "TEST-HIST-SENS-041",
        "tipo": "HUMEDAD"
      },
      {
        "id": "TEST-HIST-SENS-042",
        "tipo": "GPS"
      }
    ],
    "desde": "2026-02-12T00:00:00-03:00",
    "hasta": "2026-03-05T00:00:00-03:00",
    "refrigerado": false,
    "pico": null,
    "origen": [
      -58.3816,
      -34.6037
    ],
    "destino": [
      -3.7038,
      40.4168
    ],
    "estado_incidente_sensor": null
  },
  {
    "id_envio": "TEST-HIST-003",
    "n": 3,
    "id_contenedor": "TEST-HIST-CONT-03",
    "sensores": [
      {
        "id": "TEST-HIST-SENS-031",
        "tipo": "TEMPERATURA"
      },
      {
        "id": "TEST-HIST-SENS-032",
        "tipo": "GPS"
      }
    ],
    "desde": "2026-03-04T00:00:00-03:00",
    "hasta": "2026-03-17T00:00:00-03:00",
    "refrigerado": true,
    "pico": null,
    "origen": [
      -60.6393,
      -32.9442
    ],
    "destino": [
      -46.3336,
      -23.9608
    ],
    "estado_incidente_sensor": null
  },
  {
    "id_envio": "TEST-HIST-004",
    "n": 4,
    "id_contenedor": "TEST-HIST-CONT-02",
    "sensores": [
      {
        "id": "TEST-HIST-SENS-021",
        "tipo": "HUMEDAD"
      },
      {
        "id": "TEST-HIST-SENS-022",
        "tipo": "GPS"
      }
    ],
    "desde": "2026-04-08T00:00:00-03:00",
    "hasta": "2026-04-11T00:00:00-03:00",
    "refrigerado": false,
    "pico": null,
    "origen": [
      -58.3816,
      -34.6037
    ],
    "destino": [
      -80.1918,
      25.7617
    ],
    "estado_incidente_sensor": null
  },
  {
    "id_envio": "TEST-HIST-005",
    "n": 5,
    "id_contenedor": "TEST-HIST-CONT-02",
    "sensores": [
      {
        "id": "TEST-HIST-SENS-021",
        "tipo": "HUMEDAD"
      },
      {
        "id": "TEST-HIST-SENS-022",
        "tipo": "GPS"
      }
    ],
    "desde": "2026-06-03T00:00:00-03:00",
    "hasta": "2026-06-23T00:00:00-03:00",
    "refrigerado": false,
    "pico": null,
    "origen": [
      -58.3816,
      -34.6037
    ],
    "destino": [
      -3.7038,
      40.4168
    ],
    "estado_incidente_sensor": null
  },
  {
    "id_envio": "TEST-HIST-006",
    "n": 6,
    "id_contenedor": "TEST-HIST-CONT-03",
    "sensores": [
      {
        "id": "TEST-HIST-SENS-031",
        "tipo": "TEMPERATURA"
      },
      {
        "id": "TEST-HIST-SENS-032",
        "tipo": "GPS"
      }
    ],
    "desde": "2026-07-08T00:00:00-03:00",
    "hasta": "2026-07-20T00:00:00-03:00",
    "refrigerado": true,
    "pico": "ALTO",
    "origen": [
      -60.6393,
      -32.9442
    ],
    "destino": [
      -46.3336,
      -23.9608
    ],
    "estado_incidente_sensor": "RESUELTO"
  },
  {
    "id_envio": "TEST-HIST-007",
    "n": 7,
    "id_contenedor": "TEST-HIST-CONT-02",
    "sensores": [
      {
        "id": "TEST-HIST-SENS-021",
        "tipo": "HUMEDAD"
      },
      {
        "id": "TEST-HIST-SENS-022",
        "tipo": "GPS"
      }
    ],
    "desde": "2026-01-14T00:00:00-03:00",
    "hasta": "2026-02-10T00:00:00-03:00",
    "refrigerado": false,
    "pico": null,
    "origen": [
      -64.1888,
      -31.4201
    ],
    "destino": [
      -9.1393,
      38.7223
    ],
    "estado_incidente_sensor": null
  },
  {
    "id_envio": "TEST-HIST-008",
    "n": 8,
    "id_contenedor": "TEST-HIST-CONT-05",
    "sensores": [
      {
        "id": "TEST-HIST-SENS-051",
        "tipo": "TEMPERATURA"
      },
      {
        "id": "TEST-HIST-SENS-052",
        "tipo": "GPS"
      }
    ],
    "desde": "2026-04-15T00:00:00-03:00",
    "hasta": "2026-05-11T00:00:00-03:00",
    "refrigerado": true,
    "pico": "ALTO",
    "origen": [
      -64.1888,
      -31.4201
    ],
    "destino": [
      -9.1393,
      38.7223
    ],
    "estado_incidente_sensor": "RESUELTO"
  },
  {
    "id_envio": "TEST-HIST-009",
    "n": 9,
    "id_contenedor": "TEST-HIST-CONT-02",
    "sensores": [
      {
        "id": "TEST-HIST-SENS-021",
        "tipo": "HUMEDAD"
      },
      {
        "id": "TEST-HIST-SENS-022",
        "tipo": "GPS"
      }
    ],
    "desde": "2026-07-15T00:00:00-03:00",
    "hasta": "2026-08-12T00:00:00-03:00",
    "refrigerado": false,
    "pico": null,
    "origen": [
      -64.1888,
      -31.4201
    ],
    "destino": [
      -9.1393,
      38.7223
    ],
    "estado_incidente_sensor": null
  },
  {
    "id_envio": "TEST-HIST-010",
    "n": 10,
    "id_contenedor": "TEST-HIST-CONT-04",
    "sensores": [
      {
        "id": "TEST-HIST-SENS-041",
        "tipo": "HUMEDAD"
      },
      {
        "id": "TEST-HIST-SENS-042",
        "tipo": "GPS"
      }
    ],
    "desde": "2026-05-06T00:00:00-03:00",
    "hasta": "2026-05-26T00:00:00-03:00",
    "refrigerado": false,
    "pico": null,
    "origen": [
      -58.3816,
      -34.6037
    ],
    "destino": [
      -3.7038,
      40.4168
    ],
    "estado_incidente_sensor": null
  },
  {
    "id_envio": "TEST-HIST-011",
    "n": 11,
    "id_contenedor": "TEST-HIST-CONT-05",
    "sensores": [
      {
        "id": "TEST-HIST-SENS-051",
        "tipo": "TEMPERATURA"
      },
      {
        "id": "TEST-HIST-SENS-052",
        "tipo": "GPS"
      }
    ],
    "desde": "2026-02-04T00:00:00-03:00",
    "hasta": "2026-03-02T00:00:00-03:00",
    "refrigerado": true,
    "pico": null,
    "origen": [
      -58.3816,
      -34.6037
    ],
    "destino": [
      2.3522,
      48.8566
    ],
    "estado_incidente_sensor": null
  },
  {
    "id_envio": "TEST-HIST-012",
    "n": 12,
    "id_contenedor": "TEST-HIST-CONT-04",
    "sensores": [
      {
        "id": "TEST-HIST-SENS-041",
        "tipo": "HUMEDAD"
      },
      {
        "id": "TEST-HIST-SENS-042",
        "tipo": "GPS"
      }
    ],
    "desde": "2026-06-17T00:00:00-03:00",
    "hasta": "2026-07-11T00:00:00-03:00",
    "refrigerado": false,
    "pico": null,
    "origen": [
      -58.3816,
      -34.6037
    ],
    "destino": [
      2.3522,
      48.8566
    ],
    "estado_incidente_sensor": null
  },
  {
    "id_envio": "TEST-HIST-013",
    "n": 13,
    "id_contenedor": "TEST-HIST-CONT-04",
    "sensores": [
      {
        "id": "TEST-HIST-SENS-041",
        "tipo": "HUMEDAD"
      },
      {
        "id": "TEST-HIST-SENS-042",
        "tipo": "GPS"
      }
    ],
    "desde": "2026-08-05T00:00:00-03:00",
    "hasta": "2026-08-08T00:00:00-03:00",
    "refrigerado": false,
    "pico": null,
    "origen": [
      -58.3816,
      -34.6037
    ],
    "destino": [
      -80.1918,
      25.7617
    ],
    "estado_incidente_sensor": null
  },
  {
    "id_envio": "TEST-HIST-014",
    "n": 14,
    "id_contenedor": "TEST-HIST-CONT-03",
    "sensores": [
      {
        "id": "TEST-HIST-SENS-031",
        "tipo": "TEMPERATURA"
      },
      {
        "id": "TEST-HIST-SENS-032",
        "tipo": "GPS"
      }
    ],
    "desde": "2026-01-21T00:00:00-03:00",
    "hasta": "2026-01-24T00:00:00-03:00",
    "refrigerado": true,
    "pico": null,
    "origen": [
      -68.8458,
      -32.8895
    ],
    "destino": [
      -70.6693,
      -33.4489
    ],
    "estado_incidente_sensor": null
  },
  {
    "id_envio": "TEST-HIST-015",
    "n": 15,
    "id_contenedor": "TEST-HIST-CONT-01",
    "sensores": [
      {
        "id": "TEST-HIST-SENS-011",
        "tipo": "TEMPERATURA"
      },
      {
        "id": "TEST-HIST-SENS-012",
        "tipo": "GPS"
      }
    ],
    "desde": "2026-03-18T00:00:00-03:00",
    "hasta": "2026-03-21T00:00:00-03:00",
    "refrigerado": true,
    "pico": "LEVE",
    "origen": [
      -68.8458,
      -32.8895
    ],
    "destino": [
      -70.6693,
      -33.4489
    ],
    "estado_incidente_sensor": null
  },
  {
    "id_envio": "TEST-HIST-016",
    "n": 16,
    "id_contenedor": "TEST-HIST-CONT-02",
    "sensores": [
      {
        "id": "TEST-HIST-SENS-021",
        "tipo": "HUMEDAD"
      },
      {
        "id": "TEST-HIST-SENS-022",
        "tipo": "GPS"
      }
    ],
    "desde": "2026-05-20T00:00:00-03:00",
    "hasta": "2026-05-24T00:00:00-03:00",
    "refrigerado": false,
    "pico": null,
    "origen": [
      -68.8458,
      -32.8895
    ],
    "destino": [
      -70.6693,
      -33.4489
    ],
    "estado_incidente_sensor": null
  },
  {
    "id_envio": "TEST-HIST-017",
    "n": 17,
    "id_contenedor": "TEST-HIST-CONT-04",
    "sensores": [
      {
        "id": "TEST-HIST-SENS-041",
        "tipo": "HUMEDAD"
      },
      {
        "id": "TEST-HIST-SENS-042",
        "tipo": "GPS"
      }
    ],
    "desde": "2026-08-19T00:00:00-03:00",
    "hasta": "2026-08-22T00:00:00-03:00",
    "refrigerado": false,
    "pico": null,
    "origen": [
      -68.8458,
      -32.8895
    ],
    "destino": [
      -70.6693,
      -33.4489
    ],
    "estado_incidente_sensor": null
  },
  {
    "id_envio": "TEST-HIST-018",
    "n": 18,
    "id_contenedor": "TEST-HIST-CONT-02",
    "sensores": [
      {
        "id": "TEST-HIST-SENS-021",
        "tipo": "HUMEDAD"
      },
      {
        "id": "TEST-HIST-SENS-022",
        "tipo": "GPS"
      }
    ],
    "desde": "2026-09-09T00:00:00-03:00",
    "hasta": "2026-09-18T00:00:00-03:00",
    "refrigerado": false,
    "pico": null,
    "origen": [
      -60.6393,
      -32.9442
    ],
    "destino": [
      -46.3336,
      -23.9608
    ],
    "estado_incidente_sensor": null
  },
  {
    "id_envio": "TEST-HIST-019",
    "n": 19,
    "id_contenedor": "TEST-HIST-CONT-01",
    "sensores": [
      {
        "id": "TEST-HIST-SENS-011",
        "tipo": "TEMPERATURA"
      },
      {
        "id": "TEST-HIST-SENS-012",
        "tipo": "GPS"
      }
    ],
    "desde": "2026-09-23T00:00:00-03:00",
    "hasta": "2026-10-07T00:00:00-03:00",
    "refrigerado": true,
    "pico": null,
    "origen": [
      -60.6393,
      -32.9442
    ],
    "destino": [
      -46.3336,
      -23.9608
    ],
    "estado_incidente_sensor": null
  },
  {
    "id_envio": "TEST-HIST-020",
    "n": 20,
    "id_contenedor": "TEST-HIST-CONT-04",
    "sensores": [
      {
        "id": "TEST-HIST-SENS-041",
        "tipo": "HUMEDAD"
      },
      {
        "id": "TEST-HIST-SENS-042",
        "tipo": "GPS"
      }
    ],
    "desde": "2026-09-16T00:00:00-03:00",
    "hasta": "2026-10-06T00:00:00-03:00",
    "refrigerado": false,
    "pico": null,
    "origen": [
      -58.3816,
      -34.6037
    ],
    "destino": [
      -3.7038,
      40.4168
    ],
    "estado_incidente_sensor": null
  },
  {
    "id_envio": "TEST-HIST-021",
    "n": 21,
    "id_contenedor": "TEST-HIST-CONT-02",
    "sensores": [
      {
        "id": "TEST-HIST-SENS-021",
        "tipo": "HUMEDAD"
      },
      {
        "id": "TEST-HIST-SENS-022",
        "tipo": "GPS"
      }
    ],
    "desde": "2026-10-18T00:00:00-03:00",
    "hasta": "2026-11-04T12:00:00-03:00",
    "refrigerado": false,
    "pico": null,
    "origen": [
      -64.1888,
      -31.4201
    ],
    "destino": [
      -9.1393,
      38.7223
    ],
    "estado_incidente_sensor": null
  },
  {
    "id_envio": "TEST-HIST-022",
    "n": 22,
    "id_contenedor": "TEST-HIST-CONT-05",
    "sensores": [
      {
        "id": "TEST-HIST-SENS-051",
        "tipo": "TEMPERATURA"
      },
      {
        "id": "TEST-HIST-SENS-052",
        "tipo": "GPS"
      }
    ],
    "desde": "2026-10-14T00:00:00-03:00",
    "hasta": "2026-11-04T12:00:00-03:00",
    "refrigerado": true,
    "pico": "ALTO",
    "origen": [
      -60.6393,
      -32.9442
    ],
    "destino": [
      -46.3336,
      -23.9608
    ],
    "estado_incidente_sensor": "ABIERTO"
  },
  {
    "id_envio": "TEST-HIST-023",
    "n": 23,
    "id_contenedor": "TEST-HIST-CONT-04",
    "sensores": [
      {
        "id": "TEST-HIST-SENS-041",
        "tipo": "HUMEDAD"
      },
      {
        "id": "TEST-HIST-SENS-042",
        "tipo": "GPS"
      }
    ],
    "desde": "2026-11-03T00:00:00-03:00",
    "hasta": "2026-11-04T12:00:00-03:00",
    "refrigerado": false,
    "pico": null,
    "origen": [
      -68.8458,
      -32.8895
    ],
    "destino": [
      -70.6693,
      -33.4489
    ],
    "estado_incidente_sensor": null
  }
];

const incidentesOperativos = [
  {
    "id_incidente": "TEST-HIST-INC-003-DEMORA_PUERTO",
    "id_envio": "TEST-HIST-003",
    "id_contenedor": "TEST-HIST-CONT-03",
    "tipo": "DEMORA_PUERTO",
    "severidad": "ALTA",
    "estado": "CERRADO",
    "descripcion": "Congestion en el puerto de Santos",
    "fecha_inicio": "2026-03-09T06:00:00-03:00",
    "ubicacion": [
      -46.3336,
      -23.9608
    ]
  },
  {
    "id_incidente": "TEST-HIST-INC-007-DEMORA_ADUANA",
    "id_envio": "TEST-HIST-007",
    "id_contenedor": "TEST-HIST-CONT-02",
    "tipo": "DEMORA_ADUANA",
    "severidad": "MEDIA",
    "estado": "CERRADO",
    "descripcion": "Inspeccion aduanera en Lisboa",
    "fecha_inicio": "2026-02-03T06:00:00-03:00",
    "ubicacion": [
      -9.1393,
      38.7223
    ]
  },
  {
    "id_incidente": "TEST-HIST-INC-008-DEMORA_PUERTO",
    "id_envio": "TEST-HIST-008",
    "id_contenedor": "TEST-HIST-CONT-05",
    "tipo": "DEMORA_PUERTO",
    "severidad": "MEDIA",
    "estado": "CERRADO",
    "descripcion": "Espera de amarre en Lisboa",
    "fecha_inicio": "2026-05-06T06:00:00-03:00",
    "ubicacion": [
      -9.1393,
      38.7223
    ]
  },
  {
    "id_incidente": "TEST-HIST-INC-009-DEMORA_ADUANA",
    "id_envio": "TEST-HIST-009",
    "id_contenedor": "TEST-HIST-CONT-02",
    "tipo": "DEMORA_ADUANA",
    "severidad": "ALTA",
    "estado": "CERRADO",
    "descripcion": "Documentacion incompleta en aduana de Lisboa",
    "fecha_inicio": "2026-08-04T06:00:00-03:00",
    "ubicacion": [
      -9.1393,
      38.7223
    ]
  },
  {
    "id_incidente": "TEST-HIST-INC-011-DANIO_CARGA",
    "id_envio": "TEST-HIST-011",
    "id_contenedor": "TEST-HIST-CONT-05",
    "tipo": "DANIO_CARGA",
    "severidad": "MEDIA",
    "estado": "CERRADO",
    "descripcion": "Pallets danados en el transbordo",
    "fecha_inicio": "2026-02-26T06:00:00-03:00",
    "ubicacion": [
      2.3522,
      48.8566
    ]
  },
  {
    "id_incidente": "TEST-HIST-INC-019-DEMORA_PUERTO",
    "id_envio": "TEST-HIST-019",
    "id_contenedor": "TEST-HIST-CONT-01",
    "tipo": "DEMORA_PUERTO",
    "severidad": "ALTA",
    "estado": "RESUELTO",
    "descripcion": "Huelga portuaria en Santos",
    "fecha_inicio": "2026-09-29T06:00:00-03:00",
    "ubicacion": [
      -46.3336,
      -23.9608
    ]
  },
  {
    "id_incidente": "TEST-HIST-INC-021-CONDICIONES_CLIMATICAS",
    "id_envio": "TEST-HIST-021",
    "id_contenedor": "TEST-HIST-CONT-02",
    "tipo": "CONDICIONES_CLIMATICAS",
    "severidad": "ALTA",
    "estado": "ABIERTO",
    "descripcion": "Temporal en el Atlantico, buque detenido",
    "fecha_inicio": "2026-10-28T06:00:00-03:00",
    "ubicacion": [
      -9.1393,
      38.7223
    ]
  },
  {
    "id_incidente": "TEST-HIST-INC-022-DEMORA_PUERTO",
    "id_envio": "TEST-HIST-022",
    "id_contenedor": "TEST-HIST-CONT-05",
    "tipo": "DEMORA_PUERTO",
    "severidad": "ALTA",
    "estado": "EN_TRATAMIENTO",
    "descripcion": "Buque sin turno de descarga en Santos",
    "fecha_inicio": "2026-10-22T06:00:00-03:00",
    "ubicacion": [
      -46.3336,
      -23.9608
    ]
  }
];

database.LecturasIoT.deleteMany({ id_lectura: /^TEST-HIST-/ });
database.Alertas.deleteMany({ id_alerta: /^TEST-HIST-/ });
database.Incidentes.deleteMany({ id_incidente: /^TEST-HIST-/ });

const DOCE_HORAS = 12 * 60 * 60 * 1000;
const reglaPorTipo = {
  TEMPERATURA: { id: "TEST-REGLA-TEMPERATURA", variable: "temperatura", operador: ">", umbral: 8.0, unidad: "C", severidad: "ALTA" },
  HUMEDAD: { id: "TEST-REGLA-HUMEDAD", variable: "humedad", operador: ">", umbral: 90.0, unidad: "%", severidad: "MEDIA" }
};

function redondear(valor) {
  return Math.round(valor * 100) / 100;
}

function punto(origen, destino, avance) {
  return {
    type: "Point",
    coordinates: [
      redondear(origen[0] + (destino[0] - origen[0]) * avance),
      redondear(origen[1] + (destino[1] - origen[1]) * avance)
    ]
  };
}

const lecturas = [];
const alertas = [];
const incidentes = [];

envios.forEach(envio => {
  const desde = new Date(envio.desde).getTime();
  const hasta = new Date(envio.hasta).getTime();
  const total = Math.max(1, Math.floor((hasta - desde) / DOCE_HORAS));
  // Los picos se ubican a mitad del recorrido.
  const inicioPico = Math.floor(total / 2);
  let incidenteSensorCreado = false;

  envio.sensores.forEach(sensor => {
    for (let i = 0; i <= total; i++) {
      const fecha = new Date(desde + i * DOCE_HORAS);
      const ruido = Math.sin(envio.n * 7 + i * 1.3) * 0.4;
      let temperatura = envio.refrigerado ? 4.0 + ruido : 18.0 + ruido * 5;
      let humedad = (envio.refrigerado ? 70 : 60) + Math.cos(envio.n + i) * 6;
      let calidad = "VALIDA";
      if (sensor.tipo === "TEMPERATURA" && envio.pico === "ALTO" && i >= inicioPico && i < inicioPico + 3) {
        temperatura = 11.0 + (i - inicioPico);
        calidad = "FUERA_DE_RANGO_POTENCIAL";
      }
      if (sensor.tipo === "TEMPERATURA" && envio.pico === "LEVE" && i === inicioPico) {
        temperatura = 7.5;
      }
      const idLectura = `TEST-HIST-LECT-${envio.id_envio}-${sensor.id}-${String(i).padStart(3, "0")}`;
      const posicion = punto(envio.origen, envio.destino, i / total);
      const conFalla = envio.estado_incidente_sensor && sensor.tipo === "GPS"
        && i >= inicioPico && i < inicioPico + 2;
      const estadoSensor = !conFalla ? "ACTIVO"
        : envio.estado_incidente_sensor === "ABIERTO" ? "INACTIVO" : "ERROR";
      const idIncidente = `TEST-HIST-INC-${envio.id_envio}-SENSOR`;
      if (conFalla) {
        calidad = "SENSOR_CON_FALLA";
        if (!incidenteSensorCreado) {
          incidenteSensorCreado = true;
          incidentes.push({
            id_incidente: idIncidente,
            id_lectura_origen: idLectura,
            id_sensor: sensor.id,
            id_contenedor: envio.id_contenedor,
            id_envio: envio.id_envio,
            tipo: estadoSensor === "ERROR" ? "SENSOR_EN_ERROR" : "SENSOR_INACTIVO",
            severidad: "ALTA",
            estado: envio.estado_incidente_sensor,
            descripcion: `El sensor ${sensor.id} (${sensor.tipo}) informó estado ${estadoSensor}`,
            fecha_inicio: fecha,
            ubicacion: posicion
          });
        }
      }
      const lectura = {
        id_lectura: idLectura,
        fecha_y_hora: fecha,
        id_sensor: sensor.id,
        id_contenedor: envio.id_contenedor,
        id_envio: envio.id_envio,
        tipo_sensor: sensor.tipo,
        temperatura: redondear(temperatura),
        humedad: redondear(humedad),
        vibracion: redondear(1.0 + Math.abs(ruido)),
        nivel_de_bateria: redondear(Math.max(5, 95 - envio.n * 2 - i * 0.05)),
        posicion_gps: posicion,
        sensor: { id_sensor: sensor.id, tipo: sensor.tipo, estado: estadoSensor },
        calidad: calidad
      };
      if (conFalla) {
        lectura.id_incidente = idIncidente;
      }
      lecturas.push(lectura);

      const regla = reglaPorTipo[sensor.tipo];
      if (regla && !conFalla && lectura[regla.variable] > regla.umbral) {
        const idAlerta = `${idLectura}-${regla.id}`;
        const resuelta = envio.estado_incidente_sensor !== "ABIERTO";
        alertas.push({
          id_alerta: idAlerta,
          id_lectura: idLectura,
          id_regla: regla.id,
          id_sensor: sensor.id,
          id_contenedor: envio.id_contenedor,
          id_envio: envio.id_envio,
          tipo: "LECTURA_FUERA_DE_RANGO",
          variable: regla.variable,
          valor_observado: lectura[regla.variable],
          umbral: regla.umbral,
          operador: regla.operador,
          unidad: regla.unidad,
          severidad: regla.severidad,
          estado: resuelta ? "RESUELTA" : "ACTIVA",
          fecha: fecha
        });
      }
    }
  });
});

incidentesOperativos.forEach(incidente => {
  incidentes.push({
    id_incidente: incidente.id_incidente,
    id_sensor: null,
    id_contenedor: incidente.id_contenedor,
    id_envio: incidente.id_envio,
    tipo: incidente.tipo,
    severidad: incidente.severidad,
    estado: incidente.estado,
    descripcion: incidente.descripcion,
    fecha_inicio: new Date(incidente.fecha_inicio),
    ubicacion: { type: "Point", coordinates: incidente.ubicacion }
  });
});

database.LecturasIoT.insertMany(lecturas);
if (alertas.length > 0) {
  database.Alertas.insertMany(alertas);
}
database.Incidentes.insertMany(incidentes);

print(`Lecturas: ${lecturas.length} | Alertas: ${alertas.length} | Incidentes: ${incidentes.length}`);
