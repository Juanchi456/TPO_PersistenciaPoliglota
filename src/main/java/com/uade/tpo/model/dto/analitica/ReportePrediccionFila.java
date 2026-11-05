package com.uade.tpo.model.dto.analitica;

/**
 * Predicción guardada en MongoDB junto con el estado actual del envío en
 * PostgreSQL. vigente = el envío sigue activo (no entregado ni cancelado).
 */
public record ReportePrediccionFila(PrediccionAtraso prediccion, EnvioResumen envio) {
    public boolean vigente() {
        return envio != null && !"ENTREGADO".equalsIgnoreCase(envio.estado())
                && !"CANCELADO".equalsIgnoreCase(envio.estado());
    }
}
