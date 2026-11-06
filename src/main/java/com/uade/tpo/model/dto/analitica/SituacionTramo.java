package com.uade.tpo.model.dto.analitica;

/**
 * Situación de un tramo según sus fechas reales (no según la columna estado,
 * que puede no estar actualizada).
 */
public enum SituacionTramo {
    /** Sin salida real registrada. */
    PENDIENTE,
    /** Salida real registrada y sin llegada real. */
    EN_CURSO,
    /** Llegada real registrada. */
    COMPLETADO
}
