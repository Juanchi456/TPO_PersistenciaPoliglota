package com.uade.tpo.repository.jdbc;

import com.uade.tpo.config.DatabaseConnectionManager;
import com.uade.tpo.model.dto.sesion.SesionDetalle;
import com.uade.tpo.model.relacional.EstadoSesion;
import com.uade.tpo.model.relacional.RolUsuario;
import com.uade.tpo.repository.RepositoryException;
import com.uade.tpo.repository.SesionRepository;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcSesionRepository implements SesionRepository {
    /** También lo usa JdbcUsuarioRepository al dar de baja o desactivar un usuario. */
    static final String CERRAR_ACTIVAS_DE_USUARIO =
            "UPDATE sesion SET estado = 'CERRADA', fecha_fin = LOCALTIMESTAMP WHERE id_usuario = ? AND estado = 'ACTIVA'";

    private static final String SELECT_DETALLE = """
            SELECT s.id_sesion, s.id_usuario, u.email, u.nombre || ' ' || u.apellido AS nombre_completo, u.id_rol,
                   s.fecha_inicio, s.fecha_fin, s.estado,
                   FLOOR(EXTRACT(EPOCH FROM (COALESCE(s.fecha_fin, LOCALTIMESTAMP) - s.fecha_inicio)) / 60)::BIGINT AS minutos
            FROM sesion s
            JOIN usuario u ON u.id_usuario = s.id_usuario
            """;

    private final DatabaseConnectionManager connections;

    public JdbcSesionRepository() {
        this(DatabaseConnectionManager.getInstance());
    }

    public JdbcSesionRepository(DatabaseConnectionManager connections) {
        this.connections = connections;
    }

    @Override
    public SesionDetalle abrir(int idUsuario) {
        String sql = "INSERT INTO sesion (id_usuario, fecha_inicio, estado) VALUES (?, LOCALTIMESTAMP, 'ACTIVA') RETURNING id_sesion";
        try (Connection connection = connections.getPostgresConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, idUsuario);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) throw new SQLException("PostgreSQL no devolvió el id de la sesión");
                int id = result.getInt(1);
                return findById(id).orElseThrow(() -> new RepositoryException("Sesión recién creada inexistente: " + id));
            }
        } catch (SQLException e) {
            if ("23505".equals(e.getSQLState())) {
                throw new IllegalStateException("El usuario " + idUsuario + " ya tiene una sesión activa.");
            }
            throw new RepositoryException("No se pudo iniciar la sesión", e);
        }
    }

    @Override
    public Optional<SesionDetalle> findById(int idSesion) {
        List<SesionDetalle> result = query(SELECT_DETALLE + " WHERE s.id_sesion = ?", idSesion);
        return result.stream().findFirst();
    }

    @Override
    public Optional<SesionDetalle> activaDeUsuario(int idUsuario) {
        return query(SELECT_DETALLE + " WHERE s.id_usuario = ? AND s.estado = 'ACTIVA'", idUsuario).stream().findFirst();
    }

    @Override
    public List<SesionDetalle> activas() {
        return query(SELECT_DETALLE + " WHERE s.estado = 'ACTIVA' ORDER BY s.fecha_inicio");
    }

    @Override
    public List<SesionDetalle> historialDeUsuario(int idUsuario) {
        return query(SELECT_DETALLE + " WHERE s.id_usuario = ? ORDER BY s.fecha_inicio DESC, s.id_sesion DESC", idUsuario);
    }

    @Override
    public boolean cerrar(int idSesion, EstadoSesion estadoFinal) {
        return update("UPDATE sesion SET estado = ?, fecha_fin = LOCALTIMESTAMP WHERE id_sesion = ? AND estado = 'ACTIVA'",
                estadoFinal.name(), idSesion) > 0;
    }

    @Override
    public int cerrarDeUsuario(int idUsuario) {
        return update(CERRAR_ACTIVAS_DE_USUARIO, idUsuario);
    }

    @Override
    public int expirarIniciadasHaceMasDe(int horas) {
        return update("""
                UPDATE sesion SET estado = 'EXPIRADA', fecha_fin = LOCALTIMESTAMP
                WHERE estado = 'ACTIVA' AND fecha_inicio < LOCALTIMESTAMP - make_interval(hours => ?)
                """, horas);
    }

    private List<SesionDetalle> query(String sql, Object... params) {
        try (Connection connection = connections.getPostgresConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) statement.setObject(i + 1, params[i]);
            try (ResultSet result = statement.executeQuery()) {
                List<SesionDetalle> rows = new ArrayList<>();
                while (result.next()) rows.add(map(result));
                return rows;
            }
        } catch (SQLException e) {
            throw new RepositoryException("No se pudieron consultar las sesiones", e);
        }
    }

    private int update(String sql, Object... params) {
        try (Connection connection = connections.getPostgresConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) statement.setObject(i + 1, params[i]);
            return statement.executeUpdate();
        } catch (SQLException e) {
            throw new RepositoryException("No se pudieron actualizar las sesiones", e);
        }
    }

    private static SesionDetalle map(ResultSet r) throws SQLException {
        Timestamp fin = r.getTimestamp("fecha_fin");
        Integer idRol = (Integer) r.getObject("id_rol");
        return new SesionDetalle(r.getInt("id_sesion"), r.getInt("id_usuario"), r.getString("email"),
                r.getString("nombre_completo"), idRol == null ? "-" : RolUsuario.fromId(idRol).name(),
                r.getTimestamp("fecha_inicio").toLocalDateTime(), fin == null ? null : fin.toLocalDateTime(),
                EstadoSesion.fromValue(r.getString("estado")), r.getLong("minutos"));
    }
}
