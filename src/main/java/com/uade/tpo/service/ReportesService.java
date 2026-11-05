package com.uade.tpo.service;

import com.uade.tpo.model.dto.analitica.AgrupacionTiempo;
import com.uade.tpo.model.dto.analitica.ConteoIncidentes;
import com.uade.tpo.model.dto.analitica.CostoTransporte;
import com.uade.tpo.model.dto.analitica.DimensionIncidentes;
import com.uade.tpo.model.dto.analitica.EnvioResumen;
import com.uade.tpo.model.dto.analitica.FiltroEnvios;
import com.uade.tpo.model.dto.analitica.GastoMensualCliente;
import com.uade.tpo.model.dto.analitica.PeriodoConsulta;
import com.uade.tpo.model.dto.analitica.PromedioIncidentes;
import com.uade.tpo.model.dto.analitica.ReporteEnvioFila;
import com.uade.tpo.model.dto.analitica.TiempoEnvioCliente;
import com.uade.tpo.model.dto.analitica.TiempoPromedioEntrega;
import com.uade.tpo.repository.AnaliticaRepository;
import com.uade.tpo.repository.TelemetriaAnaliticaRepository;
import com.uade.tpo.repository.jdbc.JdbcAnaliticaRepository;
import com.uade.tpo.repository.mongo.MongoTelemetriaAnaliticaRepository;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Generación de reportes operativos y analíticos. Los reportes cross-db leen
 * primero PostgreSQL y después MongoDB, y combinan los resultados en memoria.
 * La solicitud facturable se agrega en un paso posterior.
 */
public class ReportesService {
    private final AnaliticaRepository repository;
    private final TelemetriaAnaliticaRepository telemetria;

    public ReportesService() {
        this(new JdbcAnaliticaRepository(), new MongoTelemetriaAnaliticaRepository());
    }

    /** Solo para reportes de PostgreSQL; los cross-db requieren el repositorio de telemetría. */
    public ReportesService(AnaliticaRepository repository) {
        this(repository, null);
    }

    public ReportesService(AnaliticaRepository repository, TelemetriaAnaliticaRepository telemetria) {
        this.repository = Objects.requireNonNull(repository);
        this.telemetria = telemetria;
    }

    /**
     * Reporte de envíos por país, estado y cliente, con demoras e incidentes.
     * 1) PostgreSQL: envíos según período, país, estado y cliente.
     * 2) MongoDB: incidentes de esos envíos.
     * 3) Filtros de demora e incidentes sin resolver en memoria.
     */
    public List<ReporteEnvioFila> reporteEnvios(FiltroEnvios filtro) {
        FiltroEnvios f = filtro == null ? FiltroEnvios.todos() : filtro;
        List<EnvioResumen> envios = repository.envios(f);
        Map<String, ConteoIncidentes> incidentes = telemetria().incidentesPorEnvio(AnaliticaService.ids(envios));
        return envios.stream()
                .map(envio -> new ReporteEnvioFila(envio,
                        incidentes.getOrDefault(envio.idEnvio(), ConteoIncidentes.NINGUNO)))
                .filter(fila -> !f.soloDemorados() || fila.envio().demorado())
                .filter(fila -> !f.soloConIncidentesSinResolver() || fila.incidentes().sinResolver() > 0)
                .toList();
    }

    /**
     * Promedio de incidentes por envío agrupado por país de destino, estado o cliente.
     * Incluye en el denominador los envíos sin incidentes. Ordena de mayor a menor promedio.
     */
    public List<PromedioIncidentes> promedioIncidentes(PeriodoConsulta periodo, DimensionIncidentes dimension) {
        DimensionIncidentes d = dimension == null ? DimensionIncidentes.PAIS_DESTINO : dimension;
        List<EnvioResumen> envios = repository.envios(new FiltroEnvios(periodo, null, null, null, false, false));
        Map<String, ConteoIncidentes> incidentes = telemetria().incidentesPorEnvio(AnaliticaService.ids(envios));
        Map<String, List<EnvioResumen>> grupos = envios.stream()
                .collect(Collectors.groupingBy(d::clave, LinkedHashMap::new, Collectors.toList()));
        List<PromedioIncidentes> filas = new ArrayList<>();
        grupos.forEach((grupo, enviosGrupo) -> {
            ConteoIncidentes total = ConteoIncidentes.NINGUNO;
            long conIncidentes = 0;
            for (EnvioResumen envio : enviosGrupo) {
                ConteoIncidentes delEnvio = incidentes.getOrDefault(envio.idEnvio(), ConteoIncidentes.NINGUNO);
                total = total.sumar(delEnvio);
                if (delEnvio.total() > 0) {
                    conIncidentes++;
                }
            }
            filas.add(new PromedioIncidentes(grupo, enviosGrupo.size(), conIncidentes, total,
                    AnaliticaService.promedio(total.total(), enviosGrupo.size())));
        });
        filas.sort(Comparator.comparing(PromedioIncidentes::promedioPorEnvio, Comparator.reverseOrder())
                .thenComparing(PromedioIncidentes::grupo));
        return filas;
    }

    private TelemetriaAnaliticaRepository telemetria() {
        if (telemetria == null) {
            throw new IllegalStateException("Este reporte requiere MongoDB y no hay repositorio de telemetría configurado");
        }
        return telemetria;
    }

    /** Tiempos máximos, mínimos y promedio de envío por cliente (envíos entregados). */
    public List<TiempoEnvioCliente> tiemposPorCliente(PeriodoConsulta periodo) {
        return repository.tiemposPorCliente(periodo);
    }

    /** Tiempos promedio de entrega, agrupados globalmente, por ruta, país de destino o prioridad. */
    public List<TiempoPromedioEntrega> tiemposPromedioEntrega(PeriodoConsulta periodo, AgrupacionTiempo agrupacion) {
        return repository.tiemposPromedioEntrega(periodo,
                agrupacion == null ? AgrupacionTiempo.GLOBAL : agrupacion);
    }

    /**
     * Costos por tipo de transporte, ordenados de mayor a menor costo total,
     * con la participación porcentual de cada medio sobre el total.
     */
    public List<CostoTransporte> costosPorTipoTransporte(PeriodoConsulta periodo) {
        List<CostoTransporte> filas = repository.costosPorMedioTransporte(periodo);
        BigDecimal total = filas.stream().map(CostoTransporte::costoTotal)
                .filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
        return filas.stream()
                .map(fila -> fila.conPorcentaje(porcentaje(fila.costoTotal(), total)))
                .sorted(Comparator.comparing(CostoTransporte::costoTotal,
                                Comparator.nullsLast(Comparator.reverseOrder()))
                        .thenComparing(CostoTransporte::medioTransporte))
                .toList();
    }

    /** Gasto mensual (facturación emitida) por cliente; idCliente nulo = todos. */
    public List<GastoMensualCliente> gastoMensualPorCliente(PeriodoConsulta periodo, Integer idCliente) {
        return repository.gastoMensualPorCliente(periodo, idCliente);
    }

    static BigDecimal porcentaje(BigDecimal parte, BigDecimal total) {
        if (parte == null || total == null || total.signum() == 0) {
            return BigDecimal.ZERO.setScale(1, RoundingMode.HALF_UP);
        }
        return parte.multiply(BigDecimal.valueOf(100)).divide(total, 1, RoundingMode.HALF_UP);
    }
}
