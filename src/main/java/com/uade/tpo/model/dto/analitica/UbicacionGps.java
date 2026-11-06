package com.uade.tpo.model.dto.analitica;

import java.time.LocalDateTime;

/** Última posición GPS registrada para un envío (lectura de MongoDB). */
public record UbicacionGps(
        LocalDateTime fecha,
        double longitud,
        double latitud,
        String idContenedor,
        String idSensor
) {
}
