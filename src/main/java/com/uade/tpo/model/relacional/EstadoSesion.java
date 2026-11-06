package com.uade.tpo.model.relacional;

import java.util.Arrays;

/** ACTIVA: abierta. CERRADA: cerrada por el usuario o un administrador. EXPIRADA: cerrada por inactividad. */
public enum EstadoSesion {
    ACTIVA, CERRADA, EXPIRADA;

    public static EstadoSesion fromValue(String value) {
        return Arrays.stream(values()).filter(item -> item.name().equalsIgnoreCase(value))
                .findFirst().orElseThrow(() -> new IllegalArgumentException("Estado de sesión inválido: " + value));
    }
}
