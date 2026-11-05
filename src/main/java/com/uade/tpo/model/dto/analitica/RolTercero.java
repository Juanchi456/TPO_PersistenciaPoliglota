package com.uade.tpo.model.dto.analitica;

import java.util.Arrays;

/** Rol de un tercero en un tramo, según la relación proyectada en Neo4j. */
public enum RolTercero {
    OPERADOR_LOGISTICO("REALIZADO_POR", "Operador logístico"),
    PROVEEDOR("PROVISTO_POR", "Proveedor");

    private final String relacion;
    private final String etiqueta;

    RolTercero(String relacion, String etiqueta) {
        this.relacion = relacion;
        this.etiqueta = etiqueta;
    }

    /** Tipo de relación Tramo -> Tercero en Neo4j. Valor fijo, nunca proviene del usuario. */
    public String relacion() {
        return relacion;
    }

    public String etiqueta() {
        return etiqueta;
    }

    public static RolTercero desdeRelacion(String relacion) {
        return Arrays.stream(values()).filter(rol -> rol.relacion.equals(relacion)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Relación desconocida: " + relacion));
    }
}
