package com.uade.tpo.model.dto.analitica;

import java.math.BigDecimal;

/** Promedio de incidentes por envío dentro de un grupo (país, estado o cliente). */
public record PromedioIncidentes(
        String grupo,
        long envios,
        long enviosConIncidentes,
        ConteoIncidentes incidentes,
        BigDecimal promedioPorEnvio
) {
}
