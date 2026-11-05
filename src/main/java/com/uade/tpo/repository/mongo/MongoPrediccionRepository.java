package com.uade.tpo.repository.mongo;

import com.mongodb.MongoException;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.ReplaceOptions;
import com.uade.tpo.config.DatabaseConnectionManager;
import com.uade.tpo.model.dto.analitica.BaseHistorica;
import com.uade.tpo.model.dto.analitica.NivelRiesgo;
import com.uade.tpo.model.dto.analitica.PrediccionAtraso;
import com.uade.tpo.repository.PrediccionRepository;
import com.uade.tpo.repository.RepositoryException;
import org.bson.Document;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.function.Supplier;

/** Predicciones en la colección PrediccionesRiesgo (fechas en UTC). */
public class MongoPrediccionRepository implements PrediccionRepository {
    private static final String COLECCION = "PrediccionesRiesgo";
    private final Supplier<MongoDatabase> database;

    public MongoPrediccionRepository() {
        this(() -> DatabaseConnectionManager.getInstance().getMongoDatabase());
    }

    public MongoPrediccionRepository(Supplier<MongoDatabase> database) {
        this.database = database;
    }

    @Override
    public void guardar(List<PrediccionAtraso> predicciones) {
        try {
            MongoCollection<Document> collection = database.get().getCollection(COLECCION);
            for (PrediccionAtraso p : predicciones) {
                collection.replaceOne(Filters.eq("id_envio", p.idEnvio()), documento(p),
                        new ReplaceOptions().upsert(true));
            }
        } catch (MongoException ex) {
            throw new RepositoryException("No se pudieron guardar las predicciones", ex);
        }
    }

    @Override
    public List<PrediccionAtraso> listar() {
        try {
            List<PrediccionAtraso> result = new ArrayList<>();
            for (Document d : database.get().getCollection(COLECCION)
                    .find(Filters.eq("modelo", PrediccionAtraso.MODELO))) {
                result.add(new PrediccionAtraso(d.getString("id_envio"), d.getInteger("id_cliente", 0),
                        d.getString("destino_pais"), BaseHistorica.valueOf(d.getString("base_historica")),
                        numero(d, "casos_historicos"), numero(d, "atrasos_historicos"),
                        decimal(d, "riesgo_historico"), numero(d, "incidentes_sin_resolver"),
                        decimal(d, "riesgo_operativo"), decimal(d, "probabilidad_demora"),
                        NivelRiesgo.valueOf(d.getString("nivel")),
                        LocalDateTime.ofInstant(d.getDate("fecha_calculo").toInstant(), ZoneOffset.UTC)));
            }
            return result;
        } catch (MongoException ex) {
            throw new RepositoryException("No se pudieron leer las predicciones", ex);
        }
    }

    private static Document documento(PrediccionAtraso p) {
        return new Document("id_envio", p.idEnvio())
                .append("id_cliente", p.idCliente())
                .append("destino_pais", p.destinoPais())
                .append("modelo", PrediccionAtraso.MODELO)
                .append("base_historica", p.base().name())
                .append("casos_historicos", p.casosHistoricos())
                .append("atrasos_historicos", p.atrasosHistoricos())
                .append("riesgo_historico", p.riesgoHistorico().doubleValue())
                .append("incidentes_sin_resolver", p.incidentesSinResolver())
                .append("riesgo_operativo", p.riesgoOperativo().doubleValue())
                .append("probabilidad_demora", p.probabilidad().doubleValue())
                .append("nivel", p.nivel().name())
                .append("fecha_calculo", Date.from(p.fechaCalculo().toInstant(ZoneOffset.UTC)));
    }

    private static long numero(Document d, String campo) {
        Object value = d.get(campo);
        return value instanceof Number n ? n.longValue() : 0;
    }

    private static BigDecimal decimal(Document d, String campo) {
        Object value = d.get(campo);
        return value instanceof Number n ? BigDecimal.valueOf(n.doubleValue()).setScale(2, java.math.RoundingMode.HALF_UP)
                : BigDecimal.ZERO.setScale(2);
    }
}
