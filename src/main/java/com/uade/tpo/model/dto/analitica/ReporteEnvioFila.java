package com.uade.tpo.model.dto.analitica;

/** Fila del reporte de envíos: datos de PostgreSQL más incidentes de MongoDB. */
public record ReporteEnvioFila(EnvioResumen envio, ConteoIncidentes incidentes) {
}
