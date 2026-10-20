package com.uade.tpo.model.grafo;

/**
 * Nodo Vehiculo (Motor de Grafos - Neo4j).
 * Modela el medio de locomoción física (barco, avión, camión, tren) que transporta el contenedor.
 */
public class NodoVehiculo {
    private String idVehiculo;
    private String tipo; // 'Camión Articulado', 'Buque Portacontenedores', 'Avión de Carga', 'Tren'
    private String identificacion; // Patente, matrícula o código IMO
    private String empresaOperadora;
    private String estado; // 'Activo', 'En Mantenimiento', 'Inactivo'

    public NodoVehiculo() {
    }

    public NodoVehiculo(String idVehiculo, String tipo, String identificacion, String empresaOperadora, String estado) {
        this.idVehiculo = idVehiculo;
        this.tipo = tipo;
        this.identificacion = identificacion;
        this.empresaOperadora = empresaOperadora;
        this.estado = estado;
    }

    public String getIdVehiculo() {
        return idVehiculo;
    }

    public void setIdVehiculo(String idVehiculo) {
        this.idVehiculo = idVehiculo;
    }

    public String getTipo() {
        return tipo;
    }

    public void setTipo(String tipo) {
        this.tipo = tipo;
    }

    public String getIdentificacion() {
        return identificacion;
    }

    public void setIdentificacion(String identificacion) {
        this.identificacion = identificacion;
    }

    public String getEmpresaOperadora() {
        return empresaOperadora;
    }

    public void setEmpresaOperadora(String empresaOperadora) {
        this.empresaOperadora = empresaOperadora;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    @Override
    public String toString() {
        return "(:Vehiculo {idVehiculo='" + idVehiculo + "', tipo='" + tipo + "', id='" + identificacion + "'})";
    }
}
