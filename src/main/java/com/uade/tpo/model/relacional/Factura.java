package com.uade.tpo.model.relacional;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Entidad Factura (Motor Relacional - PostgreSQL).
 * Registro contable de facturación con particionamiento por rango sobre fechaEmision.
 */
public class Factura {
    private Integer idFactura;
    private Integer idCliente;
    private Integer idTercero;
    private String tipoFactura; // EMITIDA o RECIBIDA
    private String periodo;
    private String idEnvio;
    private LocalDate fechaEmision;
    private BigDecimal importeTotal;
    private String estado; // 'Pendiente', 'Pagado'

    public Factura() {
    }

    public Factura(Integer idFactura, Integer idCliente, LocalDate fechaEmision, BigDecimal importeTotal, String estado) {
        this.idFactura = idFactura;
        this.idCliente = idCliente;
        this.idTercero = idCliente;
        this.fechaEmision = fechaEmision;
        this.importeTotal = importeTotal;
        this.estado = estado;
    }

    public Integer getIdFactura() {
        return idFactura;
    }

    public void setIdFactura(Integer idFactura) {
        this.idFactura = idFactura;
    }

    public Integer getIdCliente() {
        return idCliente;
    }

    public void setIdCliente(Integer idCliente) {
        this.idCliente = idCliente;
        this.idTercero = idCliente;
    }

    public Integer getIdTercero() {
        return idTercero;
    }

    public void setIdTercero(Integer idTercero) {
        this.idTercero = idTercero;
    }

    public String getTipoFactura() {
        return tipoFactura;
    }

    public void setTipoFactura(String tipoFactura) {
        this.tipoFactura = tipoFactura;
    }

    public String getPeriodo() {
        return periodo;
    }

    public void setPeriodo(String periodo) {
        this.periodo = periodo;
    }

    public String getIdEnvio() {
        return idEnvio;
    }

    public void setIdEnvio(String idEnvio) {
        this.idEnvio = idEnvio;
    }

    public LocalDate getFechaEmision() {
        return fechaEmision;
    }

    public void setFechaEmision(LocalDate fechaEmision) {
        this.fechaEmision = fechaEmision;
    }

    public BigDecimal getImporteTotal() {
        return importeTotal;
    }

    public void setImporteTotal(BigDecimal importeTotal) {
        this.importeTotal = importeTotal;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    @Override
    public String toString() {
        return "Factura{" +
                "idFactura=" + idFactura +
                ", idCliente=" + idCliente +
                ", fechaEmision=" + fechaEmision +
                ", importeTotal=" + importeTotal +
                ", estado='" + estado + '\'' +
                '}';
    }
}
