package com.uade.tpo.model.relacional;

import java.time.LocalDateTime;

public record ReglaMonitoreo(
        String idRegla,
        String tipoSensor,
        String variable,
        String operador,
        Double valorUmbral,
        String unidad,
        String severidad,
        String estado,
        LocalDateTime fechaVigenciaDesde,
        LocalDateTime fechaVigenciaHasta
) {
}
