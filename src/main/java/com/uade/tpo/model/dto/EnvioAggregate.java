package com.uade.tpo.model.dto;

import com.uade.tpo.model.relacional.*;

import java.util.List;

public record EnvioAggregate(
        Envio envio,
        List<Contenedor> contenedores,
        List<Sensor> sensores,
        List<EnvioContenedor> asignacionesContenedores,
        List<ContenedorSensor> asignacionesSensores,
        List<Tramo> tramos
) {
    public EnvioAggregate {
        contenedores = List.copyOf(contenedores);
        sensores = List.copyOf(sensores);
        asignacionesContenedores = List.copyOf(asignacionesContenedores);
        asignacionesSensores = List.copyOf(asignacionesSensores);
        tramos = List.copyOf(tramos);
    }
}
