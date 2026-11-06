package com.uade.tpo.model.dto.finanzas;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Cierre de la cuenta de un proveedor u operador en un período. Se calcula
 * sobre movimiento_cuenta cada vez que se pide; no se guarda.
 * saldoPeriodo = pagado - contratado (negativo: quedó deuda del período);
 * saldoAlCierre = saldo de la cuenta al final del período (negativo: lo que le debemos).
 */
public record CierreMensualCuenta(
        int idTercero,
        String razonSocial,
        String tipoCuenta,
        LocalDate periodoDesde,
        LocalDate periodoHasta,
        BigDecimal totalContratado,
        BigDecimal totalPagado,
        BigDecimal saldoPeriodo,
        BigDecimal saldoAlCierre
) {
}
