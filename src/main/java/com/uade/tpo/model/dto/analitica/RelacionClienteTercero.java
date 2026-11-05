package com.uade.tpo.model.dto.analitica;

/** Arista agregada cliente -> tercero de la red, con su peso en envíos y tramos. */
public record RelacionClienteTercero(
        int idCliente,
        String cliente,
        int idTercero,
        String tercero,
        RolTercero rol,
        long envios,
        long tramos
) {
}
