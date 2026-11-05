package com.uade.tpo.integration;

import com.mongodb.client.model.Filters;
import com.uade.tpo.config.DatabaseConnectionManager;
import com.uade.tpo.model.dto.analitica.ParametrosReporte;
import com.uade.tpo.model.dto.analitica.PeriodoConsulta;
import com.uade.tpo.model.dto.analitica.ReporteGenerado;
import com.uade.tpo.model.dto.analitica.TipoReporteFacturable;
import com.uade.tpo.service.SolicitudReporteService;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Solicita un reporte facturable real y verifica los tres pasos: solicitud y
 * factura en PostgreSQL, documento en MongoDB y débito en la cuenta corriente.
 * Revierte todo lo creado al finalizar.
 */
@EnabledIfSystemProperty(named = "runIntegrationTests", matches = "true")
class SolicitudReporteIntegrationTest {
    private static final int CLIENTE = 9002;
    private static final List<String> solicitudesCreadas = new ArrayList<>();
    private static SolicitudReporteService service;

    @BeforeAll
    static void setUp() throws Exception {
        assumeTrue(valorLong("SELECT count(*) FROM envio WHERE id_envio LIKE 'TEST-HIST-%'") >= 24,
                "Ejecutar scripts/seed-analitica.ps1 antes de esta prueba");
        service = new SolicitudReporteService();
    }

    @AfterAll
    static void tearDown() throws Exception {
        try (Connection c = DatabaseConnectionManager.getInstance().getPostgresConnection()) {
            c.setAutoCommit(false);
            for (String id : solicitudesCreadas) {
                Integer factura = null;
                LocalDate emision = null;
                try (PreparedStatement s = c.prepareStatement(
                        "SELECT id_factura, fecha_emision_factura FROM solicitud_reporte WHERE id_solicitud = ?")) {
                    s.setString(1, id);
                    try (ResultSet r = s.executeQuery()) {
                        if (r.next()) {
                            factura = (Integer) r.getObject(1);
                            emision = r.getObject(2, LocalDate.class);
                        }
                    }
                }
                if (factura != null) {
                    ejecutar(c, """
                            UPDATE cuenta_corriente cc SET saldo = cc.saldo - m.importe
                            FROM movimiento_cuenta m WHERE m.id_factura = ? AND m.id_cuenta = cc.id_cuenta
                            """, factura);
                    ejecutar(c, "DELETE FROM movimiento_cuenta WHERE id_factura = ?", factura);
                    ejecutar(c, "DELETE FROM factura_detalle WHERE id_factura = ?", factura);
                    ejecutar(c, "UPDATE solicitud_reporte SET id_factura = NULL, fecha_emision_factura = NULL "
                            + "WHERE id_factura = ?", factura);
                    try (PreparedStatement s = c.prepareStatement(
                            "DELETE FROM factura WHERE id_factura = ? AND fecha_emision = ?")) {
                        s.setInt(1, factura);
                        s.setObject(2, emision);
                        s.executeUpdate();
                    }
                }
                try (PreparedStatement s = c.prepareStatement("DELETE FROM solicitud_reporte WHERE id_solicitud = ?")) {
                    s.setString(1, id);
                    s.executeUpdate();
                }
                DatabaseConnectionManager.getInstance().getMongoDatabase().getCollection("Reportes")
                        .deleteMany(Filters.eq("id_solicitud", id));
            }
            c.commit();
        } finally {
            DatabaseConnectionManager.getInstance().close();
        }
    }

    @Test
    void solicitudOperativaGeneraReporteFacturaYDebitoEnLaCuentaDelCliente() throws Exception {
        BigDecimal saldoAntes = saldoCliente();

        SolicitudReporteService.Resultado r = service.solicitar(null, TipoReporteFacturable.OPERATIVO_ENVIOS,
                new ParametrosReporte(CLIENTE, new PeriodoConsulta(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 10, 31)),
                        "Portugal"));
        solicitudesCreadas.add(r.idSolicitud());

        assertEquals("GENERADO", valorTexto("SELECT estado FROM solicitud_reporte WHERE id_solicitud = ?", r.idSolicitud()));
        assertEquals(r.reporte().idReporte(),
                valorTexto("SELECT id_reporte FROM solicitud_reporte WHERE id_solicitud = ?", r.idSolicitud()));
        assertEquals(0, new BigDecimal("150.00").compareTo(new BigDecimal(valorTexto(
                "SELECT importe_total::text FROM factura WHERE id_factura = " + r.factura().idFactura()
                        + " AND id_envio IS NULL AND fecha_emision = ?", r.factura().fechaEmision()))));
        assertEquals(0, saldoAntes.add(new BigDecimal("150.00")).compareTo(saldoCliente()));

        ReporteGenerado guardado = service.verReporte(r.idSolicitud()).orElseThrow();
        assertEquals(List.of("Portugal", "4", "3", "3", "4", "5", "1", "100.0%"), guardado.contenido().filas().get(0),
                "4 envíos a Portugal en el período: 3 entregados con atraso y 1 en tránsito, todos con incidentes");
        assertTrue(service.listar(CLIENTE).stream()
                .anyMatch(s -> s.solicitud().idSolicitud().equals(r.idSolicitud())
                        && r.factura().idFactura() == s.solicitud().idFactura()));
    }

    @Test
    void reporteSinDatosNoDejaSolicitudNiFactura() throws Exception {
        long antes = valorLong("SELECT count(*) FROM solicitud_reporte");
        assertThrows(IllegalArgumentException.class, () -> service.solicitar(null,
                TipoReporteFacturable.OPERATIVO_ENVIOS, new ParametrosReporte(CLIENTE, null, "Japon")));
        assertEquals(antes, valorLong("SELECT count(*) FROM solicitud_reporte"));
    }

    private static BigDecimal saldoCliente() throws Exception {
        return new BigDecimal(valorTexto("SELECT saldo::text FROM cuenta_corriente "
                + "WHERE COALESCE(id_tercero, id_cliente) = ? AND tipo_cuenta = 'CLIENTE'", CLIENTE));
    }

    private static void ejecutar(Connection c, String sql, Object parametro) throws Exception {
        try (PreparedStatement s = c.prepareStatement(sql)) {
            s.setObject(1, parametro);
            s.executeUpdate();
        }
    }

    private static String valorTexto(String sql, Object parametro) throws Exception {
        try (Connection c = DatabaseConnectionManager.getInstance().getPostgresConnection();
             PreparedStatement s = c.prepareStatement(sql)) {
            s.setObject(1, parametro);
            try (ResultSet r = s.executeQuery()) {
                assertTrue(r.next(), "sin resultados: " + sql);
                return r.getString(1);
            }
        }
    }

    private static long valorLong(String sql) throws Exception {
        try (Connection c = DatabaseConnectionManager.getInstance().getPostgresConnection();
             PreparedStatement s = c.prepareStatement(sql);
             ResultSet r = s.executeQuery()) {
            r.next();
            return r.getLong(1);
        }
    }
}
