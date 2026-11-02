package com.uade.tpo.model.relacional;

import java.time.LocalDateTime;

public record SolicitudReporte(
        String idSolicitud,
        Integer idUsuario,
        String tipoReporte,
        String parametros,
        LocalDateTime fechaSolicitud,
        String estado,
        String idReporte
) {
}
