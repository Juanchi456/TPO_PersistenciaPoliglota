package com.uade.tpo.model.relacional;

/**
 * Parte comercial del sistema. Un tercero puede tener uno o varios roles
 * (CLIENTE, PROVEEDOR u OPERADOR_LOGISTICO).
 */
public record Tercero(
        Integer idTercero,
        String tipoPersona,
        String razonSocial,
        String cuit,
        String email,
        String telefono,
        String direccion,
        String pais,
        String estado
) {
}
