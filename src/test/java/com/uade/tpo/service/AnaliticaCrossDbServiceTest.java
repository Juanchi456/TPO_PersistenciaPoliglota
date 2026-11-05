package com.uade.tpo.service;

import com.uade.tpo.model.dto.analitica.AgrupacionTiempo;
import com.uade.tpo.model.dto.analitica.AnomaliaTemperatura;
import com.uade.tpo.model.dto.analitica.ConteoIncidentes;
import com.uade.tpo.model.dto.analitica.CostoTransporte;
import com.uade.tpo.model.dto.analitica.DimensionIncidentes;
import com.uade.tpo.model.dto.analitica.EnvioResumen;
import com.uade.tpo.model.dto.analitica.FiltroEnvios;
import com.uade.tpo.model.dto.analitica.GastoMensualCliente;
import com.uade.tpo.model.dto.analitica.LecturaAnomala;
import com.uade.tpo.model.dto.analitica.PeriodoConsulta;
import com.uade.tpo.model.dto.analitica.PromedioIncidentes;
import com.uade.tpo.model.dto.analitica.RankingClienteVolumen;
import com.uade.tpo.model.dto.analitica.RankingRutaIncidentes;
import com.uade.tpo.model.dto.analitica.ReporteEnvioFila;
import com.uade.tpo.model.dto.analitica.TiempoEnvioCliente;
import com.uade.tpo.model.dto.analitica.TiempoPromedioEntrega;
import com.uade.tpo.repository.AnaliticaRepository;
import com.uade.tpo.repository.TelemetriaAnaliticaRepository;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** Combinación en memoria de PostgreSQL (envíos) y MongoDB (incidentes, lecturas y alertas). */
class AnaliticaCrossDbServiceTest {
    private final FakeRelacional relacional = new FakeRelacional();
    private final FakeTelemetria telemetria = new FakeTelemetria();
    private final AnaliticaService analitica = new AnaliticaService(relacional, telemetria);
    private final ReportesService reportes = new ReportesService(relacional, telemetria);

    @Test
    void rankingDeRutasSumaIncidentesPorRutaEIncluyeRutasSinIncidentes() {
        relacional.envios = List.of(
                envio("E1", 1, "Rosario", "Brasil", "ENTREGADO", null),
                envio("E2", 2, "Rosario", "Brasil", "ENTREGADO", null),
                envio("E3", 1, "Cordoba", "Portugal", "ENTREGADO", null),
                envio("E4", 3, "Mendoza", "Chile", "ENTREGADO", null));
        telemetria.incidentes.put("E1", new ConteoIncidentes(2, 1, 1));
        telemetria.incidentes.put("E2", new ConteoIncidentes(1, 0, 1));
        telemetria.incidentes.put("E3", new ConteoIncidentes(1, 1, 0));

        List<RankingRutaIncidentes> ranking = analitica.rankingRutasPorIncidentes(null, 10);

        assertEquals(3, ranking.size());
        RankingRutaIncidentes primera = ranking.get(0);
        assertEquals(1, primera.posicion());
        assertTrue(primera.ruta().contains("Brasil"));
        assertEquals(3, primera.incidentes().total());
        assertEquals(2, primera.enviosConIncidentes());
        assertEquals(new BigDecimal("1.50"), primera.promedioPorEnvio());
        assertTrue(ranking.get(1).ruta().contains("Portugal"));
        assertEquals(0, ranking.get(2).incidentes().total());
        assertEquals(Set.of("E1", "E2", "E3", "E4"), new HashSet<>(telemetria.idsConsultados),
                "MongoDB se consulta solo con los envíos que devolvió PostgreSQL");
    }

