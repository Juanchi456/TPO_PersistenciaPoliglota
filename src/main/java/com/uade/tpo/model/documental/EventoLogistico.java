package com.uade.tpo.model.documental;

import java.time.LocalDateTime;

/**
 * Entidad EventoLogistico (Motor Documental - MongoDB).
 * Registra hitos operativos y eventos de transporte asociados a un envío.
 */
public class EventoLogistico {
    private String idEvento;
    private String idEnvio;
    private LocalDateTime fechaYHora;
    private String tipoEvento; // 'Partida', 'Llegada', 'InspeccionAduanera', 'Transbordo', 'Entrega'
    private String ubicacion;
    private String pais;
    private PosicionGps posicion;
    private String descripcion;
    private Integer retrasoMinutos;
    private String tipoRegistro; // 'Operativo', 'Alerta', 'Incidente'

    public EventoLogistico() {
    }

    public EventoLogistico(String idEvento, String idEnvio, LocalDateTime fechaYHora, String tipoEvento,
                           String ubicacion, String descripcion, Integer retrasoMinutos, String tipoRegistro) {
        this.idEvento = idEvento;
        this.idEnvio = idEnvio;
        this.fechaYHora = fechaYHora;
        this.tipoEvento = tipoEvento;
        this.ubicacion = ubicacion;
        this.descripcion = descripcion;
        this.retrasoMinutos = retrasoMinutos;
        this.tipoRegistro = tipoRegistro;
    }

    public String getIdEvento() {
        return idEvento;
    }

    public void setIdEvento(String idEvento) {
        this.idEvento = idEvento;
    }

    public String getIdEnvio() {
        return idEnvio;
    }

    public void setIdEnvio(String idEnvio) {
        this.idEnvio = idEnvio;
    }

    public LocalDateTime getFechaYHora() {
        return fechaYHora;
    }

    public void setFechaYHora(LocalDateTime fechaYHora) {
        this.fechaYHora = fechaYHora;
    }

    public String getTipoEvento() {
        return tipoEvento;
    }

    public void setTipoEvento(String tipoEvento) {
        this.tipoEvento = tipoEvento;
    }

    public String getUbicacion() {
        return ubicacion;
    }

    public void setUbicacion(String ubicacion) {
        this.ubicacion = ubicacion;
    }

    public String getPais() {
        return pais;
    }

    public void setPais(String pais) {
        this.pais = pais;
    }

    public PosicionGps getPosicion() {
        return posicion;
    }

    public void setPosicion(PosicionGps posicion) {
        this.posicion = posicion;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public Integer getRetrasoMinutos() {
        return retrasoMinutos;
    }

    public void setRetrasoMinutos(Integer retrasoMinutos) {
        this.retrasoMinutos = retrasoMinutos;
    }

    public String getTipoRegistro() {
        return tipoRegistro;
    }

    public void setTipoRegistro(String tipoRegistro) {
        this.tipoRegistro = tipoRegistro;
    }

    @Override
    public String toString() {
        return "EventoLogistico{" +
                "idEvento='" + idEvento + '\'' +
                ", idEnvio='" + idEnvio + '\'' +
                ", fechaYHora=" + fechaYHora +
                ", tipoEvento='" + tipoEvento + '\'' +
                ", ubicacion='" + ubicacion + '\'' +
                ", retrasoMinutos=" + retrasoMinutos +
                '}';
    }
}
