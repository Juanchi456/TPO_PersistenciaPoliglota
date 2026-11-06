package com.uade.tpo.service;

import com.uade.tpo.model.dto.analitica.AgrupacionTiempo;
import com.uade.tpo.model.dto.analitica.AnomaliaTemperatura;
import com.uade.tpo.model.dto.analitica.ConteoIncidentes;
import com.uade.tpo.model.dto.analitica.CostoTransporte;
import com.uade.tpo.model.dto.analitica.DesempenoTercero;
import com.uade.tpo.model.dto.analitica.DimensionIncidentes;
import com.uade.tpo.model.dto.analitica.EnvioResumen;
import com.uade.tpo.model.dto.analitica.FiltroEnvios;
import com.uade.tpo.model.dto.analitica.GastoMensualCliente;
import com.uade.tpo.model.dto.analitica.IncidenteFechado;
import com.uade.tpo.model.dto.analitica.LecturaAnomala;
import com.uade.tpo.model.dto.analitica.PeriodoConsulta;
import com.uade.tpo.model.dto.analitica.PromedioIncidentes;
import com.uade.tpo.model.dto.analitica.RankingClienteVolumen;
import com.uade.tpo.model.dto.analitica.RankingRutaIncidentes;
import com.uade.tpo.model.dto.analitica.ReporteEnvioFila;
import com.uade.tpo.model.dto.analitica.ResultadoDesempeno;
import com.uade.tpo.model.dto.analitica.RolTercero;
import com.uade.tpo.model.dto.analitica.TiempoEnvioCliente;
import com.uade.tpo.model.dto.analitica.TiempoPromedioEntrega;
import com.uade.tpo.model.dto.analitica.TramoCompletado;
import com.uade.tpo.model.dto.analitica.EventoMonitoreo;
import com.uade.tpo.model.dto.analitica.NivelRiesgo;
import com.uade.tpo.model.dto.analitica.ResultadoRiesgoTramos;
import com.uade.tpo.model.dto.analitica.RiesgoTramo;
import com.uade.tpo.model.dto.analitica.TramoRuta;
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

    @Test
    void desempenoAtribuyeCadaIncidenteAlTramoEnCursoYCuentaLosQueCaenEntreTramos() {
        relacional.tramos = List.of(
                tramo("T1", "E1", 1, 10, dia(1), dia(3), "0", "100"),
                tramo("T2", "E1", 2, 11, dia(4), dia(10), "2.00", "500"));
        telemetria.incidentesFechados = List.of(
                incidente("I1", "E1", dia(2)),
                incidente("I2", "E1", dia(5)),
                incidente("I3", "E1", dia(3).plusHours(12)));

        ResultadoDesempeno resultado = analitica.desempenoHistorico(null, RolTercero.OPERADOR_LOGISTICO, false);

        assertEquals(1, resultado.incidentesSinTramo(), "I3 ocurre durante el transbordo");
        assertEquals(List.of(1, 2), resultado.filas().stream().map(DesempenoTercero::idTercero).toList());
        DesempenoTercero puntual = resultado.filas().get(0);
        assertEquals(new BigDecimal("100.0"), puntual.porcentajeATiempo());
        assertEquals(1, puntual.incidentes());
        DesempenoTercero demorado = resultado.filas().get(1);
        assertEquals(new BigDecimal("0.0"), demorado.porcentajeATiempo());
        assertEquals(new BigDecimal("2.00"), demorado.demoraPromedioDias());
        assertEquals(new BigDecimal("500"), demorado.costoTotal());
        assertEquals(1, demorado.incidentes());
    }

    @Test
    void desempenoSinRolIncluyeOperadoresYProveedoresYPorMesSeparaPeriodos() {
        relacional.tramos = List.of(
                tramo("T1", "E1", 1, 10, dia(1), dia(3), "0", "100"),
                tramo("T2", "E2", 1, 10, dia(1).plusMonths(1), dia(3).plusMonths(1), "1.00", "100"));

        ResultadoDesempeno ambos = analitica.desempenoHistorico(null, null, false);
        assertEquals(List.of(RolTercero.OPERADOR_LOGISTICO, RolTercero.PROVEEDOR),
                ambos.filas().stream().map(DesempenoTercero::rol).toList());
        assertEquals(2, ambos.filas().get(0).tramos());
        assertEquals(new BigDecimal("50.0"), ambos.filas().get(0).porcentajeATiempo());

        ResultadoDesempeno porMes = analitica.desempenoHistorico(null, RolTercero.PROVEEDOR, true);
        assertEquals(List.of("2026-01", "2026-02"), porMes.filas().stream().map(DesempenoTercero::periodo).toList());
    }

    @Test
    void desempenoSinTramosNoConsultaMongo() {
        assertTrue(analitica.desempenoHistorico(null, null, false).filas().isEmpty());
        assertFalse(telemetria.consultoFechas);
    }

    @Test
    void riesgoPorTramoAtribuyeAlertasEIncidentesAlTramoEnViajeYPuntuaLaRuta() {
        relacional.tramosRuta = List.of(
                tramoRuta("A-T1", "A", 1, "Argentina", "Argentina", dia(1), dia(2), dia(2)),
                tramoRuta("A-T2", "A", 2, "Argentina", "Brasil", dia(3), dia(10), dia(12)),
                tramoRuta("B-T1", "B", 1, "Argentina", "Brasil", dia(5), dia(8), null));
        telemetria.eventos = List.of(
                evento(EventoMonitoreo.Clase.INCIDENTE, "I1", "A", dia(5), "ALTA", "ABIERTO"),
                evento(EventoMonitoreo.Clase.ALERTA, "AL1", "A", dia(1).plusHours(12), "MEDIA", "ACTIVA"),
                evento(EventoMonitoreo.Clase.ALERTA, "AL2", "B", dia(20), "ALTA", "RESUELTA"),
                // Entre la llegada del tramo 1 y la salida del tramo 2: no se atribuye.
                evento(EventoMonitoreo.Clase.INCIDENTE, "I2", "A", dia(2).plusHours(12), "MEDIA", "CERRADO"));

        ResultadoRiesgoTramos resultado = analitica.riesgoPorTramo(null, LocalDateTime.of(2026, 2, 1, 0, 0));

        assertEquals(List.of("Argentina -> Brasil", "Argentina -> Argentina"),
                resultado.filas().stream().map(RiesgoTramo::ruta).toList());
        RiesgoTramo brasil = resultado.filas().get(0);
        assertEquals(2, brasil.atrasados(), "Llegó tarde uno y el otro sigue en viaje con la llegada vencida");
        assertEquals(new BigDecimal("1.00"), brasil.tasaAtraso());
        assertEquals(1, brasil.alertas());
        assertEquals(0, brasil.alertasActivas());
        assertEquals(1, brasil.incidentes());
        assertEquals(1, brasil.incidentesSinResolver());
        assertEquals(2, brasil.eventosGraves());
        assertEquals(new BigDecimal("1.00"), brasil.puntaje());
        assertEquals(NivelRiesgo.ALTO, brasil.nivel());
        RiesgoTramo argentina = resultado.filas().get(1);
        assertEquals(1, argentina.alertasActivas());
        assertEquals(0, argentina.atrasados());
        assertEquals(NivelRiesgo.BAJO, argentina.nivel());
        assertEquals(1, resultado.eventosSinTramo());
        assertEquals(List.of("AL1", "I1", "AL2"), resultado.eventos().stream().map(e -> e.evento().id()).toList());
    }

    @Test
    void riesgoPorTramoSinTramosNoConsultaMongo() {
        assertTrue(analitica.riesgoPorTramo(null, dia(1)).filas().isEmpty());
        assertFalse(telemetria.consultoEventos);
    }

    private static TramoRuta tramoRuta(String id, String envio, int orden, String origenPais, String destinoPais,
                                       LocalDateTime salida, LocalDateTime estimada, LocalDateTime llegada) {
        return new TramoRuta(id, envio, orden, "CAMION", "O", origenPais, "D", destinoPais, salida, estimada, llegada);
    }

    private static EventoMonitoreo evento(EventoMonitoreo.Clase clase, String id, String envio, LocalDateTime fecha,
                                          String severidad, String estado) {
        return new EventoMonitoreo(clase, id, envio, fecha, "TIPO", severidad, estado, null);
    }

    private static LocalDateTime dia(int dia) {
        return LocalDateTime.of(2026, 1, dia, 0, 0);
    }

    private static TramoCompletado tramo(String id, String envio, int operador, int proveedor,
                                         LocalDateTime salida, LocalDateTime llegada, String demora, String costo) {
        return new TramoCompletado(id, envio, "CAMION", operador, "Operador " + operador, proveedor,
                "Proveedor " + proveedor, salida, llegada, llegada, new BigDecimal(costo), new BigDecimal(demora));
    }

    private static IncidenteFechado incidente(String id, String envio, LocalDateTime fecha) {
        return new IncidenteFechado(id, envio, fecha, "ALTA");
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
        private List<IncidenteFechado> incidentesFechados = List.of();
        private boolean consultoFechas;
        private List<EventoMonitoreo> eventos = List.of();
        private boolean consultoEventos;

        @Override
        public List<EventoMonitoreo> eventosDeEnvios(Collection<String> idsEnvio) {
            consultoEventos = true;
            return eventos.stream().filter(e -> idsEnvio.contains(e.idEnvio())).toList();
        }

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

        @Override
        public List<IncidenteFechado> incidentesConFecha(Collection<String> idsEnvio) {
            consultoFechas = true;
            return incidentesFechados.stream().filter(i -> idsEnvio.contains(i.idEnvio())).toList();
        }

        @Override
        public java.util.Optional<com.uade.tpo.model.dto.analitica.UbicacionGps> ultimaUbicacion(String idEnvio) {
            return java.util.Optional.empty();
        }
    }

    private static final class FakeRelacional implements AnaliticaRepository {
        private List<EnvioResumen> envios = List.of();
        private final Map<String, String> tipos = new HashMap<>();
        private boolean consultadoPorId;
        private List<TramoCompletado> tramos = List.of();
        private List<TramoRuta> tramosRuta = List.of();

        @Override
        public List<TramoRuta> tramosConRuta(PeriodoConsulta periodo) {
            return tramosRuta;
        }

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
        public List<TramoCompletado> tramosCompletados(PeriodoConsulta periodo) {
            return tramos;
        }

        @Override
        public List<com.uade.tpo.model.dto.analitica.HistorialAtraso> historialAtrasos() {
            return List.of();
        }

        @Override
        public List<com.uade.tpo.model.dto.analitica.TramoEnvio> tramosDeEnvio(String idEnvio) {
            return List.of();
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
