package com.uade.tpo.model.dto.analitica;

/** Alerta o incidente atribuido a un tramo (para el detalle de una ruta). */
public record EventoTramo(String ruta, String idTramo, EventoMonitoreo evento) {
}
