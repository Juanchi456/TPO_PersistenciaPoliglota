package com.uade.tpo.model.relacional;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Tramo de un envío. origen y destino son lugares en texto (ciudad, puerto, depósito, ...). */
public record Tramo(
        String idTramo,
        String idEnvio,
        Integer orden,
        String medioTransporte,
        String origen,
        String destino,
        LocalDateTime fechaSalidaPlanificada,
        LocalDateTime fechaSalidaReal,
        LocalDateTime fechaLlegadaEstimada,
        LocalDateTime fechaLlegadaReal,
        String estado,
        BigDecimal costo,
        Integer idOperadorLogistico,
        Integer idProveedor
) {
    public Tramo(String idTramo, String idEnvio, Integer orden, String medioTransporte,
                 String origen, String destino, LocalDateTime fechaSalidaPlanificada,
                 LocalDateTime fechaSalidaReal, LocalDateTime fechaLlegadaEstimada,
                 LocalDateTime fechaLlegadaReal, String estado, BigDecimal costo) {
        this(idTramo, idEnvio, orden, medioTransporte, origen, destino,
                fechaSalidaPlanificada, fechaSalidaReal, fechaLlegadaEstimada,
                fechaLlegadaReal, estado, costo, null, null);
    }
}
