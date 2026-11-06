package com.uade.tpo.model.dto.analitica;

import java.math.BigDecimal;

/**
 * Riesgo de una ruta de tramos (país de origen -> país de destino): atrasos de los
 * tramos y alertas e incidentes ocurridos mientras un envío la recorría.
 * puntaje = 0,6 x tasa de atraso + 0,4 x min(1, eventos graves por tramo).
 */
public record RiesgoTramo(
        String ruta,
        long tramos,
        long iniciados,
        long atrasados,
        BigDecimal tasaAtraso,
        long alertas,
        long alertasActivas,
        long incidentes,
        long incidentesSinResolver,
        long eventosGraves,
        BigDecimal puntaje,
        NivelRiesgo nivel
) {
}
