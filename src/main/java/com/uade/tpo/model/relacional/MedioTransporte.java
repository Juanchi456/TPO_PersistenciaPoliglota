package com.uade.tpo.model.relacional;

import java.util.Arrays;

public enum MedioTransporte {
    CAMION, BARCO, AVION, TREN;

    public static MedioTransporte fromValue(String value) {
        return Arrays.stream(values()).filter(item -> item.name().equalsIgnoreCase(value))
                .findFirst().orElseThrow(() -> new IllegalArgumentException("Medio de transporte inválido: " + value));
    }
}
