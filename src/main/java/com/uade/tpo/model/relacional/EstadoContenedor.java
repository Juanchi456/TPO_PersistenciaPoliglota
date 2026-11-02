package com.uade.tpo.model.relacional;

import java.util.Arrays;

public enum EstadoContenedor {
    ACTIVO, INACTIVO, ASIGNADO, EN_TRANSITO, EN_PUERTO;

    public static EstadoContenedor fromValue(String value) {
        return Arrays.stream(values()).filter(item -> item.name().equalsIgnoreCase(value))
                .findFirst().orElseThrow(() -> new IllegalArgumentException("Estado de contenedor inválido: " + value));
    }
}
