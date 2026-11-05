package com.uade.tpo.model.dto.analitica;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Datos de un envío leídos de PostgreSQL para combinarlos con MongoDB.
 * diasAtraso es positivo si el envío está atrasado: entregado después de lo
 * planificado, o todavía activo con la entrega planificada vencida. Es nulo
 * si no hay atraso o no hay fecha planificada.
 */
public record EnvioResumen(
        String idEnvio,
        int idCliente,
        String razonSocial,
        String origen,
        String origenPais,
        String destino,
        String destinoPais,
        String estado,
        String prioridad,
        LocalDate fechaCreacion,
        LocalDateTime entregaPlanificada,
        LocalDateTime entregaReal,
        BigDecimal diasAtraso
) {
    public String ruta() {
        return origen + " (" + origenPais + ") -> " + destino + " (" + destinoPais + ")";
    }

    public boolean demorado() {
        return "DEMORADO".equalsIgnoreCase(estado) || (diasAtraso != null && diasAtraso.signum() > 0);
    }
}
