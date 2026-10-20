package com.uade.tpo.model.dto;

import java.math.BigDecimal;

/**
 * DTO para Reporte Analítico Cross-DB:
 * Ranking de rutas con incidentes e impacto financiero.
 */
public class ReporteRutaIncidentesDTO {
    private String origen;
    private String destino;
    private String medioTransporte;
    private long totalEnvios;
    private long cantidadIncidentes;
    private double promedioRetrasoMinutos;
    private BigDecimal costoTotalFacturado;

    public ReporteRutaIncidentesDTO() {
    }

    public ReporteRutaIncidentesDTO(String origen, String destino, String medioTransporte, long totalEnvios,
                                    long cantidadIncidentes, double promedioRetrasoMinutos, BigDecimal costoTotalFacturado) {
        this.origen = origen;
        this.destino = destino;
        this.medioTransporte = medioTransporte;
        this.totalEnvios = totalEnvios;
        this.cantidadIncidentes = cantidadIncidentes;
        this.promedioRetrasoMinutos = promedioRetrasoMinutos;
        this.costoTotalFacturado = costoTotalFacturado;
    }

    public String getOrigen() {
        return origen;
    }

    public void setOrigen(String origen) {
        this.origen = origen;
    }

    public String getDestino() {
        return destino;
    }

    public void setDestino(String destino) {
        this.destino = destino;
    }

    public String getMedioTransporte() {
        return medioTransporte;
    }

    public void setMedioTransporte(String medioTransporte) {
        this.medioTransporte = medioTransporte;
    }

    public long getTotalEnvios() {
        return totalEnvios;
    }

    public void setTotalEnvios(long totalEnvios) {
        this.totalEnvios = totalEnvios;
    }

    public long getCantidadIncidentes() {
        return cantidadIncidentes;
    }

    public void setCantidadIncidentes(long cantidadIncidentes) {
        this.cantidadIncidentes = cantidadIncidentes;
    }

    public double getPromedioRetrasoMinutos() {
        return promedioRetrasoMinutos;
    }

    public void setPromedioRetrasoMinutos(double promedioRetrasoMinutos) {
        this.promedioRetrasoMinutos = promedioRetrasoMinutos;
    }

    public BigDecimal getCostoTotalFacturado() {
        return costoTotalFacturado;
    }

    public void setCostoTotalFacturado(BigDecimal costoTotalFacturado) {
        this.costoTotalFacturado = costoTotalFacturado;
    }
}
