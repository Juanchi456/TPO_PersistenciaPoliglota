package com.uade.tpo.model.grafo;

import java.time.LocalDateTime;
import java.math.BigDecimal;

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
    private LocalDateTime fechaSalidaReal;
    private LocalDateTime fechaLlegadaReal;
    private Integer orden;
    private String estado;
    private String idOperadorLogistico;
    private String idProveedor;
    private String idVehiculo;
    private BigDecimal costo;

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

    public LocalDateTime getFechaSalidaReal() { return fechaSalidaReal; }
    public void setFechaSalidaReal(LocalDateTime value) { this.fechaSalidaReal = value; }
    public LocalDateTime getFechaLlegadaReal() { return fechaLlegadaReal; }
    public void setFechaLlegadaReal(LocalDateTime value) { this.fechaLlegadaReal = value; }
    public Integer getOrden() { return orden; }
    public void setOrden(Integer orden) { this.orden = orden; }
    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }
    public String getIdOperadorLogistico() { return idOperadorLogistico; }
    public void setIdOperadorLogistico(String value) { this.idOperadorLogistico = value; }
    public String getIdProveedor() { return idProveedor; }
    public void setIdProveedor(String value) { this.idProveedor = value; }
    public String getIdVehiculo() { return idVehiculo; }
    public void setIdVehiculo(String value) { this.idVehiculo = value; }
    public BigDecimal getCosto() { return costo; }
    public void setCosto(BigDecimal costo) { this.costo = costo; }

    @Override
    public String toString() {
        return "(:Tramo {idTramo='" + idTramo + "', medioTransporte='"
                + medioTransporte + "', fechaSalida='" + fechaSalida + "'})";
    }
}
