package com.uade.tpo.integration;

import com.uade.tpo.config.DatabaseConnectionManager;
import com.uade.tpo.model.dto.EnvioAggregate;
import com.uade.tpo.model.dto.ContenedorAggregate;
import com.uade.tpo.model.relacional.*;
import com.uade.tpo.service.AbmEnviosService;
import com.uade.tpo.service.AbmMaestrosService;
import com.uade.tpo.service.AbmContenedoresService;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.neo4j.driver.Session;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@EnabledIfSystemProperty(named = "runIntegrationTests", matches = "true")
class AbmEnviosIntegrationTest {
    private static final String ID = "IT-ENV-" + System.currentTimeMillis();
    private static AbmEnviosService service;
    private static AbmContenedoresService containers;
    private static Integer clientId;

    @BeforeAll
    static void setUp() {
        service = AbmEnviosService.fromDatabase();
        containers = AbmContenedoresService.fromDatabase();
        AbmMaestrosService masters = AbmMaestrosService.fromDatabase();
        clientId = masters.altaCliente(new Cliente(null, "Cliente envío integración", "20-" + ID.substring(ID.length() - 10),
                ID + "@mail.com", "111", "Direccion", "Argentina", "ACTIVO")).getIdCliente();
    }

    @AfterAll
    static void tearDown() {
        try (Connection c = DatabaseConnectionManager.getInstance().getPostgresConnection()) {
            try (PreparedStatement s = c.prepareStatement("DELETE FROM tramo WHERE id_envio=?")) {
                s.setString(1, ID);
                s.executeUpdate();
            }
            String containerId = ID + "-CONT";
            try (PreparedStatement s = c.prepareStatement("DELETE FROM contenedor_sensor WHERE id_contenedor=?")) {
                s.setString(1, containerId);
                s.executeUpdate();
            }
            try (PreparedStatement s = c.prepareStatement("DELETE FROM envio_contenedor WHERE id_envio=?")) {
                s.setString(1, ID);
                s.executeUpdate();
            }
            for (String sql : java.util.List.of(
                    "DELETE FROM movimiento_cuenta WHERE id_envio=?",
                    "DELETE FROM factura_detalle WHERE id_envio=?",
                    "DELETE FROM factura WHERE id_envio=?")) {
                try (PreparedStatement s = c.prepareStatement(sql)) {
                    s.setString(1, ID);
                    s.executeUpdate();
                }
            }
            try (PreparedStatement s = c.prepareStatement("DELETE FROM envio WHERE id_envio=?")) {
                s.setString(1, ID);
                s.executeUpdate();
            }
            // El cliente de la prueba y su cuenta corriente no deben sumar en la cuenta propia.
            for (String sql : java.util.List.of(
                    "DELETE FROM cuenta_corriente WHERE COALESCE(id_tercero, id_cliente)=?",
                    "DELETE FROM tercero_rol WHERE id_tercero=?",
                    "DELETE FROM tercero WHERE id_tercero=?")) {
                try (PreparedStatement s = c.prepareStatement(sql)) {
                    s.setInt(1, clientId);
                    s.executeUpdate();
                }
            }
            try (PreparedStatement s = c.prepareStatement("DELETE FROM sensor WHERE id_sensor=?")) {
                s.setString(1, ID + "-SENS");
                s.executeUpdate();
            }
            try (PreparedStatement s = c.prepareStatement("DELETE FROM contenedor WHERE id_contenedor=?")) {
                s.setString(1, containerId);
                s.executeUpdate();
            }
        } catch (Exception e) {
            throw new IllegalStateException("No se pudo limpiar la prueba de envíos", e);
        } finally {
            try (Session session = DatabaseConnectionManager.getInstance().getNeo4jDriver().session()) {
                session.run("MATCH (t:Tramo {id_envio:$id}) DETACH DELETE t",
                        Map.of("id", ID)).consume();
                session.run("MATCH (e:Envio {id_envio:$id}) DETACH DELETE e",
                        Map.of("id", ID)).consume();
                session.run("MATCH (c:Contenedor {id_contenedor:$id}) DETACH DELETE c",
                        Map.of("id", ID + "-CONT")).consume();
                session.run("MATCH (s:Sensor {id_sensor:$id}) DETACH DELETE s",
                        Map.of("id", ID + "-SENS")).consume();
                session.run("MATCH (c:Cliente {id_cliente:$id}) DETACH DELETE c",
                        Map.of("id", clientId)).consume();
            }
            DatabaseConnectionManager.getInstance().close();
        }
    }

