package com.uade.tpo.integration;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.uade.tpo.config.DatabaseConnectionManager;
import com.uade.tpo.service.MonitoreoService;
import org.bson.Document;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

import java.util.Date;

import static org.junit.jupiter.api.Assertions.*;

/** Resolución de alertas en MongoDB. Crea una alerta propia y la borra al terminar. */
@EnabledIfSystemProperty(named = "runIntegrationTests", matches = "true")
class MonitoreoAlertasIntegrationTest {
    private static final String ID = "TEST-IT-ALERTA-RESOLVER";
    private static MongoCollection<Document> alertas;
    private static MonitoreoService service;

    @BeforeAll
    static void setUp() {
        alertas = DatabaseConnectionManager.getInstance().getMongoDatabase().getCollection("Alertas");
        alertas.deleteMany(Filters.eq("id_alerta", ID));
        alertas.insertOne(new Document("id_alerta", ID).append("tipo", "LECTURA_FUERA_DE_RANGO")
                .append("severidad", "MEDIA").append("estado", "ACTIVA").append("fecha", new Date()));
        // La resolución de alertas no usa reglas ni contenedores.
        service = new MonitoreoService(DatabaseConnectionManager.getInstance().getMongoDatabase(), null, null);
    }

    @AfterAll
    static void tearDown() {
        alertas.deleteMany(Filters.eq("id_alerta", ID));
        DatabaseConnectionManager.getInstance().close();
    }

    @Test
    void resolverPasaLaAlertaAResueltaYLaSacaDeLasActivas() {
        assertTrue(service.alertasActivas().stream().anyMatch(a -> ID.equals(a.getString("id_alerta"))));

        service.resolverAlerta(ID);

        Document guardada = alertas.find(Filters.eq("id_alerta", ID)).first();
        assertEquals("RESUELTA", guardada.getString("estado"));
        assertNotNull(guardada.getDate("fecha_resolucion"));
        assertTrue(service.alertasActivas().stream().noneMatch(a -> ID.equals(a.getString("id_alerta"))));

        IllegalArgumentException repetida = assertThrows(IllegalArgumentException.class,
                () -> service.resolverAlerta(ID));
        assertTrue(repetida.getMessage().contains("no está activa"));
        assertThrows(IllegalArgumentException.class, () -> service.resolverAlerta("NO-EXISTE"));
    }
}
