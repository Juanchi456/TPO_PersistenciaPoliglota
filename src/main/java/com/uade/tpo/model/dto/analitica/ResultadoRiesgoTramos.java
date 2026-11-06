package com.uade.tpo.model.dto.analitica;

import java.util.List;

/**
 * Resultado del análisis de riesgos por tramo: una fila por ruta, los eventos
 * atribuidos (para el detalle) y los que no cayeron dentro de ningún tramo en viaje.
 */
public record ResultadoRiesgoTramos(List<RiesgoTramo> filas, List<EventoTramo> eventos, long eventosSinTramo) {
}
