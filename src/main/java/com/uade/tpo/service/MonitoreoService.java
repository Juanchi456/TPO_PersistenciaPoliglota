package com.uade.tpo.service;

import com.uade.tpo.config.Fechas;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import com.uade.tpo.model.dto.ContenedorAggregate;
import com.uade.tpo.model.relacional.ReglaMonitoreo;
import org.bson.Document;
import org.bson.conversions.Bson;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.Set;

/**
 * Procesamiento de lecturas IoT:
 * <ul>
 *   <li>Alertas: las generan las reglas de monitoreo vigentes al evaluar los valores
 *       de cada lectura de un sensor que funciona.</li>
 *   <li>Incidentes: no se derivan de las alertas. Se generan cuando una lectura informa
 *       que el sensor está en ERROR o INACTIVO. Mientras el incidente del sensor siga
 *       sin resolver, las lecturas siguientes con la misma falla se asocian a él.</li>
 * </ul>
 */
public class MonitoreoService {
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(MonitoreoService.class);
    /** Estados del sensor que indican una falla y el tipo de incidente que abren. */
    static final Map<String, String> FALLAS_SENSOR = Map.of(
            "ERROR", "SENSOR_EN_ERROR",
            "INACTIVO", "SENSOR_INACTIVO");
    static final List<String> INCIDENTE_SIN_RESOLVER = List.of("ABIERTO", "EN_TRATAMIENTO");
    private final MongoDatabase database;
    private final AbmReglasMonitoreoService reglas;
    private final AbmContenedoresService contenedores;

    public MonitoreoService(MongoDatabase database, AbmReglasMonitoreoService reglas,
                            AbmContenedoresService contenedores) {
        this.database = database;
        this.reglas = reglas;
        this.contenedores = contenedores;
    }

    /** Genera las alertas por reglas y los incidentes por falla de sensor pendientes. */
    public ProcessingResult procesarLecturas() {
        int alertas = procesarAlertas();
        int incidentes = procesarEstadoSensores();
        if (alertas > 0 || incidentes > 0) {
            log.info("Procesamiento de lecturas: {} alerta(s) y {} incidente(s) nuevos", alertas, incidentes);
        }
        return new ProcessingResult(alertas, incidentes);
    }

    /** Evalúa las reglas vigentes sobre las lecturas de sensores que funcionan. */
    int procesarAlertas() {
        int alertas = 0;
        List<ReglaMonitoreo> vigentes = reglas.listar();
        MongoCollection<Document> lecturas = database.getCollection("LecturasIoT");
        for (Document lectura : lecturas.find()) {
            if (FALLAS_SENSOR.containsKey(estadoSensor(lectura))) {
                // Los valores de un sensor con falla no son confiables: no se evalúan reglas.
                continue;
            }
            for (ReglaMonitoreo regla : vigentes) {
                if (!esAplicable(lectura, regla)) {
                    continue;
                }
                String idAlerta = lectura.getString("id_lectura") + "-" + regla.idRegla();
                MongoCollection<Document> alertasCollection = database.getCollection("Alertas");
                if (alertasCollection.find(Filters.eq("id_alerta", idAlerta)).first() != null) {
                    continue;
                }
                Document alerta = crearAlerta(lectura, regla, idAlerta);
                alertasCollection.insertOne(alerta);
                alertas++;
            }
        }
        return alertas;
    }

