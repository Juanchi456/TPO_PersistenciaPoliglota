package com.uade.tpo.model.dto.analitica;

import java.util.List;

/**
 * Vínculo de la red de relaciones visto desde un extremo: los terceros de un
 * cliente o los clientes de un tercero, con los envíos y tramos que comparten.
 */
public record VinculoRed(
        int id,
        String nombre,
        RolTercero rol,
        long envios,
        long tramos,
        List<String> idsEnvio
) {
}
