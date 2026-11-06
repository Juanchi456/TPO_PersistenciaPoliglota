package com.uade.tpo.repository.jdbc;

import com.uade.tpo.config.DatabaseConnectionManager;
import com.uade.tpo.model.dto.ContenedorAggregate;
import com.uade.tpo.model.relacional.Contenedor;
import com.uade.tpo.model.relacional.ContenedorSensor;
import com.uade.tpo.model.relacional.Sensor;
import com.uade.tpo.repository.ContenedorRepository;
import com.uade.tpo.repository.RepositoryException;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcContenedorRepository implements ContenedorRepository {
    private final DatabaseConnectionManager connections;

    public JdbcContenedorRepository() {
        this(DatabaseConnectionManager.getInstance());
    }

    public JdbcContenedorRepository(DatabaseConnectionManager connections) {
        this.connections = connections;
    }

    @Override
    public ContenedorAggregate create(ContenedorAggregate aggregate) {
        return persist(aggregate, false);
    }

    @Override
    public ContenedorAggregate update(ContenedorAggregate aggregate) {
        return persist(aggregate, true);
    }

    private ContenedorAggregate persist(ContenedorAggregate aggregate, boolean update) {
        validate(aggregate);
        try (Connection connection = connections.getPostgresConnection()) {
            connection.setAutoCommit(false);
            try {
                Contenedor c = aggregate.contenedor();
                if (update) {
                    execute(connection, """
                            UPDATE contenedor SET codigo_internacional=?, tipo=?, capacidad=?, estado=?
                            WHERE id_contenedor=?
                            """, c.codigoInternacional(), c.tipo(), c.capacidad(), c.estado(), c.idContenedor());
                    deleteSensors(connection, c.idContenedor());
                } else {
                    execute(connection, """
                            INSERT INTO contenedor (id_contenedor, codigo_internacional, tipo, capacidad, estado)
                            VALUES (?, ?, ?, ?, ?)
                            """, c.idContenedor(), c.codigoInternacional(), c.tipo(), c.capacidad(), c.estado());
                }
                for (Sensor sensor : aggregate.sensores()) {
                    execute(connection, """
                            INSERT INTO sensor (id_sensor, numero_serie, tipo, fabricante, modelo,
                            fecha_instalacion, fecha_ultima_lectura, estado_actual, bateria_actual)
                            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                            ON CONFLICT (id_sensor) DO UPDATE SET numero_serie=EXCLUDED.numero_serie,
                            tipo=EXCLUDED.tipo, fabricante=EXCLUDED.fabricante, modelo=EXCLUDED.modelo,
                            fecha_instalacion=EXCLUDED.fecha_instalacion,
                            fecha_ultima_lectura=EXCLUDED.fecha_ultima_lectura,
                            estado_actual=EXCLUDED.estado_actual, bateria_actual=EXCLUDED.bateria_actual
                            """, sensor.idSensor(), sensor.numeroSerie(), sensor.tipo(), sensor.fabricante(),
                            sensor.modelo(), timestamp(sensor.fechaInstalacion()),
                            timestamp(sensor.fechaUltimaLectura()), sensor.estadoActual(), sensor.bateriaActual());
                }
                for (ContenedorSensor relation : aggregate.asignacionesSensores()) {
                    execute(connection, "INSERT INTO contenedor_sensor VALUES (?, ?, ?, ?, ?)",
                            relation.idContenedor(), relation.idSensor(), timestamp(relation.fechaDesde()),
                            timestamp(relation.fechaHasta()), relation.motivoDesvinculacion());
                }
                connection.commit();
                return aggregate;
            } catch (SQLException ex) {
                try {
                    connection.rollback();
                } catch (SQLException rollbackError) {
                    ex.addSuppressed(rollbackError);
                }
                throw ex;
            }
        } catch (SQLException ex) {
            throw new RepositoryException("No se pudo persistir el contenedor "
                    + aggregate.contenedor().idContenedor(), ex);
        }
    }

    @Override
    public Optional<ContenedorAggregate> findById(String id) {
        try (Connection connection = connections.getPostgresConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT * FROM contenedor WHERE id_contenedor=?")) {
            statement.setString(1, id);
            try (ResultSet result = statement.executeQuery()) {
                return result.next()
                        ? Optional.of(load(connection, mapContainer(result)))
                        : Optional.empty();
            }
        } catch (SQLException ex) {
            throw new RepositoryException("No se pudo consultar el contenedor " + id, ex);
        }
    }

    @Override
    public List<ContenedorAggregate> findAll() {
        List<ContenedorAggregate> result = new ArrayList<>();
        try (Connection connection = connections.getPostgresConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT * FROM contenedor ORDER BY id_contenedor");
             ResultSet rows = statement.executeQuery()) {
            while (rows.next()) result.add(load(connection, mapContainer(rows)));
            return result;
        } catch (SQLException ex) {
            throw new RepositoryException("No se pudieron consultar los contenedores", ex);
        }
    }

    @Override
    public Optional<String> findEnvioId(String idContenedor, LocalDateTime fecha) {
        try (Connection connection = connections.getPostgresConnection();
             PreparedStatement statement = connection.prepareStatement("""
                     SELECT id_envio
                     FROM envio_contenedor
                     WHERE id_contenedor=?
                       AND fecha_asignacion <= ?
                       AND (fecha_desasignacion IS NULL OR ? < fecha_desasignacion)
                     ORDER BY fecha_asignacion DESC
                     LIMIT 1
                     """)) {
            Timestamp momento = timestamp(fecha);
            statement.setString(1, idContenedor);
            statement.setTimestamp(2, momento);
            statement.setTimestamp(3, momento);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? Optional.of(result.getString("id_envio")) : Optional.empty();
            }
        } catch (SQLException ex) {
            throw new RepositoryException("No se pudo resolver el envío del contenedor " + idContenedor, ex);
        }
    }

    @Override
    public void delete(String id) {
        try (Connection connection = connections.getPostgresConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "UPDATE contenedor SET estado='INACTIVO' WHERE id_contenedor=?")) {
            statement.setString(1, id);
            if (statement.executeUpdate() == 0) {
                throw new RepositoryException("Contenedor inexistente: " + id);
            }
        } catch (SQLException ex) {
            throw new RepositoryException("No se pudo dar de baja el contenedor " + id, ex);
        }
    }

    private static ContenedorAggregate load(Connection connection, Contenedor container) throws SQLException {
        List<Sensor> sensors = new ArrayList<>();
        List<ContenedorSensor> relations = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT s.*, cs.fecha_desde, cs.fecha_hasta, cs.motivo_desvinculacion
                FROM sensor s JOIN contenedor_sensor cs ON cs.id_sensor=s.id_sensor
                WHERE cs.id_contenedor=? AND cs.fecha_hasta IS NULL
                """)) {
            statement.setString(1, container.idContenedor());
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    sensors.add(new Sensor(result.getString("id_sensor"), result.getString("numero_serie"),
                            result.getString("tipo"), result.getString("fabricante"), result.getString("modelo"),
                            localDateTime(result.getTimestamp("fecha_instalacion")),
                            localDateTime(result.getTimestamp("fecha_ultima_lectura")),
                            result.getString("estado_actual"), number(result.getBigDecimal("bateria_actual"))));
                    relations.add(new ContenedorSensor(container.idContenedor(), result.getString("id_sensor"),
                            result.getTimestamp("fecha_desde").toLocalDateTime(),
                            localDateTime(result.getTimestamp("fecha_hasta")),
                            result.getString("motivo_desvinculacion")));
                }
            }
        }
        return new ContenedorAggregate(container, sensors, relations);
    }

    private static Contenedor mapContainer(ResultSet result) throws SQLException {
        return new Contenedor(result.getString("id_contenedor"),
                result.getString("codigo_internacional"), result.getString("tipo"),
                result.getString("capacidad"), result.getString("estado"));
    }

    /** Reemplaza solo los vínculos vigentes: el historial de sensores retirados se conserva. */
    private static void deleteSensors(Connection connection, String id) throws SQLException {
        execute(connection, "DELETE FROM contenedor_sensor WHERE id_contenedor=? AND fecha_hasta IS NULL", id);
    }

    @Override
    public void registrarUltimaLectura(String idSensor, LocalDateTime fecha, Double bateria) {
        try (Connection connection = connections.getPostgresConnection();
             PreparedStatement statement = connection.prepareStatement("""
                     UPDATE sensor SET fecha_ultima_lectura=?, bateria_actual=COALESCE(?, bateria_actual)
                     WHERE id_sensor=? AND (fecha_ultima_lectura IS NULL OR fecha_ultima_lectura < ?)
                     """)) {
            statement.setTimestamp(1, timestamp(fecha));
            statement.setObject(2, bateria);
            statement.setString(3, idSensor);
            statement.setTimestamp(4, timestamp(fecha));
            statement.executeUpdate();
        } catch (SQLException ex) {
            throw new RepositoryException("No se pudo registrar la última lectura del sensor " + idSensor, ex);
        }
    }

    @Override
    public void retirarSensor(String idContenedor, String idSensor, String motivo, LocalDateTime fecha) {
        try (Connection connection = connections.getPostgresConnection()) {
            connection.setAutoCommit(false);
            try (PreparedStatement vinculo = connection.prepareStatement("""
                         UPDATE contenedor_sensor SET fecha_hasta=?, motivo_desvinculacion=?
                         WHERE id_contenedor=? AND id_sensor=? AND fecha_hasta IS NULL
                         """);
                 PreparedStatement sensor = connection.prepareStatement(
                         "UPDATE sensor SET estado_actual='INACTIVO' WHERE id_sensor=?")) {
                vinculo.setTimestamp(1, timestamp(fecha));
                vinculo.setString(2, motivo);
                vinculo.setString(3, idContenedor);
                vinculo.setString(4, idSensor);
                if (vinculo.executeUpdate() == 0) {
                    throw new IllegalArgumentException("El sensor " + idSensor
                            + " no está vinculado al contenedor " + idContenedor);
                }
                sensor.setString(1, idSensor);
                sensor.executeUpdate();
                connection.commit();
            } catch (SQLException | RuntimeException ex) {
                connection.rollback();
                throw ex;
            }
        } catch (SQLException ex) {
            throw new RepositoryException("No se pudo retirar el sensor " + idSensor, ex);
        }
    }

    private static void execute(Connection connection, String sql, Object... values) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            for (int i = 0; i < values.length; i++) statement.setObject(i + 1, values[i]);
            statement.executeUpdate();
        }
    }

    private static Timestamp timestamp(java.time.LocalDateTime value) {
        return value == null ? null : Timestamp.valueOf(value);
    }

    private static java.time.LocalDateTime localDateTime(Timestamp value) {
        return value == null ? null : value.toLocalDateTime();
    }

    private static Double number(java.math.BigDecimal value) {
        return value == null ? null : value.doubleValue();
    }

    private static void validate(ContenedorAggregate aggregate) {
        if (aggregate == null || aggregate.contenedor() == null
                || aggregate.contenedor().idContenedor() == null
                || aggregate.contenedor().idContenedor().isBlank()) {
            throw new IllegalArgumentException("El contenedor y su ID son obligatorios");
        }
    }
}