    @Test
    void persisteAgregadoCompletoActualizaRelacionesYCancela() {
        LocalDateTime now = LocalDateTime.now();
        String containerId = ID + "-CONT";
        String sensorId = ID + "-SENS";
        String segmentId = ID + "-TRAMO";
        containers.alta(new ContenedorAggregate(
                new Contenedor(containerId, "INT" + ID.substring(ID.length() - 10), "DRY", "20T", "ACTIVO"),
                java.util.List.of(new Sensor(sensorId, ID + "-SER", "GPS", "Acme", "G1",
                        now, null, "ACTIVO", 90.0)),
                java.util.List.of(new ContenedorSensor(containerId, sensorId, now, null, null))));
        EnvioAggregate aggregate = new EnvioAggregate(
                new Envio(ID, clientId, ID + "-TRACK", LocalDate.now(), null, null,
                        now.plusDays(2), null, "Buenos Aires", "Argentina", "Madrid", "España",
                        "EN_TRANSITO", "ALTA", BigDecimal.TEN, BigDecimal.ONE, BigDecimal.valueOf(100), now),
                java.util.List.of(new Contenedor(containerId, "INT" + ID.substring(ID.length() - 10), "DRY", "20T", "ASIGNADO")),
                java.util.List.of(),
                java.util.List.of(new EnvioContenedor(ID, containerId, now, null)),
                java.util.List.of(),
                java.util.List.of(new Tramo(segmentId, ID, 1, "CAMION", "Rosario", "Argentina", "Puerto de Rosario", "Argentina",
                        now, null, now.plusHours(5), null, "PENDIENTE", null, null, null, null)));

        service.alta(aggregate);
        assertEquals(1, postgresCount("SELECT count(*) FROM envio_contenedor WHERE id_envio=?", ID));
        assertEquals(1, neo4jCount("MATCH (:Envio {id_envio:$id})-[:USA]->(:Contenedor) RETURN count(*)", ID));
        assertEquals(1, postgresCount("SELECT count(*) FROM contenedor_sensor WHERE id_contenedor=?", containerId));

        service.baja(ID);
        assertEquals("CANCELADO", postgresString("SELECT estado FROM envio WHERE id_envio=?", ID));
        assertEquals(0, neo4jCount("MATCH (e:Envio {id_envio:$id}) WHERE e.estado <> 'CANCELADO' RETURN count(e)", ID));
        assertEquals(0, postgresCount(
                "SELECT count(*) FROM envio_contenedor WHERE id_envio=? AND fecha_desasignacion IS NULL", ID));
        assertEquals(1, service.buscar(ID).contenedores().size());
    }

    private static long postgresCount(String sql, String value) {
        try (Connection c = DatabaseConnectionManager.getInstance().getPostgresConnection();
             PreparedStatement s = c.prepareStatement(sql)) {
            s.setString(1, value);
            try (var r = s.executeQuery()) { assertTrue(r.next()); return r.getLong(1); }
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private static String postgresString(String sql, String value) {
        try (Connection c = DatabaseConnectionManager.getInstance().getPostgresConnection();
             PreparedStatement s = c.prepareStatement(sql)) {
            s.setString(1, value);
            try (var r = s.executeQuery()) { assertTrue(r.next()); return r.getString(1); }
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private static long neo4jCount(String cypher, String value) {
        try (Session session = DatabaseConnectionManager.getInstance().getNeo4jDriver().session()) {
            return session.run(cypher, Map.of("id", value)).single().get(0).asLong();
        }
    }
}
