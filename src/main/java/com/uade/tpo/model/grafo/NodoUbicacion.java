package com.uade.tpo.model.grafo;

/**
 * Nodo Ubicacion (Motor de Grafos - Neo4j).
 * Modela puertos, aeropuertos, centros de distribución o terminales de escala.
 */
public class NodoUbicacion {
    private String nombre;
    private String pais;

    public NodoUbicacion() {
    }

    public NodoUbicacion(String nombre, String pais) {
        this.nombre = nombre;
        this.pais = pais;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getPais() {
        return pais;
    }

    public void setPais(String pais) {
        this.pais = pais;
    }

    @Override
    public String toString() {
        return "(:Ubicacion {nombre='" + nombre + "', pais='" + pais + "'})";
    }
}
