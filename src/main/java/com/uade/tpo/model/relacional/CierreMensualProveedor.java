package com.uade.tpo.model.relacional;

import java.math.BigDecimal;
import java.time.LocalDate;

public record CierreMensualProveedor(
        Integer idTercero,
        LocalDate periodoDesde,
        LocalDate periodoHasta,
        BigDecimal totalDebitos,
        BigDecimal totalCreditos,
        BigDecimal saldoPendiente
) {
}
