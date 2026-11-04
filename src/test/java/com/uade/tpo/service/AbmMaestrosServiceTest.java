package com.uade.tpo.service;

import com.uade.tpo.model.relacional.Cliente;
import com.uade.tpo.model.relacional.Tercero;
import com.uade.tpo.model.relacional.Usuario;
import com.uade.tpo.model.relacional.RolUsuario;
import com.uade.tpo.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class AbmMaestrosServiceTest {
    private InMemoryClienteRepository clientes;
    private InMemoryTerceroRepository proveedores;
    private InMemoryTerceroRepository operadores;
    private InMemoryUsuarioRepository usuarios;
    private RecordingProjection graph;
    private AbmMaestrosService service;

    @BeforeEach
    void setUp() {
        clientes = new InMemoryClienteRepository();
        proveedores = new InMemoryTerceroRepository();
        operadores = new InMemoryTerceroRepository();
        usuarios = new InMemoryUsuarioRepository();
        graph = new RecordingProjection();
        service = new AbmMaestrosService(clientes, proveedores, operadores, usuarios, graph);
    }

    @Test
    void altaClientePersisteYProyectaEnNeo4j() {
        Cliente created = service.altaCliente(cliente(null, "Cliente nuevo"));

        assertNotNull(created.getIdCliente());
        assertEquals(created, clientes.findById(created.getIdCliente()).orElseThrow());
        assertEquals(List.of("upsertCliente:" + created.getIdCliente()), graph.operations);
    }

    @Test
    void listarClientesDevuelveLosRegistrosDelRepository() {
        clientes.create(cliente(null, "Cliente A"));
        clientes.create(cliente(null, "Cliente B"));

        assertEquals(2, service.listarClientes().size());
    }

    @Test
    void modificarClienteActualizaYProyectaEnNeo4j() {
        Cliente created = service.altaCliente(cliente(null, "Nombre anterior"));
        created.setRazonSocial("Nombre actualizado");

        service.modificarCliente(created);

        assertEquals("Nombre actualizado", clientes.findById(created.getIdCliente()).orElseThrow().getRazonSocial());
        assertEquals("upsertCliente:" + created.getIdCliente(), graph.operations.get(1));
    }

    @Test
    void bajaClienteEsLogicaYActualizaNeo4j() {
        Cliente created = service.altaCliente(cliente(null, "Cliente a desactivar"));

        service.bajaCliente(created.getIdCliente());

        assertEquals("INACTIVO", clientes.findById(created.getIdCliente()).orElseThrow().getEstado());
        assertEquals("deleteCliente:" + created.getIdCliente(), graph.operations.get(1));
    }

    @Test
    void abmProveedorPersisteListaModificaDaDeBajaYProyecta() {
        Tercero created = service.altaProveedor(tercero(null, "Proveedor"));
        assertEquals(1, service.listarProveedores().size());

        Tercero updated = tercero(created.idTercero(), "Proveedor actualizado");
        service.modificarProveedor(updated);
        service.bajaProveedor(created.idTercero());

        assertEquals("Proveedor actualizado", proveedores.findById(created.idTercero()).orElseThrow().razonSocial());
        assertEquals("INACTIVO", proveedores.findById(created.idTercero()).orElseThrow().estado());
        assertEquals(List.of(
                "upsertTercero:" + created.idTercero(),
                "upsertTercero:" + created.idTercero(),
                "deleteTercero:" + created.idTercero()), graph.operations);
    }

    @Test
    void abmOperadorPersisteListaModificaDaDeBajaYProyecta() {
        Tercero created = service.altaOperador(tercero(null, "Operador"));
        assertEquals(1, service.listarOperadores().size());

        service.modificarOperador(tercero(created.idTercero(), "Operador actualizado"));
        service.bajaOperador(created.idTercero());

        assertEquals("INACTIVO", operadores.findById(created.idTercero()).orElseThrow().estado());
        assertEquals(List.of(
                "upsertTercero:" + created.idTercero(),
                "upsertTercero:" + created.idTercero(),
                "deleteTercero:" + created.idTercero()), graph.operations);
    }

    @Test
    void abmUsuarioPersisteListaModificaYDaDeBajaSinProyectarEnNeo4j() {
        Usuario created = service.altaUsuario(usuario(null, "Ana"));
        assertEquals(1, service.listarUsuarios().size());

        created.setNombre("Ana actualizada");
        service.modificarUsuario(created);
        service.bajaUsuario(created.getIdUsuario());

        Usuario stored = usuarios.findById(created.getIdUsuario()).orElseThrow();
        assertEquals("Ana actualizada", stored.getNombre());
        assertEquals("INACTIVO", stored.getEstado());
        assertTrue(graph.operations.isEmpty());
    }

    @Test
    void rechazaUsuarioSinRol() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> service.altaUsuario(new Usuario(null, null, null, "SinRol", "Perez",
                        "sinrol@mail.com", "password", LocalDateTime.now(), "ACTIVO")));

        assertEquals("El rol del usuario es obligatorio", error.getMessage());
    }

    private static Cliente cliente(Integer id, String name) {
        return new Cliente(id, name, "20-12345678-9", name.toLowerCase().replace(" ", "") + "@mail.com",
                "1122334455", "Direccion 1", "Argentina", "ACTIVO");
    }

    private static Tercero tercero(Integer id, String name) {
        return new Tercero(id, "JURIDICA", name, "30-12345678-0",
                name.toLowerCase().replace(" ", "") + "@mail.com", "1122334455",
                "Direccion 1", "Argentina", "ACTIVO");
    }

    private static Usuario usuario(Integer id, String name) {
        return new Usuario(id, null, RolUsuario.EMPLEADO.id(), name, "Perez", name.toLowerCase() + "@mail.com",
                "password", LocalDateTime.now(), "ACTIVO");
    }

    private static final class InMemoryClienteRepository implements ClienteRepository {
        private final List<Cliente> data = new ArrayList<>();
        private int sequence = 1;

        public Cliente create(Cliente value) {
            value.setIdCliente(sequence++);
            data.add(value);
            return value;
        }

        public Optional<Cliente> findById(Integer id) {
            return data.stream().filter(value -> id.equals(value.getIdCliente())).findFirst();
        }

        public List<Cliente> findAll() { return new ArrayList<>(data); }

        public Cliente update(Cliente value) {
            findById(value.getIdCliente()).orElseThrow();
            return value;
        }

        public void delete(Integer id) { findById(id).orElseThrow().setEstado("INACTIVO"); }
    }

    private static final class InMemoryTerceroRepository implements ProveedorRepository, OperadorLogisticoRepository {
        private final List<Tercero> data = new ArrayList<>();
        private int sequence = 1;

        public Tercero create(Tercero value) {
            Tercero created = new Tercero(sequence++, value.tipoPersona(), value.razonSocial(), value.cuit(),
                    value.email(), value.telefono(), value.direccion(), value.pais(), value.estado());
            data.add(created);
            return created;
        }

        public Optional<Tercero> findById(Integer id) {
            return data.stream().filter(value -> id.equals(value.idTercero())).findFirst();
        }

        public List<Tercero> findAll() { return new ArrayList<>(data); }

        public Tercero update(Tercero value) {
            Tercero existing = findById(value.idTercero()).orElseThrow();
            data.set(data.indexOf(existing), value);
            return value;
        }

        public void delete(Integer id) {
            Tercero existing = findById(id).orElseThrow();
            data.set(data.indexOf(existing), new Tercero(existing.idTercero(), existing.tipoPersona(),
                    existing.razonSocial(), existing.cuit(), existing.email(), existing.telefono(),
                    existing.direccion(), existing.pais(), "INACTIVO"));
        }
    }

    private static final class InMemoryUsuarioRepository implements UsuarioRepository {
        private final List<Usuario> data = new ArrayList<>();
        private int sequence = 1;

        public Usuario create(Usuario value) {
            value.setIdUsuario(sequence++);
            data.add(value);
            return value;
        }

        public Optional<Usuario> findById(Integer id) {
            return data.stream().filter(value -> id.equals(value.getIdUsuario())).findFirst();
        }

        public List<Usuario> findAll() { return new ArrayList<>(data); }

        public Usuario update(Usuario value) {
            findById(value.getIdUsuario()).orElseThrow();
            return value;
        }

        public void delete(Integer id) { findById(id).orElseThrow().setEstado("INACTIVO"); }
    }

    private static final class RecordingProjection implements Neo4jPartyProjectionRepository {
        private final List<String> operations = new ArrayList<>();

        public void upsertCliente(Cliente value) { operations.add("upsertCliente:" + value.getIdCliente()); }
        public void upsertTercero(Tercero value) { operations.add("upsertTercero:" + value.idTercero()); }
        public void deleteCliente(Integer id) { operations.add("deleteCliente:" + id); }
        public void deleteTercero(Integer id) { operations.add("deleteTercero:" + id); }
    }
}
