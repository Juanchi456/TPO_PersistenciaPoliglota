package com.uade.tpo.service;

import com.uade.tpo.config.Fechas;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.uade.tpo.config.DatabaseConnectionManager;
import com.uade.tpo.model.dto.ContenedorAggregate;
import com.uade.tpo.model.relacional.Sensor;
import org.bson.Document;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Date;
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
        }
        log.info("Simulación IoT: {} lectura(s) para {} sensor(es), {} con falla ({} ronda(s))",
                lecturas.size(), sensores, sensoresConFalla, cantidadRondas);
        MonitoreoService.ProcessingResult processing = monitoreo.procesarLecturas();
        return new SimulationResult(lecturas.size(), sensores, sensoresConFalla,
                processing.alertasGeneradas(), processing.incidentesGenerados());
    }

    private Document crearLectura(ContenedorAggregate aggregate, Sensor sensor,
                                  LocalDateTime fecha, int ronda, boolean anomalia, boolean conFalla,
                                  String idEnvio) {
        double temperatura = anomalia ? 12.0 : 4.0 + ronda;
        double humedad = anomalia ? 95.0 : 55.0 + ronda;
        double vibracion = anomalia ? 8.0 : 1.0;
        double bateria = Math.max(0.0, (sensor.bateriaActual() == null ? 100.0 : sensor.bateriaActual())
                - ronda * 0.1);
        double longitud = -58.3816 + ronda * 0.001;
        double latitud = -34.6037 + ronda * 0.001;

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

    public record SimulationResult(int lecturasGeneradas, int sensores, int sensoresConFalla,
                                   int alertasGeneradas, int incidentesGenerados) {
    }
}
