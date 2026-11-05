package com.uade.tpo.model.dto.analitica;

import java.math.BigDecimal;

/** Nivel de riesgo de atraso según la probabilidad calculada. */
public enum NivelRiesgo {
    BAJO, MEDIO, ALTO;

    private static final BigDecimal LIMITE_MEDIO = new BigDecimal("0.30");
    private static final BigDecimal LIMITE_ALTO = new BigDecimal("0.60");

    public static NivelRiesgo desde(BigDecimal probabilidad) {
        if (probabilidad.compareTo(LIMITE_ALTO) >= 0) {
            return ALTO;
        }
        return probabilidad.compareTo(LIMITE_MEDIO) >= 0 ? MEDIO : BAJO;
    }
}
