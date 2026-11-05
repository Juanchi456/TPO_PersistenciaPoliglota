package com.uade.tpo.repository;

import com.uade.tpo.model.dto.analitica.FacturaEmitida;
import com.uade.tpo.model.dto.analitica.SolicitudReporteResumen;
import com.uade.tpo.model.relacional.SolicitudReporte;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Solicitudes de reportes facturables en PostgreSQL. */
public interface SolicitudReporteRepository {
    /** Registra la solicitud en estado PENDIENTE. */
    void crear(SolicitudReporte solicitud);

    /** Marca la solicitud en ERROR (no se emitió factura). */
    void marcarError(String idSolicitud);

    /**
     * En una única transacción: emite la factura del reporte, debita la cuenta
     * corriente del cliente y deja la solicitud en GENERADO con el reporte y la factura.
     */
    FacturaEmitida completarYFacturar(String idSolicitud, String idReporte, int idCliente, String concepto,
                                      BigDecimal importe, LocalDate fecha);

    /** Solicitudes de un cliente (o de todos si es nulo), de la más reciente a la más antigua. */
    List<SolicitudReporteResumen> listar(Integer idCliente);
}
