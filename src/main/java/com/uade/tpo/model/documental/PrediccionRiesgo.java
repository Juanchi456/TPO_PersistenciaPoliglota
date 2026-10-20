package com.uade.tpo.model.documental;

import java.time.LocalDateTime;

/**
 * Entidad PrediccionRiesgo (Motor Documental - MongoDB / Colección PrediccionesRiesgo).
 * Modela el análisis predictivo de demoras y contingencias climáticas u operativas.
 */
public class PrediccionRiesgo {
    private String idPrediccion;
    private String idEnvio;
    private Double riesgoClimatico; // Escala 0.0 a 1.0
    private Double riesgoOperativo; // Escala 0.0 a 1.0
    private LocalDateTime fechaCalculo;
    private Double probabilidadDemora; // 0.0 a 1.0 o porcentaje

    public PrediccionRiesgo() {
    }

    public PrediccionRiesgo(String idPrediccion, String idEnvio, Double riesgoClimatico,
                            Double riesgoOperativo, LocalDateTime fechaCalculo, Double probabilidadDemora) {
        this.idPrediccion = idPrediccion;
        this.idEnvio = idEnvio;
        this.riesgoClimatico = riesgoClimatico;
        this.riesgoOperativo = riesgoOperativo;
        this.fechaCalculo = fechaCalculo;
        this.probabilidadDemora = probabilidadDemora;
    }

    public String getIdPrediccion() {
        return idPrediccion;
    }

    public void setIdPrediccion(String idPrediccion) {
        this.idPrediccion = idPrediccion;
    }

    public String getIdEnvio() {
        return idEnvio;
    }

    public void setIdEnvio(String idEnvio) {
        this.idEnvio = idEnvio;
    }

    public Double getRiesgoClimatico() {
        return riesgoClimatico;
    }

    public void setRiesgoClimatico(Double riesgoClimatico) {
        this.riesgoClimatico = riesgoClimatico;
    }

    public Double getRiesgoOperativo() {
        return riesgoOperativo;
    }

    public void setRiesgoOperativo(Double riesgoOperativo) {
        this.riesgoOperativo = riesgoOperativo;
    }

    public LocalDateTime getFechaCalculo() {
        return fechaCalculo;
    }

    public void setFechaCalculo(LocalDateTime fechaCalculo) {
        this.fechaCalculo = fechaCalculo;
    }

    public Double getProbabilidadDemora() {
        return probabilidadDemora;
    }

    public void setProbabilidadDemora(Double probabilidadDemora) {
        this.probabilidadDemora = probabilidadDemora;
    }

    @Override
    public String toString() {
        return "PrediccionRiesgo{" +
                "idPrediccion='" + idPrediccion + '\'' +
                ", idEnvio='" + idEnvio + '\'' +
                ", riesgoClimatico=" + riesgoClimatico +
                ", riesgoOperativo=" + riesgoOperativo +
                ", probabilidadDemora=" + (probabilidadDemora * 100) + "%" +
                ", fechaCalculo=" + fechaCalculo +
                '}';
    }
}
