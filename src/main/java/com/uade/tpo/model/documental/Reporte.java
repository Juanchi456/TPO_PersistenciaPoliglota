package com.uade.tpo.model.documental;

import java.time.LocalDateTime;

/**
 * Entidad Reporte (Motor Documental - MongoDB / Colección Reportes).
 * Almacena el resultado y contenido estructurado de reportes operativos y analíticos.
 */
public class Reporte {
    private String idReporte;
    private Integer idUsuario;
    private String tipo; // 'Operativo', 'Analitico', 'Demoras', 'Costos'
    private LocalDateTime fechaYHora;
    private LocalDateTime fechaGeneracion;
    private String formato; // 'JSON', 'TEXT', 'CSV'
    private String estado; // 'Generado', 'Pendiente', 'Archivado'
    private String contenido; // Formato JSON o texto del reporte generado
    private String idSolicitud;
    private String parametros;

    public Reporte() {
    }

    public Reporte(String idReporte, Integer idUsuario, String tipo, LocalDateTime fechaYHora,
                   LocalDateTime fechaGeneracion, String formato, String estado, String contenido) {
        this.idReporte = idReporte;
        this.idUsuario = idUsuario;
        this.tipo = tipo;
        this.fechaYHora = fechaYHora;
        this.fechaGeneracion = fechaGeneracion;
        this.formato = formato;
        this.estado = estado;
        this.contenido = contenido;
    }

    public String getIdReporte() {
        return idReporte;
    }

    public void setIdReporte(String idReporte) {
        this.idReporte = idReporte;
    }

    public Integer getIdUsuario() {
        return idUsuario;
    }

    public void setIdUsuario(Integer idUsuario) {
        this.idUsuario = idUsuario;
    }

    public String getTipo() {
        return tipo;
    }

    public void setTipo(String tipo) {
        this.tipo = tipo;
    }

    public LocalDateTime getFechaYHora() {
        return fechaYHora;
    }

    public void setFechaYHora(LocalDateTime fechaYHora) {
        this.fechaYHora = fechaYHora;
    }

    public LocalDateTime getFechaGeneracion() {
        return fechaGeneracion;
    }

    public void setFechaGeneracion(LocalDateTime fechaGeneracion) {
        this.fechaGeneracion = fechaGeneracion;
    }

    public String getFormato() {
        return formato;
    }

    public void setFormato(String formato) {
        this.formato = formato;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public String getContenido() {
        return contenido;
    }

    public void setContenido(String contenido) {
        this.contenido = contenido;
    }

    public String getIdSolicitud() {
        return idSolicitud;
    }

    public void setIdSolicitud(String idSolicitud) {
        this.idSolicitud = idSolicitud;
    }

    public String getParametros() {
        return parametros;
    }

    public void setParametros(String parametros) {
        this.parametros = parametros;
    }

    @Override
    public String toString() {
        return "Reporte{" +
                "idReporte='" + idReporte + '\'' +
                ", tipo='" + tipo + '\'' +
                ", idUsuario=" + idUsuario +
                ", fechaGeneracion=" + fechaGeneracion +
                ", estado='" + estado + '\'' +
                '}';
    }
}
