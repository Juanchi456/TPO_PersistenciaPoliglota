package com.uade.tpo.service;

import com.uade.tpo.model.dto.EnvioAggregate;
import com.uade.tpo.model.relacional.*;
import com.uade.tpo.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class AbmEnviosServiceTest {
    private final InMemoryClientes clients = new InMemoryClientes();
    private final InMemoryTerceros suppliers = new InMemoryTerceros();
    private final InMemoryTerceros operators = new InMemoryTerceros();
    private final InMemoryShipments shipments = new InMemoryShipments();
    private final RecordingShipmentProjection graph = new RecordingShipmentProjection();
    private AbmEnviosService service;
    private GenerarEnvioService generator;

    @BeforeEach
    void setUp() {
        clients.data.clear();
        suppliers.data.clear();
        operators.data.clear();
        shipments.data.clear();
        graph.operations.clear();
        clients.data.put(1, new Cliente(1, "Cliente", "20-12345678-9", "cliente@mail.com",
                "111", "Direccion", "Argentina", "ACTIVO"));
        suppliers.data.put(2, new Tercero(2, "JURIDICA", "Proveedor", "30-12345678-0",
                "proveedor@mail.com", "222", "Direccion", "Argentina", "ACTIVO"));
        operators.data.put(3, new Tercero(3, "JURIDICA", "Operador", "30-12345678-1",
                "operador@mail.com", "333", "Direccion", "Argentina", "ACTIVO"));
        service = new AbmEnviosService(shipments, clients, suppliers, operators, graph);
        generator = new GenerarEnvioService(shipments, clients, suppliers, operators, null, graph);
    }

    @Test
    void casoDeUsoGeneraElEnvioYProyecta() {
        EnvioAggregate created = generator.ejecutar(aggregate("ENV-USE-CASE", 1, 1, 2, 3));

        assertEquals("ENV-USE-CASE", created.envio().idEnvio());
        assertEquals(created, shipments.findById("ENV-USE-CASE").orElseThrow());
        assertEquals(List.of("upsert:ENV-USE-CASE"), graph.operations);
    }

    @Test
    void altaValidaPersisteElAgregadoYProyecta() {
        EnvioAggregate created = service.alta(aggregate("ENV-1", 1, 1, 2, 3));

        assertEquals(created, shipments.findById("ENV-1").orElseThrow());
        assertEquals(List.of("upsert:ENV-1"), graph.operations);
    }

    @Test
    void rechazaClienteInexistente() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> service.alta(aggregate("ENV-2", 99, 1, 2, 3)));

        assertEquals("El cliente no existe o está inactivo", error.getMessage());
        assertTrue(shipments.data.isEmpty());
    }

    @Test
    void rechazaTramosNoConsecutivos() {
        EnvioAggregate value = aggregate("ENV-3", 1, 2, 2, 3);

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> service.alta(value));

        assertEquals("Los tramos deben tener IDs y orden consecutivo desde 1", error.getMessage());
    }

    @Test
    void rechazaOperadorDeTramoSinCosto() {
        EnvioAggregate base = aggregate("ENV-6", 1, 1, 2, 3);
        Tramo t = base.tramos().get(0);
        Tramo sinCosto = new Tramo(t.idTramo(), t.idEnvio(), t.orden(), t.medioTransporte(), t.origen(), t.origenPais(), t.destino(), t.destinoPais(),
                t.fechaSalidaPlanificada(), null, t.fechaLlegadaEstimada(), null, t.estado(),
                t.idOperadorLogistico(), null, t.idProveedor(), t.costoProveedor());
        EnvioAggregate value = new EnvioAggregate(base.envio(), base.contenedores(), base.sensores(),
                base.asignacionesContenedores(), base.asignacionesSensores(), List.of(sinCosto));

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> service.alta(value));

        assertEquals("El costo del operador logístico del tramo 1 debe ser mayor que cero", error.getMessage());
    }

    @Test
    void costoDelTramoEsLaSumaDeOperadorYProveedor() {
        assertEquals(new BigDecimal("50"), aggregate("ENV-7", 1, 1, 2, 3).tramos().get(0).costo());
    }

    @Test
    void bajaCancelaYDesactivaLaProyeccion() {
        service.alta(aggregate("ENV-4", 1, 1, 2, 3));

        service.baja("ENV-4");

        assertEquals("CANCELADO", shipments.findById("ENV-4").orElseThrow().envio().estado());
        assertEquals(List.of("upsert:ENV-4", "deactivate:ENV-4"), graph.operations);
    }

    @Test
    void noPermiteCancelarEnvioEntregado() {
        service.alta(aggregate("ENV-5", 1, 1, 2, 3, "ENTREGADO"));

        assertThrows(IllegalStateException.class, () -> service.baja("ENV-5"));
        assertEquals("ENTREGADO", shipments.findById("ENV-5").orElseThrow().envio().estado());
    }

    private static EnvioAggregate aggregate(String id, int client, int order, int supplier, int operator) {
        return aggregate(id, client, order, supplier, operator, "EN_TRANSITO");
    }

    private static EnvioAggregate aggregate(String id, int client, int order, int supplier,
                                            int operator, String state) {
        LocalDateTime now = LocalDateTime.now();
        Envio shipment = new Envio(id, client, "TRACK-" + id, LocalDate.now(), null, null,
                now.plusDays(2), null, "Buenos Aires", "Argentina", "Madrid", "España",
                state, "ALTA", BigDecimal.TEN, BigDecimal.ONE, BigDecimal.valueOf(100), now);
        Contenedor container = new Contenedor("CONT-" + id, "INT-" + id, "DRY", "20T", "ASIGNADO");
        return new EnvioAggregate(shipment, List.of(container), List.of(),
                List.of(new EnvioContenedor(id, container.idContenedor(), now, null)),
                List.of(),
                List.of(new Tramo("TRAMO-" + id, id, order, "CAMION", "Rosario", "Argentina", "Puerto de Rosario", "Argentina",
                        now, null, now.plusHours(5), null, "PENDIENTE",
                        operator, BigDecimal.valueOf(30), supplier, BigDecimal.valueOf(20))));
    }

    private static final class InMemoryClientes implements ClienteRepository {
        private final Map<Integer, Cliente> data = new HashMap<>();
        public Cliente create(Cliente value) { data.put(value.getIdCliente(), value); return value; }
        public Optional<Cliente> findById(Integer id) { return Optional.ofNullable(data.get(id)); }
        public List<Cliente> findAll() { return new ArrayList<>(data.values()); }
        public Cliente update(Cliente value) { return data.put(value.getIdCliente(), value); }
        public void delete(Integer id) { data.get(id).setEstado("INACTIVO"); }
    }

    private static final class InMemoryTerceros implements ProveedorRepository, OperadorLogisticoRepository {
        private final Map<Integer, Tercero> data = new HashMap<>();
        public Tercero create(Tercero value) { data.put(value.idTercero(), value); return value; }
        public Optional<Tercero> findById(Integer id) { return Optional.ofNullable(data.get(id)); }
        public List<Tercero> findAll() { return new ArrayList<>(data.values()); }
        public Tercero update(Tercero value) { data.put(value.idTercero(), value); return value; }
        public void delete(Integer id) {
            Tercero value = data.get(id);
            data.put(id, new Tercero(value.idTercero(), value.tipoPersona(), value.razonSocial(), value.cuit(),
                    value.email(), value.telefono(), value.direccion(), value.pais(), "INACTIVO"));
        }
    }

    private static final class InMemoryShipments implements EnvioRepository {
        private final Map<String, EnvioAggregate> data = new HashMap<>();
        public EnvioAggregate create(EnvioAggregate value) { data.put(value.envio().idEnvio(), value); return value; }
        public Optional<EnvioAggregate> findById(String id) { return Optional.ofNullable(data.get(id)); }
        public List<EnvioAggregate> findAll() { return new ArrayList<>(data.values()); }
        public EnvioAggregate update(EnvioAggregate value) { data.put(value.envio().idEnvio(), value); return value; }
        public void delete(String id) {
            EnvioAggregate value = data.get(id);
            Envio e = value.envio();
            data.put(id, new EnvioAggregate(new Envio(e.idEnvio(), e.idCliente(), e.codigoSeguimiento(),
                    e.fechaCreacion(), e.fechaDespachoPlanificada(), e.fechaDespachoReal(),
                    e.fechaEntregaPlanificada(), e.fechaEntregaReal(), e.origen(), e.origenPais(),
                    e.destino(), e.destinoPais(), "CANCELADO", e.prioridad(), e.peso(), e.volumen(),
                    e.costoTotal(), e.fechaUltimaActualizacion()), value.contenedores(), value.sensores(),
                    value.asignacionesContenedores(), value.asignacionesSensores(), value.tramos()));
        }
    }

    private static final class RecordingShipmentProjection implements Neo4jShipmentProjectionRepository {
        private final List<String> operations = new ArrayList<>();
        public void upsert(EnvioAggregate value) { operations.add("upsert:" + value.envio().idEnvio()); }
        public void deactivate(String id) { operations.add("deactivate:" + id); }
    }
}
