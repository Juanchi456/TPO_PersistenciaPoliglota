package com.uade.tpo.model.documental;

import java.time.LocalDateTime;

/**
 * Entidad Alerta (Motor Documental - MongoDB).
 * Generada automáticamente ante disparos de umbrales en sensores o eventos anómalos.
 */
public class Alerta {
    private String idAlerta;
    private String idSensor;
    private String idEvento;
    private String idEnvio;
    private String idContenedor;
    private String idIncidente;
    private String tipo; // 'TemperaturaExcedida', 'BateriaCritica', 'ImpactoFuerte', 'DesvioRuta'
    private LocalDateTime fecha;
    private String estado; // 'Activa', 'Reconocida', 'Resuelta', 'Expirada'
    private Double valorObservado;
    private Double umbral;
    private Integer versionRegla;

    public Alerta() {
    }

    public Alerta(String idAlerta, String idSensor, String idEvento, String tipo, LocalDateTime fecha, String estado) {
        this.idAlerta = idAlerta;
        this.idSensor = idSensor;
        this.idEvento = idEvento;
        this.tipo = tipo;
        this.fecha = fecha;
        this.estado = estado;
    }

    public String getIdAlerta() {
        return idAlerta;
    }

    public void setIdAlerta(String idAlerta) {
        this.idAlerta = idAlerta;
    }

    public String getIdSensor() {
        return idSensor;
    }

    public void setIdSensor(String idSensor) {
        this.idSensor = idSensor;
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

    public String getIdContenedor() {
        return idContenedor;
    }

    public void setIdContenedor(String idContenedor) {
        this.idContenedor = idContenedor;
    }

    public String getIdIncidente() {
        return idIncidente;
    }

    public void setIdIncidente(String idIncidente) {
        this.idIncidente = idIncidente;
    }

    public String getTipo() {
        return tipo;
    }

    public void setTipo(String tipo) {
        this.tipo = tipo;
    }

    public LocalDateTime getFecha() {
        return fecha;
    }

    public void setFecha(LocalDateTime fecha) {
        this.fecha = fecha;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public Double getValorObservado() {
        return valorObservado;
    }

    public void setValorObservado(Double valorObservado) {
        this.valorObservado = valorObservado;
    }

    public Double getUmbral() {
        return umbral;
    }

    public void setUmbral(Double umbral) {
        this.umbral = umbral;
    }

    public Integer getVersionRegla() {
        return versionRegla;
    }

    public void setVersionRegla(Integer versionRegla) {
        this.versionRegla = versionRegla;
    }

    @Override
    public String toString() {
        return "Alerta{" +
                "idAlerta='" + idAlerta + '\'' +
                ", idSensor='" + idSensor + '\'' +
                ", tipo='" + tipo + '\'' +
                ", fecha=" + fecha +
                ", estado='" + estado + '\'' +
                '}';
    }
}
