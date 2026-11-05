package com.uade.tpo.repository.jdbc;

import com.uade.tpo.config.DatabaseConnectionManager;
import com.uade.tpo.model.relacional.Cliente;
import com.uade.tpo.repository.ClienteRepository;
import com.uade.tpo.repository.RepositoryException;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcClienteRepository implements ClienteRepository {
    private final DatabaseConnectionManager connections;

    public JdbcClienteRepository() {
        this(DatabaseConnectionManager.getInstance());
    }

    public JdbcClienteRepository(DatabaseConnectionManager connections) {
        this.connections = connections;
    }

    @Override
    public Cliente create(Cliente cliente) {
        String terceroSql = """
                INSERT INTO tercero (tipo_persona, razon_social, cuit, email, telefono, direccion, pais, estado)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?) RETURNING id_tercero
                """;
        String clienteSql = "INSERT INTO cliente (id_cliente, razon_social, cuit, email, telefono, direccion, pais, estado) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        Connection connection = null;
        try {
            connection = connections.getPostgresConnection();
            connection.setAutoCommit(false);
            int id;
            try (PreparedStatement statement = connection.prepareStatement(terceroSql);
                 PreparedStatement clientStatement = connection.prepareStatement(clienteSql)) {
                bindTercero(statement, cliente);
                try (ResultSet result = statement.executeQuery()) {
                    if (!result.next()) throw new SQLException("PostgreSQL no devolvió el id del tercero");
                    id = result.getInt(1);
                }
                clientStatement.setInt(1, id);
                bindClientFields(clientStatement, cliente, 2);
                clientStatement.executeUpdate();
                try (PreparedStatement role = connection.prepareStatement(
                        "INSERT INTO tercero_rol (id_tercero, rol) VALUES (?, 'CLIENTE')")) {
                    role.setInt(1, id);
                    role.executeUpdate();
                }
            }
            connection.commit();
            cliente.setIdCliente(id);
            return cliente;
        } catch (SQLException e) {
            if (connection != null) {
                try {
                    connection.rollback();
                } catch (SQLException rollbackError) {
                    e.addSuppressed(rollbackError);
                }
            }
            throw new RepositoryException("No se pudo crear el cliente", e);
        } finally {
            if (connection != null) {
                try {
                    connection.close();
                } catch (SQLException closeError) {
                    throw new RepositoryException("No se pudo cerrar la conexión de PostgreSQL", closeError);
                }
            }
        }
    }

    @Override
    public Optional<Cliente> findById(Integer id) {
        return query("SELECT id_cliente, razon_social, cuit, email, telefono, direccion, pais, estado FROM cliente WHERE id_cliente = ?", id);
    }

    @Override
    public List<Cliente> findAll() {
        List<Cliente> clients = new ArrayList<>();
        try (Connection connection = connections.getPostgresConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT id_cliente, razon_social, cuit, email, telefono, direccion, pais, estado FROM cliente ORDER BY id_cliente");
             ResultSet result = statement.executeQuery()) {
            while (result.next()) clients.add(map(result));
            return clients;
        } catch (SQLException e) {
            throw new RepositoryException("No se pudieron consultar los clientes", e);
        }
    }

    @Override
    public Cliente update(Cliente cliente) {
        requireId(cliente.getIdCliente());
        String sql = "UPDATE cliente SET razon_social=?, cuit=?, email=?, telefono=?, direccion=?, pais=?, estado=? WHERE id_cliente=?";
        String thirdSql = "UPDATE tercero SET razon_social=?, cuit=?, email=?, telefono=?, direccion=?, pais=?, estado=? WHERE id_tercero=?";
        try (Connection connection = connections.getPostgresConnection()) {
            connection.setAutoCommit(false);
            try (PreparedStatement statement = connection.prepareStatement(sql);
                 PreparedStatement third = connection.prepareStatement(thirdSql)) {
                bindClientFields(statement, cliente);
                statement.setInt(8, cliente.getIdCliente());
                if (statement.executeUpdate() == 0) throw new RepositoryException("Cliente inexistente: " + cliente.getIdCliente());
                bindClientFields(third, cliente);
                third.setInt(8, cliente.getIdCliente());
                third.executeUpdate();
            }
            connection.commit();
            return cliente;
        } catch (SQLException e) {
            throw new RepositoryException("No se pudo actualizar el cliente", e);
        }
    }

    @Override
    public void delete(Integer id) {
        softDelete(id, "cliente", "id_cliente");
        softDelete(id, "tercero", "id_tercero");
    }

    private Optional<Cliente> query(String sql, int id) {
        try (Connection connection = connections.getPostgresConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, id);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? Optional.of(map(result)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new RepositoryException("No se pudo consultar el cliente " + id, e);
        }
    }

    private static Cliente map(ResultSet result) throws SQLException {
        return new Cliente(result.getInt("id_cliente"), result.getString("razon_social"), result.getString("cuit"),
                result.getString("email"), result.getString("telefono"), result.getString("direccion"),
                result.getString("pais"), result.getString("estado"));
    }

    private static void bindTercero(PreparedStatement statement, Cliente c) throws SQLException {
        statement.setString(1, "NATURAL");
        bindClientFields(statement, c, 2);
    }

    private static void bindClientFields(PreparedStatement statement, Cliente c) throws SQLException {
        bindClientFields(statement, c, 1);
    }

    private static void bindClientFields(PreparedStatement statement, Cliente c, int offset) throws SQLException {
        statement.setString(offset, c.getRazonSocial());
        statement.setString(offset + 1, c.getCuit());
        statement.setString(offset + 2, c.getEmail());
        statement.setString(offset + 3, c.getTelefono());
        statement.setString(offset + 4, c.getDireccion());
        statement.setString(offset + 5, c.getPais());
        statement.setString(offset + 6, c.getEstado());
    }

    private void softDelete(int id, String table, String key) {
        try (Connection connection = connections.getPostgresConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "UPDATE " + table + " SET estado = 'INACTIVO' WHERE " + key + " = ?")) {
            statement.setInt(1, id);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new RepositoryException("No se pudo dar de baja el cliente " + id, e);
        }
    }

    private static void requireId(Integer id) {
        if (id == null) throw new IllegalArgumentException("El id del cliente es obligatorio");
    }
}
