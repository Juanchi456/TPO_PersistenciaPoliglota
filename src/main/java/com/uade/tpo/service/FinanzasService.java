package com.uade.tpo.service;

import com.uade.tpo.model.dto.finanzas.CierreMensualCuenta;
import com.uade.tpo.model.dto.finanzas.FacturaPendiente;
import com.uade.tpo.model.dto.finanzas.ResumenCuentaPropia;
import com.uade.tpo.model.dto.finanzas.SaldoPorTipo;
import com.uade.tpo.model.relacional.CuentaCorriente;
import com.uade.tpo.model.relacional.MovimientoCuenta;
import com.uade.tpo.model.relacional.Pago;
import com.uade.tpo.repository.jdbc.JdbcFinanzasRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Cuentas corrientes, cobros a clientes y pagos a proveedores y operadores.
 * Saldo positivo = a favor de la empresa; negativo = en contra.
 */
public class FinanzasService {
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(FinanzasService.class);
    private static final List<String> TIPOS = List.of(
            JdbcFinanzasRepository.CLIENTE, JdbcFinanzasRepository.PROVEEDOR, JdbcFinanzasRepository.OPERADOR);
    private final JdbcFinanzasRepository repository;

    public FinanzasService() {
        this(new JdbcFinanzasRepository());
    }

    public FinanzasService(JdbcFinanzasRepository repository) {
        this.repository = repository;
    }

    public List<CuentaCorriente> listarCuentasCorrientes() {
        return repository.listarCuentas();
    }

    /** Suma de las cuentas de clientes, proveedores y operadores, por tipo y neta. */
    public ResumenCuentaPropia cuentaPropia() {
        return resumir(repository.listarCuentas());
    }

    static ResumenCuentaPropia resumir(List<CuentaCorriente> cuentas) {
        List<SaldoPorTipo> porTipo = TIPOS.stream().map(tipo -> {
            List<CuentaCorriente> delTipo = cuentas.stream()
                    .filter(c -> tipo.equalsIgnoreCase(c.getTipoCuenta())).toList();
            BigDecimal saldo = delTipo.stream().map(FinanzasService::saldo).reduce(BigDecimal.ZERO, BigDecimal::add);
            return new SaldoPorTipo(tipo, delTipo.size(), saldo);
        }).toList();
        BigDecimal neto = porTipo.stream().map(SaldoPorTipo::saldo).reduce(BigDecimal.ZERO, BigDecimal::add);
        return new ResumenCuentaPropia(porTipo, neto);
    }

    private static BigDecimal saldo(CuentaCorriente cuenta) {
        return cuenta.getSaldo() == null ? BigDecimal.ZERO : cuenta.getSaldo();
    }

    public List<FacturaPendiente> facturasPendientes(int idCliente) {
        return repository.facturasPendientes(idCliente);
    }

    public void registrarCobro(Pago cobro) {
        repository.registrarCobro(cobro);
        log.info("Cobro registrado al cliente {}: {} ({}) el {}{}", cobro.getIdTercero(), cobro.getMonto(),
                cobro.getMedioPago(), cobro.getFechaPago(),
                cobro.getIdFactura() == null ? "" : " por la factura " + cobro.getIdFactura());
    }

    /** Pago a un proveedor (PROVEEDOR) o a un operador logístico (OPERADOR_LOGISTICO). */
    public void registrarPago(Pago pago, String tipoCuenta) {
        repository.registrarPago(pago, tipoCuenta);
        log.info("Pago registrado al {} {}: {} ({}) el {}", tipoCuenta, pago.getIdTercero(), pago.getMonto(),
                pago.getMedioPago(), pago.getFechaPago());
    }

    public List<MovimientoCuenta> listarMovimientos(int idCuenta) {
        return repository.listarMovimientos(idCuenta);
    }

    public List<MovimientoCuenta> listarMovimientos(int idCuenta, LocalDate desde, LocalDate hasta) {
        return repository.listarMovimientos(idCuenta, desde, hasta);
    }

    public List<CierreMensualCuenta> cerrarMes(LocalDate desde, LocalDate hasta) {
        List<CierreMensualCuenta> cierre = repository.cerrarMes(desde, hasta);
        log.info("Cierre mensual {} a {}: {} cuenta(s)", desde, hasta, cierre.size());
        return cierre;
    }
}
