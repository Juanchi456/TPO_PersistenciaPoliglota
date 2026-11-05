package com.uade.tpo.model.dto.analitica;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;

/** Documento de la colección Reportes de MongoDB. */
public record ReporteGenerado(
        String idReporte,
        String idSolicitud,
        int idCliente,
        TipoReporteFacturable tipo,
        Map<String, String> parametros,
        BigDecimal costo,
        LocalDateTime fechaGeneracion,
        ContenidoReporte contenido
) {
}
