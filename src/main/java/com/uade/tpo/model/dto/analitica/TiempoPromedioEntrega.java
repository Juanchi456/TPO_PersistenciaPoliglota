package com.uade.tpo.model.dto.analitica;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Tiempo promedio de entrega de un grupo de envíos entregados. La demora
 * promedio compara la entrega real con la planificada (negativa = antes de lo previsto).
 */
public record TiempoPromedioEntrega(
        String grupo,
        long entregados,
        BigDecimal promedioDias,
        BigDecimal demoraPromedioDias,
        long atrasados
) {
    public BigDecimal porcentajeAtrasados() {
        if (entregados == 0) {
            return BigDecimal.ZERO;
        }
        return BigDecimal.valueOf(atrasados * 100L)
                .divide(BigDecimal.valueOf(entregados), 1, RoundingMode.HALF_UP);
    }
}
