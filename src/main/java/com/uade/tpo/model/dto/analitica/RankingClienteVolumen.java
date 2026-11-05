package com.uade.tpo.model.dto.analitica;

import java.math.BigDecimal;

/** Fila del ranking de clientes por volumen transportado (envíos no cancelados). */
public record RankingClienteVolumen(
        int posicion,
        int idCliente,
        String razonSocial,
        long envios,
        long contenedores,
        BigDecimal pesoTotal,
        BigDecimal volumenTotal
) {
    public RankingClienteVolumen conPosicion(int nuevaPosicion) {
        return new RankingClienteVolumen(nuevaPosicion, idCliente, razonSocial, envios, contenedores,
                pesoTotal, volumenTotal);
    }
}
