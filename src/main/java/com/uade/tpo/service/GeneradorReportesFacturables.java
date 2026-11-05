package com.uade.tpo.service;

import com.uade.tpo.model.dto.analitica.ContenidoReporte;
import com.uade.tpo.model.dto.analitica.FiltroEnvios;
import com.uade.tpo.model.dto.analitica.GastoMensualCliente;
import com.uade.tpo.model.dto.analitica.HistorialAtraso;
import com.uade.tpo.model.dto.analitica.ParametrosReporte;
import com.uade.tpo.model.dto.analitica.PrediccionAtraso;
import com.uade.tpo.model.dto.analitica.ReporteEnvioFila;
import com.uade.tpo.model.dto.analitica.TipoReporteFacturable;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/**
 * Genera el contenido de los reportes facturables reutilizando los reportes y
 * la predicción existentes, siempre restringidos al cliente que los paga.
 */
public class GeneradorReportesFacturables {
    private final ReportesService reportes;
    private final PrediccionService prediccion;

    public GeneradorReportesFacturables() {
        this(new ReportesService(), new PrediccionService());
    }

    public GeneradorReportesFacturables(ReportesService reportes, PrediccionService prediccion) {
        this.reportes = Objects.requireNonNull(reportes);
        this.prediccion = Objects.requireNonNull(prediccion);
    }

    public ContenidoReporte generar(TipoReporteFacturable tipo, ParametrosReporte p) {
        return switch (tipo) {
            case OPERATIVO_ENVIOS -> operativoEnvios(p);
            case GASTO_MENSUAL -> gastoMensual(p);
            case PREDICTIVO_ATRASOS -> predictivoAtrasos(p);
        };
    }

    /** Cuántos envíos hizo el cliente a cada país y cuántos tuvieron demoras e incidentes (PostgreSQL + MongoDB). */
    private ContenidoReporte operativoEnvios(ParametrosReporte p) {
        List<ReporteEnvioFila> envios = reportes.reporteEnvios(
                new FiltroEnvios(p.periodo(), p.paisDestino(), null, p.idCliente(), false, false));
        Map<String, long[]> porPais = new TreeMap<>();
        for (ReporteEnvioFila f : envios) {
            long[] t = porPais.computeIfAbsent(f.envio().destinoPais(), k -> new long[6]);
            t[0]++;
            if ("ENTREGADO".equalsIgnoreCase(f.envio().estado())) t[1]++;
            if (f.envio().demorado()) t[2]++;
            if (f.incidentes().total() > 0) t[3]++;
            t[4] += f.incidentes().total();
            t[5] += f.incidentes().sinResolver();
        }
        List<List<String>> filas = new ArrayList<>();
        long[] total = new long[6];
        porPais.forEach((pais, t) -> {
            filas.add(List.of(pais, String.valueOf(t[0]), String.valueOf(t[1]), String.valueOf(t[2]),
                    String.valueOf(t[3]), String.valueOf(t[4]), String.valueOf(t[5]),
                    ReportesService.porcentaje(BigDecimal.valueOf(t[3]), BigDecimal.valueOf(t[0])) + "%"));
            for (int i = 0; i < total.length; i++) total[i] += t[i];
        });
        Map<String, String> resumen = new LinkedHashMap<>();
        resumen.put("Envíos", String.valueOf(total[0]));
        resumen.put("Entregados", String.valueOf(total[1]));
        resumen.put("Demorados", String.valueOf(total[2]));
        resumen.put("Envíos con incidentes", String.valueOf(total[3]));
        resumen.put("Incidentes", String.valueOf(total[4]));
        resumen.put("Incidentes sin resolver", String.valueOf(total[5]));
        return new ContenidoReporte(TipoReporteFacturable.OPERATIVO_ENVIOS.descripcion(),
                List.of("País de destino", "Envíos", "Entregados", "Demorados", "Con incidentes", "Incidentes",
                        "Sin resolver", "% con incidentes"), filas, resumen);
    }

    /** Facturación emitida al cliente por mes (PostgreSQL). */
    private ContenidoReporte gastoMensual(ParametrosReporte p) {
        List<GastoMensualCliente> meses = reportes.gastoMensualPorCliente(p.periodo(), p.idCliente());
        BigDecimal total = meses.stream().map(GastoMensualCliente::total).filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        Map<String, String> resumen = new LinkedHashMap<>();
        resumen.put("Meses con facturación", String.valueOf(meses.size()));
        resumen.put("Total facturado", total.toPlainString());
        return new ContenidoReporte(TipoReporteFacturable.GASTO_MENSUAL.descripcion(),
                List.of("Período", "Facturas", "Total facturado"),
                meses.stream().map(m -> List.of(m.periodo(), String.valueOf(m.facturas()), m.total().toPlainString()))
                        .toList(), resumen);
    }

    /**
     * Riesgo de atraso de los envíos activos del cliente y sus patrones históricos
     * por país. Recalcula y guarda las predicciones antes de generar el reporte.
     */
    private ContenidoReporte predictivoAtrasos(ParametrosReporte p) {
        List<PrediccionAtraso> predicciones = prediccion.calcularYGuardar().stream()
                .filter(x -> x.idCliente() == p.idCliente())
                .filter(x -> p.paisDestino() == null || x.destinoPais().equalsIgnoreCase(p.paisDestino()))
                .toList();
        Map<String, String> resumen = new LinkedHashMap<>();
        resumen.put("Modelo", PrediccionAtraso.MODELO);
        for (HistorialAtraso h : prediccion.patronesDeAtraso(1, BigDecimal.ZERO)) {
            if (h.idCliente() == p.idCliente()
                    && (p.paisDestino() == null || h.destinoPais().equalsIgnoreCase(p.paisDestino()))) {
                resumen.put("Historial hacia " + h.destinoPais(), h.atrasados() + " de " + h.entregados()
                        + " atrasados (" + h.tasa().multiply(BigDecimal.valueOf(100)).stripTrailingZeros().toPlainString() + "%)");
            }
        }
        return new ContenidoReporte(TipoReporteFacturable.PREDICTIVO_ATRASOS.descripcion(),
                List.of("Envío", "Destino", "Base histórica", "Casos", "Atrasos", "Incid. sin resolver",
                        "Probabilidad", "Nivel"),
                predicciones.stream().map(x -> List.of(x.idEnvio(), x.destinoPais(), x.base().name(),
                        String.valueOf(x.casosHistoricos()), String.valueOf(x.atrasosHistoricos()),
                        String.valueOf(x.incidentesSinResolver()), x.probabilidad().toPlainString(),
                        x.nivel().name())).toList(), resumen);
    }
}
