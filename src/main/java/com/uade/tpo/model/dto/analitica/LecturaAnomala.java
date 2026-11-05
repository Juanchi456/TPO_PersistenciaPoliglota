package com.uade.tpo.model.dto.analitica;

import java.time.LocalDateTime;

/**
 * Lectura de temperatura cuyo desvío respecto de la media de su sensor supera
 * el umbral de puntaje z. La media y el desvío se calculan con todas las
 * lecturas del sensor dentro del período consultado.
 */
public record LecturaAnomala(
        String idLectura,
        LocalDateTime fecha,
        String idSensor,
        String idContenedor,
        String idEnvio,
        double temperatura,
        double media,
        double desvio,
        double puntajeZ,
        long lecturasDelSensor
) {
}
