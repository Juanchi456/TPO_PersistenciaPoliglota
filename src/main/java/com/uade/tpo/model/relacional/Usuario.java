package com.uade.tpo.model.relacional;

import java.time.LocalDateTime;

/**
 * Entidad Usuario (Motor Relacional - PostgreSQL).
 * Representa usuarios de la plataforma asociados a un cliente y con un rol específico.
 */
public class Usuario {
    private Integer idUsuario;
    private Integer idCliente;
    private Integer idRol;
    private String nombre;
    private String apellido;
    private String email;
    private String contrasenaEncriptada;
    private LocalDateTime fechaRegistro;
    private String estado;

    public Usuario() {
    }

    public Usuario(Integer idUsuario, Integer idCliente, Integer idRol, String nombre, String apellido,
                   String email, String contrasenaEncriptada, LocalDateTime fechaRegistro, String estado) {
        this.idUsuario = idUsuario;
        this.idCliente = idCliente;
        this.idRol = idRol;
        this.nombre = nombre;
        this.apellido = apellido;
        this.email = email;
        this.contrasenaEncriptada = contrasenaEncriptada;
        this.fechaRegistro = fechaRegistro;
        this.estado = estado;
    }

    public Integer getIdUsuario() {
        return idUsuario;
    }

    public void setIdUsuario(Integer idUsuario) {
        this.idUsuario = idUsuario;
    }

    public Integer getIdCliente() {
        return idCliente;
    }

    public void setIdCliente(Integer idCliente) {
        this.idCliente = idCliente;
    }

    public Integer getIdRol() {
        return idRol;
    }

    public void setIdRol(Integer idRol) {
        this.idRol = idRol;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getApellido() {
        return apellido;
    }

    public void setApellido(String apellido) {
        this.apellido = apellido;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getContrasenaEncriptada() {
        return contrasenaEncriptada;
    }

    public void setContrasenaEncriptada(String contrasenaEncriptada) {
        this.contrasenaEncriptada = contrasenaEncriptada;
    }

    public LocalDateTime getFechaRegistro() {
        return fechaRegistro;
    }

    public void setFechaRegistro(LocalDateTime fechaRegistro) {
        this.fechaRegistro = fechaRegistro;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    @Override
    public String toString() {
        return "Usuario{" +
                "idUsuario=" + idUsuario +
                ", idCliente=" + idCliente +
                ", idRol=" + idRol +
                ", nombre='" + nombre + '\'' +
                ", apellido='" + apellido + '\'' +
                ", email='" + email + '\'' +
                ", estado='" + estado + '\'' +
                '}';
    }
}
