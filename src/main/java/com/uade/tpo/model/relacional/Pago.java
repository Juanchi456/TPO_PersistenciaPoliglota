package com.uade.tpo.model.relacional;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Entidad Pago (Motor Relacional - PostgreSQL).
 * Registro de cancelaciones de facturas con particionamiento por rango sobre fechaPago.
 */
public class Pago {
    private Integer idPago;
    private Integer idFactura;
    private Integer idTercero;
    private String tipoPago; // COBRO o PAGO
    private LocalDate fechaEmisionFactura;
    private LocalDate fechaPago;
    private BigDecimal monto;
    private String medioPago;

    public Pago() {
    }

    public Pago(Integer idPago, Integer idFactura, LocalDate fechaEmisionFactura, LocalDate fechaPago, BigDecimal monto, String medioPago) {
        this.idPago = idPago;
        this.idFactura = idFactura;
        this.fechaEmisionFactura = fechaEmisionFactura;
        this.fechaPago = fechaPago;
        this.monto = monto;
        this.medioPago = medioPago;
    }

    public Integer getIdPago() {
        return idPago;
    }

    public void setIdPago(Integer idPago) {
        this.idPago = idPago;
    }

    public Integer getIdFactura() {
        return idFactura;
    }

    public void setIdFactura(Integer idFactura) {
        this.idFactura = idFactura;
    }

    public Integer getIdTercero() {
        return idTercero;
    }

    public void setIdTercero(Integer idTercero) {
        this.idTercero = idTercero;
    }

    public String getTipoPago() {
        return tipoPago;
    }

    public void setTipoPago(String tipoPago) {
        this.tipoPago = tipoPago;
    }

    public LocalDate getFechaEmisionFactura() {
        return fechaEmisionFactura;
    }

    public void setFechaEmisionFactura(LocalDate fechaEmisionFactura) {
        this.fechaEmisionFactura = fechaEmisionFactura;
    }

    public LocalDate getFechaPago() {
        return fechaPago;
    }

    public void setFechaPago(LocalDate fechaPago) {
        this.fechaPago = fechaPago;
    }

    public BigDecimal getMonto() {
        return monto;
    }

    public void setMonto(BigDecimal monto) {
        this.monto = monto;
    }

    public String getMedioPago() {
        return medioPago;
    }

    public void setMedioPago(String medioPago) {
        this.medioPago = medioPago;
    }

    @Override
    public String toString() {
        return "Pago{" +
                "idPago=" + idPago +
                ", idFactura=" + idFactura +
                ", fechaPago=" + fechaPago +
                ", monto=" + monto +
                ", medioPago='" + medioPago + '\'' +
                '}';
    }
}
