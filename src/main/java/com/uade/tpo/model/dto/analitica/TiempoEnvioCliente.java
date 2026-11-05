package com.uade.tpo.model.dto.analitica;

import java.math.BigDecimal;

/**
 * Tiempos de envío de un cliente, en días, medidos desde el despacho real
 * hasta la entrega real de los envíos entregados.
 */
public record TiempoEnvioCliente(
        int idCliente,
        String razonSocial,
        long entregados,
        BigDecimal minimoDias,
        BigDecimal maximoDias,
        BigDecimal promedioDias,
        String envioMasRapido,
        String envioMasLento
) {
}
