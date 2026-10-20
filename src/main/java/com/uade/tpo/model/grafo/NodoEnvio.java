package com.uade.tpo.model.grafo;

import java.time.LocalDate;

/**
 * Nodo Envio (Motor de Grafos - Neo4j).
 * Punto central del grafo que vincula Cliente, Contenedor y Tramos de viaje.
 */
public class NodoEnvio {
    private String idEnvio;
    private LocalDate fechaCreacion;
    private String origen;
    private String destino;
    private String estado; // 'Pendiente', 'En tránsito', 'Entregado', 'Demorado'
    private String prioridad; // 'Normal', 'Alta', 'Urgente'

    public NodoEnvio() {
    }

    public NodoEnvio(String idEnvio, LocalDate fechaCreacion, String origen, String destino, String estado, String prioridad) {
        this.idEnvio = idEnvio;
        this.fechaCreacion = fechaCreacion;
        this.origen = origen;
        this.destino = destino;
        this.estado = estado;
        this.prioridad = prioridad;
    }

    public String getIdEnvio() {
        return idEnvio;
    }

    public void setIdEnvio(String idEnvio) {
        this.idEnvio = idEnvio;
    }

    public LocalDate getFechaCreacion() {
        return fechaCreacion;
    }

    public void setFechaCreacion(LocalDate fechaCreacion) {
        this.fechaCreacion = fechaCreacion;
    }

    public String getOrigen() {
        return origen;
    }

    public void setOrigen(String origen) {
        this.origen = origen;
    }

    public String getDestino() {
        return destino;
    }

    public void setDestino(String destino) {
        this.destino = destino;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public String getPrioridad() {
        return prioridad;
    }

    public void setPrioridad(String prioridad) {
        this.prioridad = prioridad;
    }

    @Override
    public String toString() {
        return "(:Envio {idEnvio='" + idEnvio + "', origen='" + origen + "', destino='" + destino + "', estado='" + estado + "'})";
    }
}
