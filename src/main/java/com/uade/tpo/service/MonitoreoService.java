package com.uade.tpo.service;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import com.uade.tpo.model.dto.ContenedorAggregate;
import com.uade.tpo.model.relacional.ReglaMonitoreo;
import org.bson.Document;
import org.bson.conversions.Bson;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.UUID;
import java.util.Set;

public class MonitoreoService {
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(MonitoreoService.class);
    private final MongoDatabase database;
    private final AbmReglasMonitoreoService reglas;
    private final AbmContenedoresService contenedores;

    public MonitoreoService(MongoDatabase database, AbmReglasMonitoreoService reglas,
                            AbmContenedoresService contenedores) {
        this.database = database;
        this.reglas = reglas;
        this.contenedores = contenedores;
    }

    public ProcessingResult procesarLecturas() {
        int alertas = 0;
        int incidentes = 0;
        MongoCollection<Document> lecturas = database.getCollection("LecturasIoT");
        for (Document lectura : lecturas.find()) {
            for (ReglaMonitoreo regla : reglas.listar()) {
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
                if (esAlta(regla.severidad())) {
                    incidentes += crearIncidente(lectura, alerta);
                }
            }
        }
        if (alertas > 0 || incidentes > 0) {
            log.info("Procesamiento de lecturas: {} alerta(s) y {} incidente(s) nuevos", alertas, incidentes);
        }
        return new ProcessingResult(alertas, incidentes);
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

    public List<Document> incidentesActivos() {
        return database.getCollection("Incidentes")
                .find(Filters.eq("estado", "ABIERTO"))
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
     * Marca una alerta ACTIVA como RESUELTA y registra la fecha de resolución (UTC).
     * No modifica el incidente que la alerta haya originado: se gestiona aparte.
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

    public List<Document> posicionesGps(String idContenedor) {
        return lecturas(idContenedor).stream()
                .filter(lectura -> lectura.get("posicion_gps") != null)
                .toList();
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
        LocalDateTime momento = LocalDateTime.ofInstant(fecha.toInstant(), ZoneOffset.UTC);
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

    private int crearIncidente(Document lectura, Document alerta) {
        String idAlerta = alerta.getString("id_alerta");
        MongoCollection<Document> collection = database.getCollection("Incidentes");
        if (collection.find(Filters.eq("id_alerta_origen", idAlerta)).first() != null) {
            return 0;
        }
        Document incidente = new Document("id_incidente", "INC-" + UUID.randomUUID())
                .append("id_alerta_origen", idAlerta)
                .append("id_sensor", lectura.getString("id_sensor"))
                .append("id_contenedor", lectura.getString("id_contenedor"))
                .append("id_envio", lectura.getString("id_envio"))
                .append("tipo", "ANOMALIA_SENSOR")
                .append("severidad", alerta.getString("severidad"))
                .append("estado", "ABIERTO")
                .append("descripcion", "Lectura fuera de rango según regla " + alerta.getString("id_regla"))
                .append("fecha_inicio", alerta.getDate("fecha"))
                .append("ubicacion", lectura.get("posicion_gps"));
        collection.insertOne(incidente);
        return 1;
    }

    private boolean esAlta(String severidad) {
        return "ALTA".equalsIgnoreCase(severidad) || "CRITICA".equalsIgnoreCase(severidad);
    }

    public record ProcessingResult(int alertasGeneradas, int incidentesGenerados) {
    }
}
