package com.uade.tpo.model.dto.analitica;

/**
 * Filtros del reporte de envíos. Los valores nulos no filtran.
 * El período se aplica sobre la fecha de creación del envío.
 */
public record FiltroEnvios(
        PeriodoConsulta periodo,
        String paisDestino,
        String estado,
        Integer idCliente,
        boolean soloDemorados,
        boolean soloConIncidentesSinResolver
) {
    public static FiltroEnvios todos() {
        return new FiltroEnvios(PeriodoConsulta.completo(), null, null, null, false, false);
    }
}
