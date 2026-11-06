package com.uade.tpo.integration;

import com.uade.tpo.config.DatabaseConnectionManager;
import com.uade.tpo.model.dto.analitica.BaseHistorica;
import com.uade.tpo.model.dto.analitica.HistorialAtraso;
import com.uade.tpo.model.dto.analitica.NivelRiesgo;
import com.uade.tpo.model.dto.analitica.PrediccionAtraso;
import com.uade.tpo.model.dto.analitica.ReportePrediccionFila;
import com.uade.tpo.service.PrediccionService;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Calcula y guarda predicciones con los datos de seed-analitica y valida los
 * patrones deliberados. Escribe en MongoDB (PrediccionesRiesgo), igual que la terminal,
 * y borra al terminar las predicciones que guardó.
 */
@EnabledIfSystemProperty(named = "runIntegrationTests", matches = "true")
class PrediccionIntegrationTest {
    private static PrediccionService service;
    private static List<PrediccionAtraso> calculadas;

    @BeforeAll
    static void setUp() throws Exception {
        try (Connection c = DatabaseConnectionManager.getInstance().getPostgresConnection();
             PreparedStatement s = c.prepareStatement("SELECT count(*) FROM envio WHERE id_envio BETWEEN 'ENV-2026-0001' AND 'ENV-2026-0061'");
             ResultSet r = s.executeQuery()) {
            assumeTrue(r.next() && r.getLong(1) >= 61, "Ejecutar scripts/seed-analitica.ps1 antes de esta prueba");
        }
        service = new PrediccionService();
        calculadas = service.calcularYGuardar();
    }

    @AfterAll
    static void tearDown() {
        if (calculadas != null && !calculadas.isEmpty()) {
            DatabaseConnectionManager.getInstance().getMongoDatabase().getCollection("PrediccionesRiesgo")
                    .deleteMany(com.mongodb.client.model.Filters.in("id_envio",
                            calculadas.stream().map(PrediccionAtraso::idEnvio).toList()));
        }
        DatabaseConnectionManager.getInstance().close();
    }

    @Test
    void envioDelCliente9002APortugalTieneRiesgoAltoPorSuHistorial() {
        PrediccionAtraso p = buscar("ENV-2026-0056");
        assertEquals(BaseHistorica.CLIENTE_PAIS, p.base());
        assertEquals(new BigDecimal("1.00"), p.riesgoHistorico());
        assertTrue(p.incidentesSinResolver() >= 1);
        assertEquals(NivelRiesgo.ALTO, p.nivel());
    }

    @Test
    void envioYaDemoradoTieneProbabilidadUnoYChileRiesgoBajo() {
        assertEquals(BaseHistorica.YA_DEMORADO, buscar("ENV-2026-0053").base());
        assertEquals(new BigDecimal("1.00"), buscar("ENV-2026-0053").probabilidad());
        assertEquals(NivelRiesgo.BAJO, buscar("ENV-2026-0061").nivel());
    }

    @Test
    void lasPrediccionesQuedanGuardadasYElReporteLasCruzaConPostgres() {
        List<ReportePrediccionFila> altas = service.reportePredictivo(NivelRiesgo.ALTO, true);
        ReportePrediccionFila fila = altas.stream()
                .filter(f -> f.prediccion().idEnvio().equals("ENV-2026-0056")).findFirst().orElseThrow();
        assertTrue(fila.vigente());
        assertEquals("EN_TRANSITO", fila.envio().estado());
        assertTrue(altas.stream().allMatch(f -> f.prediccion().nivel() == NivelRiesgo.ALTO));
    }

    @Test
    void patronesIdentificanAlCliente9002HaciaPortugal() {
        List<HistorialAtraso> patrones = service.patronesDeAtraso(2, new BigDecimal("0.50"));
        assertTrue(patrones.stream().anyMatch(h -> h.idCliente() == 9002 && h.destinoPais().equals("Portugal")
                && h.tasa().compareTo(BigDecimal.ONE) == 0));
        assertTrue(patrones.stream().noneMatch(h -> h.destinoPais().equals("Chile")));
    }

    private static PrediccionAtraso buscar(String idEnvio) {
        return calculadas.stream().filter(p -> p.idEnvio().equals(idEnvio)).findFirst().orElseThrow();
    }
}
