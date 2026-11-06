package com.uade.tpo.integration;

import com.uade.tpo.config.DatabaseConnectionManager;
import com.uade.tpo.model.dto.analitica.AgrupacionTiempo;
import com.uade.tpo.model.dto.analitica.AnomaliaTemperatura;
import com.uade.tpo.model.dto.analitica.DesempenoTercero;
import com.uade.tpo.model.dto.analitica.DimensionIncidentes;
import com.uade.tpo.model.dto.analitica.FiltroEnvios;
import com.uade.tpo.model.dto.analitica.PromedioIncidentes;
import com.uade.tpo.model.dto.analitica.RankingRutaIncidentes;
import com.uade.tpo.model.dto.analitica.ReporteEnvioFila;
import com.uade.tpo.model.dto.analitica.ResultadoDesempeno;
import com.uade.tpo.model.dto.analitica.RolTercero;
import com.uade.tpo.model.dto.analitica.NivelRiesgo;
import com.uade.tpo.model.dto.analitica.ResultadoRiesgoTramos;
import com.uade.tpo.model.dto.analitica.RiesgoTramo;
import com.uade.tpo.model.dto.analitica.CostoTransporte;
import com.uade.tpo.model.dto.analitica.CriterioVolumen;
import com.uade.tpo.model.dto.analitica.GastoMensualCliente;
import com.uade.tpo.model.dto.analitica.PeriodoConsulta;
import com.uade.tpo.model.dto.analitica.RankingClienteVolumen;
import com.uade.tpo.model.dto.analitica.TiempoEnvioCliente;
import com.uade.tpo.model.dto.analitica.TiempoPromedioEntrega;
import com.uade.tpo.service.AnaliticaService;
import com.uade.tpo.service.ReportesService;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Valida los reportes de PostgreSQL contra los datos de scripts/seed-analitica.sql.
 * Se omite si los envíos históricos ENV-2026-0001 a 0061 no están cargados. Las aserciones usan cotas
 * mínimas para tolerar otros datos cargados desde la terminal.
 */