    /**
     * Recorre, en orden cronológico, las lecturas que informan un sensor en ERROR o
     * INACTIVO y todavía no están asociadas a un incidente. Si el sensor ya tiene un
     * incidente sin resolver por esa misma falla, la lectura se asocia a él; si no,
     * se abre un incidente nuevo. Cada lectura queda marcada con su id_incidente, por
     * lo que volver a procesar no duplica incidentes.
     *
     * @return cantidad de incidentes nuevos
     */
    public int procesarEstadoSensores() {
        MongoCollection<Document> lecturas = database.getCollection("LecturasIoT");
        MongoCollection<Document> incidentes = database.getCollection("Incidentes");
        Bson pendientes = Filters.and(
                Filters.in("sensor.estado", FALLAS_SENSOR.keySet()),
                Filters.exists("id_incidente", false));
        int nuevos = 0;
        List<Document> porProcesar = lecturas.find(pendientes)
                .sort(new Document("fecha_y_hora", 1)).into(new ArrayList<>());
        for (Document lectura : porProcesar) {
            String tipo = FALLAS_SENSOR.get(estadoSensor(lectura));
            Document abierto = incidentes.find(Filters.and(
                    Filters.eq("id_sensor", lectura.getString("id_sensor")),
                    Filters.eq("tipo", tipo),
                    Filters.in("estado", INCIDENTE_SIN_RESOLVER))).first();
            String idIncidente;
            if (abierto != null) {
                idIncidente = abierto.getString("id_incidente");
            } else {
                Document incidente = crearIncidente(lectura, tipo);
                incidentes.insertOne(incidente);
                idIncidente = incidente.getString("id_incidente");
                nuevos++;
                log.info("Incidente {} abierto: sensor {} en {}", idIncidente,
                        lectura.getString("id_sensor"), estadoSensor(lectura));
            }
            lecturas.updateOne(Filters.eq("_id", lectura.get("_id")),
                    new Document("$set", new Document("id_incidente", idIncidente)));
        }
        return nuevos;
    }

    private static String estadoSensor(Document lectura) {
        Object sensor = lectura.get("sensor");
        String estado = sensor instanceof Document documento ? documento.getString("estado") : null;
        return estado == null ? null : estado.toUpperCase();
    }

    public List<Document> lecturas(String idContenedor) {
        return database.getCollection("LecturasIoT")
                .find(Filters.eq("id_contenedor", idContenedor))
                .sort(new Document("fecha_y_hora", 1))
                .into(new ArrayList<>());
    }

    public List<Document> alertas(String idContenedor) {
        return database.getCollection("Alertas")
                .find(Filters.eq("id_contenedor", idContenedor))
                .sort(new Document("fecha", -1))
                .into(new ArrayList<>());
    }

    public List<Document> alertasActivas() {
        return database.getCollection("Alertas")
                .find(Filters.eq("estado", "ACTIVA"))
                .sort(new Document("fecha", -1))
                .into(new ArrayList<>());
    }

    public List<Document> incidentes(String idContenedor) {
        return database.getCollection("Incidentes")
                .find(Filters.eq("id_contenedor", idContenedor))
                .sort(new Document("fecha_inicio", -1))
                .into(new ArrayList<>());
    }

    /** Incidentes sin resolver (ABIERTO o EN_TRATAMIENTO). */
    public List<Document> incidentesActivos() {
        return database.getCollection("Incidentes")
                .find(Filters.in("estado", INCIDENTE_SIN_RESOLVER))
                .sort(new Document("fecha_inicio", -1))
                .into(new ArrayList<>());
    }

    public void cambiarEstadoIncidente(String idIncidente, String estado) {
        Set<String> estados = Set.of("ABIERTO", "EN_TRATAMIENTO", "RESUELTO", "CERRADO");
        if (!estados.contains(estado)) {
            throw new IllegalArgumentException("Estado de incidente inválido: " + estado);
        }
        long encontrados = database.getCollection("Incidentes")
                .updateOne(Filters.eq("id_incidente", idIncidente),
                        new Document("$set", new Document("estado", estado)))
                .getMatchedCount();
        if (encontrados == 0) {
            throw new IllegalArgumentException("Incidente inexistente: " + idIncidente);
        }
        log.info("Incidente {} pasó a {}", idIncidente, estado);
    }

    /**
     * Marca una alerta ACTIVA como RESUELTA y registra la fecha de resolución.
     */
    public void resolverAlerta(String idAlerta) {
        if (idAlerta == null || idAlerta.isBlank()) {
            throw new IllegalArgumentException("Debe indicar el ID de la alerta");
        }
        String id = idAlerta.trim();
        MongoCollection<Document> alertas = database.getCollection("Alertas");
        long actualizadas = alertas.updateOne(
                        Filters.and(Filters.eq("id_alerta", id), Filters.eq("estado", "ACTIVA")),
                        new Document("$set", new Document("estado", "RESUELTA")
                                .append("fecha_resolucion", Date.from(Instant.now()))))
                .getMatchedCount();
        if (actualizadas == 0) {
            Document existente = alertas.find(Filters.eq("id_alerta", id)).first();
            throw new IllegalArgumentException(existente == null
                    ? "Alerta inexistente: " + id
                    : "La alerta " + id + " no está activa (estado " + existente.getString("estado") + ")");
        }
        log.info("Alerta {} resuelta", id);
    }

