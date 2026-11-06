package com.uade.tpo.integration;

import com.uade.tpo.config.DatabaseConnectionManager;
import com.uade.tpo.model.dto.finanzas.CierreMensualCuenta;
import com.uade.tpo.model.dto.finanzas.FacturaPendiente;
import com.uade.tpo.model.relacional.CuentaCorriente;
import com.uade.tpo.model.relacional.Pago;
import com.uade.tpo.service.FinanzasService;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Valida el circuito de cuentas corrientes contra scripts/seed-envio-prueba.sql:
 * saldos con signo, cobros a clientes y pagos a proveedores. Los cobros y pagos
 * que crea usan el medio de pago TEST-INTEGRACION y se borran al terminar.
 */
@EnabledIfSystemProperty(named = "runIntegrationTests", matches = "true")
class FinanzasIntegrationTest {
    private static final String MEDIO = "TEST-INTEGRACION";
    private static FinanzasService service;

    @BeforeAll
    static void setUp() throws SQLException {
        assumeTrue(numero("SELECT COUNT(*) FROM envio WHERE id_envio BETWEEN 'ENV-2026-0062' AND 'ENV-2026-0067'").intValue() == 6,
                "Ejecutar scripts/seed-envio-prueba.ps1 antes de esta prueba");
        service = new FinanzasService();
    }

    @AfterEach
    void borrarCobrosYPagos() throws SQLException {
        try (Connection c = DatabaseConnectionManager.getInstance().getPostgresConnection()) {
            ejecutar(c, """
                    UPDATE factura f SET estado = 'Pendiente'
                    FROM pago p
                    WHERE p.medio_pago = ? AND p.id_factura = f.id_factura
                      AND p.fecha_emision_factura = f.fecha_emision AND f.id_envio <> 'ENV-2026-0064'
                    """);
            ejecutar(c, """
                    DELETE FROM movimiento_cuenta mc USING pago p
                    WHERE p.medio_pago = ? AND mc.id_cuenta = p.id_cuenta
                      AND mc.fecha = p.fecha_pago::timestamp AND mc.importe = p.monto
                      AND mc.tipo = CASE p.tipo_pago WHEN 'COBRO' THEN 'CREDITO' ELSE 'DEBITO' END
                    """);
            ejecutar(c, "DELETE FROM pago WHERE medio_pago = ?");
            try (PreparedStatement s = c.prepareStatement("""
                    UPDATE cuenta_corriente cc
                    SET saldo = COALESCE((SELECT SUM(CASE WHEN tipo = 'DEBITO' THEN importe ELSE -importe END)
                                          FROM movimiento_cuenta mc WHERE mc.id_cuenta = cc.id_cuenta), 0)
                    WHERE COALESCE(id_tercero, id_cliente) IN (9001, 9101)
                    """)) {
                s.executeUpdate();
            }
        }
    }

    @AfterAll
    static void tearDown() {
        DatabaseConnectionManager.getInstance().close();
    }

    @Test
    void altaDelEnvioRegistraElServicioDeCadaTerceroPorSuCosto() throws SQLException {
        assertEquals(new BigDecimal("300.00"), numero("""
                SELECT mc.importe FROM movimiento_cuenta mc
                JOIN cuenta_corriente cc ON cc.id_cuenta = mc.id_cuenta
                WHERE cc.id_tercero = 9102 AND cc.tipo_cuenta = 'OPERADOR_LOGISTICO'
                  AND mc.tipo = 'CREDITO' AND mc.concepto = 'Servicio contratado: tramo ENV-2026-0062-T1'
                """));
        assertEquals(new BigDecimal("200.00"), numero("""
                SELECT mc.importe FROM movimiento_cuenta mc
                JOIN cuenta_corriente cc ON cc.id_cuenta = mc.id_cuenta
                WHERE cc.id_tercero = 9101 AND cc.tipo_cuenta = 'PROVEEDOR'
                  AND mc.tipo = 'CREDITO' AND mc.concepto = 'Servicio contratado: tramo ENV-2026-0062-T1'
                """));
    }

    @Test
    void clientesQuedanAFavorYTercerosEnContra() {
        assertTrue(saldo(9001, "CLIENTE").signum() > 0);
        assertTrue(saldo(9101, "PROVEEDOR").signum() < 0);
        assertTrue(saldo(9102, "OPERADOR_LOGISTICO").signum() < 0);
    }

    @Test
    void facturaCobradaPorCompletoQuedaPagadaYSaleDePendientes() throws SQLException {
        assertEquals(1, numero("SELECT COUNT(*) FROM factura WHERE id_envio = 'ENV-2026-0064' AND estado = 'Pagado'").intValue());
        assertTrue(service.facturasPendientes(9003).stream().noneMatch(f -> "ENV-2026-0064".equals(f.idEnvio())));
    }

    @Test
    void cobroImputadoAFacturaReduceElSaldoDelCliente() {
        BigDecimal antes = saldo(9001, "CLIENTE");
        FacturaPendiente factura = service.facturasPendientes(9001).stream()
                .filter(f -> "ENV-2026-0062".equals(f.idEnvio())).findFirst().orElseThrow();
        assertEquals(new BigDecimal("1000.00"), factura.pendiente());

        service.registrarCobro(pago(9001, "100.00", factura.idFactura()));

        assertEquals(antes.subtract(new BigDecimal("100.00")), saldo(9001, "CLIENTE"));
        assertEquals(new BigDecimal("900.00"), service.facturasPendientes(9001).stream()
                .filter(f -> f.idFactura() == factura.idFactura()).findFirst().orElseThrow().pendiente());
    }

