package com.uade.tpo.model.dto.analitica;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Tramo de un envío tal como está guardado en PostgreSQL, con los nombres de
 * operador y proveedor. Puede tener fechas nulas (tramo pendiente o sin llegada).
 */
public record TramoEnvio(
        String idTramo,
        int orden,
        String medioTransporte,
        String origen,
        String destino,
        Integer idOperador,
        String operador,
        Integer idProveedor,
        String proveedor,
        String estado,
        LocalDateTime salidaPlanificada,
        LocalDateTime salidaReal,
        LocalDateTime llegadaEstimada,
        LocalDateTime llegadaReal,
        BigDecimal costo
) {
}
