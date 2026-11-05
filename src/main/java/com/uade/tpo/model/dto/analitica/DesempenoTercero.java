package com.uade.tpo.model.dto.analitica;

import java.math.BigDecimal;

/**
 * Desempeño histórico de un operador o proveedor en un período (AAAA-MM) o en
 * todo el rango consultado (periodo = "TOTAL").
 */
public record DesempenoTercero(
        int idTercero,
        String nombre,
        RolTercero rol,
        String periodo,
        long tramos,
        long tramosATiempo,
        BigDecimal porcentajeATiempo,
        BigDecimal demoraPromedioDias,
        BigDecimal costoTotal,
        long incidentes,
        BigDecimal incidentesPorTramo
) {
}
