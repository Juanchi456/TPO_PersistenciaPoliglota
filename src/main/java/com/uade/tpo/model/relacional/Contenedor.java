package com.uade.tpo.model.relacional;

public record Contenedor(
        String idContenedor,
        String codigoInternacional,
        String tipo,
        String capacidad,
        String estado
) {
}
