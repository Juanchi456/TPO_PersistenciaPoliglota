package com.uade.tpo.model.relacional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record CierreMensual(
        Long idCierre,
        Integer idTercero,
        String tipoCuenta,
        LocalDate periodoDesde,
        LocalDate periodoHasta,
        BigDecimal saldoInicial,
        BigDecimal totalDebitos,
        BigDecimal totalCreditos,
        BigDecimal saldoFinal,
        LocalDateTime fechaCierre
) {
}
