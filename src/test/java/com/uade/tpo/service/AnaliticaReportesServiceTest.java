package com.uade.tpo.service;

import com.uade.tpo.model.dto.analitica.AgrupacionTiempo;
import com.uade.tpo.model.dto.analitica.CostoTransporte;
import com.uade.tpo.model.dto.analitica.CriterioVolumen;
import com.uade.tpo.model.dto.analitica.GastoMensualCliente;
import com.uade.tpo.model.dto.analitica.PeriodoConsulta;
import com.uade.tpo.model.dto.analitica.RankingClienteVolumen;
import com.uade.tpo.model.dto.analitica.TiempoEnvioCliente;
import com.uade.tpo.model.dto.analitica.TiempoPromedioEntrega;
import com.uade.tpo.repository.AnaliticaRepository;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AnaliticaReportesServiceTest {

    @Test
    void rankingOrdenaPorCriterioAsignaPosicionesYLimita() {
        FakeRepository repository = new FakeRepository();
        repository.volumen = List.of(
                volumen(1, 3, "1000", "50"),
                volumen(2, 9, "800", "90"),
                volumen(3, 5, "1200", "10"));
        AnaliticaService service = new AnaliticaService(repository);

        List<RankingClienteVolumen> porPeso = service.rankingClientesPorVolumen(null, CriterioVolumen.PESO, 2);
        assertEquals(List.of(3, 1), porPeso.stream().map(RankingClienteVolumen::idCliente).toList());
        assertEquals(List.of(1, 2), porPeso.stream().map(RankingClienteVolumen::posicion).toList());

        List<RankingClienteVolumen> porVolumen = service.rankingClientesPorVolumen(null, CriterioVolumen.VOLUMEN, 10);
        assertEquals(List.of(2, 1, 3), porVolumen.stream().map(RankingClienteVolumen::idCliente).toList());

        List<RankingClienteVolumen> porEnvios = service.rankingClientesPorVolumen(null, CriterioVolumen.ENVIOS, 10);
        assertEquals(List.of(2, 3, 1), porEnvios.stream().map(RankingClienteVolumen::idCliente).toList());
    }

    @Test
    void rankingDesempataPorIdDeClienteYValidaLimite() {
        FakeRepository repository = new FakeRepository();
        repository.volumen = List.of(volumen(7, 1, "100", "1"), volumen(4, 1, "100", "1"));
        AnaliticaService service = new AnaliticaService(repository);

        assertEquals(List.of(4, 7), service.rankingClientesPorVolumen(null, null, 5).stream()
                .map(RankingClienteVolumen::idCliente).toList());
        assertThrows(IllegalArgumentException.class,
                () -> service.rankingClientesPorVolumen(null, CriterioVolumen.PESO, 0));
    }

    @Test
    void costosSeOrdenanDeMayorAMenorConPorcentajeDelTotal() {
        FakeRepository repository = new FakeRepository();
        repository.costos = List.of(
                costo("CAMION", "250.00"),
                costo("BARCO", "700.00"),
                costo("TREN", "50.00"));
        List<CostoTransporte> costos = new ReportesService(repository).costosPorTipoTransporte(null);

        assertEquals(List.of("BARCO", "CAMION", "TREN"),
                costos.stream().map(CostoTransporte::medioTransporte).toList());
        assertEquals(new BigDecimal("70.0"), costos.get(0).porcentajeDelTotal());
        assertEquals(new BigDecimal("25.0"), costos.get(1).porcentajeDelTotal());
        assertEquals(new BigDecimal("5.0"), costos.get(2).porcentajeDelTotal());
    }

    @Test
    void costosSinDatosDevuelvenListaVacia() {
        assertTrue(new ReportesService(new FakeRepository()).costosPorTipoTransporte(null).isEmpty());
    }

    @Test
    void tiemposPromedioUsaAgrupacionGlobalPorDefecto() {
        FakeRepository repository = new FakeRepository();
        new ReportesService(repository).tiemposPromedioEntrega(null, null);
        assertEquals(AgrupacionTiempo.GLOBAL, repository.ultimaAgrupacion);
    }

    @Test
    void porcentajeDeAtrasadosSeCalculaSobreEntregados() {
        assertEquals(new BigDecimal("33.3"),
                new TiempoPromedioEntrega("Ruta", 3, BigDecimal.TEN, BigDecimal.ONE, 1).porcentajeAtrasados());
        assertEquals(BigDecimal.ZERO,
                new TiempoPromedioEntrega("Ruta", 0, null, null, 0).porcentajeAtrasados());
    }

    @Test
    void periodoRechazaRangoInvertido() {
        assertThrows(IllegalArgumentException.class,
                () -> new PeriodoConsulta(LocalDate.of(2026, 5, 1), LocalDate.of(2026, 4, 1)));
        assertEquals("inicio a hoy", PeriodoConsulta.completo().descripcion());
    }

    private static RankingClienteVolumen volumen(int cliente, long envios, String peso, String volumen) {
        return new RankingClienteVolumen(0, cliente, "Cliente " + cliente, envios, envios,
                new BigDecimal(peso), new BigDecimal(volumen));
    }

    private static CostoTransporte costo(String medio, String total) {
        BigDecimal value = new BigDecimal(total);
        return new CostoTransporte(medio, 1, value, value, value, value, null);
    }

    private static final class FakeRepository implements AnaliticaRepository {
        private List<RankingClienteVolumen> volumen = List.of();
        private List<CostoTransporte> costos = List.of();
        private AgrupacionTiempo ultimaAgrupacion;

        @Override
        public List<RankingClienteVolumen> volumenPorCliente(PeriodoConsulta periodo) {
            return volumen;
        }

        @Override
        public List<TiempoEnvioCliente> tiemposPorCliente(PeriodoConsulta periodo) {
            return List.of();
        }

        @Override
        public List<TiempoPromedioEntrega> tiemposPromedioEntrega(PeriodoConsulta periodo, AgrupacionTiempo agrupacion) {
            ultimaAgrupacion = agrupacion;
            return List.of();
        }

        @Override
        public List<CostoTransporte> costosPorMedioTransporte(PeriodoConsulta periodo) {
            return costos;
        }

        @Override
        public List<GastoMensualCliente> gastoMensualPorCliente(PeriodoConsulta periodo, Integer idCliente) {
            return List.of();
        }

        @Override
        public List<com.uade.tpo.model.dto.analitica.EnvioResumen> envios(
                com.uade.tpo.model.dto.analitica.FiltroEnvios filtro) {
            return List.of();
        }

        @Override
        public List<com.uade.tpo.model.dto.analitica.EnvioResumen> enviosPorId(java.util.Collection<String> ids) {
            return List.of();
        }

        @Override
        public java.util.Map<String, String> tiposDeContenedor(java.util.Collection<String> ids) {
            return java.util.Map.of();
        }

        @Override
        public List<com.uade.tpo.model.dto.analitica.TramoCompletado> tramosCompletados(PeriodoConsulta periodo) {
            return List.of();
        }

        @Override
        public List<com.uade.tpo.model.dto.analitica.HistorialAtraso> historialAtrasos() {
            return List.of();
        }

        @Override
        public List<com.uade.tpo.model.dto.analitica.TramoEnvio> tramosDeEnvio(String idEnvio) {
            return List.of();
        }
    }
}
