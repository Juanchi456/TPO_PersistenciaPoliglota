package com.uade.tpo.model.documental;

import java.time.LocalDateTime;

/**
 * Entidad Mensaje (Motor Documental - MongoDB / Colección Chats).
 * Modela mensajes de mensajería privada o grupal entre operadores logísticos y clientes.
 */
public class Mensaje {
    private String idMensaje;
    private Integer idRemitente;
    private Integer idDestinatario;
    private String tipoDestinatario; // CLIENTE, PROVEEDOR u OPERADOR_LOGISTICO
    private String idEnvio;
    private String idGrupo;
    private String tipo; // 'Privado', 'Grupal'
    private LocalDateTime fecha;
    private String contenido;
    private String estado; // 'Enviado', 'Entregado', 'Leido'

    public Mensaje() {
    }

    public Mensaje(String idMensaje, Integer idRemitente, Integer idDestinatario, String idGrupo,
                   String tipo, LocalDateTime fecha, String contenido, String estado) {
        this.idMensaje = idMensaje;
        this.idRemitente = idRemitente;
        this.idDestinatario = idDestinatario;
        this.idGrupo = idGrupo;
        this.tipo = tipo;
        this.fecha = fecha;
        this.contenido = contenido;
        this.estado = estado;
    }

    public String getIdMensaje() {
        return idMensaje;
    }

    public void setIdMensaje(String idMensaje) {
        this.idMensaje = idMensaje;
    }

    public Integer getIdRemitente() {
        return idRemitente;
    }

    public void setIdRemitente(Integer idRemitente) {
        this.idRemitente = idRemitente;
    }

    public Integer getIdDestinatario() {
        return idDestinatario;
    }

    public void setIdDestinatario(Integer idDestinatario) {
        this.idDestinatario = idDestinatario;
    }

    public String getTipoDestinatario() {
        return tipoDestinatario;
    }

    public void setTipoDestinatario(String tipoDestinatario) {
        this.tipoDestinatario = tipoDestinatario;
    }

    public String getIdEnvio() {
        return idEnvio;
    }

    public void setIdEnvio(String idEnvio) {
        this.idEnvio = idEnvio;
    }

    public String getIdGrupo() {
        return idGrupo;
    }

    public void setIdGrupo(String idGrupo) {
        this.idGrupo = idGrupo;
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

    public String getContenido() {
        return contenido;
    }

    public void setContenido(String contenido) {
        this.contenido = contenido;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    @Override
    public String toString() {
        return "Mensaje{" +
                "idMensaje='" + idMensaje + '\'' +
                ", idRemitente=" + idRemitente +
                ", tipo='" + tipo + '\'' +
                ", fecha=" + fecha +
                ", contenido='" + contenido + '\'' +
                '}';
    }
}