    @Test
    void noSePuedeCobrarMasDeLoQueDebeElCliente() {
        BigDecimal deuda = saldo(9001, "CLIENTE");

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> service.registrarCobro(pago(9001, deuda.add(BigDecimal.ONE).toPlainString(), null)));

        assertTrue(error.getMessage().startsWith("El cobro supera lo que debe el cliente"));
        assertEquals(deuda, saldo(9001, "CLIENTE"));
    }

    @Test
    void noSePuedeCobrarMasDeLoPendienteDeLaFactura() {
        FacturaPendiente factura = service.facturasPendientes(9001).stream()
                .filter(f -> "ENV-2026-0062".equals(f.idEnvio())).findFirst().orElseThrow();

        assertThrows(IllegalArgumentException.class, () -> service.registrarCobro(
                pago(9001, factura.pendiente().add(BigDecimal.ONE).toPlainString(), factura.idFactura())));
    }

    @Test
    void pagoAProveedorReduceLaDeudaYNoPuedeSuperarla() {
        BigDecimal antes = saldo(9101, "PROVEEDOR");

        service.registrarPago(pago(9101, "50.00", null), "PROVEEDOR");

        assertEquals(antes.add(new BigDecimal("50.00")), saldo(9101, "PROVEEDOR"));
        BigDecimal deuda = saldo(9101, "PROVEEDOR").negate();
        assertThrows(IllegalArgumentException.class, () -> service.registrarPago(
                pago(9101, deuda.add(BigDecimal.ONE).toPlainString(), null), "PROVEEDOR"));
    }

    @Test
    void cierreMensualMuestraLoContratadoYPagadoDelPeriodoYElSaldoAlCierre() {
        LocalDate desde = LocalDate.of(2026, 11, 1);
        LocalDate hasta = LocalDate.of(2026, 11, 30);
        CierreMensualCuenta antes = cierre(desde, hasta, 9101, "PROVEEDOR");

        assertEquals(new BigDecimal("200.00"), antes.totalPagado(), "Pago de prueba del seed (2026-11-15)");
        assertTrue(antes.totalContratado().compareTo(new BigDecimal("680.00")) >= 0,
                "Incluye los servicios de los tramos de los envíos de prueba (200 + 320 + 160)");
        assertEquals(antes.totalPagado().subtract(antes.totalContratado()), antes.saldoPeriodo());
        assertEquals(saldo(9101, "PROVEEDOR"), antes.saldoAlCierre(), "Sin movimientos posteriores al período");
        assertTrue(service.cerrarMes(desde, hasta).stream()
                .anyMatch(c -> c.idTercero() == 9102 && "OPERADOR_LOGISTICO".equals(c.tipoCuenta())));

        service.registrarPago(pago(9101, "50.00", null), "PROVEEDOR");

        CierreMensualCuenta despues = cierre(desde, hasta, 9101, "PROVEEDOR");
        assertEquals(new BigDecimal("250.00"), despues.totalPagado());
        assertEquals(antes.saldoAlCierre().add(new BigDecimal("50.00")), despues.saldoAlCierre());
        CierreMensualCuenta octubre = cierre(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 31), 9101, "PROVEEDOR");
        assertEquals(0, octubre.totalPagado().signum(), "El pago de noviembre no entra en octubre");
        assertThrows(IllegalArgumentException.class, () -> service.cerrarMes(hasta, desde));
    }

    private static CierreMensualCuenta cierre(LocalDate desde, LocalDate hasta, int tercero, String tipo) {
        return service.cerrarMes(desde, hasta).stream()
                .filter(c -> c.idTercero() == tercero && tipo.equals(c.tipoCuenta()))
                .findFirst().orElseThrow();
    }

    private static Pago pago(int tercero, String monto, Integer factura) {
        Pago pago = new Pago();
        pago.setIdTercero(tercero);
        pago.setIdFactura(factura);
        pago.setFechaPago(LocalDate.of(2026, 11, 20));
        pago.setMonto(new BigDecimal(monto));
        pago.setMedioPago(MEDIO);
        return pago;
    }

    private static BigDecimal saldo(int tercero, String tipo) {
        return service.listarCuentasCorrientes().stream()
                .filter(c -> c.getIdTercero() == tercero && tipo.equals(c.getTipoCuenta()))
                .map(CuentaCorriente::getSaldo).findFirst().orElseThrow();
    }

    private static void ejecutar(Connection c, String sql) throws SQLException {
        try (PreparedStatement s = c.prepareStatement(sql)) {
            s.setString(1, MEDIO);
            s.executeUpdate();
        }
    }

    private static BigDecimal numero(String sql) throws SQLException {
        try (Connection c = DatabaseConnectionManager.getInstance().getPostgresConnection();
             PreparedStatement s = c.prepareStatement(sql);
             ResultSet r = s.executeQuery()) {
            assertTrue(r.next(), "Sin resultados: " + sql);
            return r.getBigDecimal(1);
        }
    }
}
