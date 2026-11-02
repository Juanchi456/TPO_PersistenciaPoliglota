package com.uade.tpo.model.relacional;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Entidad CuentaCorriente (Motor Relacional - PostgreSQL).
 * Registro financiero del balance y saldo deudor/acreedor de cada cliente.
 */
public class CuentaCorriente {
    private Integer idCuenta;
    private Integer idCliente;
    private Integer idTercero;
    private String tipoCuenta;
    private String moneda;
    private BigDecimal saldo;
    private LocalDateTime fechaActualizacion;

    public CuentaCorriente() {
    }

    public CuentaCorriente(Integer idCuenta, Integer idCliente, BigDecimal saldo, LocalDateTime fechaActualizacion) {
        this.idCuenta = idCuenta;
        this.idCliente = idCliente;
        this.idTercero = idCliente;
        this.saldo = saldo;
        this.fechaActualizacion = fechaActualizacion;
    }

    public CuentaCorriente(Integer idCuenta, Integer idTercero, String tipoCuenta, String moneda,
                           BigDecimal saldo, LocalDateTime fechaActualizacion) {
        this.idCuenta = idCuenta;
        this.idTercero = idTercero;
        this.idCliente = "CLIENTE".equalsIgnoreCase(tipoCuenta) ? idTercero : null;
        this.tipoCuenta = tipoCuenta;
        this.moneda = moneda;
        this.saldo = saldo;
        this.fechaActualizacion = fechaActualizacion;
    }

    public Integer getIdCuenta() {
        return idCuenta;
    }

    public void setIdCuenta(Integer idCuenta) {
        this.idCuenta = idCuenta;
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

    public String getTipoCuenta() {
        return tipoCuenta;
    }

    public void setTipoCuenta(String tipoCuenta) {
        this.tipoCuenta = tipoCuenta;
    }

    public String getMoneda() {
        return moneda;
    }

    public void setMoneda(String moneda) {
        this.moneda = moneda;
    }

    public BigDecimal getSaldo() {
        return saldo;
    }

    public void setSaldo(BigDecimal saldo) {
        this.saldo = saldo;
    }

    public LocalDateTime getFechaActualizacion() {
        return fechaActualizacion;
    }

    public void setFechaActualizacion(LocalDateTime fechaActualizacion) {
        this.fechaActualizacion = fechaActualizacion;
    }

    @Override
    public String toString() {
        return "CuentaCorriente{" +
                "idCuenta=" + idCuenta +
                ", idCliente=" + idCliente +
                ", idTercero=" + idTercero +
                ", tipoCuenta='" + tipoCuenta + '\'' +
                ", moneda='" + moneda + '\'' +
                ", saldo=" + saldo +
                ", fechaActualizacion=" + fechaActualizacion +
                '}';
    }
}
