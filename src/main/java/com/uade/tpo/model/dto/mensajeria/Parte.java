package com.uade.tpo.model.dto.mensajeria;

/** Cliente, proveedor u operador leído de PostgreSQL. */
public record Parte(TipoParte tipo, int id, String nombre, String estado) {
    public boolean activa() {
        return "ACTIVO".equalsIgnoreCase(estado);
    }

    public String descripcion() {
        return tipo.etiqueta() + " " + id + " - " + nombre;
    }
}
