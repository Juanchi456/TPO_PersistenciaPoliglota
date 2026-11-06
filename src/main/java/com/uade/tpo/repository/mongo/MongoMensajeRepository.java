package com.uade.tpo.repository.mongo;

import com.mongodb.MongoException;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import com.uade.tpo.config.DatabaseConnectionManager;
import com.uade.tpo.model.dto.mensajeria.Direccion;
import com.uade.tpo.model.dto.mensajeria.MensajeChat;
import com.uade.tpo.model.dto.mensajeria.ResumenConversacion;
import com.uade.tpo.model.dto.mensajeria.TipoParte;
import com.uade.tpo.repository.MensajeRepository;
import com.uade.tpo.repository.RepositoryException;
import org.bson.Document;
import org.bson.conversions.Bson;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.function.Supplier;

/** Mensajes de la colección Mensajes (fechas en UTC). */
public class MongoMensajeRepository implements MensajeRepository {
    private static final String COLECCION = "Mensajes";
    private final Supplier<MongoDatabase> database;

    public MongoMensajeRepository() {
        this(() -> DatabaseConnectionManager.getInstance().getMongoDatabase());
    }

    public MongoMensajeRepository(Supplier<MongoDatabase> database) {
        this.database = database;
    }

    @Override
    public void guardar(MensajeChat m) {
        try {
            database.get().getCollection(COLECCION).insertOne(documento(m));
        } catch (MongoException ex) {
            throw new RepositoryException("No se pudo guardar el mensaje en MongoDB", ex);
        }
    }

    @Override
    public void guardarDifusion(String idDifusion, List<MensajeChat> mensajes) {
        if (mensajes.isEmpty()) {
            return;
        }
        List<Document> documentos = mensajes.stream()
                .map(m -> documento(m).append("id_difusion", idDifusion)).toList();
        try {
            database.get().getCollection(COLECCION).insertMany(documentos);
        } catch (MongoException ex) {
            throw new RepositoryException("No se pudo guardar el envío masivo en MongoDB", ex);
        }
    }

    private static Document documento(MensajeChat m) {
        return new Document("id_mensaje", m.idMensaje())
                .append("tipo_parte", m.tipoParte().name())
                .append("id_parte", m.idParte())
                .append("direccion", m.direccion().name())
                .append("texto", m.texto())
                .append("fecha", Date.from(m.fecha().toInstant(ZoneOffset.UTC)));
    }

    @Override
    public List<MensajeChat> conversacion(TipoParte tipo, int idParte) {
        try {
            List<MensajeChat> result = new ArrayList<>();
            for (Document d : database.get().getCollection(COLECCION)
                    .find(Filters.and(Filters.eq("tipo_parte", tipo.name()), Filters.eq("id_parte", idParte)))
                    .sort(new Document("fecha", 1).append("id_mensaje", 1))) {
                result.add(new MensajeChat(d.getString("id_mensaje"), tipo, idParte,
                        Direccion.valueOf(d.getString("direccion")), d.getString("texto"), fecha(d.getDate("fecha"))));
            }
            return result;
        } catch (MongoException ex) {
            throw new RepositoryException("No se pudo leer la conversación", ex);
        }
    }

    @Override
    public List<ResumenConversacion> resumenes() {
        List<Bson> pipeline = List.of(
                new Document("$sort", new Document("fecha", 1).append("id_mensaje", 1)),
                new Document("$group", new Document("_id",
                        new Document("tipo", "$tipo_parte").append("id", "$id_parte"))
                        .append("mensajes", new Document("$sum", 1))
                        .append("ultimaFecha", new Document("$last", "$fecha"))
                        .append("ultimaDireccion", new Document("$last", "$direccion"))
                        .append("ultimoTexto", new Document("$last", "$texto"))),
                new Document("$sort", new Document("ultimaFecha", -1)));
        try {
            List<ResumenConversacion> result = new ArrayList<>();
            for (Document d : database.get().getCollection(COLECCION).aggregate(pipeline)) {
                Document id = d.get("_id", Document.class);
                result.add(new ResumenConversacion(TipoParte.valueOf(id.getString("tipo")), id.getInteger("id"),
                        null, ((Number) d.get("mensajes")).longValue(), fecha(d.getDate("ultimaFecha")),
                        Direccion.valueOf(d.getString("ultimaDireccion")), d.getString("ultimoTexto")));
            }
            return result;
        } catch (MongoException ex) {
            throw new RepositoryException("No se pudieron listar las conversaciones", ex);
        }
    }

    private static LocalDateTime fecha(Date value) {
        return value == null ? null : LocalDateTime.ofInstant(value.toInstant(), ZoneOffset.UTC);
    }
}
