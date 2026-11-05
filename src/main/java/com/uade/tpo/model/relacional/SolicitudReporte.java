package com.uade.tpo.model.relacional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Solicitud de un reporte facturable (tabla solicitud_reporte). El contenido
 * del reporte se guarda en MongoDB (colección Reportes) con id_reporte; la
 * factura emitida al cliente queda en id_factura / fecha_emision_factura.
 * Estados: PENDIENTE -> GENERADO, o ERROR si falla la generación o la facturación.
 */
public record SolicitudReporte(
        String idSolicitud,
        Integer idUsuario,
        Integer idCliente,
        String tipoReporte,
        String parametros,
        LocalDateTime fechaSolicitud,
        String estado,
        BigDecimal costo,
        String idReporte,
        Integer idFactura,
        LocalDate fechaEmisionFactura
) {
}
