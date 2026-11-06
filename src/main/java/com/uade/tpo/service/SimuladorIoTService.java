package com.uade.tpo.service;

import com.uade.tpo.config.Fechas;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.uade.tpo.config.DatabaseConnectionManager;
import com.uade.tpo.model.dto.ContenedorAggregate;
import com.uade.tpo.model.relacional.Sensor;
import org.bson.Document;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Genera lecturas reproducibles para probar el flujo IoT desde la terminal, para los
 * sensores vinculados hoy a contenedores activos (los retirados no generan lecturas).
 * Cada lectura informa el estado del sensor registrado en PostgreSQL. Un sensor
 * en ERROR o INACTIVO sigue reportando su estado (con calidad SENSOR_CON_FALLA):
 * esas lecturas no se evalúan contra las reglas y abren un incidente.
 */
public class SimuladorIoTService {
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(SimuladorIoTService.class);
    private final AbmContenedoresService contenedores;
    private final MongoDatabase database;
    private final MonitoreoService monitoreo;

    public SimuladorIoTService(AbmContenedoresService contenedores, MonitoreoService monitoreo) {
        this(contenedores, DatabaseConnectionManager.getInstance().getMongoDatabase(), monitoreo);
    }

    SimuladorIoTService(AbmContenedoresService contenedores, MongoDatabase database,
                        MonitoreoService monitoreo) {
        this.contenedores = contenedores;
        this.database = database;
        this.monitoreo = monitoreo;
    }

    public SimulationResult generar(int cantidadRondas) {
        if (cantidadRondas <= 0) {
            throw new IllegalArgumentException("La cantidad de lecturas debe ser mayor que cero");
        }

        List<Document> lecturas = new ArrayList<>();
        int sensores = 0;
        int sensoresConFalla = 0;
        LocalDateTime base = Fechas.ahora().withNano(0);

        for (ContenedorAggregate aggregate : contenedores.listar()) {
            if (!"ACTIVO".equalsIgnoreCase(aggregate.contenedor().estado())) {
                continue;
            }
            for (Sensor sensor : aggregate.sensores()) {
                boolean conFalla = MonitoreoService.FALLAS_SENSOR.containsKey(
                        sensor.estadoActual() == null ? "" : sensor.estadoActual().toUpperCase());
                sensores++;
                if (conFalla) {
                    sensoresConFalla++;
                }
                for (int ronda = 1; ronda <= cantidadRondas; ronda++) {
                    boolean anomalia = !conFalla && ronda % 3 == 0;
                    LocalDateTime fecha = base.plusMinutes(ronda);
                    String idEnvio = contenedores.envioId(
                            aggregate.contenedor().idContenedor(), fecha).orElse(null);
                    Document lectura = crearLectura(aggregate, sensor, fecha, ronda, anomalia, conFalla, idEnvio);
                    lecturas.add(lectura);
                }
            }
        }

        if (!lecturas.isEmpty()) {
            MongoCollection<Document> collection = database.getCollection("LecturasIoT");
            collection.insertMany(lecturas);
            registrarUltimasLecturas(lecturas);
        }
        log.info("Simulación IoT: {} lectura(s) para {} sensor(es), {} con falla ({} ronda(s))",
                lecturas.size(), sensores, sensoresConFalla, cantidadRondas);
        MonitoreoService.ProcessingResult processing = monitoreo.procesarLecturas();
        return new SimulationResult(lecturas.size(), sensores, sensoresConFalla,
                processing.alertasGeneradas(), processing.incidentesGenerados());
    }

    /**
     * Después de guardar las lecturas en MongoDB, registra en PostgreSQL la última de cada
     * sensor (fecha y batería). Se hace a continuación, sin eventos: si falla, las lecturas
     * ya quedaron guardadas y el error se informa.
     */
    private void registrarUltimasLecturas(List<Document> lecturas) {
        java.util.Map<String, Document> ultimas = new java.util.HashMap<>();
        for (Document lectura : lecturas) {
            ultimas.merge(lectura.getString("id_sensor"), lectura, (a, b) ->
                    a.getDate("fecha_y_hora").after(b.getDate("fecha_y_hora")) ? a : b);
        }
        ultimas.forEach((sensor, lectura) -> contenedores.registrarUltimaLectura(sensor,
                Fechas.local(lectura.getDate("fecha_y_hora")), lectura.getDouble("nivel_de_bateria")));
    }

    private Document crearLectura(ContenedorAggregate aggregate, Sensor sensor,
                                  LocalDateTime fecha, int ronda, boolean anomalia, boolean conFalla,
                                  String idEnvio) {
        double temperatura = anomalia ? 12.0 : 4.0 + ronda;
        double humedad = anomalia ? 95.0 : 55.0 + ronda;
        double vibracion = anomalia ? 8.0 : 1.0;
        double bateria = Math.max(0.0, (sensor.bateriaActual() == null ? 100.0 : sensor.bateriaActual())
                - ronda * 0.1);
        // El contenedor avanza un poco desde su última posición conocida.
        double[] inicio = ultimaPosicion(aggregate.contenedor().idContenedor());
        double longitud = redondear(inicio[0] + ronda * 0.001);
        double latitud = redondear(inicio[1] + ronda * 0.001);

        Document sensorDocument = new Document("id_sensor", sensor.idSensor())
                .append("tipo", sensor.tipo())
                .append("estado", sensor.estadoActual());
        Document posicion = new Document("type", "Point")
                .append("coordinates", List.of(longitud, latitud));

        return new Document("id_lectura", "LECT-" + UUID.randomUUID())
                .append("fecha_y_hora", Fechas.instante(fecha))
                .append("id_sensor", sensor.idSensor())
                .append("id_contenedor", aggregate.contenedor().idContenedor())
                .append("id_envio", idEnvio)
                .append("tipo_sensor", sensor.tipo())
                .append("temperatura", temperatura)
                .append("humedad", humedad)
                .append("vibracion", vibracion)
                .append("nivel_de_bateria", bateria)
                .append("posicion_gps", posicion)
                .append("sensor", sensorDocument)
                .append("calidad", conFalla ? "SENSOR_CON_FALLA"
                        : anomalia ? "FUERA_DE_RANGO_POTENCIAL" : "VALIDA");
    }

    /** Última posición GPS registrada del contenedor; Buenos Aires si no tiene lecturas. */
    private double[] ultimaPosicion(String idContenedor) {
        Document ultima = database.getCollection("LecturasIoT")
                .find(com.mongodb.client.model.Filters.and(
                        com.mongodb.client.model.Filters.eq("id_contenedor", idContenedor),
                        com.mongodb.client.model.Filters.exists("posicion_gps")))
                .sort(new Document("fecha_y_hora", -1))
                .first();
        if (ultima != null && ultima.get("posicion_gps") instanceof Document punto
                && punto.get("coordinates") instanceof List<?> coordenadas && coordenadas.size() == 2
                && coordenadas.get(0) instanceof Number lon && coordenadas.get(1) instanceof Number lat) {
            return new double[]{lon.doubleValue(), lat.doubleValue()};
        }
        return new double[]{-58.3816, -34.6037};
    }

    private static double redondear(double valor) {
        return Math.round(valor * 100000.0) / 100000.0;
    }

    public record SimulationResult(int lecturasGeneradas, int sensores, int sensoresConFalla,
                                   int alertasGeneradas, int incidentesGenerados) {
    }
}
