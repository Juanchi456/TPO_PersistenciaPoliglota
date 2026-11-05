package com.uade.tpo.model.dto.analitica;

/**
 * Cantidad de incidentes de un envío o de un grupo de envíos.
 * "Sin resolver" incluye los estados ABIERTO y EN_TRATAMIENTO; "graves" son
 * los de severidad ALTA o CRITICA.
 */
public record ConteoIncidentes(long total, long sinResolver, long graves) {
    public static final ConteoIncidentes NINGUNO = new ConteoIncidentes(0, 0, 0);

    public ConteoIncidentes sumar(ConteoIncidentes otro) {
        return new ConteoIncidentes(total + otro.total, sinResolver + otro.sinResolver, graves + otro.graves);
    }
}
