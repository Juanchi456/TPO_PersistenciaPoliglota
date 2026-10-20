package com.uade.tpo.model.documental;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Entidad GrupoDeTrabajo (Motor Documental - MongoDB).
 * Agrupa usuarios en canales colaborativos para coordinación logística.
 */
public class GrupoDeTrabajo {
    private String idGrupo;
    private String nombre;
    private String tipo; // 'Operaciones', 'SoporteTecnico', 'MonitoreoAduana'
    private List<Integer> integrantes = new ArrayList<>();
    private LocalDateTime fechaCreacion;

    public GrupoDeTrabajo() {
    }

    public GrupoDeTrabajo(String idGrupo, String nombre, String tipo, List<Integer> integrantes, LocalDateTime fechaCreacion) {
        this.idGrupo = idGrupo;
        this.nombre = nombre;
        this.tipo = tipo;
        this.integrantes = integrantes != null ? integrantes : new ArrayList<>();
        this.fechaCreacion = fechaCreacion;
    }

    public String getIdGrupo() {
        return idGrupo;
    }

    public void setIdGrupo(String idGrupo) {
        this.idGrupo = idGrupo;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getTipo() {
        return tipo;
    }

    public void setTipo(String tipo) {
        this.tipo = tipo;
    }

    public List<Integer> getIntegrantes() {
        return integrantes;
    }

    public void setIntegrantes(List<Integer> integrantes) {
        this.integrantes = integrantes;
    }

    public LocalDateTime getFechaCreacion() {
        return fechaCreacion;
    }

    public void setFechaCreacion(LocalDateTime fechaCreacion) {
        this.fechaCreacion = fechaCreacion;
    }

    @Override
    public String toString() {
        return "GrupoDeTrabajo{" +
                "idGrupo='" + idGrupo + '\'' +
                ", nombre='" + nombre + '\'' +
                ", tipo='" + tipo + '\'' +
                ", integrantes=" + integrantes.size() +
                '}';
    }
}
