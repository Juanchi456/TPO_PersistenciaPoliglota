package com.uade.tpo.service;

import com.uade.tpo.model.dto.analitica.AgrupacionTiempo;
import com.uade.tpo.model.dto.analitica.BaseHistorica;
import com.uade.tpo.model.dto.analitica.ConteoIncidentes;
import com.uade.tpo.model.dto.analitica.CostoTransporte;
import com.uade.tpo.model.dto.analitica.EnvioResumen;
import com.uade.tpo.model.dto.analitica.FiltroEnvios;
import com.uade.tpo.model.dto.analitica.GastoMensualCliente;
import com.uade.tpo.model.dto.analitica.HistorialAtraso;
import com.uade.tpo.model.dto.analitica.IncidenteFechado;
import com.uade.tpo.model.dto.analitica.LecturaAnomala;
import com.uade.tpo.model.dto.analitica.NivelRiesgo;
import com.uade.tpo.model.dto.analitica.PeriodoConsulta;
import com.uade.tpo.model.dto.analitica.PrediccionAtraso;
import com.uade.tpo.model.dto.analitica.RankingClienteVolumen;
import com.uade.tpo.model.dto.analitica.ReportePrediccionFila;
import com.uade.tpo.model.dto.analitica.TiempoEnvioCliente;
import com.uade.tpo.model.dto.analitica.TiempoPromedioEntrega;
import com.uade.tpo.model.dto.analitica.TramoCompletado;
import com.uade.tpo.repository.AnaliticaRepository;
import com.uade.tpo.repository.PrediccionRepository;
import com.uade.tpo.repository.TelemetriaAnaliticaRepository;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class PrediccionServiceTest {
    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 11, 5, 12, 0);
    private static final List<HistorialAtraso> HISTORIAL = List.of(
            new HistorialAtraso("Portugal", 2, "Cliente 2", 3, 3),
            new HistorialAtraso("Portugal", 5, "Cliente 5", 1, 0),
            new HistorialAtraso("Chile", 4, "Cliente 4", 4, 1));

    @Test
    void usaElHistorialDelClienteEnElPaisCuandoHayAlMenosDosCasos() {
        PrediccionAtraso p = PrediccionService.predecir(envio("E1", 2, "Portugal", "EN_TRANSITO"), HISTORIAL, 0, AHORA);
        assertEquals(BaseHistorica.CLIENTE_PAIS, p.base());
        assertEquals(new BigDecimal("1.00"), p.riesgoHistorico());
        assertEquals(new BigDecimal("0.70"), p.probabilidad());
        assertEquals(NivelRiesgo.ALTO, p.nivel());
    }

    @Test
    void conPocosCasosDelClienteUsaTodoElPaisYSumaRiesgoOperativo() {
        PrediccionAtraso p = PrediccionService.predecir(envio("E1", 5, "portugal", "PENDIENTE"), HISTORIAL, 1, AHORA);
        assertEquals(BaseHistorica.PAIS, p.base());
        assertEquals(4, p.casosHistoricos());
        assertEquals(new BigDecimal("0.75"), p.riesgoHistorico());
        assertEquals(new BigDecimal("0.20"), p.riesgoOperativo());
        assertEquals(new BigDecimal("0.59"), p.probabilidad(), "0,7 x 0,75 + 0,3 x 0,20");
        assertEquals(NivelRiesgo.MEDIO, p.nivel());
    }

    @Test
    void sinHistorialDelPaisSoloCuentaElRiesgoOperativoTopeadoEnUno() {
        PrediccionAtraso p = PrediccionService.predecir(envio("E1", 9, "Japon", "PENDIENTE"), HISTORIAL, 7, AHORA);
        assertEquals(BaseHistorica.SIN_HISTORIAL, p.base());
        assertEquals(new BigDecimal("1.00"), p.riesgoOperativo());
        assertEquals(new BigDecimal("0.30"), p.probabilidad());
        assertEquals(NivelRiesgo.MEDIO, p.nivel());
    }

    @Test
    void envioYaDemoradoTieneProbabilidadUno() {
        PrediccionAtraso p = PrediccionService.predecir(envio("E1", 4, "Chile", "DEMORADO"), HISTORIAL, 0, AHORA);
        assertEquals(BaseHistorica.YA_DEMORADO, p.base());
        assertEquals(new BigDecimal("1.00"), p.probabilidad());
        assertEquals(new BigDecimal("0.25"), p.riesgoHistorico(), "conserva la tasa histórica como referencia");
    }

    @Test
    void calcularGuardaSoloEnviosActivosOrdenadosPorProbabilidad() {
        Fakes f = new Fakes();
        f.envios = List.of(envio("E1", 4, "Chile", "EN_TRANSITO"), envio("E2", 2, "Portugal", "PENDIENTE"),
                envio("E3", 2, "Portugal", "ENTREGADO"), envio("E4", 2, "Portugal", "CANCELADO"));
        f.incidentes.put("E1", new ConteoIncidentes(3, 2, 0));

        List<PrediccionAtraso> resultado = f.servicio().calcularYGuardar();

        assertEquals(List.of("E2", "E1"), resultado.stream().map(PrediccionAtraso::idEnvio).toList());
        assertEquals(resultado, f.guardadas);
        assertEquals(new BigDecimal("0.40"), resultado.get(1).riesgoOperativo());
        assertEquals(AHORA, resultado.get(0).fechaCalculo());
        assertEquals(Set.of("E1", "E2"), Set.copyOf(f.idsConsultadosEnMongo));
    }

    @Test
    void reporteFiltraPorNivelYMarcaLosEnviosQueYaTerminaron() {
        Fakes f = new Fakes();
        f.envios = List.of(envio("E1", 2, "Portugal", "ENTREGADO"), envio("E2", 4, "Chile", "EN_TRANSITO"));
        f.guardadas.add(PrediccionService.predecir(envio("E1", 2, "Portugal", "EN_TRANSITO"), HISTORIAL, 0, AHORA));
        f.guardadas.add(PrediccionService.predecir(envio("E2", 4, "Chile", "EN_TRANSITO"), HISTORIAL, 0, AHORA));

        List<ReportePrediccionFila> altas = f.servicio().reportePredictivo(NivelRiesgo.ALTO, false);
        assertEquals(1, altas.size());
        assertFalse(altas.get(0).vigente(), "E1 ya fue entregado");

        List<ReportePrediccionFila> vigentes = f.servicio().reportePredictivo(null, true);
        assertEquals(List.of("E2"), vigentes.stream().map(r -> r.prediccion().idEnvio()).toList());
    }

    @Test
    void patronesDeAtrasoFiltranPorCasosYTasa() {
        Fakes f = new Fakes();
        List<HistorialAtraso> patrones = f.servicio().patronesDeAtraso(2, new BigDecimal("0.50"));
        assertEquals(1, patrones.size());
        assertEquals(2, patrones.get(0).idCliente());
    }

    private static EnvioResumen envio(String id, int cliente, String pais, String estado) {
        return new EnvioResumen(id, cliente, "Cliente " + cliente, "Origen", "Argentina", "Destino", pais, estado,
                "NORMAL", LocalDate.of(2026, 11, 1), LocalDateTime.of(2026, 11, 20, 0, 0), null, null);
    }

    /** Repositorios en memoria para PostgreSQL y las dos colecciones de MongoDB. */
    private static final class Fakes implements AnaliticaRepository, TelemetriaAnaliticaRepository, PrediccionRepository {
        private List<EnvioResumen> envios = List.of();
        private final Map<String, ConteoIncidentes> incidentes = new HashMap<>();
        private final List<PrediccionAtraso> guardadas = new ArrayList<>();
        private final List<String> idsConsultadosEnMongo = new ArrayList<>();

        PrediccionService servicio() {
            return new PrediccionService(this, this, this, Clock.fixed(Instant.parse("2026-11-05T12:00:00Z"), ZoneOffset.UTC));
        }

        @Override public List<HistorialAtraso> historialAtrasos() { return HISTORIAL; }
        @Override public List<EnvioResumen> envios(FiltroEnvios filtro) { return envios; }
        @Override public List<EnvioResumen> enviosPorId(Collection<String> ids) {
            return envios.stream().filter(e -> ids.contains(e.idEnvio())).toList();
        }
        @Override public Map<String, ConteoIncidentes> incidentesPorEnvio(Collection<String> ids) {
            idsConsultadosEnMongo.addAll(ids);
            return incidentes;
        }
        @Override public void guardar(List<PrediccionAtraso> predicciones) {
            guardadas.clear();
            guardadas.addAll(predicciones);
        }
        @Override public List<PrediccionAtraso> listar() { return guardadas; }

        @Override public Map<String, String> tiposDeContenedor(Collection<String> ids) { return Map.of(); }
        @Override public List<TramoCompletado> tramosCompletados(PeriodoConsulta periodo) { return List.of(); }
        @Override public List<RankingClienteVolumen> volumenPorCliente(PeriodoConsulta periodo) { return List.of(); }
        @Override public List<TiempoEnvioCliente> tiemposPorCliente(PeriodoConsulta periodo) { return List.of(); }
        @Override public List<TiempoPromedioEntrega> tiemposPromedioEntrega(PeriodoConsulta p, AgrupacionTiempo a) { return List.of(); }
        @Override public List<CostoTransporte> costosPorMedioTransporte(PeriodoConsulta periodo) { return List.of(); }
        @Override public List<GastoMensualCliente> gastoMensualPorCliente(PeriodoConsulta p, Integer id) { return List.of(); }
        @Override public ConteoIncidentes incidentesSinEnvio() { return ConteoIncidentes.NINGUNO; }
        @Override public List<LecturaAnomala> anomaliasTemperatura(PeriodoConsulta p, double z, int min) { return List.of(); }
        @Override public Set<String> lecturasConAlerta(Collection<String> ids) { return Set.of(); }
        @Override public List<IncidenteFechado> incidentesConFecha(Collection<String> ids) { return List.of(); }
        @Override public java.util.Optional<com.uade.tpo.model.dto.analitica.UbicacionGps> ultimaUbicacion(String id) { return java.util.Optional.empty(); }
        @Override public List<com.uade.tpo.model.dto.analitica.TramoEnvio> tramosDeEnvio(String id) { return List.of(); }
    }
}
