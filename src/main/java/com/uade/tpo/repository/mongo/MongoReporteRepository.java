package com.uade.tpo.repository.mongo;

import com.mongodb.MongoException;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import com.uade.tpo.config.DatabaseConnectionManager;
import com.uade.tpo.model.dto.analitica.ContenidoReporte;
import com.uade.tpo.model.dto.analitica.ReporteGenerado;
import com.uade.tpo.model.dto.analitica.TipoReporteFacturable;
import com.uade.tpo.repository.ReporteDocumentalRepository;
import com.uade.tpo.repository.RepositoryException;
import org.bson.Document;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

/** Reportes generados en la colección Reportes (fechas en UTC). */
public class MongoReporteRepository implements ReporteDocumentalRepository {
    private static final String COLECCION = "Reportes";
    private final Supplier<MongoDatabase> database;

    public MongoReporteRepository() {
        this(() -> DatabaseConnectionManager.getInstance().getMongoDatabase());
    }

    public MongoReporteRepository(Supplier<MongoDatabase> database) {
        this.database = database;
    }

    @Override
    public void guardar(ReporteGenerado r) {
        ContenidoReporte c = r.contenido();
        Document documento = new Document("id_reporte", r.idReporte())
                .append("id_solicitud", r.idSolicitud())
                .append("id_cliente", r.idCliente())
                .append("tipo", r.tipo().name())
                .append("parametros", new Document(new LinkedHashMap<>(r.parametros())))
                .append("costo", r.costo().doubleValue())
                .append("formato", "TABLA")
                .append("estado", "GENERADO")
                .append("fecha_generacion", Date.from(r.fechaGeneracion().toInstant(ZoneOffset.UTC)))
                .append("contenido", new Document("titulo", c.titulo())
                        .append("columnas", c.columnas())
                        .append("filas", c.filas())
                        .append("resumen", new Document(new LinkedHashMap<>(c.resumen()))));
        try {
            database.get().getCollection(COLECCION).insertOne(documento);
        } catch (MongoException ex) {
            throw new RepositoryException("No se pudo guardar el reporte en MongoDB", ex);
        }
    }

    @Override
    public Optional<ReporteGenerado> buscar(String id) {
        try {
            Document d = database.get().getCollection(COLECCION)
                    .find(Filters.or(Filters.eq("id_reporte", id), Filters.eq("id_solicitud", id))).first();
            return Optional.ofNullable(d).map(MongoReporteRepository::mapear);
        } catch (MongoException ex) {
            throw new RepositoryException("No se pudo leer el reporte de MongoDB", ex);
        }
    }

    @SuppressWarnings("unchecked")
    private static ReporteGenerado mapear(Document d) {
        Document contenido = d.get("contenido", Document.class);
        List<List<String>> filas = new ArrayList<>();
        for (Object fila : contenido.getList("filas", Object.class)) {
            List<String> celdas = new ArrayList<>();
            ((List<Object>) fila).forEach(celda -> celdas.add(celda == null ? null : celda.toString()));
            filas.add(celdas);
        }
        return new ReporteGenerado(d.getString("id_reporte"), d.getString("id_solicitud"),
                d.getInteger("id_cliente", 0), TipoReporteFacturable.valueOf(d.getString("tipo")),
                texto(d.get("parametros", Document.class)), BigDecimal.valueOf(d.getDouble("costo")),
                LocalDateTime.ofInstant(d.getDate("fecha_generacion").toInstant(), ZoneOffset.UTC),
                new ContenidoReporte(contenido.getString("titulo"), contenido.getList("columnas", String.class),
                        filas, texto(contenido.get("resumen", Document.class))));
    }

    private static Map<String, String> texto(Document documento) {
        Map<String, String> mapa = new LinkedHashMap<>();
        if (documento != null) {
            documento.forEach((k, v) -> mapa.put(k, v == null ? null : v.toString()));
        }
        return mapa;
    }
}
