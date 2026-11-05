package com.uade.tpo.model.dto.analitica;

import java.util.List;

/**
 * Resultado del análisis de desempeño. incidentesSinTramo cuenta los incidentes
 * de los envíos analizados que no caen en la ventana real de ningún tramo
 * analizado: tramos todavía en curso (sin llegada real), tramos fuera del
 * período o transbordos entre tramos.
 */
public record ResultadoDesempeno(List<DesempenoTercero> filas, long incidentesSinTramo) {
}
