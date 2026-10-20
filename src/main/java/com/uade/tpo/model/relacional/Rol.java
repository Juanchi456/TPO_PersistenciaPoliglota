package com.uade.tpo.model.relacional;

/**
 * Entidad Rol (Motor Relacional - PostgreSQL).
 * Representa los niveles de permisos asignables a los usuarios del sistema.
 */
public class Rol {
    private Integer idRol;
    private String descripcion;
    private Integer nivelPermisos;
    private String estado;

    public Rol() {
    }

    public Rol(Integer idRol, String descripcion, Integer nivelPermisos, String estado) {
        this.idRol = idRol;
        this.descripcion = descripcion;
        this.nivelPermisos = nivelPermisos;
        this.estado = estado;
    }

    public Integer getIdRol() {
        return idRol;
    }

    public void setIdRol(Integer idRol) {
        this.idRol = idRol;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public Integer getNivelPermisos() {
        return nivelPermisos;
    }

    public void setNivelPermisos(Integer nivelPermisos) {
        this.nivelPermisos = nivelPermisos;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    @Override
    public String toString() {
        return "Rol{" +
                "idRol=" + idRol +
                ", descripcion='" + descripcion + '\'' +
                ", nivelPermisos=" + nivelPermisos +
                ", estado='" + estado + '\'' +
                '}';
    }
}
