package com.uade.tpo.model.dto.mensajeria;

/** Partes con las que la empresa puede conversar. Nunca se comunican entre sí. */
public enum TipoParte {
    CLIENTE("Cliente"),
    PROVEEDOR("Proveedor"),
    OPERADOR_LOGISTICO("Operador logístico");

    private final String etiqueta;

    TipoParte(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String etiqueta() {
        return etiqueta;
    }
}
