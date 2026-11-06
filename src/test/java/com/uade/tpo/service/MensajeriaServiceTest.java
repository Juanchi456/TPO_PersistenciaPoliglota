package com.uade.tpo.service;

import com.uade.tpo.model.dto.mensajeria.Direccion;
import com.uade.tpo.model.dto.mensajeria.MensajeChat;
import com.uade.tpo.model.dto.mensajeria.Parte;
import com.uade.tpo.model.dto.mensajeria.ResumenConversacion;
import com.uade.tpo.model.dto.mensajeria.TipoParte;
import com.uade.tpo.model.relacional.Cliente;
import com.uade.tpo.model.relacional.Tercero;
import com.uade.tpo.repository.ClienteRepository;
import com.uade.tpo.repository.MensajeRepository;
import com.uade.tpo.repository.OperadorLogisticoRepository;
import com.uade.tpo.repository.ProveedorRepository;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class MensajeriaServiceTest {
    private final FakeClientes clientes = new FakeClientes();
    private final FakeTerceros proveedores = new FakeTerceros();
    private final FakeTerceros operadores = new FakeTerceros();
    private final FakeMensajes mensajes = new FakeMensajes();
    private final MensajeriaService service = new MensajeriaService(clientes, proveedores, operadores, mensajes,
            Clock.fixed(Instant.parse("2026-11-05T15:30:00Z"), ZoneOffset.UTC));

    @Test
    void enviarGuardaElMensajeComoEnviadoYApareceEnElHistorial() {
        clientes.agregar(9002, "ACTIVO");

        MensajeChat enviado = service.enviar(TipoParte.CLIENTE, 9002, "  Hola, ¿novedades?  ");

        assertEquals(Direccion.ENVIADO, enviado.direccion());
        assertEquals("Hola, ¿novedades?", enviado.texto());
        assertEquals(LocalDateTime.of(2026, 11, 5, 15, 30), enviado.fecha());
        assertEquals(List.of(enviado), service.conversacion(TipoParte.CLIENTE, 9002));
    }

    @Test
    void elTipoDeParteDistingueConversacionesConElMismoId() {
        proveedores.agregar(9103, "ACTIVO");
        operadores.agregar(9103, "ACTIVO");
        service.enviar(TipoParte.PROVEEDOR, 9103, "Al proveedor");

        assertEquals(1, service.conversacion(TipoParte.PROVEEDOR, 9103).size());
        assertTrue(service.conversacion(TipoParte.OPERADOR_LOGISTICO, 9103).isEmpty());
    }

    @Test
    void validaTextoYDestinatario() {
        clientes.agregar(1, "INACTIVO");
        operadores.agregar(2, "ACTIVO");
        assertThrows(IllegalArgumentException.class, () -> service.enviar(TipoParte.OPERADOR_LOGISTICO, 2, "   "));
        assertThrows(IllegalArgumentException.class,
                () -> service.enviar(TipoParte.OPERADOR_LOGISTICO, 2, "x".repeat(MensajeriaService.LONGITUD_MAXIMA + 1)));
        assertThrows(IllegalArgumentException.class, () -> service.enviar(TipoParte.CLIENTE, 1, "Hola"),
                "cliente inactivo");
        assertThrows(IllegalArgumentException.class, () -> service.enviar(TipoParte.PROVEEDOR, 2, "Hola"),
                "el 2 es operador, no proveedor");
        assertTrue(mensajes.guardados.isEmpty());
    }

    @Test
    void conversacionesCompletanElNombreDesdeLasPartesYListanSoloActivasParaElegir() {
        clientes.agregar(9001, "ACTIVO");
        clientes.agregar(9005, "INACTIVO");
        mensajes.resumen = List.of(new ResumenConversacion(TipoParte.CLIENTE, 9001, null, 3,
                        LocalDateTime.of(2026, 10, 25, 13, 20), Direccion.ENVIADO, "Último"),
                new ResumenConversacion(TipoParte.PROVEEDOR, 77, null, 1, LocalDateTime.of(2026, 10, 1, 0, 0),
                        Direccion.RECIBIDO, "Viejo"));

        List<ResumenConversacion> conversaciones = service.conversaciones();

        assertEquals("Cliente 9001", conversaciones.get(0).nombre());
        assertEquals("(no existe)", conversaciones.get(1).nombre());
        assertEquals(List.of(9001), service.partesActivas(TipoParte.CLIENTE).stream().map(Parte::id).toList());
    }

    @Test
    void envioMasivoLlegaSoloALasPartesActivasDeLosTiposElegidos() {
        clientes.agregar(1, "ACTIVO");
        clientes.agregar(2, "ACTIVO");
        clientes.agregar(3, "INACTIVO");
        proveedores.agregar(10, "ACTIVO");
        operadores.agregar(20, "ACTIVO");

        List<MensajeChat> enviados = service.enviarATodos(
                EnumSet.of(TipoParte.CLIENTE, TipoParte.PROVEEDOR), "  Feriado el lunes  ");

        assertEquals(List.of("CLIENTE-1", "CLIENTE-2", "PROVEEDOR-10"), enviados.stream()
                .map(m -> m.tipoParte() + "-" + m.idParte()).sorted().toList());
        assertTrue(enviados.stream().allMatch(m -> m.texto().equals("Feriado el lunes")
                && m.direccion() == Direccion.ENVIADO));
        assertEquals(1, mensajes.difusiones.size(), "una sola inserción");
        assertTrue(mensajes.difusiones.keySet().iterator().next().startsWith("DIF-"));
        assertEquals(1, service.conversacion(TipoParte.CLIENTE, 2).size(), "queda en la conversación de cada parte");
        assertTrue(service.conversacion(TipoParte.OPERADOR_LOGISTICO, 20).isEmpty());
    }

    @Test
    void envioMasivoValidaTextoYTipos() {
        clientes.agregar(1, "ACTIVO");
        assertThrows(IllegalArgumentException.class, () -> service.enviarATodos(EnumSet.of(TipoParte.CLIENTE), " "));
        assertThrows(IllegalArgumentException.class,
                () -> service.enviarATodos(EnumSet.noneOf(TipoParte.class), "Hola"));
        assertTrue(mensajes.guardados.isEmpty());
        assertTrue(service.enviarATodos(EnumSet.of(TipoParte.PROVEEDOR), "Hola").isEmpty(), "sin destinatarios");
    }

    private static final class FakeMensajes implements MensajeRepository {
        private final List<MensajeChat> guardados = new ArrayList<>();
        private final Map<String, List<MensajeChat>> difusiones = new HashMap<>();
        private List<ResumenConversacion> resumen = List.of();

        @Override
        public void guardar(MensajeChat mensaje) {
            guardados.add(mensaje);
        }

        @Override
        public void guardarDifusion(String idDifusion, List<MensajeChat> mensajes) {
            if (!mensajes.isEmpty()) {
                difusiones.put(idDifusion, mensajes);
                guardados.addAll(mensajes);
            }
        }

        @Override
        public List<MensajeChat> conversacion(TipoParte tipo, int idParte) {
            return guardados.stream().filter(m -> m.tipoParte() == tipo && m.idParte() == idParte)
                    .sorted(Comparator.comparing(MensajeChat::fecha)).toList();
        }

        @Override
        public List<ResumenConversacion> resumenes() {
            return resumen;
        }
    }

    private static final class FakeClientes implements ClienteRepository {
        private final Map<Integer, Cliente> datos = new HashMap<>();

        void agregar(int id, String estado) {
            datos.put(id, new Cliente(id, "Cliente " + id, "20-" + id, id + "@mail.com", "1", "Dir", "Argentina", estado));
        }

        @Override public Cliente create(Cliente c) { return c; }
        @Override public Optional<Cliente> findById(Integer id) { return Optional.ofNullable(datos.get(id)); }
        @Override public List<Cliente> findAll() { return List.copyOf(datos.values()); }
        @Override public Cliente update(Cliente c) { return c; }
        @Override public void delete(Integer id) { }
    }

    private static final class FakeTerceros implements ProveedorRepository, OperadorLogisticoRepository {
        private final Map<Integer, Tercero> datos = new HashMap<>();

        void agregar(int id, String estado) {
            datos.put(id, new Tercero(id, "JURIDICA", "Tercero " + id, "30-" + id, null, null, null, "Argentina", estado));
        }

        @Override public Tercero create(Tercero t) { return t; }
        @Override public Optional<Tercero> findById(Integer id) { return Optional.ofNullable(datos.get(id)); }
        @Override public List<Tercero> findAll() { return List.copyOf(datos.values()); }
        @Override public Tercero update(Tercero t) { return t; }
        @Override public void delete(Integer id) { }
    }
}
