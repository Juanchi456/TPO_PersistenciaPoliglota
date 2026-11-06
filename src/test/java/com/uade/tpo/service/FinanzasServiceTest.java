package com.uade.tpo.service;

import com.uade.tpo.model.dto.finanzas.ResumenCuentaPropia;
import com.uade.tpo.model.relacional.CuentaCorriente;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FinanzasServiceTest {

    @Test
    void cuentaPropiaSumaTodasLasCuentasConSigno() {
        ResumenCuentaPropia resumen = FinanzasService.resumir(List.of(
                cuenta(1, "CLIENTE", "1500.00"),
                cuenta(2, "CLIENTE", "-100.00"),
                cuenta(3, "PROVEEDOR", "-800.00"),
                cuenta(4, "OPERADOR_LOGISTICO", "-1200.00")));

        assertEquals(List.of("CLIENTE", "PROVEEDOR", "OPERADOR_LOGISTICO"),
                resumen.porTipo().stream().map(t -> t.tipoCuenta()).toList());
        assertEquals(new BigDecimal("1400.00"), resumen.porTipo().get(0).saldo());
        assertEquals(2, resumen.porTipo().get(0).cuentas());
        assertEquals(new BigDecimal("-800.00"), resumen.porTipo().get(1).saldo());
        assertEquals(new BigDecimal("-600.00"), resumen.neto());
    }

    @Test
    void cuentaPropiaSinCuentasDaCero() {
        ResumenCuentaPropia resumen = FinanzasService.resumir(List.of());

        assertEquals(3, resumen.porTipo().size());
        assertEquals(0, resumen.neto().signum());
    }

    private static CuentaCorriente cuenta(int id, String tipo, String saldo) {
        return new CuentaCorriente(id, 100 + id, tipo, "ARS", new BigDecimal(saldo), LocalDateTime.now());
    }
}
