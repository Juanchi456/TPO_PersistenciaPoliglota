// Telemetría, alertas e incidentes históricos para los envíos ENV-2026-0001 a
// ENV-2026-0061. Se ejecuta después de seed-analitica.sql (usa los mismos IDs de
// envío, contenedor y sensor). Idempotente: elimina y recrea solo los documentos
// de esos envíos.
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
// abierto); la primera abre el incidente id_incidente_sensor y ambas quedan
// asociadas con id_incidente, como lo hace MonitoreoService.procesarEstadoSensores.

const database = db.getSiblingDB("tpo_logistica");

const envios = [
  {
    "id_envio": "ENV-2026-0001",
    "n": 1,
    "id_contenedor": "CNT-0001",
    "sensores": [
      {
        "id": "SNS-0001",
        "tipo": "TEMPERATURA"
      },
      {
        "id": "SNS-0002",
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
    "estado_incidente_sensor": null,
    "id_incidente_sensor": null
  },
  {
    "id_envio": "ENV-2026-0002",
    "n": 2,
    "id_contenedor": "CNT-0002",
    "sensores": [
      {
        "id": "SNS-0003",
        "tipo": "HUMEDAD"
      },
      {
        "id": "SNS-0004",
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
    "estado_incidente_sensor": null,
    "id_incidente_sensor": null
  },
  {
    "id_envio": "ENV-2026-0003",
    "n": 3,
    "id_contenedor": "CNT-0003",
    "sensores": [
      {
        "id": "SNS-0005",
        "tipo": "TEMPERATURA"
      },
      {
        "id": "SNS-0006",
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
    "estado_incidente_sensor": null,
    "id_incidente_sensor": null
  },
  {
    "id_envio": "ENV-2026-0004",
    "n": 4,
    "id_contenedor": "CNT-0006",
    "sensores": [
      {
        "id": "SNS-0011",
        "tipo": "TEMPERATURA"
      },
      {
        "id": "SNS-0012",
        "tipo": "GPS"
      }
    ],
    "desde": "2026-01-28T00:00:00-03:00",
    "hasta": "2026-02-17T00:00:00-03:00",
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
    "estado_incidente_sensor": null,
    "id_incidente_sensor": null
  },
  {
    "id_envio": "ENV-2026-0005",
    "n": 5,
    "id_contenedor": "CNT-0005",
    "sensores": [
      {
        "id": "SNS-0009",
        "tipo": "TEMPERATURA"
      },
      {
        "id": "SNS-0010",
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
    "estado_incidente_sensor": null,
    "id_incidente_sensor": null
  },
  {
    "id_envio": "ENV-2026-0006",
    "n": 6,
    "id_contenedor": "CNT-0007",
    "sensores": [
      {
        "id": "SNS-0013",
        "tipo": "HUMEDAD"
      },
      {
        "id": "SNS-0014",
        "tipo": "GPS"
      }
    ],
    "desde": "2026-02-04T00:00:00-03:00",
    "hasta": "2026-02-28T00:00:00-03:00",
    "refrigerado": false,
    "pico": null,
    "origen": [
      -60.6393,
      -32.9442
    ],
    "destino": [
      4.4777,
      51.9244
    ],
    "estado_incidente_sensor": null,
    "id_incidente_sensor": null
  },
  {
    "id_envio": "ENV-2026-0007",
    "n": 7,
    "id_contenedor": "CNT-0009",
    "sensores": [
      {
        "id": "SNS-0017",
        "tipo": "HUMEDAD"
      },
      {
        "id": "SNS-0018",
        "tipo": "GPS"
      }
    ],
    "desde": "2026-02-11T00:00:00-03:00",
    "hasta": "2026-03-06T00:00:00-03:00",
    "refrigerado": false,
    "pico": null,
    "origen": [
      -68.8458,
      -32.8895
    ],
    "destino": [
      -74.006,
      40.7128
    ],
    "estado_incidente_sensor": null,
    "id_incidente_sensor": null
  },
  {
    "id_envio": "ENV-2026-0008",
    "n": 8,
    "id_contenedor": "CNT-0004",
    "sensores": [
      {
        "id": "SNS-0007",
        "tipo": "HUMEDAD"
      },
      {
        "id": "SNS-0008",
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
    "estado_incidente_sensor": null,
    "id_incidente_sensor": null
  },
  {
    "id_envio": "ENV-2026-0009",
    "n": 9,
    "id_contenedor": "CNT-0008",
    "sensores": [
      {
        "id": "SNS-0015",
        "tipo": "TEMPERATURA"
      },
      {
        "id": "SNS-0016",
        "tipo": "GPS"
      }
    ],
    "desde": "2026-02-18T00:00:00-03:00",
    "hasta": "2026-02-21T00:00:00-03:00",
    "refrigerado": true,
    "pico": null,
    "origen": [
      -58.3816,
      -34.6037
    ],
    "destino": [
      -80.1918,
      25.7617
    ],
    "estado_incidente_sensor": null,
    "id_incidente_sensor": null
  },
  {
    "id_envio": "ENV-2026-0010",
    "n": 10,
    "id_contenedor": "CNT-0017",
    "sensores": [
      {
        "id": "SNS-0021",
        "tipo": "HUMEDAD"
      },
      {
        "id": "SNS-0022",
        "tipo": "GPS"
      }
    ],
    "desde": "2026-02-25T00:00:00-03:00",
    "hasta": "2026-03-24T00:00:00-03:00",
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
    "estado_incidente_sensor": null,
    "id_incidente_sensor": null
  },
  {
    "id_envio": "ENV-2026-0011",
    "n": 11,
    "id_contenedor": "CNT-0003",
    "sensores": [
      {
        "id": "SNS-0005",
        "tipo": "TEMPERATURA"
      },
      {
        "id": "SNS-0006",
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
    "estado_incidente_sensor": null,
    "id_incidente_sensor": null
  },
  {
    "id_envio": "ENV-2026-0012",
    "n": 12,
    "id_contenedor": "CNT-0007",
    "sensores": [
      {
        "id": "SNS-0013",
        "tipo": "HUMEDAD"
      },
      {
        "id": "SNS-0014",
        "tipo": "GPS"
      }
    ],
    "desde": "2026-03-04T00:00:00-03:00",
    "hasta": "2026-03-06T00:00:00-03:00",
    "refrigerado": false,
    "pico": null,
    "origen": [
      -58.3816,
      -34.6037
    ],
    "destino": [
      -56.1645,
      -34.9011
    ],
    "estado_incidente_sensor": null,
    "id_incidente_sensor": null
  },
  {
    "id_envio": "ENV-2026-0013",
    "n": 13,
    "id_contenedor": "CNT-0006",
    "sensores": [
      {
        "id": "SNS-0011",
        "tipo": "TEMPERATURA"
      },
      {
        "id": "SNS-0012",
        "tipo": "GPS"
      }
    ],
    "desde": "2026-03-11T00:00:00-03:00",
    "hasta": "2026-04-06T00:00:00-03:00",
    "refrigerado": true,
    "pico": null,
    "origen": [
      -62.2663,
      -38.7196
    ],
    "destino": [
      9.9937,
      53.5511
    ],
    "estado_incidente_sensor": null,
    "id_incidente_sensor": null
  },
  {
    "id_envio": "ENV-2026-0014",
    "n": 14,
    "id_contenedor": "CNT-0001",
    "sensores": [
      {
        "id": "SNS-0001",
        "tipo": "TEMPERATURA"
      },
      {
        "id": "SNS-0002",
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
    "estado_incidente_sensor": null,
    "id_incidente_sensor": null
  },
  {
    "id_envio": "ENV-2026-0015",
    "n": 15,
    "id_contenedor": "CNT-0007",
    "sensores": [
      {
        "id": "SNS-0013",
        "tipo": "HUMEDAD"
      },
      {
        "id": "SNS-0014",
        "tipo": "GPS"
      }
    ],
    "desde": "2026-03-18T00:00:00-03:00",
    "hasta": "2026-03-21T00:00:00-03:00",
    "refrigerado": false,
    "pico": null,
    "origen": [
      -60.6393,
      -32.9442
    ],
    "destino": [
      -77.0428,
      -12.0464
    ],
    "estado_incidente_sensor": null,
    "id_incidente_sensor": null
  },
  {
    "id_envio": "ENV-2026-0016",
    "n": 16,
    "id_contenedor": "CNT-0007",
    "sensores": [
      {
        "id": "SNS-0013",
        "tipo": "HUMEDAD"
      },
      {
        "id": "SNS-0014",
        "tipo": "GPS"
      }
    ],
    "desde": "2026-03-25T00:00:00-03:00",
    "hasta": "2026-04-06T00:00:00-03:00",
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
    "estado_incidente_sensor": null,
    "id_incidente_sensor": null
  },
  {
    "id_envio": "ENV-2026-0017",
    "n": 17,
    "id_contenedor": "CNT-0002",
    "sensores": [
      {
        "id": "SNS-0003",
        "tipo": "HUMEDAD"
      },
      {
        "id": "SNS-0004",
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
    "estado_incidente_sensor": null,
    "id_incidente_sensor": null
  },
  {
    "id_envio": "ENV-2026-0018",
    "n": 18,
    "id_contenedor": "CNT-0006",
    "sensores": [
      {
        "id": "SNS-0011",
        "tipo": "TEMPERATURA"
      },
      {
        "id": "SNS-0012",
        "tipo": "GPS"
      }
    ],
    "desde": "2026-04-08T00:00:00-03:00",
    "hasta": "2026-05-03T00:00:00-03:00",
    "refrigerado": true,
    "pico": null,
    "origen": [
      -65.2226,
      -26.8083
    ],
    "destino": [
      4.4777,
      51.9244
    ],
    "estado_incidente_sensor": null,
    "id_incidente_sensor": null
  },
  {
    "id_envio": "ENV-2026-0019",
    "n": 19,
    "id_contenedor": "CNT-0005",
    "sensores": [
      {
        "id": "SNS-0009",
        "tipo": "TEMPERATURA"
      },
      {
        "id": "SNS-0010",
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
    "estado_incidente_sensor": "RESUELTO",
    "id_incidente_sensor": "INC-2026-0006"
  },
  {
    "id_envio": "ENV-2026-0020",
    "n": 20,
    "id_contenedor": "CNT-0008",
    "sensores": [
      {
        "id": "SNS-0015",
        "tipo": "TEMPERATURA"
      },
      {
        "id": "SNS-0016",
        "tipo": "GPS"
      }
    ],
    "desde": "2026-04-15T00:00:00-03:00",
    "hasta": "2026-04-18T00:00:00-03:00",
    "refrigerado": true,
    "pico": null,
    "origen": [
      -60.6393,
      -32.9442
    ],
    "destino": [
      -57.5759,
      -25.2637
    ],
    "estado_incidente_sensor": null,
    "id_incidente_sensor": null
  },
  {
    "id_envio": "ENV-2026-0021",
    "n": 21,
    "id_contenedor": "CNT-0008",
    "sensores": [
      {
        "id": "SNS-0015",
        "tipo": "TEMPERATURA"
      },
      {
        "id": "SNS-0016",
        "tipo": "GPS"
      }
    ],
    "desde": "2026-04-22T00:00:00-03:00",
    "hasta": "2026-04-25T00:00:00-03:00",
    "refrigerado": true,
    "pico": "LEVE",
    "origen": [
      -58.3816,
      -34.6037
    ],
    "destino": [
      -99.1332,
      19.4326
    ],
    "estado_incidente_sensor": null,
    "id_incidente_sensor": null
  },
  {
    "id_envio": "ENV-2026-0022",
    "n": 22,
    "id_contenedor": "CNT-0004",
    "sensores": [
      {
        "id": "SNS-0007",
        "tipo": "HUMEDAD"
      },
      {
        "id": "SNS-0008",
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
    "estado_incidente_sensor": null,
    "id_incidente_sensor": null
  },
  {
    "id_envio": "ENV-2026-0023",
    "n": 23,
    "id_contenedor": "CNT-0007",
    "sensores": [
      {
        "id": "SNS-0013",
        "tipo": "HUMEDAD"
      },
      {
        "id": "SNS-0014",
        "tipo": "GPS"
      }
    ],
    "desde": "2026-05-06T00:00:00-03:00",
    "hasta": "2026-05-09T00:00:00-03:00",
    "refrigerado": false,
    "pico": null,
    "origen": [
      -64.1888,
      -31.4201
    ],
    "destino": [
      -70.6693,
      -33.4489
    ],
    "estado_incidente_sensor": null,
    "id_incidente_sensor": null
  },
  {
    "id_envio": "ENV-2026-0024",
    "n": 24,
    "id_contenedor": "CNT-0007",
    "sensores": [
      {
        "id": "SNS-0013",
        "tipo": "HUMEDAD"
      },
      {
        "id": "SNS-0014",
        "tipo": "GPS"
      }
    ],
    "desde": "2026-05-13T00:00:00-03:00",
    "hasta": "2026-06-07T00:00:00-03:00",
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
    "estado_incidente_sensor": null,
    "id_incidente_sensor": null
  },
  {
    "id_envio": "ENV-2026-0025",
    "n": 25,
    "id_contenedor": "CNT-0002",
    "sensores": [
      {
        "id": "SNS-0003",
        "tipo": "HUMEDAD"
      },
      {
        "id": "SNS-0004",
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
    "estado_incidente_sensor": null,
    "id_incidente_sensor": null
  },
  {
    "id_envio": "ENV-2026-0027",
    "n": 27,
    "id_contenedor": "CNT-0002",
    "sensores": [
      {
        "id": "SNS-0003",
        "tipo": "HUMEDAD"
      },
      {
        "id": "SNS-0004",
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
    "estado_incidente_sensor": null,
    "id_incidente_sensor": null
  },
  {
    "id_envio": "ENV-2026-0028",
    "n": 28,
    "id_contenedor": "CNT-0006",
    "sensores": [
      {
        "id": "SNS-0011",
        "tipo": "TEMPERATURA"
      },
      {
        "id": "SNS-0012",
        "tipo": "GPS"
      }
    ],
    "desde": "2026-06-03T00:00:00-03:00",
    "hasta": "2026-06-06T00:00:00-03:00",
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
    "estado_incidente_sensor": null,
    "id_incidente_sensor": null
  },
  {
    "id_envio": "ENV-2026-0029",
    "n": 29,
    "id_contenedor": "CNT-0007",
    "sensores": [
      {
        "id": "SNS-0013",
        "tipo": "HUMEDAD"
      },
      {
        "id": "SNS-0014",
        "tipo": "GPS"
      }
    ],
    "desde": "2026-06-10T00:00:00-03:00",
    "hasta": "2026-06-11T00:00:00-03:00",
    "refrigerado": false,
    "pico": null,
    "origen": [
      -55.8961,
      -27.3671
    ],
    "destino": [
      -57.5759,
      -25.2637
    ],
    "estado_incidente_sensor": null,
    "id_incidente_sensor": null
  },
  {
    "id_envio": "ENV-2026-0030",
    "n": 30,
    "id_contenedor": "CNT-0004",
    "sensores": [
      {
        "id": "SNS-0007",
        "tipo": "HUMEDAD"
      },
      {
        "id": "SNS-0008",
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
    "estado_incidente_sensor": null,
    "id_incidente_sensor": null
  },
  {
    "id_envio": "ENV-2026-0031",
    "n": 31,
    "id_contenedor": "CNT-0006",
    "sensores": [
      {
        "id": "SNS-0011",
        "tipo": "TEMPERATURA"
      },
      {
        "id": "SNS-0012",
        "tipo": "GPS"
      }
    ],
    "desde": "2026-06-24T00:00:00-03:00",
    "hasta": "2026-07-07T00:00:00-03:00",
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
    "estado_incidente_sensor": "RESUELTO",
    "id_incidente_sensor": "INC-2026-0008"
  },
  {
    "id_envio": "ENV-2026-0032",
    "n": 32,
    "id_contenedor": "CNT-0003",
    "sensores": [
      {
        "id": "SNS-0005",
        "tipo": "TEMPERATURA"
      },
      {
        "id": "SNS-0006",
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
    "estado_incidente_sensor": "RESUELTO",
    "id_incidente_sensor": "INC-2026-0009"
  },
  {
    "id_envio": "ENV-2026-0034",
    "n": 34,
    "id_contenedor": "CNT-0007",
    "sensores": [
      {
        "id": "SNS-0013",
        "tipo": "HUMEDAD"
      },
      {
        "id": "SNS-0014",
        "tipo": "GPS"
      }
    ],
    "desde": "2026-07-08T00:00:00-03:00",
    "hasta": "2026-08-16T00:00:00-03:00",
    "refrigerado": false,
    "pico": null,
    "origen": [
      -60.6393,
      -32.9442
    ],
    "destino": [
      121.4737,
      31.2304
    ],
    "estado_incidente_sensor": null,
    "id_incidente_sensor": null
  },
  {
    "id_envio": "ENV-2026-0035",
    "n": 35,
    "id_contenedor": "CNT-0002",
    "sensores": [
      {
        "id": "SNS-0003",
        "tipo": "HUMEDAD"
      },
      {
        "id": "SNS-0004",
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
    "estado_incidente_sensor": null,
    "id_incidente_sensor": null
  },
  {
    "id_envio": "ENV-2026-0036",
    "n": 36,
    "id_contenedor": "CNT-0009",
    "sensores": [
      {
        "id": "SNS-0017",
        "tipo": "HUMEDAD"
      },
      {
        "id": "SNS-0018",
        "tipo": "GPS"
      }
    ],
    "desde": "2026-07-15T00:00:00-03:00",
    "hasta": "2026-08-09T00:00:00-03:00",
    "refrigerado": false,
    "pico": null,
    "origen": [
      -68.8458,
      -32.8895
    ],
    "destino": [
      -74.006,
      40.7128
    ],
    "estado_incidente_sensor": null,
    "id_incidente_sensor": null
  },
  {
    "id_envio": "ENV-2026-0037",
    "n": 37,
    "id_contenedor": "CNT-0017",
    "sensores": [
      {
        "id": "SNS-0021",
        "tipo": "HUMEDAD"
      },
      {
        "id": "SNS-0022",
        "tipo": "GPS"
      }
    ],
    "desde": "2026-07-29T00:00:00-03:00",
    "hasta": "2026-08-18T00:00:00-03:00",
    "refrigerado": false,
    "pico": null,
    "origen": [
      -64.1888,
      -31.4201
    ],
    "destino": [
      -3.7038,
      40.4168
    ],
    "estado_incidente_sensor": null,
    "id_incidente_sensor": null
  },
  {
    "id_envio": "ENV-2026-0038",
    "n": 38,
    "id_contenedor": "CNT-0004",
    "sensores": [
      {
        "id": "SNS-0007",
        "tipo": "HUMEDAD"
      },
      {
        "id": "SNS-0008",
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
    "estado_incidente_sensor": null,
    "id_incidente_sensor": null
  },
  {
    "id_envio": "ENV-2026-0039",
    "n": 39,
    "id_contenedor": "CNT-0006",
    "sensores": [
      {
        "id": "SNS-0011",
        "tipo": "TEMPERATURA"
      },
      {
        "id": "SNS-0012",
        "tipo": "GPS"
      }
    ],
    "desde": "2026-08-12T00:00:00-03:00",
    "hasta": "2026-08-25T00:00:00-03:00",
    "refrigerado": true,
    "pico": "ALTO",
    "origen": [
      -62.2663,
      -38.7196
    ],
    "destino": [
      -46.3336,
      -23.9608
    ],
    "estado_incidente_sensor": null,
    "id_incidente_sensor": null
  },
  {
    "id_envio": "ENV-2026-0040",
    "n": 40,
    "id_contenedor": "CNT-0004",
    "sensores": [
      {
        "id": "SNS-0007",
        "tipo": "HUMEDAD"
      },
      {
        "id": "SNS-0008",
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
    "estado_incidente_sensor": null,
    "id_incidente_sensor": null
  },
  {
    "id_envio": "ENV-2026-0041",
    "n": 41,
    "id_contenedor": "CNT-0007",
    "sensores": [
      {
        "id": "SNS-0013",
        "tipo": "HUMEDAD"
      },
      {
        "id": "SNS-0014",
        "tipo": "GPS"
      }
    ],
    "desde": "2026-08-19T00:00:00-03:00",
    "hasta": "2026-08-21T00:00:00-03:00",
    "refrigerado": false,
    "pico": null,
    "origen": [
      -58.3816,
      -34.6037
    ],
    "destino": [
      -56.1645,
      -34.9011
    ],
    "estado_incidente_sensor": null,
    "id_incidente_sensor": null
  },
  {
    "id_envio": "ENV-2026-0042",
    "n": 42,
    "id_contenedor": "CNT-0008",
    "sensores": [
      {
        "id": "SNS-0015",
        "tipo": "TEMPERATURA"
      },
      {
        "id": "SNS-0016",
        "tipo": "GPS"
      }
    ],
    "desde": "2026-08-26T00:00:00-03:00",
    "hasta": "2026-08-29T00:00:00-03:00",
    "refrigerado": true,
    "pico": null,
    "origen": [
      -58.3816,
      -34.6037
    ],
    "destino": [
      -80.1918,
      25.7617
    ],
    "estado_incidente_sensor": null,
    "id_incidente_sensor": null
  },
  {
    "id_envio": "ENV-2026-0043",
    "n": 43,
    "id_contenedor": "CNT-0006",
    "sensores": [
      {
        "id": "SNS-0011",
        "tipo": "TEMPERATURA"
      },
      {
        "id": "SNS-0012",
        "tipo": "GPS"
      }
    ],
    "desde": "2026-09-02T00:00:00-03:00",
    "hasta": "2026-09-28T00:00:00-03:00",
    "refrigerado": true,
    "pico": null,
    "origen": [
      -65.2226,
      -26.8083
    ],
    "destino": [
      4.4777,
      51.9244
    ],
    "estado_incidente_sensor": null,
    "id_incidente_sensor": null
  },
  {
    "id_envio": "ENV-2026-0044",
    "n": 44,
    "id_contenedor": "CNT-0002",
    "sensores": [
      {
        "id": "SNS-0003",
        "tipo": "HUMEDAD"
      },
      {
        "id": "SNS-0004",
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
    "estado_incidente_sensor": null,
    "id_incidente_sensor": null
  },
  {
    "id_envio": "ENV-2026-0045",
    "n": 45,
    "id_contenedor": "CNT-0007",
    "sensores": [
      {
        "id": "SNS-0013",
        "tipo": "HUMEDAD"
      },
      {
        "id": "SNS-0014",
        "tipo": "GPS"
      }
    ],
    "desde": "2026-09-09T00:00:00-03:00",
    "hasta": "2026-10-07T00:00:00-03:00",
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
    "estado_incidente_sensor": "RESUELTO",
    "id_incidente_sensor": "INC-2026-0014"
  },
  {
    "id_envio": "ENV-2026-0046",
    "n": 46,
    "id_contenedor": "CNT-0004",
    "sensores": [
      {
        "id": "SNS-0007",
        "tipo": "HUMEDAD"
      },
      {
        "id": "SNS-0008",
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
    "estado_incidente_sensor": null,
    "id_incidente_sensor": null
  },
  {
    "id_envio": "ENV-2026-0047",
    "n": 47,
    "id_contenedor": "CNT-0008",
    "sensores": [
      {
        "id": "SNS-0015",
        "tipo": "TEMPERATURA"
      },
      {
        "id": "SNS-0016",
        "tipo": "GPS"
      }
    ],
    "desde": "2026-09-16T00:00:00-03:00",
    "hasta": "2026-09-20T00:00:00-03:00",
    "refrigerado": true,
    "pico": null,
    "origen": [
      -60.6393,
      -32.9442
    ],
    "destino": [
      -57.5759,
      -25.2637
    ],
    "estado_incidente_sensor": null,
    "id_incidente_sensor": null
  },
  {
    "id_envio": "ENV-2026-0048",
    "n": 48,
    "id_contenedor": "CNT-0001",
    "sensores": [
      {
        "id": "SNS-0001",
        "tipo": "TEMPERATURA"
      },
      {
        "id": "SNS-0002",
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
    "estado_incidente_sensor": null,
    "id_incidente_sensor": null
  },
  {
    "id_envio": "ENV-2026-0049",
    "n": 49,
    "id_contenedor": "CNT-0009",
    "sensores": [
      {
        "id": "SNS-0017",
        "tipo": "HUMEDAD"
      },
      {
        "id": "SNS-0018",
        "tipo": "GPS"
      }
    ],
    "desde": "2026-09-23T00:00:00-03:00",
    "hasta": "2026-09-26T00:00:00-03:00",
    "refrigerado": false,
    "pico": null,
    "origen": [
      -60.6393,
      -32.9442
    ],
    "destino": [
      -77.0428,
      -12.0464
    ],
    "estado_incidente_sensor": null,
    "id_incidente_sensor": null
  },
  {
    "id_envio": "ENV-2026-0050",
    "n": 50,
    "id_contenedor": "CNT-0006",
    "sensores": [
      {
        "id": "SNS-0011",
        "tipo": "TEMPERATURA"
      },
      {
        "id": "SNS-0012",
        "tipo": "GPS"
      }
    ],
    "desde": "2026-09-30T00:00:00-03:00",
    "hasta": "2026-10-22T00:00:00-03:00",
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
    "estado_incidente_sensor": null,
    "id_incidente_sensor": null
  },
  {
    "id_envio": "ENV-2026-0051",
    "n": 51,
    "id_contenedor": "CNT-0009",
    "sensores": [
      {
        "id": "SNS-0017",
        "tipo": "HUMEDAD"
      },
      {
        "id": "SNS-0018",
        "tipo": "GPS"
      }
    ],
    "desde": "2026-10-07T00:00:00-03:00",
    "hasta": "2026-10-31T00:00:00-03:00",
    "refrigerado": false,
    "pico": null,
    "origen": [
      -60.6393,
      -32.9442
    ],
    "destino": [
      4.4777,
      51.9244
    ],
    "estado_incidente_sensor": null,
    "id_incidente_sensor": null
  },
  {
    "id_envio": "ENV-2026-0052",
    "n": 52,
    "id_contenedor": "CNT-0017",
    "sensores": [
      {
        "id": "SNS-0021",
        "tipo": "HUMEDAD"
      },
      {
        "id": "SNS-0022",
        "tipo": "GPS"
      }
    ],
    "desde": "2026-10-07T00:00:00-03:00",
    "hasta": "2026-10-10T00:00:00-03:00",
    "refrigerado": false,
    "pico": null,
    "origen": [
      -64.1888,
      -31.4201
    ],
    "destino": [
      -70.6693,
      -33.4489
    ],
    "estado_incidente_sensor": null,
    "id_incidente_sensor": null
  },
  {
    "id_envio": "ENV-2026-0053",
    "n": 53,
    "id_contenedor": "CNT-0005",
    "sensores": [
      {
        "id": "SNS-0009",
        "tipo": "TEMPERATURA"
      },
      {
        "id": "SNS-0010",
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
    "estado_incidente_sensor": "ABIERTO",
    "id_incidente_sensor": "INC-2026-0019"
  },
  {
    "id_envio": "ENV-2026-0054",
    "n": 54,
    "id_contenedor": "CNT-0008",
    "sensores": [
      {
        "id": "SNS-0015",
        "tipo": "TEMPERATURA"
      },
      {
        "id": "SNS-0016",
        "tipo": "GPS"
      }
    ],
    "desde": "2026-10-14T00:00:00-03:00",
    "hasta": "2026-10-17T00:00:00-03:00",
    "refrigerado": true,
    "pico": null,
    "origen": [
      -58.3816,
      -34.6037
    ],
    "destino": [
      -99.1332,
      19.4326
    ],
    "estado_incidente_sensor": null,
    "id_incidente_sensor": null
  },
  {
    "id_envio": "ENV-2026-0055",
    "n": 55,
    "id_contenedor": "CNT-0007",
    "sensores": [
      {
        "id": "SNS-0013",
        "tipo": "HUMEDAD"
      },
      {
        "id": "SNS-0014",
        "tipo": "GPS"
      }
    ],
    "desde": "2026-10-17T00:00:00-03:00",
    "hasta": "2026-11-04T12:00:00-03:00",
    "refrigerado": false,
    "pico": null,
    "origen": [
      -68.8458,
      -32.8895
    ],
    "destino": [
      -74.006,
      40.7128
    ],
    "estado_incidente_sensor": null,
    "id_incidente_sensor": null
  },
  {
    "id_envio": "ENV-2026-0056",
    "n": 56,
    "id_contenedor": "CNT-0002",
    "sensores": [
      {
        "id": "SNS-0003",
        "tipo": "HUMEDAD"
      },
      {
        "id": "SNS-0004",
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
    "estado_incidente_sensor": null,
    "id_incidente_sensor": null
  },
  {
    "id_envio": "ENV-2026-0057",
    "n": 57,
    "id_contenedor": "CNT-0017",
    "sensores": [
      {
        "id": "SNS-0021",
        "tipo": "HUMEDAD"
      },
      {
        "id": "SNS-0022",
        "tipo": "GPS"
      }
    ],
    "desde": "2026-10-21T00:00:00-03:00",
    "hasta": "2026-11-04T12:00:00-03:00",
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
    "estado_incidente_sensor": "ABIERTO",
    "id_incidente_sensor": "INC-2026-0020"
  },
  {
    "id_envio": "ENV-2026-0058",
    "n": 58,
    "id_contenedor": "CNT-0008",
    "sensores": [
      {
        "id": "SNS-0015",
        "tipo": "TEMPERATURA"
      },
      {
        "id": "SNS-0016",
        "tipo": "GPS"
      }
    ],
    "desde": "2026-10-22T00:00:00-03:00",
    "hasta": "2026-11-04T12:00:00-03:00",
    "refrigerado": true,
    "pico": null,
    "origen": [
      -65.2226,
      -26.8083
    ],
    "destino": [
      4.4777,
      51.9244
    ],
    "estado_incidente_sensor": null,
    "id_incidente_sensor": null
  },
  {
    "id_envio": "ENV-2026-0059",
    "n": 59,
    "id_contenedor": "CNT-0006",
    "sensores": [
      {
        "id": "SNS-0011",
        "tipo": "TEMPERATURA"
      },
      {
        "id": "SNS-0012",
        "tipo": "GPS"
      }
    ],
    "desde": "2026-10-24T00:00:00-03:00",
    "hasta": "2026-11-04T12:00:00-03:00",
    "refrigerado": true,
    "pico": null,
    "origen": [
      -62.2663,
      -38.7196
    ],
    "destino": [
      9.9937,
      53.5511
    ],
    "estado_incidente_sensor": null,
    "id_incidente_sensor": null
  },
  {
    "id_envio": "ENV-2026-0060",
    "n": 60,
    "id_contenedor": "CNT-0019",
    "sensores": [
      {
        "id": "SNS-0025",
        "tipo": "HUMEDAD"
      },
      {
        "id": "SNS-0026",
        "tipo": "GPS"
      }
    ],
    "desde": "2026-10-28T00:00:00-03:00",
    "hasta": "2026-10-29T00:00:00-03:00",
    "refrigerado": false,
    "pico": null,
    "origen": [
      -55.8961,
      -27.3671
    ],
    "destino": [
      -57.5759,
      -25.2637
    ],
    "estado_incidente_sensor": null,
    "id_incidente_sensor": null
  },
  {
    "id_envio": "ENV-2026-0061",
    "n": 61,
    "id_contenedor": "CNT-0004",
    "sensores": [
      {
        "id": "SNS-0007",
        "tipo": "HUMEDAD"
      },
      {
        "id": "SNS-0008",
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
    "estado_incidente_sensor": null,
    "id_incidente_sensor": null
  }
];

const incidentesOperativos = [
  {
    "id_incidente": "INC-2026-0001",
    "id_envio": "ENV-2026-0002",
    "id_contenedor": "CNT-0002",
    "tipo": "DEMORA_ADUANA",
    "severidad": "MEDIA",
    "estado": "CERRADO",
    "descripcion": "Inspección aduanera en Lisboa",
    "fecha_inicio": "2026-02-03T06:00:00-03:00",
    "ubicacion": [
      -9.1393,
      38.7223
    ]
  },
  {
    "id_incidente": "INC-2026-0002",
    "id_envio": "ENV-2026-0005",
    "id_contenedor": "CNT-0005",
    "tipo": "DANIO_CARGA",
    "severidad": "MEDIA",
    "estado": "CERRADO",
    "descripcion": "Pallets dañados en el transbordo",
    "fecha_inicio": "2026-02-26T06:00:00-03:00",
    "ubicacion": [
      2.3522,
      48.8566
    ]
  },
  {
    "id_incidente": "INC-2026-0003",
    "id_envio": "ENV-2026-0011",
    "id_contenedor": "CNT-0003",
    "tipo": "DEMORA_PUERTO",
    "severidad": "ALTA",
    "estado": "CERRADO",
    "descripcion": "Congestión en el puerto de Santos",
    "fecha_inicio": "2026-03-09T06:00:00-03:00",
    "ubicacion": [
      -46.3336,
      -23.9608
    ]
  },
  {
    "id_incidente": "INC-2026-0004",
    "id_envio": "ENV-2026-0010",
    "id_contenedor": "CNT-0017",
    "tipo": "DEMORA_ADUANA",
    "severidad": "MEDIA",
    "estado": "CERRADO",
    "descripcion": "Retención documental en la aduana de Lisboa",
    "fecha_inicio": "2026-03-20T06:00:00-03:00",
    "ubicacion": [
      -9.1393,
      38.7223
    ]
  },
  {
    "id_incidente": "INC-2026-0005",
    "id_envio": "ENV-2026-0016",
    "id_contenedor": "CNT-0007",
    "tipo": "DEMORA_PUERTO",
    "severidad": "ALTA",
    "estado": "CERRADO",
    "descripcion": "Cola de buques en la terminal de Santos",
    "fecha_inicio": "2026-04-02T06:00:00-03:00",
    "ubicacion": [
      -46.3336,
      -23.9608
    ]
  },
  {
    "id_incidente": "INC-2026-0007",
    "id_envio": "ENV-2026-0019",
    "id_contenedor": "CNT-0005",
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
    "id_incidente": "INC-2026-0010",
    "id_envio": "ENV-2026-0035",
    "id_contenedor": "CNT-0002",
    "tipo": "DEMORA_ADUANA",
    "severidad": "ALTA",
    "estado": "CERRADO",
    "descripcion": "Documentación incompleta en aduana de Lisboa",
    "fecha_inicio": "2026-08-04T06:00:00-03:00",
    "ubicacion": [
      -9.1393,
      38.7223
    ]
  },
  {
    "id_incidente": "INC-2026-0011",
    "id_envio": "ENV-2026-0036",
    "id_contenedor": "CNT-0009",
    "tipo": "DEMORA_ADUANA",
    "severidad": "MEDIA",
    "estado": "CERRADO",
    "descripcion": "Revisión de etiquetado en la aduana de Nueva York",
    "fecha_inicio": "2026-08-05T06:00:00-03:00",
    "ubicacion": [
      -74.006,
      40.7128
    ]
  },
  {
    "id_incidente": "INC-2026-0012",
    "id_envio": "ENV-2026-0034",
    "id_contenedor": "CNT-0007",
    "tipo": "DEMORA_PUERTO",
    "severidad": "MEDIA",
    "estado": "CERRADO",
    "descripcion": "Transbordo demorado en el puerto de Singapur",
    "fecha_inicio": "2026-08-10T06:00:00-03:00",
    "ubicacion": [
      121.4737,
      31.2304
    ]
  },
  {
    "id_incidente": "INC-2026-0013",
    "id_envio": "ENV-2026-0039",
    "id_contenedor": "CNT-0006",
    "tipo": "DEMORA_PUERTO",
    "severidad": "MEDIA",
    "estado": "RESUELTO",
    "descripcion": "Demora en la asignación de muelle en Santos",
    "fecha_inicio": "2026-08-20T06:00:00-03:00",
    "ubicacion": [
      -46.3336,
      -23.9608
    ]
  },
  {
    "id_incidente": "INC-2026-0015",
    "id_envio": "ENV-2026-0045",
    "id_contenedor": "CNT-0007",
    "tipo": "CONDICIONES_CLIMATICAS",
    "severidad": "ALTA",
    "estado": "CERRADO",
    "descripcion": "Mar gruesa en el Atlántico Norte, buque a la capa",
    "fecha_inicio": "2026-09-28T06:00:00-03:00",
    "ubicacion": [
      -9.1393,
      38.7223
    ]
  },
  {
    "id_incidente": "INC-2026-0016",
    "id_envio": "ENV-2026-0048",
    "id_contenedor": "CNT-0001",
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
    "id_incidente": "INC-2026-0017",
    "id_envio": "ENV-2026-0050",
    "id_contenedor": "CNT-0006",
    "tipo": "DEMORA_ADUANA",
    "severidad": "MEDIA",
    "estado": "CERRADO",
    "descripcion": "Inspección sanitaria en el puerto de Valencia",
    "fecha_inicio": "2026-10-19T06:00:00-03:00",
    "ubicacion": [
      -3.7038,
      40.4168
    ]
  },
  {
    "id_incidente": "INC-2026-0018",
    "id_envio": "ENV-2026-0053",
    "id_contenedor": "CNT-0005",
    "tipo": "DEMORA_PUERTO",
    "severidad": "ALTA",
    "estado": "EN_TRATAMIENTO",
    "descripcion": "Buque sin turno de descarga en Santos",
    "fecha_inicio": "2026-10-22T06:00:00-03:00",
    "ubicacion": [
      -46.3336,
      -23.9608
    ]
  },
  {
    "id_incidente": "INC-2026-0021",
    "id_envio": "ENV-2026-0056",
    "id_contenedor": "CNT-0002",
    "tipo": "CONDICIONES_CLIMATICAS",
    "severidad": "ALTA",
    "estado": "ABIERTO",
    "descripcion": "Temporal en el Atlántico, buque detenido",
    "fecha_inicio": "2026-10-28T06:00:00-03:00",
    "ubicacion": [
      -9.1393,
      38.7223
    ]
  },
  {
    "id_incidente": "INC-2026-0022",
    "id_envio": "ENV-2026-0057",
    "id_contenedor": "CNT-0017",
    "tipo": "DEMORA_PUERTO",
    "severidad": "ALTA",
    "estado": "EN_TRATAMIENTO",
    "descripcion": "Paro de estibadores en la terminal de Santos",
    "fecha_inicio": "2026-10-28T06:00:00-03:00",
    "ubicacion": [
      -46.3336,
      -23.9608
    ]
  }
];

const DE_LA_SEMILLA = { id_envio: { $gte: "ENV-2026-0001", $lte: "ENV-2026-0061" } };
database.LecturasIoT.deleteMany(DE_LA_SEMILLA);
database.Alertas.deleteMany(DE_LA_SEMILLA);
database.Incidentes.deleteMany(DE_LA_SEMILLA);

const DOCE_HORAS = 12 * 60 * 60 * 1000;
const reglaPorTipo = {
  TEMPERATURA: { id: "RM-TEMP-001", variable: "temperatura", operador: ">", umbral: 8.0, unidad: "C", severidad: "ALTA" },
  HUMEDAD: { id: "RM-HUM-001", variable: "humedad", operador: ">", umbral: 90.0, unidad: "%", severidad: "MEDIA" }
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
      const idLectura = `LECT-${envio.id_envio}-${sensor.id}-${String(i).padStart(3, "0")}`;
      const posicion = punto(envio.origen, envio.destino, i / total);
      const conFalla = envio.estado_incidente_sensor && sensor.tipo === "GPS"
        && i >= inicioPico && i < inicioPico + 2;
      const estadoSensor = !conFalla ? "ACTIVO"
        : envio.estado_incidente_sensor === "ABIERTO" ? "INACTIVO" : "ERROR";
      const idIncidente = envio.id_incidente_sensor;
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
        nivel_de_bateria: redondear(Math.max(5, 95 - (envio.n % 20) * 2 - i * 0.05)),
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
