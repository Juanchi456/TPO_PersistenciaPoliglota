package com.uade.tpo.model.grafo;

import java.time.LocalDateTime;

/**
 * Nodo Tramo (Motor de Grafos - Neo4j).
 * Representa una etapa del recorrido de un envio y conecta su ubicacion
 * de origen, ubicacion de destino y vehiculo asignado.
 */
public class NodoTramo {
    private String idTramo;
    private String medioTransporte; // 'Terrestre', 'Maritimo', 'Aereo', 'Ferroviario'
    private LocalDateTime fechaSalida;
    private LocalDateTime fechaLlegadaEstimada;

    public NodoTramo() {
    }

    public NodoTramo(String idTramo, String medioTransporte,
                     LocalDateTime fechaSalida, LocalDateTime fechaLlegadaEstimada) {
        this.idTramo = idTramo;
        this.medioTransporte = medioTransporte;
        this.fechaSalida = fechaSalida;
        this.fechaLlegadaEstimada = fechaLlegadaEstimada;
    }

    public String getIdTramo() {
        return idTramo;
    }

    public void setIdTramo(String idTramo) {
        this.idTramo = idTramo;
    }

    public String getMedioTransporte() {
        return medioTransporte;
    }

    public void setMedioTransporte(String medioTransporte) {
        this.medioTransporte = medioTransporte;
    }

    public LocalDateTime getFechaSalida() {
        return fechaSalida;
    }

    public void setFechaSalida(LocalDateTime fechaSalida) {
        this.fechaSalida = fechaSalida;
    }

    public LocalDateTime getFechaLlegadaEstimada() {
        return fechaLlegadaEstimada;
    }

    public void setFechaLlegadaEstimada(LocalDateTime fechaLlegadaEstimada) {
        this.fechaLlegadaEstimada = fechaLlegadaEstimada;
    }

    @Override
    public String toString() {
        return "(:Tramo {idTramo='" + idTramo + "', medioTransporte='"
                + medioTransporte + "', fechaSalida='" + fechaSalida + "'})";
    }
}
