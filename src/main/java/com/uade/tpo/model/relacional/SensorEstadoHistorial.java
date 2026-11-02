package com.uade.tpo.model.relacional;

import java.time.LocalDateTime;

public record SensorEstadoHistorial(
        String idSensor,
        String estado,
        LocalDateTime fechaDesde,
        LocalDateTime fechaHasta,
        String motivo
) {
}
