package com.uade.tpo.model.dto.analitica;

import java.time.LocalDateTime;

/**
 * Tramo con sus países y fechas, leído de PostgreSQL para el análisis de riesgos
 * por tramo (ruta = país de origen -> país de destino del tramo).
 */
public record TramoRuta(
        String idTramo,
        String idEnvio,
        int orden,
        String medioTransporte,
        String origen,
        String origenPais,
        String destino,
        String destinoPais,
        LocalDateTime salidaReal,
        LocalDateTime llegadaEstimada,
        LocalDateTime llegadaReal
) {
    public String ruta() {
        return pais(origenPais) + " -> " + pais(destinoPais);
    }

    private static String pais(String pais) {
        return pais == null || pais.isBlank() ? "(sin país)" : pais;
    }

    /** Ya salió (tiene salida real). */
    public boolean iniciado() {
        return salidaReal != null;
    }

    /** Atrasado: llegó después de lo estimado, o sigue en viaje con la llegada estimada vencida. */
    public boolean atrasado(LocalDateTime ahora) {
        if (salidaReal == null || llegadaEstimada == null) {
            return false;
        }
        LocalDateTime fin = llegadaReal != null ? llegadaReal : ahora;
        return fin.isAfter(llegadaEstimada);
    }

    /** Ventana [salida real, llegada real] (abierta hasta ahora si sigue en viaje) que contiene el momento. */
    public boolean contiene(LocalDateTime momento, LocalDateTime ahora) {
        if (momento == null || salidaReal == null || momento.isBefore(salidaReal)) {
            return false;
        }
        return !momento.isAfter(llegadaReal != null ? llegadaReal : ahora);
    }
}