    /**
     * Recorrido del contenedor: posiciones de las lecturas de sus sensores GPS, en orden
     * cronológico. Las lecturas de otros sensores también traen posición, pero repetirían
     * los mismos puntos, así que no se incluyen.
     */
    public List<Document> posicionesGps(String idContenedor) {
        return database.getCollection("LecturasIoT")
                .find(Filters.and(Filters.eq("id_contenedor", idContenedor),
                        Filters.eq("tipo_sensor", "GPS"),
                        Filters.exists("posicion_gps")))
                .sort(new Document("fecha_y_hora", 1))
                .into(new ArrayList<>());
    }

    public ContenedorAggregate contenedor(String id) {
        return contenedores.buscar(id);
    }

    private boolean esAplicable(Document lectura, ReglaMonitoreo regla) {
        if (!"ACTIVO".equalsIgnoreCase(regla.estado())
                || !regla.tipoSensor().equalsIgnoreCase(lectura.getString("tipo_sensor"))) {
            return false;
        }
        Date fecha = lectura.getDate("fecha_y_hora");
        LocalDateTime momento = Fechas.local(fecha);
        if (momento.isBefore(regla.fechaVigenciaDesde())
                || (regla.fechaVigenciaHasta() != null && momento.isAfter(regla.fechaVigenciaHasta()))) {
            return false;
        }
        Double valor = valor(lectura, regla.variable());
        return valor != null && comparar(valor, regla.operador(), regla.valorUmbral());
    }

    private Double valor(Document lectura, String variable) {
        Object value = lectura.get(variable);
        if (value instanceof Number number) {
            return number.doubleValue();
        }
        return null;
    }

    private boolean comparar(double valor, String operador, double umbral) {
        return switch (operador) {
            case ">" -> valor > umbral;
            case ">=" -> valor >= umbral;
            case "<" -> valor < umbral;
            case "<=" -> valor <= umbral;
            case "=" -> Double.compare(valor, umbral) == 0;
            default -> false;
        };
    }

    private Document crearAlerta(Document lectura, ReglaMonitoreo regla, String idAlerta) {
        return new Document("id_alerta", idAlerta)
                .append("id_lectura", lectura.getString("id_lectura"))
                .append("id_regla", regla.idRegla())
                .append("id_sensor", lectura.getString("id_sensor"))
                .append("id_contenedor", lectura.getString("id_contenedor"))
                .append("id_envio", lectura.getString("id_envio"))
                .append("tipo", "LECTURA_FUERA_DE_RANGO")
                .append("variable", regla.variable())
                .append("valor_observado", valor(lectura, regla.variable()))
                .append("umbral", regla.valorUmbral())
                .append("operador", regla.operador())
                .append("unidad", regla.unidad())
                .append("severidad", regla.severidad())
                .append("estado", "ACTIVA")
                .append("fecha", lectura.getDate("fecha_y_hora"));
    }

    private static Document crearIncidente(Document lectura, String tipo) {
        return new Document("id_incidente", "INC-" + UUID.randomUUID())
                .append("id_lectura_origen", lectura.getString("id_lectura"))
                .append("id_sensor", lectura.getString("id_sensor"))
                .append("id_contenedor", lectura.getString("id_contenedor"))
                .append("id_envio", lectura.getString("id_envio"))
                .append("tipo", tipo)
                .append("severidad", "ALTA")
                .append("estado", "ABIERTO")
                .append("descripcion", "El sensor " + lectura.getString("id_sensor") + " ("
                        + lectura.getString("tipo_sensor") + ") informó estado " + estadoSensor(lectura))
                .append("fecha_inicio", lectura.getDate("fecha_y_hora"))
                .append("ubicacion", lectura.get("posicion_gps"));
    }

    public record ProcessingResult(int alertasGeneradas, int incidentesGenerados) {
    }
}
