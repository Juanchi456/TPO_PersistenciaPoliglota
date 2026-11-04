package com.uade.tpo.model.relacional;

import java.util.Arrays;

public enum EstadoSensor {
    ACTIVO, INACTIVO, ALERTA, ERROR;

    public static EstadoSensor fromValue(String value) {
        return Arrays.stream(values()).filter(item -> item.name().equalsIgnoreCase(value))
                .findFirst().orElseThrow(() -> new IllegalArgumentException("Estado de sensor inválido: " + value));
    }
}
