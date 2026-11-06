package com.uade.tpo.model.relacional;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Tramo de un envío. origen y destino son lugares en texto (ciudad, puerto, depósito, ...)
 * y origenPais / destinoPais sus países, para analizar riesgos por tramo entre países.
 * Cada tramo tiene un costo para el operador logístico que lo realiza y otro para el
 * proveedor que lo provee; el costo total del tramo es la suma de ambos.
 */
public record Tramo(
        String idTramo,
        String idEnvio,
        Integer orden,
        String medioTransporte,
        String origen,
        String origenPais,
        String destino,
        String destinoPais,
        LocalDateTime fechaSalidaPlanificada,
        LocalDateTime fechaSalidaReal,
        LocalDateTime fechaLlegadaEstimada,
        LocalDateTime fechaLlegadaReal,
        String estado,
        Integer idOperadorLogistico,
        BigDecimal costoOperador,
        Integer idProveedor,
        BigDecimal costoProveedor
) {
    /** Costo total del tramo (operador + proveedor), o null si no tiene costos cargados. */
    public BigDecimal costo() {
        if (costoOperador == null && costoProveedor == null) {
            return null;
        }
        return (costoOperador == null ? BigDecimal.ZERO : costoOperador)
                .add(costoProveedor == null ? BigDecimal.ZERO : costoProveedor);
    }
}
