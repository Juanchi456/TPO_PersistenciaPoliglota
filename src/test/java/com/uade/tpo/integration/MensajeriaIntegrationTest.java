package com.uade.tpo.integration;

import com.mongodb.client.model.Filters;
import com.uade.tpo.config.DatabaseConnectionManager;
import com.uade.tpo.model.dto.mensajeria.Direccion;
import com.uade.tpo.model.dto.mensajeria.MensajeChat;
import com.uade.tpo.model.dto.mensajeria.TipoParte;
import com.uade.tpo.service.MensajeriaService;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/** Valida la mensajería contra scripts/seed-mensajes-mongodb.js y borra lo que envía. */
@EnabledIfSystemProperty(named = "runIntegrationTests", matches = "true")
class MensajeriaIntegrationTest {
    private static final List<String> enviados = new ArrayList<>();
    private static MensajeriaService service;

    @BeforeAll
    static void setUp() {
        long demo = DatabaseConnectionManager.getInstance().getMongoDatabase().getCollection("Mensajes")
                .countDocuments(Filters.regex("id_mensaje", "^MSG-2026-"));
        assumeTrue(demo >= 26, "Ejecutar scripts/seed-mensajes.ps1 antes de esta prueba");
        service = new MensajeriaService();
    }

    @AfterAll
    static void tearDown() {
        DatabaseConnectionManager.getInstance().getMongoDatabase().getCollection("Mensajes")
                .deleteMany(Filters.in("id_mensaje", enviados));
        DatabaseConnectionManager.getInstance().close();
    }

    @Test
    void conversacionDeDemostracionConElCliente9002EstaEnOrdenYAlternaDirecciones() {
        List<MensajeChat> historial = service.conversacion(TipoParte.CLIENTE, 9002);
        List<MensajeChat> demo = historial.stream().filter(m -> m.idMensaje().startsWith("MSG-2026-")).toList();
        assertEquals(List.of("MSG-2026-0001", "MSG-2026-0002", "MSG-2026-0003", "MSG-2026-0004"),
                demo.stream().map(MensajeChat::idMensaje).toList());
        assertEquals(Direccion.RECIBIDO, demo.get(0).direccion());
        assertEquals(Direccion.ENVIADO, demo.get(1).direccion());
    }

    @Test
    void mensajeEnviadoAlOperador9104QuedaAlFinalDelHistorial() {
        MensajeChat enviado = service.enviar(TipoParte.OPERADOR_LOGISTICO, 9104, "Prueba de integración");
        enviados.add(enviado.idMensaje());

        List<MensajeChat> historial = service.conversacion(TipoParte.OPERADOR_LOGISTICO, 9104);
        assertEquals(enviado.idMensaje(), historial.get(historial.size() - 1).idMensaje());
        assertTrue(service.conversaciones().stream().anyMatch(c -> c.tipoParte() == TipoParte.OPERADOR_LOGISTICO
                && c.idParte() == 9104 && c.nombre() != null && c.ultimoTexto().equals("Prueba de integración")));
    }

    @Test
    void envioMasivoAProveedoresQuedaEnLaConversacionDeCadaUno() {
        List<MensajeChat> lote = service.enviarATodos(java.util.EnumSet.of(TipoParte.PROVEEDOR), "Aviso masivo de prueba");
        lote.forEach(m -> enviados.add(m.idMensaje()));

        assertFalse(lote.isEmpty());
        assertEquals(service.partesActivas(TipoParte.PROVEEDOR).size(), lote.size());
        assertTrue(lote.stream().allMatch(m -> m.tipoParte() == TipoParte.PROVEEDOR));
        MensajeChat primero = lote.get(0);
        List<MensajeChat> historial = service.conversacion(TipoParte.PROVEEDOR, primero.idParte());
        assertTrue(historial.stream().anyMatch(m -> m.idMensaje().equals(primero.idMensaje())));
        assertEquals(1, DatabaseConnectionManager.getInstance().getMongoDatabase().getCollection("Mensajes")
                .distinct("id_difusion", Filters.in("id_mensaje", lote.stream().map(MensajeChat::idMensaje).toList()),
                        String.class).into(new ArrayList<>()).size());
    }

    @Test
    void elIdDeUnProveedorNoSirveComoOperador() {
        assertThrows(IllegalArgumentException.class,
                () -> service.enviar(TipoParte.OPERADOR_LOGISTICO, 9103, "No debería enviarse"));
    }
}