@EnabledIfSystemProperty(named = "runIntegrationTests", matches = "true")
class AnaliticaIntegrationTest {
    private static final PeriodoConsulta HISTORICO =
            new PeriodoConsulta(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 10, 31));
    private static AnaliticaService analitica;
    private static ReportesService reportes;

    @BeforeAll
    static void setUp() throws Exception {
        assumeTrue(seedCargado(), "Ejecutar scripts/seed-analitica.ps1 antes de esta prueba");
        analitica = new AnaliticaService();
        reportes = new ReportesService();
    }

    @AfterAll
    static void tearDown() {
        DatabaseConnectionManager.getInstance().close();
    }

    @Test
    void rankingDeVolumenUbicaAlCliente9001PorEncimaDelCliente9003() {
        List<RankingClienteVolumen> ranking =
                analitica.rankingClientesPorVolumen(HISTORICO, CriterioVolumen.PESO, 100);
        RankingClienteVolumen grande = fila(ranking, 9001);
        RankingClienteVolumen chico = fila(ranking, 9003);
        assertTrue(grande.posicion() < chico.posicion());
        assertTrue(grande.envios() >= 8, "9001 tiene al menos 8 envíos históricos no cancelados");
        assertTrue(grande.contenedores() >= grande.envios());
    }

    @Test
    void tiemposPorClienteReflejanLosAtrasosDelCliente9002() {
        List<TiempoEnvioCliente> tiempos = reportes.tiemposPorCliente(HISTORICO);
        TiempoEnvioCliente cliente9002 = tiempos.stream().filter(t -> t.idCliente() == 9002).findFirst().orElseThrow();
        TiempoEnvioCliente cliente9004 = tiempos.stream().filter(t -> t.idCliente() == 9004).findFirst().orElseThrow();
        assertTrue(cliente9002.entregados() >= 4);
        assertTrue(cliente9002.maximoDias().compareTo(new BigDecimal("28")) >= 0);
        assertTrue(cliente9004.minimoDias().compareTo(new BigDecimal("3")) <= 0);
        assertTrue(cliente9004.promedioDias().compareTo(cliente9002.promedioDias()) < 0);
    }

    @Test
    void tiemposPromedioPorRutaMuestranQueLisboaSiempreSeAtrasa() {
        TiempoPromedioEntrega lisboa = reportes.tiemposPromedioEntrega(HISTORICO, AgrupacionTiempo.RUTA).stream()
                .filter(t -> t.grupo().equals("Córdoba (Argentina) -> Lisboa (Portugal)"))
                .findFirst().orElseThrow();
        assertTrue(lisboa.atrasados() >= 3);
        assertTrue(lisboa.demoraPromedioDias().signum() > 0);
    }

    @Test
    void paisDeDestinoNoSeDuplicaPorCodificacion() {
        long espana = reportes.tiemposPromedioEntrega(HISTORICO, AgrupacionTiempo.PAIS_DESTINO).stream()
                .filter(t -> t.grupo().startsWith("Esp")).count();
        assertEquals(1, espana, "España debe aparecer una sola vez (sin variantes mal codificadas)");
    }

    @Test
    void riesgoPorTramoPoneArgentinaBrasilPrimeroConSusAlertasEIncidentes() {
        ResultadoRiesgoTramos resultado = analitica.riesgoPorTramo(HISTORICO);

        RiesgoTramo brasil = resultado.filas().get(0);
        assertEquals("Argentina -> Brasil", brasil.ruta());
        assertEquals(NivelRiesgo.ALTO, brasil.nivel());
        assertTrue(brasil.alertas() > 0 && brasil.incidentes() > 0);
        assertTrue(resultado.eventos().stream().anyMatch(e -> e.ruta().equals("Argentina -> Brasil")
                && "SENSOR_INACTIVO".equals(e.evento().tipo())));
        RiesgoTramo local = resultado.filas().stream()
                .filter(r -> r.ruta().equals("Argentina -> Argentina")).findFirst().orElseThrow();
        assertEquals(NivelRiesgo.BAJO, local.nivel());
    }

    @Test
    void costosPorTransporteTienenAlBarcoComoMayorCostoYSuman100Porciento() {
        List<CostoTransporte> costos = reportes.costosPorTipoTransporte(HISTORICO);
        assertEquals("BARCO", costos.get(0).medioTransporte());
        BigDecimal suma = costos.stream().map(CostoTransporte::porcentajeDelTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        assertTrue(suma.subtract(new BigDecimal("100")).abs().compareTo(new BigDecimal("0.5")) <= 0);
    }

    @Test
    void gastoMensualFiltraPorClienteYPeriodo() {
        List<GastoMensualCliente> enero = reportes.gastoMensualPorCliente(
                new PeriodoConsulta(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 31)), 9002);
        assertFalse(enero.isEmpty());
        assertTrue(enero.stream().allMatch(g -> g.idCliente() == 9002 && g.periodo().equals("2026-01")));

        List<GastoMensualCliente> agosto = reportes.gastoMensualPorCliente(
                new PeriodoConsulta(LocalDate.of(2026, 8, 1), LocalDate.of(2026, 8, 31)), 9002);
        assertTrue(agosto.isEmpty(), "9002 no tiene facturas históricas en agosto");
    }

    @Test
    void rankingDeRutasUbicaLisboaYSantosEnLosPrimerosPuestos() {
        List<RankingRutaIncidentes> ranking = analitica.rankingRutasPorIncidentes(HISTORICO, 2);
        assertEquals(Set.of("Córdoba (Argentina) -> Lisboa (Portugal)", "Rosario (Argentina) -> Santos (Brasil)"),
                Set.copyOf(ranking.stream().map(RankingRutaIncidentes::ruta).toList()));
        assertTrue(ranking.get(0).incidentes().total() >= 5);
    }

    @Test
    void anomaliasDetectanElPicoLeveQueLaReglaNoAlerta() {
        List<AnomaliaTemperatura> anomalias = analitica.anomaliasTemperatura(HISTORICO, 2.0, 5);
        AnomaliaTemperatura leve = anomalias.stream()
                .filter(a -> "ENV-2026-0014".equals(a.lectura().idEnvio())).findFirst().orElseThrow();
        assertEquals(7.5, leve.lectura().temperatura(), 0.001);
        assertFalse(leve.alertadaPorRegla(), "7,5 °C no supera la regla de 8 °C");
        assertEquals("REFRIGERADO", leve.tipoContenedor());
        assertEquals(9004, leve.envio().idCliente());
        assertTrue(anomalias.stream().filter(a -> "ENV-2026-0053".equals(a.lectura().idEnvio()))
                .allMatch(AnomaliaTemperatura::alertadaPorRegla));
    }

    @Test
    void reporteDeEnviosCombinaDemorasDePostgresEIncidentesDeMongo() {
        List<ReporteEnvioFila> demorados9002 = reportes.reporteEnvios(
                new FiltroEnvios(HISTORICO, "portugal", null, 9002, true, false));
        assertTrue(demorados9002.stream().map(f -> f.envio().idEnvio()).toList()
                .containsAll(List.of("ENV-2026-0002", "ENV-2026-0019", "ENV-2026-0035")));
        assertTrue(demorados9002.stream().allMatch(f -> f.envio().demorado()));

        List<ReporteEnvioFila> abiertos9001 = reportes.reporteEnvios(
                new FiltroEnvios(HISTORICO, null, null, 9001, false, true));
        ReporteEnvioFila demorado = abiertos9001.stream()
                .filter(f -> f.envio().idEnvio().equals("ENV-2026-0053")).findFirst().orElseThrow();
        assertEquals("DEMORADO", demorado.envio().estado());
        assertTrue(demorado.incidentes().sinResolver() >= 2);
    }

    @Test
    void promedioDeIncidentesPorPaisUbicaPortugalPorEncimaDeChile() {
        List<PromedioIncidentes> porPais = reportes.promedioIncidentes(HISTORICO, DimensionIncidentes.PAIS_DESTINO);
        PromedioIncidentes portugal = porPais.stream().filter(p -> p.grupo().equals("Portugal")).findFirst().orElseThrow();
        PromedioIncidentes chile = porPais.stream().filter(p -> p.grupo().equals("Chile")).findFirst().orElseThrow();
        assertTrue(portugal.promedioPorEnvio().compareTo(chile.promedioPorEnvio()) > 0);
        assertTrue(portugal.promedioPorEnvio().compareTo(BigDecimal.ONE) >= 0);
    }

    @Test
    void desempenoMuestraQueElOperadorMaritimo9104ConcentraDemorasEIncidentes() {
        ResultadoDesempeno resultado = analitica.desempenoHistorico(HISTORICO, RolTercero.OPERADOR_LOGISTICO, false);
        DesempenoTercero maritimo = operador(resultado, 9104);
        DesempenoTercero terrestre = operador(resultado, 9102);
        assertTrue(maritimo.porcentajeATiempo().compareTo(terrestre.porcentajeATiempo()) < 0);
        assertTrue(maritimo.demoraPromedioDias().compareTo(terrestre.demoraPromedioDias()) > 0);
        assertTrue(maritimo.incidentes() >= 5, "los incidentes de puerto ocurren en tramos marítimos");
        assertEquals(RolTercero.OPERADOR_LOGISTICO, resultado.filas().get(0).rol());
        assertNotEquals(9104, resultado.filas().get(0).idTercero(), "el peor operador no encabeza el ranking");
    }

    private static DesempenoTercero operador(ResultadoDesempeno resultado, int id) {
        return resultado.filas().stream().filter(d -> d.idTercero() == id).findFirst().orElseThrow();
    }

    private static RankingClienteVolumen fila(List<RankingClienteVolumen> ranking, int cliente) {
        return ranking.stream().filter(r -> r.idCliente() == cliente).findFirst().orElseThrow();
    }

    private static boolean seedCargado() throws Exception {
        try (Connection c = DatabaseConnectionManager.getInstance().getPostgresConnection();
             PreparedStatement s = c.prepareStatement("SELECT count(*) FROM envio WHERE id_envio BETWEEN 'ENV-2026-0001' AND 'ENV-2026-0061'");
             ResultSet r = s.executeQuery()) {
            return r.next() && r.getLong(1) >= 61;
        }
    }
}
