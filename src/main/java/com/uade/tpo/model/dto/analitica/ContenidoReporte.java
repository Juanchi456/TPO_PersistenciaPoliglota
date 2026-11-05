package com.uade.tpo.model.dto.analitica;

import java.util.List;
import java.util.Map;

/**
 * Contenido tabular de un reporte generado, independiente de su tipo, para
 * guardarlo en MongoDB y volver a mostrarlo en la terminal.
 */
public record ContenidoReporte(
        String titulo,
        List<String> columnas,
        List<List<String>> filas,
        Map<String, String> resumen
) {
    public boolean vacio() {
        return filas.isEmpty();
    }
}
