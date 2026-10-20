package com.uade.tpo.model.grafo;

/**
 * Nodo Cliente (Motor de Grafos - Neo4j).
 * Modela el actor que solicita envíos en la red logística.
 */
public class NodoCliente {
    private Integer idCliente;
    private String razonSocial;
    private String cuit;

    public NodoCliente() {
    }

    public NodoCliente(Integer idCliente, String razonSocial, String cuit) {
        this.idCliente = idCliente;
        this.razonSocial = razonSocial;
        this.cuit = cuit;
    }

    public Integer getIdCliente() {
        return idCliente;
    }

    public void setIdCliente(Integer idCliente) {
        this.idCliente = idCliente;
    }

    public String getRazonSocial() {
        return razonSocial;
    }

    public void setRazonSocial(String razonSocial) {
        this.razonSocial = razonSocial;
    }

    public String getCuit() {
        return cuit;
    }

    public void setCuit(String cuit) {
        this.cuit = cuit;
    }

    @Override
    public String toString() {
        return "(:Cliente {idCliente=" + idCliente + ", razonSocial='" + razonSocial + '\'' + "})";
    }
}
