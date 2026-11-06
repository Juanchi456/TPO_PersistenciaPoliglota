package com.uade.tpo.model.dto.analitica;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Tramo con salida y llegada reales, leído de PostgreSQL. diasDemora es la
 * diferencia positiva entre la llegada real y la estimada (0 si llegó a tiempo).
 */
public record TramoCompletado(
        String idTramo,
        String idEnvio,
        String medioTransporte,
        Integer idOperador,
        String operador,
        Integer idProveedor,
        String proveedor,
        LocalDateTime salidaReal,
        LocalDateTime llegadaReal,
        LocalDateTime llegadaEstimada,
        BigDecimal costo,
        BigDecimal diasDemora,
        BigDecimal costoOperador,
        BigDecimal costoProveedor
) {
    /** Tramo cuyo costo total corresponde por igual a su operador y a su proveedor (pruebas). */
    public TramoCompletado(String idTramo, String idEnvio, String medioTransporte, Integer idOperador,
                           String operador, Integer idProveedor, String proveedor, LocalDateTime salidaReal,
                           LocalDateTime llegadaReal, LocalDateTime llegadaEstimada, BigDecimal costo,
                           BigDecimal diasDemora) {
        this(idTramo, idEnvio, medioTransporte, idOperador, operador, idProveedor, proveedor, salidaReal,
                llegadaReal, llegadaEstimada, costo, diasDemora, costo, costo);
    }

    public boolean aTiempo() {
        return diasDemora == null || diasDemora.signum() <= 0;
    }

    /** Ventana [salida real, llegada real] en la que un incidente se atribuye al tramo. */
    public boolean contiene(LocalDateTime momento) {
        return momento != null && !momento.isBefore(salidaReal) && !momento.isAfter(llegadaReal);
    }
}
