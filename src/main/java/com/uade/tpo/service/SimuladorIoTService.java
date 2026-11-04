package com.uade.tpo.service;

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
 * Genera lecturas reproducibles para probar el flujo IoT desde la terminal.
 */
public class SimuladorIoTService {
    private final AbmContenedoresService contenedores;
    private final MongoDatabase database;

    public SimuladorIoTService(AbmContenedoresService contenedores) {
        this(contenedores, DatabaseConnectionManager.getInstance().getMongoDatabase());
    }

    SimuladorIoTService(AbmContenedoresService contenedores, MongoDatabase database) {
        this.contenedores = contenedores;
        this.database = database;
    }

    public SimulationResult generar(int cantidadRondas) {
        if (cantidadRondas <= 0) {
            throw new IllegalArgumentException("La cantidad de lecturas debe ser mayor que cero");
        }

        List<Document> lecturas = new ArrayList<>();
        List<Document> alertas = new ArrayList<>();
        int sensoresActivos = 0;
        int anomalias = 0;
        LocalDateTime base = LocalDateTime.now().withNano(0);

        for (ContenedorAggregate aggregate : contenedores.listar()) {
            if (!"ACTIVO".equalsIgnoreCase(aggregate.contenedor().estado())) {
                continue;
            }
            for (Sensor sensor : aggregate.sensores()) {
                if (!"ACTIVO".equalsIgnoreCase(sensor.estadoActual())) {
                    continue;
                }
                sensoresActivos++;
                for (int ronda = 1; ronda <= cantidadRondas; ronda++) {
                    boolean anomalia = ronda % 3 == 0;
                    Document lectura = crearLectura(aggregate, sensor, base.plusMinutes(ronda), ronda, anomalia);
                    lecturas.add(lectura);
                    if (anomalia) {
                        anomalias++;
                        alertas.add(crearAlerta(aggregate, sensor, lectura));
                    }
                }
            }
        }

        if (!lecturas.isEmpty()) {
            MongoCollection<Document> collection = database.getCollection("LecturasIoT");
            collection.insertMany(lecturas);
        }
        if (!alertas.isEmpty()) {
            database.getCollection("Alertas").insertMany(alertas);
        }
        return new SimulationResult(lecturas.size(), sensoresActivos, anomalias, alertas.size());
    }

    private Document crearLectura(ContenedorAggregate aggregate, Sensor sensor,
                                  LocalDateTime fecha, int ronda, boolean anomalia) {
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
                .append("fecha_y_hora", Date.from(fecha.toInstant(ZoneOffset.UTC)))
                .append("id_sensor", sensor.idSensor())
                .append("id_contenedor", aggregate.contenedor().idContenedor())
                .append("tipo_sensor", sensor.tipo())
                .append("temperatura", temperatura)
                .append("humedad", humedad)
                .append("vibracion", vibracion)
                .append("nivel_de_bateria", bateria)
                .append("posicion_gps", posicion)
                .append("sensor", sensorDocument)
                .append("calidad", anomalia ? "FUERA_DE_RANGO_POTENCIAL" : "VALIDA");
    }

    private Document crearAlerta(ContenedorAggregate aggregate, Sensor sensor, Document lectura) {
        return new Document("id_alerta", "ALERTA-" + UUID.randomUUID())
                .append("id_lectura", lectura.getString("id_lectura"))
                .append("id_sensor", sensor.idSensor())
                .append("id_contenedor", aggregate.contenedor().idContenedor())
                .append("tipo", "TEMPERATURA_FUERA_DE_RANGO")
                .append("variable", "temperatura")
                .append("valor_observado", lectura.getDouble("temperatura"))
                .append("umbral", 8.0)
                .append("operador", ">")
                .append("unidad", "C")
                .append("severidad", "ALTA")
                .append("estado", "ACTIVA")
                .append("fecha", lectura.getDate("fecha_y_hora"));
    }

    public record SimulationResult(int lecturasGeneradas, int sensoresActivos,
                                   int lecturasAnomalas, int alertasGeneradas) {
    }
}
