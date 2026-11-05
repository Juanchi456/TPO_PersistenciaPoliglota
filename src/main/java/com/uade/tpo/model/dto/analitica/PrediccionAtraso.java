package com.uade.tpo.model.dto.analitica;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Predicción fija de atraso de un envío activo (modelo "FIJO-v1"):
 * <pre>
 * riesgoHistorico   = atrasados / entregados (cliente + país; o país si hay menos de 2 casos)
 * riesgoOperativo   = min(1, incidentesSinResolver * 0.2)
 * probabilidad      = min(1, 0.7 * riesgoHistorico + 0.3 * riesgoOperativo)
 * </pre>
 * Si el envío ya está demorado la probabilidad es 1.
 */
public record PrediccionAtraso(
        String idEnvio,
        int idCliente,
        String destinoPais,
        BaseHistorica base,
        long casosHistoricos,
        long atrasosHistoricos,
        BigDecimal riesgoHistorico,
        long incidentesSinResolver,
        BigDecimal riesgoOperativo,
        BigDecimal probabilidad,
        NivelRiesgo nivel,
        LocalDateTime fechaCalculo
) {
    public static final String MODELO = "FIJO-v1";
}