    @Test
    void reporteDeEnviosFiltraDemoradosEIncidentesSinResolverDespuesDeConsultarMongo() {
        relacional.envios = List.of(
                envio("E1", 1, "Rosario", "Brasil", "DEMORADO", null),
                envio("E2", 1, "Rosario", "Brasil", "ENTREGADO", new BigDecimal("3.00")),
                envio("E3", 2, "Mendoza", "Chile", "ENTREGADO", null),
                envio("E4", 2, "Mendoza", "Chile", "EN_TRANSITO", null));
        telemetria.incidentes.put("E1", new ConteoIncidentes(1, 1, 1));
        telemetria.incidentes.put("E4", new ConteoIncidentes(2, 2, 0));

        List<ReporteEnvioFila> demorados = reportes.reporteEnvios(
                new FiltroEnvios(null, null, null, null, true, false));
        assertEquals(List.of("E1", "E2"), demorados.stream().map(f -> f.envio().idEnvio()).toList());

        List<ReporteEnvioFila> abiertos = reportes.reporteEnvios(
                new FiltroEnvios(null, null, null, null, false, true));
        assertEquals(List.of("E1", "E4"), abiertos.stream().map(f -> f.envio().idEnvio()).toList());

        List<ReporteEnvioFila> todos = reportes.reporteEnvios(null);
        assertEquals(ConteoIncidentes.NINGUNO, todos.get(2).incidentes(), "envío sin documentos en MongoDB");
    }

    @Test
    void promedioDeIncidentesIncluyeEnviosSinIncidentesEnElDenominador() {
        relacional.envios = List.of(
                envio("E1", 1, "Rosario", "Brasil", "ENTREGADO", null),
                envio("E2", 1, "Rosario", "Brasil", "ENTREGADO", null),
                envio("E3", 2, "Mendoza", "Chile", "ENTREGADO", null),
                envio("E4", 2, "Mendoza", "Chile", "EN_TRANSITO", null));
        telemetria.incidentes.put("E1", new ConteoIncidentes(3, 0, 0));
        telemetria.incidentes.put("E4", new ConteoIncidentes(2, 1, 0));

        List<PromedioIncidentes> porPais = reportes.promedioIncidentes(null, DimensionIncidentes.PAIS_DESTINO);
        assertEquals("Brasil", porPais.get(0).grupo());
        assertEquals(new BigDecimal("1.50"), porPais.get(0).promedioPorEnvio());
        assertEquals(new BigDecimal("1.00"), porPais.get(1).promedioPorEnvio());

        List<PromedioIncidentes> porEstado = reportes.promedioIncidentes(null, DimensionIncidentes.ESTADO);
        assertEquals(List.of("EN_TRANSITO", "ENTREGADO"), porEstado.stream().map(PromedioIncidentes::grupo).toList());
        assertEquals(new BigDecimal("2.00"), porEstado.get(0).promedioPorEnvio());
        assertEquals(3, porEstado.get(1).envios());
    }

    @Test
    void anomaliasSeEnriquecenConPostgresYAlertasYSeOrdenanPorPuntajeZ() {
        relacional.envios = List.of(envio("E1", 9, "Rosario", "Brasil", "ENTREGADO", null));
        relacional.tipos.put("C1", "REFRIGERADO");
        telemetria.anomalias = List.of(
                lectura("L1", "C1", "E1", 2.5),
                lectura("L2", "C1", "E1", -4.0),
                lectura("L3", "C1", null, 3.0));
        telemetria.alertadas.add("L2");

        List<AnomaliaTemperatura> anomalias = analitica.anomaliasTemperatura(null, 2.0, 5);

        assertEquals(List.of("L2", "L3", "L1"), anomalias.stream().map(a -> a.lectura().idLectura()).toList());
        assertTrue(anomalias.get(0).alertadaPorRegla());
        assertFalse(anomalias.get(2).alertadaPorRegla());
        assertEquals("REFRIGERADO", anomalias.get(0).tipoContenedor());
        assertEquals("Cliente 9", anomalias.get(0).envio().razonSocial());
        assertNull(anomalias.get(1).envio(), "lectura sin envío asignado");
    }

