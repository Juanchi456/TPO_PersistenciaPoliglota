package com.uade.tpo.service;

import com.uade.tpo.model.relacional.CuentaCorriente;
import com.uade.tpo.model.relacional.Pago;
import com.uade.tpo.model.relacional.MovimientoCuenta;
import com.uade.tpo.model.relacional.CierreMensualProveedor;
import com.uade.tpo.repository.jdbc.JdbcFinanzasRepository;

import java.util.List;
import java.time.LocalDate;

/** Servicios de consulta y operación de cuentas corrientes y pagos. */
public class FinanzasService {
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(FinanzasService.class);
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

    public void registrarPago(Pago pago) {
        repository.registrarPago(pago);
        log.info("Pago registrado al tercero {}: {} ({}) el {}", pago.getIdTercero(), pago.getMonto(),
                pago.getMedioPago(), pago.getFechaPago());
    }

    public List<MovimientoCuenta> listarMovimientos(int idCuenta) {
        return repository.listarMovimientos(idCuenta);
    }

    public List<MovimientoCuenta> listarMovimientos(int idCuenta, LocalDate desde, LocalDate hasta) {
        return repository.listarMovimientos(idCuenta, desde, hasta);
    }

    public List<CierreMensualProveedor> cerrarMesProveedores(LocalDate desde, LocalDate hasta) {
        List<CierreMensualProveedor> cierre = repository.cerrarMesProveedores(desde, hasta);
        log.info("Cierre mensual de proveedores {} a {}: {} fila(s)", desde, hasta, cierre.size());
        return cierre;
    }
}
