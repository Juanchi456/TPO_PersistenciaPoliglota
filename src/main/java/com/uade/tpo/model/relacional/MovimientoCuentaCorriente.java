package com.uade.tpo.model.relacional;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record MovimientoCuentaCorriente(
        Long idMovimiento,
        Integer idCuenta,
        LocalDateTime fecha,
        String tipo,
        String concepto,
        BigDecimal importe,
        Integer idFactura,
        BigDecimal saldoResultante
) {
}
