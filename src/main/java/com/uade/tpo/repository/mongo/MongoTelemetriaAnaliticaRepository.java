package com.uade.tpo.repository.mongo;

import com.uade.tpo.config.Fechas;
import com.mongodb.MongoException;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import com.uade.tpo.config.DatabaseConnectionManager;
import com.uade.tpo.model.dto.analitica.ConteoIncidentes;
import com.uade.tpo.model.dto.analitica.EventoMonitoreo;
import com.uade.tpo.model.dto.analitica.IncidenteFechado;
import com.uade.tpo.model.dto.analitica.LecturaAnomala;
import com.uade.tpo.model.dto.analitica.PeriodoConsulta;
import com.uade.tpo.model.dto.analitica.UbicacionGps;
import com.uade.tpo.repository.RepositoryException;
import com.uade.tpo.repository.TelemetriaAnaliticaRepository;
import org.bson.Document;
import org.bson.conversions.Bson;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;

/**
 * Agregaciones de MongoDB para analítica. Las fechas de MongoDB están en UTC.
 */
public class MongoTelemetriaAnaliticaRepository implements TelemetriaAnaliticaRepository {
    private static final List<String> SIN_RESOLVER = List.of("ABIERTO", "EN_TRATAMIENTO");
    private static final List<String> GRAVES = List.of("ALTA", "CRITICA");
    private static final List<String> SENSORES_TEMPERATURA = List.of("TEMP", "TEMPERATURA");
    private static final Document TODA_LA_PARTICION = new Document("documents", List.of("unbounded", "unbounded"));

    private final Supplier<MongoDatabase> database;

    public MongoTelemetriaAnaliticaRepository() {
        this(() -> DatabaseConnectionManager.getInstance().getMongoDatabase());
    }

    public MongoTelemetriaAnaliticaRepository(Supplier<MongoDatabase> database) {
        this.database = database;
    }

    @Override
    public Map<String, ConteoIncidentes> incidentesPorEnvio(Collection<String> idsEnvio) {
        Map<String, ConteoIncidentes> result = new HashMap<>();
        if (idsEnvio.isEmpty()) {
            return result;
        }
        for (Document row : agruparIncidentes(Filters.in("id_envio", idsEnvio), "$id_envio")) {
            result.put(row.getString("_id"), conteo(row));
        }
        return result;
    }

    @Override
    public ConteoIncidentes incidentesSinEnvio() {
        Bson sinEnvio = Filters.or(Filters.exists("id_envio", false), Filters.eq("id_envio", null));
        List<Document> rows = agruparIncidentes(sinEnvio, null);
        return rows.isEmpty() ? ConteoIncidentes.NINGUNO : conteo(rows.get(0));
    }

    @Override
    public List<LecturaAnomala> anomaliasTemperatura(PeriodoConsulta periodo, double umbralZ, int minimoLecturas) {
        List<Bson> filtros = new ArrayList<>();
        filtros.add(Filters.in("tipo_sensor", SENSORES_TEMPERATURA));
        filtros.add(Filters.type("temperatura", "number"));
        PeriodoConsulta rango = periodo == null ? PeriodoConsulta.completo() : periodo;
        if (rango.desde() != null) {
            filtros.add(Filters.gte("fecha_y_hora", inicioDelDia(rango.desde().atStartOfDay())));
        }
        if (rango.hasta() != null) {
            filtros.add(Filters.lt("fecha_y_hora", inicioDelDia(rango.hasta().plusDays(1).atStartOfDay())));
        }
        List<Bson> pipeline = List.of(
                new Document("$match", Filters.and(filtros)),
                new Document("$setWindowFields", new Document("partitionBy", "$id_sensor")
                        .append("output", new Document()
                                .append("media", ventana("$avg", "$temperatura"))
                                .append("desvio", ventana("$stdDevPop", "$temperatura"))
                                .append("lecturas", new Document("$count", new Document())
                                        .append("window", TODA_LA_PARTICION)))),
                new Document("$match", new Document("desvio", new Document("$gt", 0))
                        .append("lecturas", new Document("$gte", minimoLecturas))),
                new Document("$set", new Document("z", new Document("$divide", List.of(
                        new Document("$subtract", List.of("$temperatura", "$media")), "$desvio")))),
                new Document("$match", new Document("$expr", new Document("$gte",
                        List.of(new Document("$abs", "$z"), umbralZ)))),
                new Document("$sort", new Document("fecha_y_hora", 1).append("id_lectura", 1)));
        try {
            List<LecturaAnomala> result = new ArrayList<>();
            for (Document row : database.get().getCollection("LecturasIoT").aggregate(pipeline)) {
                Date fecha = row.getDate("fecha_y_hora");
                result.add(new LecturaAnomala(row.getString("id_lectura"),
                        fecha == null ? null : Fechas.local(fecha),
                        row.getString("id_sensor"), row.getString("id_contenedor"), row.getString("id_envio"),
                        numero(row, "temperatura"), numero(row, "media"), numero(row, "desvio"),
                        numero(row, "z"), ((Number) row.get("lecturas")).longValue()));
            }
            return result;
        } catch (MongoException ex) {
            throw new RepositoryException("No se pudieron calcular las anomalías de temperatura", ex);
        }
    }

    @Override
    public Set<String> lecturasConAlerta(Collection<String> idsLectura) {
        Set<String> result = new HashSet<>();
        if (idsLectura.isEmpty()) {
            return result;
        }
        try {
            for (String id : database.get().getCollection("Alertas")
                    .distinct("id_lectura", Filters.in("id_lectura", idsLectura), String.class)) {
                result.add(id);
            }
            return result;
        } catch (MongoException ex) {
            throw new RepositoryException("No se pudieron consultar las alertas", ex);
        }
    }

