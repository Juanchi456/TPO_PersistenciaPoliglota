package com.uade.tpo.repository.jdbc;

import com.uade.tpo.config.DatabaseConnectionManager;
import com.uade.tpo.model.relacional.Tercero;
import com.uade.tpo.repository.OperadorLogisticoRepository;
import com.uade.tpo.repository.ProveedorRepository;
import com.uade.tpo.repository.RepositoryException;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Terceros de un rol comercial: CLIENTE, PROVEEDOR u OPERADOR_LOGISTICO. */
public class JdbcTerceroRepository implements ProveedorRepository, OperadorLogisticoRepository {
    private final DatabaseConnectionManager connections;
    private final String role;

    public JdbcTerceroRepository(String role) {
        this(DatabaseConnectionManager.getInstance(), role);
    }

    public JdbcTerceroRepository(DatabaseConnectionManager connections, String role) {
        if (!"CLIENTE".equals(role) && !"PROVEEDOR".equals(role) && !"OPERADOR_LOGISTICO".equals(role)) {
            throw new IllegalArgumentException("Rol comercial no soportado: " + role);
        }
        this.connections = connections;
        this.role = role;
    }

    @Override
    public Tercero create(Tercero tercero) {
        String insert = """
                INSERT INTO tercero (tipo_persona, razon_social, cuit, email, telefono, direccion, pais, estado)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?) RETURNING id_tercero
                """;
        try (Connection connection = connections.getPostgresConnection()) {
            connection.setAutoCommit(false);
            int id;
            try (PreparedStatement statement = connection.prepareStatement(insert);
                 PreparedStatement roleStatement = connection.prepareStatement(
                         "INSERT INTO tercero_rol (id_tercero, rol) VALUES (?, ?)")) {
                bind(statement, tercero);
                try (ResultSet result = statement.executeQuery()) {
                    if (!result.next()) throw new SQLException("PostgreSQL no devolvió el id del tercero");
                    id = result.getInt(1);
                }
                roleStatement.setInt(1, id);
                roleStatement.setString(2, role);
                roleStatement.executeUpdate();
            }
            connection.commit();
            return withId(tercero, id);
        } catch (SQLException e) {
            throw new RepositoryException("No se pudo crear el " + role.toLowerCase(), e);
        }
    }

    @Override
    public Optional<Tercero> findById(Integer id) {
        String sql = """
                SELECT t.id_tercero, t.tipo_persona, t.razon_social, t.cuit, t.email, t.telefono,
                       t.direccion, t.pais, t.estado
                FROM tercero t JOIN tercero_rol tr ON tr.id_tercero = t.id_tercero
                WHERE t.id_tercero = ? AND tr.rol = ?
                """;
        try (Connection connection = connections.getPostgresConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, id);
            statement.setString(2, role);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? Optional.of(map(result)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new RepositoryException("No se pudo consultar el " + role.toLowerCase(), e);
        }
    }

    @Override
    public List<Tercero> findAll() {
        String sql = """
                SELECT t.id_tercero, t.tipo_persona, t.razon_social, t.cuit, t.email, t.telefono,
                       t.direccion, t.pais, t.estado
                FROM tercero t JOIN tercero_rol tr ON tr.id_tercero = t.id_tercero
                WHERE tr.rol = ? ORDER BY t.id_tercero
                """;
        List<Tercero> resultList = new ArrayList<>();
        try (Connection connection = connections.getPostgresConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, role);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) resultList.add(map(result));
            }
            return resultList;
        } catch (SQLException e) {
            throw new RepositoryException("No se pudieron consultar los " + role.toLowerCase(), e);
        }
    }

    @Override
    public Tercero update(Tercero tercero) {
        if (tercero.idTercero() == null) throw new IllegalArgumentException("El id del tercero es obligatorio");
        String sql = """
                UPDATE tercero SET tipo_persona=?, razon_social=?, cuit=?, email=?, telefono=?,
                direccion=?, pais=?, estado=?
                WHERE id_tercero=? AND EXISTS
                (SELECT 1 FROM tercero_rol WHERE id_tercero=? AND rol=?)
                """;
        try (Connection connection = connections.getPostgresConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            bind(statement, tercero);
            statement.setInt(9, tercero.idTercero());
            statement.setInt(10, tercero.idTercero());
            statement.setString(11, role);
            if (statement.executeUpdate() == 0) throw new RepositoryException("Tercero inexistente para el rol " + role);
            return tercero;
        } catch (SQLException e) {
            throw new RepositoryException("No se pudo actualizar el " + role.toLowerCase(), e);
        }
    }

    @Override
    public void delete(Integer id) {
        String sql = """
                UPDATE tercero SET estado = 'INACTIVO'
                WHERE id_tercero = ? AND EXISTS
                (SELECT 1 FROM tercero_rol WHERE id_tercero=? AND rol=?)
                """;
        try (Connection connection = connections.getPostgresConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, id);
            statement.setInt(2, id);
            statement.setString(3, role);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new RepositoryException("No se pudo dar de baja el " + role.toLowerCase(), e);
        }
    }

    private static void bind(PreparedStatement statement, Tercero t) throws SQLException {
        statement.setString(1, t.tipoPersona());
        statement.setString(2, t.razonSocial());
        statement.setString(3, t.cuit());
        statement.setString(4, t.email());
        statement.setString(5, t.telefono());
        statement.setString(6, t.direccion());
        statement.setString(7, t.pais());
        statement.setString(8, t.estado());
    }

    private static Tercero map(ResultSet result) throws SQLException {
        return new Tercero(result.getInt("id_tercero"), result.getString("tipo_persona"),
                result.getString("razon_social"), result.getString("cuit"), result.getString("email"),
                result.getString("telefono"), result.getString("direccion"), result.getString("pais"),
                result.getString("estado"));
    }

    private static Tercero withId(Tercero t, int id) {
        return new Tercero(id, t.tipoPersona(), t.razonSocial(), t.cuit(), t.email(), t.telefono(),
                t.direccion(), t.pais(), t.estado());
    }
}
