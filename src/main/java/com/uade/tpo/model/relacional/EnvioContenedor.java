package com.uade.tpo.model.relacional;

import java.time.LocalDateTime;

public record EnvioContenedor(
        String idEnvio,
        String idContenedor,
        LocalDateTime fechaAsignacion,
        LocalDateTime fechaDesasignacion
) {
}
