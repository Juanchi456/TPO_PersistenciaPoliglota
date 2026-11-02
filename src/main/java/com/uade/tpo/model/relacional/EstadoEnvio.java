package com.uade.tpo.model.relacional;

import java.util.Arrays;

public enum EstadoEnvio {
    PENDIENTE, PREPARANDO, EN_TRANSITO, DEMORADO, ENTREGADO, CANCELADO;

    public static EstadoEnvio fromValue(String value) {
        return Arrays.stream(values()).filter(item -> item.name().equalsIgnoreCase(value))
                .findFirst().orElseThrow(() -> new IllegalArgumentException("Estado de envío inválido: " + value));
    }
}
