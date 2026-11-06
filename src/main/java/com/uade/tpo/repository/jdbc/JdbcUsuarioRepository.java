package com.uade.tpo.repository.jdbc;

import com.uade.tpo.config.DatabaseConnectionManager;
import com.uade.tpo.model.relacional.Usuario;
import com.uade.tpo.repository.RepositoryException;
import com.uade.tpo.repository.UsuarioRepository;
import com.uade.tpo.seguridad.ContrasenaHasher;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcUsuarioRepository implements UsuarioRepository {
    private final DatabaseConnectionManager connections;

    public JdbcUsuarioRepository() {
        this(DatabaseConnectionManager.getInstance());
    }

    public JdbcUsuarioRepository(DatabaseConnectionManager connections) {
        this.connections = connections;
    }

    @Override
    public Usuario create(Usuario usuario) {
        String sql = """
                INSERT INTO usuario (id_cliente, id_rol, nombre, apellido, email, contrasena_encriptada, fecha_registro, estado)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?) RETURNING id_usuario
                """;
        try (Connection connection = connections.getPostgresConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            bind(statement, usuario, true);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) throw new SQLException("PostgreSQL no devolvió el id del usuario");
                usuario.setIdUsuario(result.getInt(1));
            }
            return usuario;
        } catch (SQLException e) {
            throw new RepositoryException("No se pudo crear el usuario", e);
        }
    }

    @Override
    public Optional<Usuario> findById(Integer id) {
        String sql = "SELECT id_usuario, id_cliente, id_rol, nombre, apellido, email, contrasena_encriptada, fecha_registro, estado FROM usuario WHERE id_usuario = ?";
        try (Connection connection = connections.getPostgresConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, id);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? Optional.of(map(result)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new RepositoryException("No se pudo consultar el usuario", e);
        }
    }

    @Override
    public Optional<Usuario> findByEmail(String email) {
        String sql = "SELECT id_usuario, id_cliente, id_rol, nombre, apellido, email, contrasena_encriptada, fecha_registro, estado FROM usuario WHERE LOWER(email) = LOWER(?)";
        try (Connection connection = connections.getPostgresConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, email);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? Optional.of(map(result)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new RepositoryException("No se pudo consultar el usuario", e);
        }
    }

    @Override
    public List<Usuario> findAll() {
        List<Usuario> users = new ArrayList<>();
        String sql = "SELECT id_usuario, id_cliente, id_rol, nombre, apellido, email, contrasena_encriptada, fecha_registro, estado FROM usuario ORDER BY id_usuario";
        try (Connection connection = connections.getPostgresConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            while (result.next()) users.add(map(result));
            return users;
        } catch (SQLException e) {
            throw new RepositoryException("No se pudieron consultar los usuarios", e);
        }
    }

    @Override
    public Usuario update(Usuario usuario) {
        if (usuario.getIdUsuario() == null) throw new IllegalArgumentException("El id del usuario es obligatorio");
        String sql = """
                UPDATE usuario SET id_cliente=?, id_rol=?, nombre=?, apellido=?, email=?,
                contrasena_encriptada=?, fecha_registro=?, estado=? WHERE id_usuario=?
                """;
        try (Connection connection = connections.getPostgresConnection()) {
            connection.setAutoCommit(false);
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                bind(statement, usuario, false);
                statement.setInt(9, usuario.getIdUsuario());
                if (statement.executeUpdate() == 0) throw new RepositoryException("Usuario inexistente: " + usuario.getIdUsuario());
                if ("INACTIVO".equalsIgnoreCase(usuario.getEstado())) cerrarSesiones(connection, usuario.getIdUsuario());
                connection.commit();
            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;
            }
            return usuario;
        } catch (SQLException e) {
            throw new RepositoryException("No se pudo actualizar el usuario", e);
        }
    }

    /** Baja lógica: el usuario queda INACTIVO y sus sesiones activas se cierran en la misma transacción. */
    @Override
    public void delete(Integer id) {
        try (Connection connection = connections.getPostgresConnection()) {
            connection.setAutoCommit(false);
            try (PreparedStatement statement = connection.prepareStatement("UPDATE usuario SET estado='INACTIVO' WHERE id_usuario=?")) {
                statement.setInt(1, id);
                if (statement.executeUpdate() == 0) throw new RepositoryException("Usuario inexistente: " + id);
                cerrarSesiones(connection, id);
                connection.commit();
            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new RepositoryException("No se pudo dar de baja el usuario", e);
        }
    }

    private static void cerrarSesiones(Connection connection, int idUsuario) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(JdbcSesionRepository.CERRAR_ACTIVAS_DE_USUARIO)) {
            statement.setInt(1, idUsuario);
            statement.executeUpdate();
        }
    }

    private static void bind(PreparedStatement statement, Usuario u, boolean includeGeneratedId) throws SQLException {
        statement.setObject(1, u.getIdCliente());
        statement.setObject(2, u.getIdRol());
        statement.setString(3, u.getNombre());
        statement.setString(4, u.getApellido());
        statement.setString(5, u.getEmail());
        statement.setString(6, ContrasenaHasher.hash(u.getContrasenaEncriptada()));
        statement.setTimestamp(7, Timestamp.valueOf(u.getFechaRegistro() != null ? u.getFechaRegistro() : LocalDateTime.now()));
        statement.setString(8, u.getEstado());
    }

    private static Usuario map(ResultSet result) throws SQLException {
        Timestamp registered = result.getTimestamp("fecha_registro");
        return new Usuario(result.getInt("id_usuario"), (Integer) result.getObject("id_cliente"),
                (Integer) result.getObject("id_rol"), result.getString("nombre"), result.getString("apellido"),
                result.getString("email"), result.getString("contrasena_encriptada"),
                registered == null ? null : registered.toLocalDateTime(), result.getString("estado"));
    }
}
