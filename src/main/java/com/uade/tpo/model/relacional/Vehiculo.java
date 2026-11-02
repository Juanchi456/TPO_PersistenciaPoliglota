package com.uade.tpo.model.relacional;

public record Vehiculo(
        String idVehiculo,
        String tipo,
        String identificacion,
        Integer idEmpresaOperadora,
        String estado
) {
}
