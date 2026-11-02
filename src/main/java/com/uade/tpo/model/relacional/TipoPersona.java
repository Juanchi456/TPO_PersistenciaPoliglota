package com.uade.tpo.model.relacional;

import java.util.Arrays;

public enum TipoPersona {
    FISICA, JURIDICA;

    public static TipoPersona fromValue(String value) {
        return Arrays.stream(values()).filter(item -> item.name().equalsIgnoreCase(value))
                .findFirst().orElseThrow(() -> new IllegalArgumentException("Tipo de persona inválido: " + value));
    }
}
