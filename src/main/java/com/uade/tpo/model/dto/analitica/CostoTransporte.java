package com.uade.tpo.model.dto.analitica;

import java.math.BigDecimal;

/** Costos de los tramos de un medio de transporte (envíos no cancelados). */
public record CostoTransporte(
        String medioTransporte,
        long tramos,
        BigDecimal costoTotal,
        BigDecimal costoPromedio,
        BigDecimal costoMinimo,
        BigDecimal costoMaximo,
        BigDecimal porcentajeDelTotal
) {
    public CostoTransporte conPorcentaje(BigDecimal porcentaje) {
        return new CostoTransporte(medioTransporte, tramos, costoTotal, costoPromedio, costoMinimo,
                costoMaximo, porcentaje);
    }
}