    @Test
    void anomaliasValidanParametrosYNoConsultanPostgresSiNoHayLecturas() {
        assertThrows(IllegalArgumentException.class, () -> analitica.anomaliasTemperatura(null, 0, 5));
        assertThrows(IllegalArgumentException.class, () -> analitica.anomaliasTemperatura(null, 2, 1));
        assertTrue(analitica.anomaliasTemperatura(null, 2, 5).isEmpty());
        assertFalse(relacional.consultadoPorId);
    }

    @Test
    void reportesCrossDbSinRepositorioDeTelemetriaInformanElProblema() {
        ReportesService soloPostgres = new ReportesService(relacional);
        assertThrows(IllegalStateException.class, () -> soloPostgres.reporteEnvios(null));
    }

    private static EnvioResumen envio(String id, int cliente, String origen, String paisDestino, String estado,
                                      BigDecimal atraso) {
        return new EnvioResumen(id, cliente, "Cliente " + cliente, origen, "Argentina", "Destino " + paisDestino,
                paisDestino, estado, "NORMAL", LocalDate.of(2026, 1, 1), LocalDateTime.of(2026, 1, 20, 0, 0),
                null, atraso);
    }

    private static LecturaAnomala lectura(String id, String contenedor, String envio, double z) {
        return new LecturaAnomala(id, LocalDateTime.of(2026, 1, 5, 12, 0), "S1", contenedor, envio,
                4 + z, 4, 1, z, 20);
    }

    private static final class FakeTelemetria implements TelemetriaAnaliticaRepository {
        private final Map<String, ConteoIncidentes> incidentes = new HashMap<>();
        private List<LecturaAnomala> anomalias = List.of();
        private final Set<String> alertadas = new HashSet<>();
        private final List<String> idsConsultados = new ArrayList<>();

        @Override
        public Map<String, ConteoIncidentes> incidentesPorEnvio(Collection<String> idsEnvio) {
            idsConsultados.addAll(idsEnvio);
            Map<String, ConteoIncidentes> result = new HashMap<>();
            idsEnvio.forEach(id -> {
                if (incidentes.containsKey(id)) {
                    result.put(id, incidentes.get(id));
                }
            });
            return result;
        }

        @Override
        public ConteoIncidentes incidentesSinEnvio() {
            return ConteoIncidentes.NINGUNO;
        }

        @Override
        public List<LecturaAnomala> anomaliasTemperatura(PeriodoConsulta periodo, double umbralZ, int minimoLecturas) {
            return anomalias;
        }

        @Override
        public Set<String> lecturasConAlerta(Collection<String> idsLectura) {
            Set<String> result = new HashSet<>(idsLectura);
            result.retainAll(alertadas);
            return result;
        }
    }

    private static final class FakeRelacional implements AnaliticaRepository {
        private List<EnvioResumen> envios = List.of();
        private final Map<String, String> tipos = new HashMap<>();
        private boolean consultadoPorId;

        @Override
        public List<EnvioResumen> envios(FiltroEnvios filtro) {
            return envios;
        }

        @Override
        public List<EnvioResumen> enviosPorId(Collection<String> idsEnvio) {
            consultadoPorId = true;
            return envios.stream().filter(e -> idsEnvio.contains(e.idEnvio())).toList();
        }

        @Override
        public Map<String, String> tiposDeContenedor(Collection<String> idsContenedor) {
            return tipos;
        }

        @Override
        public List<RankingClienteVolumen> volumenPorCliente(PeriodoConsulta periodo) {
            return List.of();
        }

        @Override
        public List<TiempoEnvioCliente> tiemposPorCliente(PeriodoConsulta periodo) {
            return List.of();
        }

        @Override
        public List<TiempoPromedioEntrega> tiemposPromedioEntrega(PeriodoConsulta periodo, AgrupacionTiempo agrupacion) {
            return List.of();
        }

        @Override
        public List<CostoTransporte> costosPorMedioTransporte(PeriodoConsulta periodo) {
            return List.of();
        }

        @Override
        public List<GastoMensualCliente> gastoMensualPorCliente(PeriodoConsulta periodo, Integer idCliente) {
            return List.of();
        }
    }
}
