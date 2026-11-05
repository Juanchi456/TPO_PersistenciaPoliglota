package com.uade.tpo.model.dto.analitica;

import java.util.function.Function;

/** Dimensiones para el promedio de incidentes por envío. */
public enum DimensionIncidentes {
    PAIS_DESTINO("País de destino", EnvioResumen::destinoPais),
    ESTADO("Estado del envío", EnvioResumen::estado),
    CLIENTE("Cliente", envio -> envio.idCliente() + " - " + envio.razonSocial());

    private final String etiqueta;
    private final Function<EnvioResumen, String> clave;

    DimensionIncidentes(String etiqueta, Function<EnvioResumen, String> clave) {
        this.etiqueta = etiqueta;
        this.clave = clave;
    }

    public String etiqueta() {
        return etiqueta;
    }

    public String clave(EnvioResumen envio) {
        return clave.apply(envio);
    }
}
