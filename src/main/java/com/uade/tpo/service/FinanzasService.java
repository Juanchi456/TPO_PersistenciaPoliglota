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
    }

    public List<MovimientoCuenta> listarMovimientos(int idCuenta) {
        return repository.listarMovimientos(idCuenta);
    }

    public List<MovimientoCuenta> listarMovimientos(int idCuenta, LocalDate desde, LocalDate hasta) {
        return repository.listarMovimientos(idCuenta, desde, hasta);
    }

    public List<CierreMensualProveedor> cerrarMesProveedores(LocalDate desde, LocalDate hasta) {
        return repository.cerrarMesProveedores(desde, hasta);
    }
}
