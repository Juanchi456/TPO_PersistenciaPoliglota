package com.uade.tpo.integration;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import com.uade.tpo.config.DatabaseConnectionManager;
import com.uade.tpo.service.MonitoreoService;
import org.bson.Document;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

import java.time.Instant;
import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Incidentes por falla de sensor en MongoDB: una lectura con el sensor en ERROR o
 * INACTIVO abre un incidente; las siguientes con la misma falla se asocian a él y
 * volver a procesar no duplica. Usa lecturas e incidentes propios y los borra.
 */
@EnabledIfSystemProperty(named = "runIntegrationTests", matches = "true")
class MonitoreoIncidentesIntegrationTest {
    private static final String SENSOR = "TEST-IT-SENS-FALLA";
    private static MongoCollection<Document> lecturas;
    private static MongoCollection<Document> incidentes;
    private static MonitoreoService service;

    @BeforeAll
    static void setUp() {
        MongoDatabase database = DatabaseConnectionManager.getInstance().getMongoDatabase();
        lecturas = database.getCollection("LecturasIoT");
        incidentes = database.getCollection("Incidentes");
        // El procesamiento de fallas de sensor no usa reglas ni contenedores.
        service = new MonitoreoService(database, null, null);
        borrar();
    }

    @AfterEach
    void limpiar() {
        borrar();
    }

    @AfterAll
    static void tearDown() {
        DatabaseConnectionManager.getInstance().close();
    }

    @Test
    void lecturaConSensorEnErrorAbreUnIncidenteYLasSiguientesSeAsocian() {
        lecturas.insertMany(List.of(lectura(1, "ERROR"), lectura(2, "ERROR"), lectura(3, "ACTIVO")));

        assertEquals(1, service.procesarEstadoSensores());
        assertEquals(0, service.procesarEstadoSensores(), "Volver a procesar no duplica");

        List<Document> creados = incidentesDelSensor();
        assertEquals(1, creados.size());
        Document incidente = creados.get(0);
        assertEquals("SENSOR_EN_ERROR", incidente.getString("tipo"));
        assertEquals("ABIERTO", incidente.getString("estado"));
        assertEquals(SENSOR + "-LECT-1", incidente.getString("id_lectura_origen"));
        assertNull(incidente.get("id_alerta_origen"));
        String id = incidente.getString("id_incidente");
        assertEquals(id, leer(1).getString("id_incidente"));
        assertEquals(id, leer(2).getString("id_incidente"));
        assertNull(leer(3).get("id_incidente"), "La lectura de un sensor activo no abre incidentes");
    }

    @Test
    void fallaQueReapareceTrasResolverAbreOtroIncidenteYCadaEstadoTieneSuTipo() {
        lecturas.insertOne(lectura(1, "INACTIVO"));
        assertEquals(1, service.procesarEstadoSensores());
        Document primero = incidentesDelSensor().get(0);
        assertEquals("SENSOR_INACTIVO", primero.getString("tipo"));

        service.cambiarEstadoIncidente(primero.getString("id_incidente"), "RESUELTO");
        lecturas.insertOne(lectura(2, "INACTIVO"));

        assertEquals(1, service.procesarEstadoSensores());
        assertEquals(2, incidentesDelSensor().size());
    }

    private static Document lectura(int n, String estado) {
        return new Document("id_lectura", SENSOR + "-LECT-" + n)
                .append("fecha_y_hora", Date.from(Instant.parse("2026-11-01T00:00:00Z").plusSeconds(60L * n)))
                .append("id_sensor", SENSOR)
                .append("id_contenedor", "TEST-IT-CONT-FALLA")
                .append("id_envio", null)
                .append("tipo_sensor", "TEMPERATURA")
                .append("temperatura", 4.0)
                .append("humedad", 50.0)
                .append("posicion_gps", new Document("type", "Point").append("coordinates", List.of(-58.38, -34.60)))
                .append("sensor", new Document("id_sensor", SENSOR).append("tipo", "TEMPERATURA").append("estado", estado));
    }

    private static Document leer(int n) {
        return lecturas.find(Filters.eq("id_lectura", SENSOR + "-LECT-" + n)).first();
    }

    private static List<Document> incidentesDelSensor() {
        return incidentes.find(Filters.eq("id_sensor", SENSOR)).into(new java.util.ArrayList<>());
    }

    private static void borrar() {
        lecturas.deleteMany(Filters.eq("id_sensor", SENSOR));
        incidentes.deleteMany(Filters.eq("id_sensor", SENSOR));
    }
}
