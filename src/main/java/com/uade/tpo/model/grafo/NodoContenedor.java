package com.uade.tpo.model.grafo;

/**
 * Nodo Contenedor (Motor de Grafos - Neo4j).
 * Modela el contenedor de carga marítimo/terrestre asignado al envío.
 */
public class NodoContenedor {
    private String idContenedor;
    private String codigoInternacional;
    private String tipo; // 'Refrigerado', 'Dry Cargo', 'Open Top', 'Tanque'
    private String capacidad; // '20ft', '40ft', '40ft HC'
    private String estado; // 'En tránsito', 'En puerto', 'Disponible'

    public NodoContenedor() {
    }

    public NodoContenedor(String idContenedor, String codigoInternacional, String tipo, String capacidad, String estado) {
        this.idContenedor = idContenedor;
        this.codigoInternacional = codigoInternacional;
        this.tipo = tipo;
        this.capacidad = capacidad;
        this.estado = estado;
    }

    public String getIdContenedor() {
        return idContenedor;
    }

    public void setIdContenedor(String idContenedor) {
        this.idContenedor = idContenedor;
    }

    public String getCodigoInternacional() {
        return codigoInternacional;
    }

    public void setCodigoInternacional(String codigoInternacional) {
        this.codigoInternacional = codigoInternacional;
    }

    public String getTipo() {
        return tipo;
    }

    public void setTipo(String tipo) {
        this.tipo = tipo;
    }

    public String getCapacidad() {
        return capacidad;
    }

    public void setCapacidad(String capacidad) {
        this.capacidad = capacidad;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    @Override
    public String toString() {
        return "(:Contenedor {idContenedor='" + idContenedor + "', codigo='" + codigoInternacional + "', tipo='" + tipo + "'})";
    }
}
