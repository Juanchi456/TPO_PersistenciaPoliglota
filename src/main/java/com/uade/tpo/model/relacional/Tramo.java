package com.uade.tpo.model.relacional;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record Tramo(
        String idTramo,
        String idEnvio,
        Integer orden,
        String medioTransporte,
        String idOrigen,
        String idDestino,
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
                 String idOrigen, String idDestino, LocalDateTime fechaSalidaPlanificada,
                 LocalDateTime fechaSalidaReal, LocalDateTime fechaLlegadaEstimada,
                 LocalDateTime fechaLlegadaReal, String estado, BigDecimal costo) {
        this(idTramo, idEnvio, orden, medioTransporte, idOrigen, idDestino,
                fechaSalidaPlanificada, fechaSalidaReal, fechaLlegadaEstimada,
                fechaLlegadaReal, estado, costo, null, null);
    }
}
