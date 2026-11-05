package com.uade.tpo.model.dto.analitica;

import java.util.List;

/**
 * Par de clientes conectados en la red porque sus envíos usan al menos un
 * mismo operador logístico o proveedor (camino de dos saltos por un tercero).
 */
public record ClientesConectados(
        int idClienteA,
        String clienteA,
        int idClienteB,
        String clienteB,
        List<String> tercerosEnComun
) {
}
