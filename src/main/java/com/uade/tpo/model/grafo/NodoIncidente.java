package com.uade.tpo.model.grafo;

import java.time.LocalDateTime;

public record NodoIncidente(
        String idIncidente,
        String idEnvio,
        String tipo,
        String severidad,
        String estado,
        LocalDateTime fechaInicio
) {
}