    @Override
    public List<IncidenteFechado> incidentesConFecha(Collection<String> idsEnvio) {
        List<IncidenteFechado> result = new ArrayList<>();
        if (idsEnvio.isEmpty()) {
            return result;
        }
        try {
            for (Document row : database.get().getCollection("Incidentes")
                    .find(Filters.in("id_envio", idsEnvio))
                    .projection(new Document("id_incidente", 1).append("id_envio", 1)
                            .append("fecha_inicio", 1).append("severidad", 1))) {
                Date fecha = row.getDate("fecha_inicio");
                result.add(new IncidenteFechado(row.getString("id_incidente"), row.getString("id_envio"),
                        fecha == null ? null : Fechas.local(fecha),
                        row.getString("severidad")));
            }
            return result;
        } catch (MongoException ex) {
            throw new RepositoryException("No se pudieron consultar las fechas de los incidentes", ex);
        }
    }

    @Override
    public List<EventoMonitoreo> eventosDeEnvios(Collection<String> idsEnvio) {
        List<EventoMonitoreo> result = new ArrayList<>();
        if (idsEnvio.isEmpty()) {
            return result;
        }
        try {
            for (Document row : database.get().getCollection("Alertas").find(Filters.in("id_envio", idsEnvio))) {
                Object valor = row.get("valor_observado");
                result.add(new EventoMonitoreo(EventoMonitoreo.Clase.ALERTA, row.getString("id_alerta"),
                        row.getString("id_envio"), utc(row.getDate("fecha")),
                        row.getString("variable") + " " + row.get("operador") + " " + row.get("umbral"),
                        row.getString("severidad"), row.getString("estado"),
                        valor == null ? null : "valor " + valor + " " + row.get("unidad")));
            }
            for (Document row : database.get().getCollection("Incidentes").find(Filters.in("id_envio", idsEnvio))) {
                result.add(new EventoMonitoreo(EventoMonitoreo.Clase.INCIDENTE, row.getString("id_incidente"),
                        row.getString("id_envio"), utc(row.getDate("fecha_inicio")), row.getString("tipo"),
                        row.getString("severidad"), row.getString("estado"), row.getString("descripcion")));
            }
            return result;
        } catch (MongoException ex) {
            throw new RepositoryException("No se pudieron consultar las alertas e incidentes de los envíos", ex);
        }
    }

    private static LocalDateTime utc(Date fecha) {
        return fecha == null ? null : Fechas.local(fecha);
    }

    @Override
    public Optional<UbicacionGps> ultimaUbicacion(String idEnvio) {
        try {
            Document row = database.get().getCollection("LecturasIoT")
                    .find(Filters.and(Filters.eq("id_envio", idEnvio), Filters.eq("tipo_sensor", "GPS"),
                            Filters.exists("posicion_gps")))
                    .sort(new Document("fecha_y_hora", -1))
                    .projection(new Document("fecha_y_hora", 1).append("posicion_gps", 1)
                            .append("id_contenedor", 1).append("id_sensor", 1))
                    .first();
            if (row == null) {
                return Optional.empty();
            }
            Document gps = row.get("posicion_gps", Document.class);
            List<Number> coordenadas = gps == null ? null : gps.getList("coordinates", Number.class);
            if (coordenadas == null || coordenadas.size() < 2) {
                return Optional.empty();
            }
            Date fecha = row.getDate("fecha_y_hora");
            return Optional.of(new UbicacionGps(
                    fecha == null ? null : Fechas.local(fecha),
                    coordenadas.get(0).doubleValue(), coordenadas.get(1).doubleValue(),
                    row.getString("id_contenedor"), row.getString("id_sensor")));
        } catch (MongoException ex) {
            throw new RepositoryException("No se pudo consultar la última posición GPS del envío", ex);
        }
    }

    private List<Document> agruparIncidentes(Bson filtro, Object agrupacion) {
        List<Bson> pipeline = List.of(
                new Document("$match", filtro),
                new Document("$group", new Document("_id", agrupacion)
                        .append("total", new Document("$sum", 1))
                        .append("sinResolver", contarSi("$estado", SIN_RESOLVER))
                        .append("graves", contarSi("$severidad", GRAVES))));
        try {
            return database.get().getCollection("Incidentes").aggregate(pipeline).into(new ArrayList<>());
        } catch (MongoException ex) {
            throw new RepositoryException("No se pudieron agrupar los incidentes", ex);
        }
    }

    private static Document contarSi(String campo, List<String> valores) {
        return new Document("$sum", new Document("$cond",
                List.of(new Document("$in", List.of(campo, valores)), 1, 0)));
    }

    private static Document ventana(String operador, String campo) {
        return new Document(operador, campo).append("window", TODA_LA_PARTICION);
    }

    private static ConteoIncidentes conteo(Document row) {
        return new ConteoIncidentes(entero(row, "total"), entero(row, "sinResolver"), entero(row, "graves"));
    }

    private static long entero(Document row, String campo) {
        Object value = row.get(campo);
        return value instanceof Number number ? number.longValue() : 0;
    }

    private static double numero(Document row, String campo) {
        Object value = row.get(campo);
        return value instanceof Number number ? number.doubleValue() : Double.NaN;
    }

    private static Date inicioDelDia(LocalDateTime momento) {
        return Fechas.instante(momento);
    }
}
