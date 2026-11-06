package com.uade.tpo.integration;

import com.uade.tpo.config.DatabaseConnectionManager;
import com.uade.tpo.model.dto.sesion.SesionDetalle;
import com.uade.tpo.model.relacional.EstadoSesion;
import com.uade.tpo.repository.jdbc.JdbcSesionRepository;
import com.uade.tpo.repository.jdbc.JdbcUsuarioRepository;
import com.uade.tpo.service.SesionService;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Valida el ABM de sesiones contra scripts/seed-usuarios-sesiones.sql. Usa el
 * usuario 9203, que no tiene sesión activa en el seed, y borra lo que crea.
 */
@EnabledIfSystemProperty(named = "runIntegrationTests", matches = "true")
class SesionIntegrationTest {
    private static final String EMAIL = "empleado.test.2@logistica.local";
    private static final String CLAVE = "Demo-2026";
    private static SesionService service;

    @BeforeAll
    static void setUp() throws SQLException {
        assumeTrue(contar("SELECT COUNT(*) FROM sesion WHERE id_sesion BETWEEN 9001 AND 9005") == 5,
                "Ejecutar scripts/seed-usuarios-sesiones.ps1 antes de esta prueba");
        service = new SesionService(new JdbcSesionRepository(), new JdbcUsuarioRepository());
    }

    @AfterEach
    void borrarSesionesCreadas() throws SQLException {
        try (Connection c = DatabaseConnectionManager.getInstance().getPostgresConnection();
             PreparedStatement s = c.prepareStatement("DELETE FROM sesion WHERE id_usuario = 9203 AND id_sesion <> 9003")) {
            s.executeUpdate();
        }
    }

    @AfterAll
    static void tearDown() {
        DatabaseConnectionManager.getInstance().close();
    }

    @Test
    void seedTieneSesionesActivasDeDemostracion() {
        assertTrue(service.sesionesActivas().stream()
                .anyMatch(s -> s.idSesion() == 9001 && s.rol().equals("ADMINISTRADOR")));
        assertEquals(2, service.historialDeUsuario(9202).size());
    }

    @Test
    void iniciarYCerrarSesionDejaElRegistroEnElHistorial() {
        SesionDetalle sesion = service.iniciarSesion(EMAIL, CLAVE);
        assertEquals(9203, sesion.idUsuario());
        assertEquals(EstadoSesion.ACTIVA, sesion.estado());
        assertThrows(IllegalStateException.class, () -> service.iniciarSesion(EMAIL, CLAVE));

        SesionDetalle cerrada = service.cerrarSesion(sesion.idSesion());
        assertEquals(EstadoSesion.CERRADA, cerrada.estado());
        assertFalse(cerrada.fechaFin().isBefore(cerrada.fechaInicio()));
        assertEquals(sesion.idSesion(), service.historialDeUsuario(9203).get(0).idSesion());
    }

    @Test
    void credencialesInvalidasOUsuarioInactivoNoAbrenSesion() {
        assertThrows(IllegalArgumentException.class, () -> service.iniciarSesion(EMAIL, "incorrecta"));
        assertThrows(IllegalStateException.class,
                () -> service.iniciarSesion("empleado.test.3@logistica.local", CLAVE));
        assertTrue(service.sesionesActivas().stream()
                .noneMatch(s -> s.idUsuario() == 9203 || s.idUsuario() == 9204));
    }

    @Test
    void laBaseRechazaUnaSegundaSesionActivaDelMismoUsuario() {
        JdbcSesionRepository repository = new JdbcSesionRepository();
        repository.abrir(9203);
        assertThrows(IllegalStateException.class, () -> repository.abrir(9203));
    }

    private static long contar(String sql) throws SQLException {
        try (Connection c = DatabaseConnectionManager.getInstance().getPostgresConnection();
             PreparedStatement s = c.prepareStatement(sql);
             ResultSet r = s.executeQuery()) {
            r.next();
            return r.getLong(1);
        }
    }
}
