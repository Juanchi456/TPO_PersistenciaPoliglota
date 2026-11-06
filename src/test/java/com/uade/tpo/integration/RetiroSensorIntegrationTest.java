package com.uade.tpo.integration;

import com.uade.tpo.config.DatabaseConnectionManager;
import com.uade.tpo.model.dto.ContenedorAggregate;
import com.uade.tpo.model.relacional.Contenedor;
import com.uade.tpo.model.relacional.ContenedorSensor;
import com.uade.tpo.model.relacional.Sensor;
import com.uade.tpo.service.AbmContenedoresService;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.neo4j.driver.Session;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Retiro de sensores: el sensor queda INACTIVO y sin vínculo vigente (el simulador
 * solo lee sensores vinculados), el historial se conserva y no se puede retirar el
 * único GPS. Crea un contenedor propio y lo borra al terminar.
 */
@EnabledIfSystemProperty(named = "runIntegrationTests", matches = "true")
class RetiroSensorIntegrationTest {
    private static final String CONT = "TEST-IT-CONT-RETIRO";
    private static final String GPS = CONT + "-GPS";
    private static final String TEMP = CONT + "-TEMP";
    private static AbmContenedoresService service;

    @BeforeAll
    static void setUp() {
        service = AbmContenedoresService.fromDatabase();
        borrar();
        LocalDateTime ahora = LocalDateTime.now().withNano(0);
        service.alta(new ContenedorAggregate(
                new Contenedor(CONT, "TSTU9999999", "REFRIGERADO", "20T", "ACTIVO"),
                List.of(new Sensor(GPS, GPS + "-SER", "GPS", "Acme", "G1", ahora, null, "ACTIVO", 90.0),
                        new Sensor(TEMP, TEMP + "-SER", "TEMPERATURA", "Acme", "T1", ahora, null, "ACTIVO", 90.0)),
                List.of(new ContenedorSensor(CONT, GPS, ahora, null, null),
                        new ContenedorSensor(CONT, TEMP, ahora, null, null))));
    }

    @AfterAll
    static void tearDown() {
        borrar();
        DatabaseConnectionManager.getInstance().close();
    }

    @Test
    void retirarDejaElSensorInactivoSinVinculoYConservaElHistorial() throws Exception {
        service.retirarSensor(CONT, TEMP, "Reemplazo por falla");

        List<Sensor> vinculados = service.buscar(CONT).sensores();
        assertEquals(List.of(GPS), vinculados.stream().map(Sensor::idSensor).toList(),
                "El simulador solo genera lecturas de los sensores vinculados");
        assertEquals("INACTIVO", texto("SELECT estado_actual FROM sensor WHERE id_sensor=?", TEMP));
        assertEquals("Reemplazo por falla", texto("""
                SELECT motivo_desvinculacion FROM contenedor_sensor
                WHERE id_sensor=? AND fecha_hasta IS NOT NULL""", TEMP));

        IllegalArgumentException soloGps = assertThrows(IllegalArgumentException.class,
                () -> service.retirarSensor(CONT, GPS, "Prueba"));
        assertTrue(soloGps.getMessage().contains("único sensor GPS"));
        assertThrows(IllegalArgumentException.class, () -> service.retirarSensor(CONT, TEMP, "Otra vez"));
    }

    @Test
    void registraLaUltimaLecturaYNoRetrocedeConUnaMasVieja() throws Exception {
        LocalDateTime lectura = LocalDateTime.of(2026, 11, 6, 10, 30);
        service.registrarUltimaLectura(GPS, lectura, 75.5);
        service.registrarUltimaLectura(GPS, lectura.minusHours(1), 99.0);

        Sensor gps = service.buscar(CONT).sensores().stream()
                .filter(s -> s.idSensor().equals(GPS)).findFirst().orElseThrow();
        assertEquals(lectura, gps.fechaUltimaLectura());
        assertEquals(75.5, gps.bateriaActual());
    }

    private static String texto(String sql, String id) throws Exception {
        try (Connection c = DatabaseConnectionManager.getInstance().getPostgresConnection();
             PreparedStatement s = c.prepareStatement(sql)) {
            s.setString(1, id);
            try (ResultSet r = s.executeQuery()) {
                return r.next() ? r.getString(1) : null;
            }
        }
    }

    private static void borrar() {
        try (Connection c = DatabaseConnectionManager.getInstance().getPostgresConnection()) {
            for (String sql : List.of(
                    "DELETE FROM contenedor_sensor WHERE id_contenedor=?",
                    "DELETE FROM sensor WHERE id_sensor IN (? || '-GPS', ? || '-TEMP')",
                    "DELETE FROM contenedor WHERE id_contenedor=?")) {
                try (PreparedStatement s = c.prepareStatement(sql)) {
                    int parametros = sql.chars().filter(ch -> ch == '?').map(ch -> 1).sum();
                    for (int i = 1; i <= parametros; i++) s.setString(i, CONT);
                    s.executeUpdate();
                }
            }
        } catch (Exception e) {
            throw new IllegalStateException("No se pudo limpiar la prueba de retiro de sensores", e);
        }
        try (Session session = DatabaseConnectionManager.getInstance().getNeo4jDriver().session()) {
            session.run("MATCH (c:Contenedor {id_contenedor:$id}) DETACH DELETE c", Map.of("id", CONT)).consume();
            session.run("MATCH (s:Sensor) WHERE s.id_sensor IN $ids DETACH DELETE s",
                    Map.of("ids", List.of(GPS, TEMP))).consume();
        }
    }
}
