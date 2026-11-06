package com.uade.tpo.model.dto.finanzas;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Factura emitida a un cliente con lo cobrado hasta el momento y lo que falta cobrar. */
public record FacturaPendiente(
        int idFactura,
        LocalDate fechaEmision,
        String idEnvio,
        BigDecimal importe,
        BigDecimal cobrado,
        BigDecimal pendiente
) {
}
