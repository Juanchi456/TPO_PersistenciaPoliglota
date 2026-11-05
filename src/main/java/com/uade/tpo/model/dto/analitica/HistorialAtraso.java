package com.uade.tpo.model.dto.analitica;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Envíos entregados y atrasados de un cliente hacia un país de destino. */
public record HistorialAtraso(
        String destinoPais,
        int idCliente,
        String razonSocial,
        long entregados,
        long atrasados
) {
    public BigDecimal tasa() {
        if (entregados == 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return BigDecimal.valueOf(atrasados).divide(BigDecimal.valueOf(entregados), 2, RoundingMode.HALF_UP);
    }
}
