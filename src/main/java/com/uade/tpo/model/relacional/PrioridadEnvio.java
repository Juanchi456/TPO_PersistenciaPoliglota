package com.uade.tpo.model.relacional;

import java.util.Arrays;

public enum PrioridadEnvio {
    NORMAL, ALTA, URGENTE;

    public static PrioridadEnvio fromValue(String value) {
        return Arrays.stream(values()).filter(item -> item.name().equalsIgnoreCase(value))
                .findFirst().orElseThrow(() -> new IllegalArgumentException("Prioridad inválida: " + value));
    }
}
