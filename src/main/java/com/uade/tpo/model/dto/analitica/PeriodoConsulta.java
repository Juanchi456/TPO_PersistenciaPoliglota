package com.uade.tpo.model.dto.analitica;

import java.time.LocalDate;

/**
 * Rango de fechas opcional para los reportes. Un extremo nulo significa
 * "sin límite" en ese sentido.
 */
public record PeriodoConsulta(LocalDate desde, LocalDate hasta) {
    public PeriodoConsulta {
        if (desde != null && hasta != null && hasta.isBefore(desde)) {
            throw new IllegalArgumentException("La fecha hasta no puede ser anterior a la fecha desde");
        }
    }

    public static PeriodoConsulta completo() {
        return new PeriodoConsulta(null, null);
    }

    public String descripcion() {
        return (desde == null ? "inicio" : desde.toString()) + " a " + (hasta == null ? "hoy" : hasta.toString());
    }
}
