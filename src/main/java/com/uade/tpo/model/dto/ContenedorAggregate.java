package com.uade.tpo.model.dto;

import com.uade.tpo.model.relacional.Contenedor;
import com.uade.tpo.model.relacional.ContenedorSensor;
import com.uade.tpo.model.relacional.Sensor;

import java.util.List;

public record ContenedorAggregate(
        Contenedor contenedor,
        List<Sensor> sensores,
        List<ContenedorSensor> asignacionesSensores
) {
    public ContenedorAggregate {
        sensores = List.copyOf(sensores);
        asignacionesSensores = List.copyOf(asignacionesSensores);
    }
}
