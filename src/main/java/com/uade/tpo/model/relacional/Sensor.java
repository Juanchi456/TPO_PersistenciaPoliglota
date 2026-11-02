package com.uade.tpo.model.relacional;

import java.time.LocalDateTime;

public record Sensor(
        String idSensor,
        String numeroSerie,
        String tipo,
        String fabricante,
        String modelo,
        LocalDateTime fechaInstalacion,
        LocalDateTime fechaUltimaLectura,
        String estadoActual,
        Double bateriaActual
) {
}
