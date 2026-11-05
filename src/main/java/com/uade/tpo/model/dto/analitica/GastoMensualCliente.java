package com.uade.tpo.model.dto.analitica;

import java.math.BigDecimal;

/** Total facturado a un cliente en un período mensual (AAAA-MM). */
public record GastoMensualCliente(
        int idCliente,
        String razonSocial,
        String periodo,
        long facturas,
        BigDecimal total
) {
}
