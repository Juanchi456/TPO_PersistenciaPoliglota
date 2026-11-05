package com.uade.tpo.model.dto.analitica;

/**
 * Anomalía de temperatura enriquecida con PostgreSQL (tipo de contenedor y
 * envío) y con las alertas de MongoDB. alertadaPorRegla indica si la lectura ya
 * generó una alerta por una regla de umbral fijo.
 */
public record AnomaliaTemperatura(
        LecturaAnomala lectura,
        String tipoContenedor,
        EnvioResumen envio,
        boolean alertadaPorRegla
) {
}
