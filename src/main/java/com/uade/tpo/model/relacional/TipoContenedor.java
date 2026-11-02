package com.uade.tpo.model.relacional;

import java.util.Arrays;

public enum TipoContenedor {
    DRY("DRY"),
    SECO("SECO"),
    REFRIGERADO("REFRIGERADO"),
    TANQUE("TANQUE");

    private final String value;

    TipoContenedor(String value) {
        this.value = value;
    }

    public String value() {
        return value;
    }

    public static TipoContenedor fromValue(String value) {
        return Arrays.stream(values())
                .filter(item -> item.value.equalsIgnoreCase(value))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Tipo de contenedor inválido: " + value));
    }
}
