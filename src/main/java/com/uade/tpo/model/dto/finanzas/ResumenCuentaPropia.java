package com.uade.tpo.model.dto.finanzas;

import java.math.BigDecimal;
import java.util.List;

/**
 * Cuenta corriente propia: suma de las cuentas de clientes, proveedores y
 * operadores. Saldo positivo = a favor de la empresa; negativo = en contra.
 */
public record ResumenCuentaPropia(List<SaldoPorTipo> porTipo, BigDecimal neto) {
}
