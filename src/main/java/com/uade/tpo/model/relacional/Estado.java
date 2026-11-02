package com.uade.tpo.model.relacional;

import java.util.Arrays;

public enum Estado {
    ACTIVO, INACTIVO;

    public static Estado fromValue(String value) {
        return Arrays.stream(values()).filter(item -> item.name().equalsIgnoreCase(value))
                .findFirst().orElseThrow(() -> new IllegalArgumentException("Estado inválido: " + value));
    }
}
