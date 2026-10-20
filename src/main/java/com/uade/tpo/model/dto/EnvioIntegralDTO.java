package com.uade.tpo.model.dto;

import com.uade.tpo.model.documental.Alerta;
import com.uade.tpo.model.documental.EventoLogistico;
import com.uade.tpo.model.documental.LecturaSensor;
import com.uade.tpo.model.grafo.NodoContenedor;
import com.uade.tpo.model.grafo.NodoEnvio;
import com.uade.tpo.model.grafo.NodoUbicacion;
import com.uade.tpo.model.grafo.NodoVehiculo;
import com.uade.tpo.model.relacional.Cliente;
import com.uade.tpo.model.relacional.CuentaCorriente;
import com.uade.tpo.model.relacional.Factura;

import java.util.ArrayList;
import java.util.List;

/**
 * DTO para Consulta Cross-DB: Ficha Integral de Seguimiento 360°.
 * Agrega información consolidada desde:
 * 1. PostgreSQL: Cliente, Cuenta Corriente y Facturas asociadas.
 * 2. Neo4j: Envio, Contenedor, Vehiculo y Escalas de la ruta.
 * 3. MongoDB: Últimas lecturas telemétricas IoT, eventos e incidentes/alertas.
 */
public class EnvioIntegralDTO {
    // --- Datos de Grafos (Neo4j) ---
    private NodoEnvio envio;
    private NodoContenedor contenedor;
    private NodoVehiculo vehiculo;
    private List<NodoUbicacion> escalas = new ArrayList<>();

    // --- Datos Relacionales (PostgreSQL) ---
    private Cliente cliente;
    private CuentaCorriente cuentaCorriente;
    private List<Factura> facturas = new ArrayList<>();

    // --- Datos Documentales (MongoDB) ---
    private LecturaSensor ultimaLecturaIoT;
    private List<EventoLogistico> eventosRecientes = new ArrayList<>();
    private List<Alerta> alertasActivas = new ArrayList<>();

    public EnvioIntegralDTO() {
    }

    public NodoEnvio getEnvio() {
        return envio;
    }

    public void setEnvio(NodoEnvio envio) {
        this.envio = envio;
    }

    public NodoContenedor getContenedor() {
        return contenedor;
    }

    public void setContenedor(NodoContenedor contenedor) {
        this.contenedor = contenedor;
    }

    public NodoVehiculo getVehiculo() {
        return vehiculo;
    }

    public void setVehiculo(NodoVehiculo vehiculo) {
        this.vehiculo = vehiculo;
    }

    public List<NodoUbicacion> getEscalas() {
        return escalas;
    }

    public void setEscalas(List<NodoUbicacion> escalas) {
        this.escalas = escalas;
    }

    public Cliente getCliente() {
        return cliente;
    }

    public void setCliente(Cliente cliente) {
        this.cliente = cliente;
    }

    public CuentaCorriente getCuentaCorriente() {
        return cuentaCorriente;
    }

    public void setCuentaCorriente(CuentaCorriente cuentaCorriente) {
        this.cuentaCorriente = cuentaCorriente;
    }

    public List<Factura> getFacturas() {
        return facturas;
    }

    public void setFacturas(List<Factura> facturas) {
        this.facturas = facturas;
    }

    public LecturaSensor getUltimaLecturaIoT() {
        return ultimaLecturaIoT;
    }

    public void setUltimaLecturaIoT(LecturaSensor ultimaLecturaIoT) {
        this.ultimaLecturaIoT = ultimaLecturaIoT;
    }

    public List<EventoLogistico> getEventosRecientes() {
        return eventosRecientes;
    }

    public void setEventosRecientes(List<EventoLogistico> eventosRecientes) {
        this.eventosRecientes = eventosRecientes;
    }

    public List<Alerta> getAlertasActivas() {
        return alertasActivas;
    }

    public void setAlertasActivas(List<Alerta> alertasActivas) {
        this.alertasActivas = alertasActivas;
    }
}
