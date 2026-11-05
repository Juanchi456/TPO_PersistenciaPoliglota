package com.uade.tpo.model.dto.analitica;

import java.math.BigDecimal;

/** Fila del ranking de rutas (origen -> destino) por cantidad de incidentes. */
public record RankingRutaIncidentes(
        int posicion,
        String ruta,
        long envios,
        long enviosConIncidentes,
        ConteoIncidentes incidentes,
        BigDecimal promedioPorEnvio
) {
}
