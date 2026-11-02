package com.uade.tpo.model.relacional;

import java.util.Arrays;

public enum TipoSensor {
    TEMP("TEMP"),
    TEMPERATURA("TEMPERATURA"),
    HUMEDAD("HUMEDAD"),
    GPS("GPS");

    private final String value;

    TipoSensor(String value) {
        this.value = value;
    }

    public String value() {
        return value;
    }

    public static TipoSensor fromValue(String value) {
        return Arrays.stream(values())
                .filter(item -> item.value.equalsIgnoreCase(value))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Tipo de sensor inválido: " + value));
    }
}
