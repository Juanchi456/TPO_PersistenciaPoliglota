package com.uade.tpo.model.documental;

import java.time.LocalDateTime;

/**
 * Entidad SensorIoT (Motor Documental - MongoDB).
 * Puede persistirse en colección propia o embeberse dentro de la lectura/contenedor.
 */
public class SensorIoT {
    private String idSensor;
    private String numeroSerie;
    private String tipo; // 'Temperatura', 'Humedad', 'GPS', 'Vibracion', 'Multisensor'
    private String fabricante;
    private String modelo;
    private LocalDateTime fechaInstalacion;
    private LocalDateTime fechaUltimaLectura;
    private String estado; // 'Activo', 'Inactivo', 'Calibracion', 'BateriaBaja'
    private Double bateriaActual;
    private String idContenedorAsociado;

    public SensorIoT() {
    }

    public SensorIoT(String idSensor, String tipo, String fabricante, LocalDateTime fechaInstalacion, String estado, String idContenedorAsociado) {
        this.idSensor = idSensor;
        this.tipo = tipo;
        this.fabricante = fabricante;
        this.fechaInstalacion = fechaInstalacion;
        this.estado = estado;
        this.idContenedorAsociado = idContenedorAsociado;
    }

    public String getNumeroSerie() {
        return numeroSerie;
    }

    public void setNumeroSerie(String numeroSerie) {
        this.numeroSerie = numeroSerie;
    }

    public String getModelo() {
        return modelo;
    }

    public void setModelo(String modelo) {
        this.modelo = modelo;
    }

    public LocalDateTime getFechaUltimaLectura() {
        return fechaUltimaLectura;
    }

    public void setFechaUltimaLectura(LocalDateTime fechaUltimaLectura) {
        this.fechaUltimaLectura = fechaUltimaLectura;
    }

    public Double getBateriaActual() {
        return bateriaActual;
    }

    public void setBateriaActual(Double bateriaActual) {
        this.bateriaActual = bateriaActual;
    }

    public String getIdSensor() {
        return idSensor;
    }

    public void setIdSensor(String idSensor) {
        this.idSensor = idSensor;
    }

    public String getTipo() {
        return tipo;
    }

    public void setTipo(String tipo) {
        this.tipo = tipo;
    }

    public String getFabricante() {
        return fabricante;
    }

    public void setFabricante(String fabricante) {
        this.fabricante = fabricante;
    }

    public LocalDateTime getFechaInstalacion() {
        return fechaInstalacion;
    }

    public void setFechaInstalacion(LocalDateTime fechaInstalacion) {
        this.fechaInstalacion = fechaInstalacion;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public String getIdContenedorAsociado() {
        return idContenedorAsociado;
    }

    public void setIdContenedorAsociado(String idContenedorAsociado) {
        this.idContenedorAsociado = idContenedorAsociado;
    }

    @Override
    public String toString() {
        return "SensorIoT{" +
                "idSensor='" + idSensor + '\'' +
                ", tipo='" + tipo + '\'' +
                ", estado='" + estado + '\'' +
                ", idContenedorAsociado='" + idContenedorAsociado + '\'' +
                '}';
    }
}
