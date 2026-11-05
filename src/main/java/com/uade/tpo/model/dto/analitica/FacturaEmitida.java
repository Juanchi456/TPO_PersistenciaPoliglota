package com.uade.tpo.model.dto.analitica;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Factura emitida al cliente por un reporte (clave compuesta de la tabla particionada). */
public record FacturaEmitida(int idFactura, LocalDate fechaEmision, BigDecimal importe) {
}
