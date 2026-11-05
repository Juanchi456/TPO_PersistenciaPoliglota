package com.uade.tpo.model.dto.analitica;

import java.math.BigDecimal;

/** Reportes que el cliente puede solicitar sobre sus propios envíos, con su tarifa fija. */
public enum TipoReporteFacturable {
    OPERATIVO_ENVIOS("Reporte operativo de envíos por país", new BigDecimal("150.00")),
    GASTO_MENSUAL("Reporte de gasto mensual", new BigDecimal("50.00")),
    PREDICTIVO_ATRASOS("Reporte predictivo de atrasos y riesgos", new BigDecimal("200.00"));

    private final String descripcion;
    private final BigDecimal tarifa;

    TipoReporteFacturable(String descripcion, BigDecimal tarifa) {
        this.descripcion = descripcion;
        this.tarifa = tarifa;
    }

    public String descripcion() {
        return descripcion;
    }

    public BigDecimal tarifa() {
        return tarifa;
    }
}
