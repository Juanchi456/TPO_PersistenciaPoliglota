package com.uade.tpo.service;

import com.uade.tpo.model.relacional.Cliente;
import com.uade.tpo.model.relacional.Tercero;
import com.uade.tpo.model.relacional.Usuario;
import com.uade.tpo.model.relacional.Estado;
import com.uade.tpo.model.relacional.TipoPersona;
import com.uade.tpo.model.relacional.RolUsuario;
import com.uade.tpo.repository.*;

import java.util.List;
import com.uade.tpo.repository.jdbc.JdbcClienteRepository;
import com.uade.tpo.repository.jdbc.JdbcTerceroRepository;
import com.uade.tpo.repository.jdbc.JdbcUsuarioRepository;
import com.uade.tpo.repository.neo4j.Neo4jPartyProjectionRepositoryImpl;

/**
 * Casos de uso ABM. PostgreSQL confirma primero; Neo4j se actualiza después
 * como proyección. MongoDB no participa porque no es dueño de estos maestros.
 */
public class AbmMaestrosService {
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(AbmMaestrosService.class);
    private final ClienteRepository clientes;
    private final ProveedorRepository proveedores;
    private final OperadorLogisticoRepository operadores;
    private final UsuarioRepository usuarios;
    private final Neo4jPartyProjectionRepository graph;

    public AbmMaestrosService(ClienteRepository clientes, ProveedorRepository proveedores,
                              OperadorLogisticoRepository operadores, UsuarioRepository usuarios,
                              Neo4jPartyProjectionRepository graph) {
        this.clientes = clientes;
        this.proveedores = proveedores;
        this.operadores = operadores;
        this.usuarios = usuarios;
        this.graph = graph;
    }

    public static AbmMaestrosService fromDatabase() {
        return new AbmMaestrosService(
                new JdbcClienteRepository(),
                new JdbcTerceroRepository("PROVEEDOR"),
                new JdbcTerceroRepository("OPERADOR_LOGISTICO"),
                new JdbcUsuarioRepository(),
                new Neo4jPartyProjectionRepositoryImpl());
    }

    public Cliente altaCliente(Cliente cliente) {
        validateCliente(cliente);
        Cliente created = clientes.create(cliente);
        graph.upsertCliente(created);
        log.info("Alta de cliente {}", created.getIdCliente());
        return created;
    }

    public Cliente modificarCliente(Cliente cliente) {
        validateCliente(cliente);
        Cliente updated = clientes.update(cliente);
        graph.upsertCliente(updated);
        log.info("Modificación de cliente {}", updated.getIdCliente());
        return updated;
    }

    public void bajaCliente(Integer id) {
        clientes.delete(id);
        graph.deleteCliente(id);
        log.info("Baja lógica de cliente {}", id);
    }

    public List<Cliente> listarClientes() {
        return clientes.findAll();
    }

    public Tercero altaProveedor(Tercero proveedor) {
        validateTercero(proveedor);
        Tercero created = proveedores.create(withRole(proveedor, "PROVEEDOR"));
        graph.upsertTercero(created);
        log.info("Alta de proveedor {}", created.idTercero());
        return created;
    }

    public Tercero modificarProveedor(Tercero proveedor) {
        validateTercero(proveedor);
        Tercero updated = proveedores.update(withRole(proveedor, "PROVEEDOR"));
        graph.upsertTercero(updated);
        log.info("Modificación de proveedor {}", updated.idTercero());
        return updated;
    }

    public void bajaProveedor(Integer id) {
        proveedores.delete(id);
        graph.deleteTercero(id);
        log.info("Baja lógica de proveedor {}", id);
    }

    public List<Tercero> listarProveedores() {
        return proveedores.findAll();
    }

    public Tercero altaOperador(Tercero operador) {
        validateTercero(operador);
        Tercero created = operadores.create(withRole(operador, "OPERADOR_LOGISTICO"));
        graph.upsertTercero(created);
        log.info("Alta de operador logístico {}", created.idTercero());
        return created;
    }

    public Tercero modificarOperador(Tercero operador) {
        validateTercero(operador);
        Tercero updated = operadores.update(withRole(operador, "OPERADOR_LOGISTICO"));
        graph.upsertTercero(updated);
        log.info("Modificación de operador logístico {}", updated.idTercero());
        return updated;
    }

    public void bajaOperador(Integer id) {
        operadores.delete(id);
        graph.deleteTercero(id);
        log.info("Baja lógica de operador logístico {}", id);
    }

    public List<Tercero> listarOperadores() {
        return operadores.findAll();
    }

    public Usuario altaUsuario(Usuario usuario) {
        Estado.fromValue(usuario.getEstado());
        RolUsuario.fromId(usuario.getIdRol());
        Usuario created = usuarios.create(usuario);
        log.info("Alta de usuario {} con rol {}", created.getIdUsuario(), created.getIdRol());
        return created;
    }

    public Usuario modificarUsuario(Usuario usuario) {
        Estado.fromValue(usuario.getEstado());
        RolUsuario.fromId(usuario.getIdRol());
        Usuario updated = usuarios.update(usuario);
        log.info("Modificación de usuario {}", updated.getIdUsuario());
        return updated;
    }

    public void bajaUsuario(Integer id) {
        usuarios.delete(id);
        log.info("Baja lógica de usuario {}", id);
    }

    public List<Usuario> listarUsuarios() {
        return usuarios.findAll();
    }

    private static Tercero withRole(Tercero tercero, String role) {
        return new Tercero(tercero.idTercero(), tercero.tipoPersona(), tercero.razonSocial(), tercero.cuit(),
                tercero.email(), tercero.telefono(), tercero.direccion(), tercero.pais(), tercero.estado());
    }

    private static void validateCliente(Cliente cliente) {
        Estado.fromValue(cliente.getEstado());
        if (cliente.getTipoPersona() != null) TipoPersona.fromValue(cliente.getTipoPersona());
    }

    private static void validateTercero(Tercero tercero) {
        TipoPersona.fromValue(tercero.tipoPersona());
        Estado.fromValue(tercero.estado());
    }
}
