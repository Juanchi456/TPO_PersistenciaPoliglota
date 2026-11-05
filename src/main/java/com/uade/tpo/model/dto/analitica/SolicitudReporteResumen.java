package com.uade.tpo.model.dto.analitica;

import com.uade.tpo.model.relacional.SolicitudReporte;

/** Solicitud con la razón social del cliente, para listarla en la terminal. */
public record SolicitudReporteResumen(SolicitudReporte solicitud, String razonSocial) {
}
