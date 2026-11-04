package com.uade.tpo.model.relacional;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record MovimientoCuenta(
        Long idMovimiento,
        Integer idCuenta,
        LocalDateTime fecha,
        String tipo,
        String concepto,
        BigDecimal importe,
        String idEnvio,
        BigDecimal saldoResultante
) {
}
