package com.uade.tpo.model.documental;

import java.time.LocalDateTime;

/**
 * Entidad Incidente (Motor Documental - MongoDB).
 * Registra anomalías o problemas ocurridos durante el trayecto de un envío.
 */
public class Incidente {
    private String idIncidente;
    private String idEnvio;
    private String tipo; // 'Mecanico', 'Climatico', 'Seguridad', 'CadenaDeFrio', 'Aduana'
    private String severidad; // 'Baja', 'Media', 'Alta', 'Critica'
    private String estado; // 'Abierto', 'En Tratamiento', 'Resuelto', 'Cerrado'
    private String descripcion;
    private LocalDateTime fecha;

    public Incidente() {
    }

    public Incidente(String idIncidente, String idEnvio, String tipo, String severidad, String estado, String descripcion, LocalDateTime fecha) {
        this.idIncidente = idIncidente;
        this.idEnvio = idEnvio;
        this.tipo = tipo;
        this.severidad = severidad;
        this.estado = estado;
        this.descripcion = descripcion;
        this.fecha = fecha;
    }

    public String getIdIncidente() {
        return idIncidente;
    }

    public void setIdIncidente(String idIncidente) {
        this.idIncidente = idIncidente;
    }

    public String getIdEnvio() {
        return idEnvio;
    }

    public void setIdEnvio(String idEnvio) {
        this.idEnvio = idEnvio;
    }

    public String getTipo() {
        return tipo;
    }

    public void setTipo(String tipo) {
        this.tipo = tipo;
    }

    public String getSeveridad() {
        return severidad;
    }

    public void setSeveridad(String severidad) {
        this.severidad = severidad;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public LocalDateTime getFecha() {
        return fecha;
    }

    public void setFecha(LocalDateTime fecha) {
        this.fecha = fecha;
    }

    @Override
    public String toString() {
        return "Incidente{" +
                "idIncidente='" + idIncidente + '\'' +
                ", idEnvio='" + idEnvio + '\'' +
                ", tipo='" + tipo + '\'' +
                ", severidad='" + severidad + '\'' +
                ", estado='" + estado + '\'' +
                ", fecha=" + fecha +
                '}';
    }
}
