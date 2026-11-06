package com.uade.tpo.model.dto.finanzas;

import java.math.BigDecimal;

/** Suma de los saldos de las cuentas de un tipo (CLIENTE, PROVEEDOR u OPERADOR_LOGISTICO). */
public record SaldoPorTipo(String tipoCuenta, int cuentas, BigDecimal saldo) {
}
