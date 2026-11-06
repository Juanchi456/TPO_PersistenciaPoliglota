package com.uade.tpo.model.dto.analitica;

import java.util.List;

/**
 * Seguimiento de un envío por tramos. ultimaUbicacion es nula si no hay lecturas
 * GPS del envío; idTramoUbicacion es nulo si la posición no cae en ningún tramo
 * con salida real. incidentesSinTramo cuenta incidentes fuera de toda ventana de tramo.
 */
public record SeguimientoEnvio(
        EnvioResumen envio,
        List<SeguimientoTramo> tramos,
        UbicacionGps ultimaUbicacion,
        String idTramoUbicacion,
        long incidentesSinTramo
) {
    public SeguimientoEnvio {
        tramos = List.copyOf(tramos);
    }
}
