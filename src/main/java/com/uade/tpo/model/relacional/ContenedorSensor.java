package com.uade.tpo.model.relacional;

import java.time.LocalDateTime;

public record ContenedorSensor(
        String idContenedor,
        String idSensor,
        LocalDateTime fechaDesde,
        LocalDateTime fechaHasta,
        String motivoDesvinculacion
) {
}
