package com.uade.tpo.model.dto.analitica;

import java.time.LocalDateTime;

/**
 * Alerta o incidente de MongoDB con su envío y fecha (hora local), para atribuirlo a un tramo.
 * tipo: variable de la regla (alertas) o tipo de incidente; detalle: valor o descripción.
 */
public record EventoMonitoreo(
        Clase clase,
        String id,
        String idEnvio,
        LocalDateTime fecha,
        String tipo,
        String severidad,
        String estado,
        String detalle
) {
    public enum Clase { ALERTA, INCIDENTE }

    /** Severidad ALTA o CRITICA. */
    public boolean grave() {
        return "ALTA".equalsIgnoreCase(severidad) || "CRITICA".equalsIgnoreCase(severidad);
    }

    /** Alerta ACTIVA o incidente ABIERTO / EN_TRATAMIENTO. */
    public boolean sinResolver() {
        return clase == Clase.ALERTA ? "ACTIVA".equalsIgnoreCase(estado)
                : "ABIERTO".equalsIgnoreCase(estado) || "EN_TRATAMIENTO".equalsIgnoreCase(estado);
    }
}
