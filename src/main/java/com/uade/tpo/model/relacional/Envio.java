package com.uade.tpo.model.relacional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record Envio(
        String idEnvio,
        Integer idCliente,
        String codigoSeguimiento,
        LocalDate fechaCreacion,
        LocalDateTime fechaDespachoPlanificada,
        LocalDateTime fechaDespachoReal,
        LocalDateTime fechaEntregaPlanificada,
        LocalDateTime fechaEntregaReal,
        String origen,
        String origenPais,
        String destino,
        String destinoPais,
        String estado,
        String prioridad,
        BigDecimal peso,
        BigDecimal volumen,
        BigDecimal costoTotal,
        LocalDateTime fechaUltimaActualizacion
) {
}
