package com.uade.tpo.repository.jdbc;

import com.uade.tpo.config.DatabaseConnectionManager;
import com.uade.tpo.model.relacional.Cliente;
import com.uade.tpo.model.relacional.Tercero;
import com.uade.tpo.repository.ClienteRepository;

import java.util.List;
import java.util.Optional;

/**
 * Clientes guardados como terceros con el rol CLIENTE (tablas tercero y
 * tercero_rol). id_cliente es el id_tercero.
 */
public class JdbcClienteRepository implements ClienteRepository {
    private static final String TIPO_PERSONA_POR_DEFECTO = "JURIDICA";

    private final JdbcTerceroRepository terceros;

    public JdbcClienteRepository() {
        this(DatabaseConnectionManager.getInstance());
    }

    public JdbcClienteRepository(DatabaseConnectionManager connections) {
        this.terceros = new JdbcTerceroRepository(connections, "CLIENTE");
    }

    @Override
    public Cliente create(Cliente cliente) {
        Tercero creado = terceros.create(toTercero(cliente));
        cliente.setIdCliente(creado.idTercero());
        cliente.setTipoPersona(creado.tipoPersona());
        return cliente;
    }

    @Override
    public Optional<Cliente> findById(Integer id) {
        return terceros.findById(id).map(JdbcClienteRepository::toCliente);
    }

    @Override
    public List<Cliente> findAll() {
        return terceros.findAll().stream().map(JdbcClienteRepository::toCliente).toList();
    }

    @Override
    public Cliente update(Cliente cliente) {
        if (cliente.getIdCliente() == null) throw new IllegalArgumentException("El id del cliente es obligatorio");
        terceros.update(toTercero(cliente));
        return cliente;
    }

    @Override
    public void delete(Integer id) {
        terceros.delete(id);
    }

    private static Tercero toTercero(Cliente c) {
        String tipo = c.getTipoPersona() == null ? TIPO_PERSONA_POR_DEFECTO : c.getTipoPersona();
        return new Tercero(c.getIdCliente(), tipo, c.getRazonSocial(), c.getCuit(), c.getEmail(),
                c.getTelefono(), c.getDireccion(), c.getPais(), c.getEstado());
    }

    private static Cliente toCliente(Tercero t) {
        Cliente c = new Cliente(t.idTercero(), t.razonSocial(), t.cuit(), t.email(), t.telefono(),
                t.direccion(), t.pais(), t.estado());
        c.setTipoPersona(t.tipoPersona());
        return c;
    }
}
