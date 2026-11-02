package com.uade.tpo.model.relacional;

import java.math.BigDecimal;

public record FacturaDetalle(
        Long idDetalle,
        Integer idFactura,
        String idEnvio,
        String concepto,
        BigDecimal cantidad,
        BigDecimal precioUnitario,
        BigDecimal subtotal
) {
}
