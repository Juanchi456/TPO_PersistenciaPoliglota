package com.uade.tpo.model.dto.analitica;

import java.math.BigDecimal;

/**
 * Tramo con su situación calculada a partir de las fechas, los incidentes
 * atribuidos por ventana temporal y la demora (días) frente a la llegada estimada.
 * demora es nula si el tramo todavía no salió o no tiene llegada estimada.
 */
public record SeguimientoTramo(
        TramoEnvio tramo,
        SituacionTramo situacion,
        BigDecimal demora,
        long incidentes
) {
}
