package com.uade.tpo.repository.jdbc;

import com.uade.tpo.config.DatabaseConnectionManager;
import com.uade.tpo.model.dto.EnvioAggregate;
import com.uade.tpo.model.relacional.*;
import com.uade.tpo.repository.EnvioRepository;
import com.uade.tpo.repository.RepositoryException;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcEnvioRepository implements EnvioRepository {
    private final DatabaseConnectionManager connections;
    private final JdbcFinanzasRepository finanzas;

    public JdbcEnvioRepository() {
        this(DatabaseConnectionManager.getInstance(), new JdbcFinanzasRepository());
    }

    private static void bindEnvioUpdate(PreparedStatement s, Envio e) throws SQLException {
        s.setObject(1, e.idCliente());
        s.setString(2, e.codigoSeguimiento());
        s.setObject(3, e.fechaCreacion());
        s.setTimestamp(4, timestamp(e.fechaDespachoPlanificada()));
        s.setTimestamp(5, timestamp(e.fechaDespachoReal()));
        s.setTimestamp(6, timestamp(e.fechaEntregaPlanificada()));
        s.setTimestamp(7, timestamp(e.fechaEntregaReal()));
        s.setString(8, e.origen());
        s.setString(9, e.origenPais());
        s.setString(10, e.destino());
        s.setString(11, e.destinoPais());
        s.setString(12, e.estado());
        s.setString(13, e.prioridad());
        s.setBigDecimal(14, e.peso());
        s.setBigDecimal(15, e.volumen());
        s.setBigDecimal(16, e.costoTotal());
        s.setTimestamp(17, timestamp(e.fechaUltimaActualizacion()));
    }

    public JdbcEnvioRepository(DatabaseConnectionManager connections) {
        this(connections, new JdbcFinanzasRepository(connections));
    }

    public JdbcEnvioRepository(DatabaseConnectionManager connections, JdbcFinanzasRepository finanzas) {
        this.connections = connections;
        this.finanzas = finanzas;
    }

    @Override
    public EnvioAggregate create(EnvioAggregate aggregate) {
        return persist(aggregate, false);
    }

    @Override
    public EnvioAggregate update(EnvioAggregate aggregate) {
        return persist(aggregate, true);
    }

    private EnvioAggregate persist(EnvioAggregate aggregate, boolean update) {
        validateAggregate(aggregate);
        Envio e = aggregate.envio();
        try (Connection connection = connections.getPostgresConnection()) {
            connection.setAutoCommit(false);
            try {
                if (update) {
                try (PreparedStatement statement = connection.prepareStatement("""
                        UPDATE envio SET id_cliente=?, codigo_seguimiento=?, fecha_creacion=?,
                        fecha_despacho_planificada=?, fecha_despacho_real=?, fecha_entrega_planificada=?,
                        fecha_entrega_real=?, origen=?, origen_pais=?, destino=?, destino_pais=?,
                        estado=?, prioridad=?, peso=?, volumen=?, costo_total=?,
                        fecha_ultima_actualizacion=? WHERE id_envio=?
                        """)) {
                    bindEnvioUpdate(statement, e);
                    statement.setString(18, e.idEnvio());
                    if (statement.executeUpdate() == 0) throw new RepositoryException("Envío inexistente: " + e.idEnvio());
                }
                deleteChildren(connection, e.idEnvio());
                } else {
                try (PreparedStatement statement = connection.prepareStatement("""
                        INSERT INTO envio (id_envio, id_cliente, codigo_seguimiento, fecha_creacion,
                        fecha_despacho_planificada, fecha_despacho_real, fecha_entrega_planificada,
                        fecha_entrega_real, origen, origen_pais, destino, destino_pais, estado,
                        prioridad, peso, volumen, costo_total, fecha_ultima_actualizacion)
                        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                        """)) {
                    bindEnvio(statement, e);
                    statement.executeUpdate();
                }
                }
                upsertChildren(connection, aggregate);
                cerrarAsignacionesSiTerminado(connection, e.idEnvio());
                if (!update) {
                    finanzas.registrarGeneracion(connection, aggregate);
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
            throw new RepositoryException("No se pudo persistir el envío " + e.idEnvio(), ex);
        }
    }

    @Override
    public Optional<EnvioAggregate> findById(String idEnvio) {
        try (Connection connection = connections.getPostgresConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT * FROM envio WHERE id_envio = ?")) {
            statement.setString(1, idEnvio);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? Optional.of(loadAggregate(connection, mapEnvio(result))) : Optional.empty();
            }
        } catch (SQLException ex) {
            throw new RepositoryException("No se pudo consultar el envío " + idEnvio, ex);
        }
    }

    @Override
    public List<EnvioAggregate> findAll() {
        List<EnvioAggregate> result = new ArrayList<>();
        try (Connection connection = connections.getPostgresConnection();
             PreparedStatement statement = connection.prepareStatement("SELECT * FROM envio ORDER BY fecha_creacion DESC");
             ResultSet rows = statement.executeQuery()) {
            while (rows.next()) result.add(loadAggregate(connection, mapEnvio(rows)));
            return result;
        } catch (SQLException ex) {
            throw new RepositoryException("No se pudieron consultar los envíos", ex);
        }
    }

    @Override
    public void delete(String idEnvio) {
        try (Connection connection = connections.getPostgresConnection()) {
            connection.setAutoCommit(false);
            try (PreparedStatement statement = connection.prepareStatement(
                    "UPDATE envio SET estado='CANCELADO', fecha_ultima_actualizacion=LOCALTIMESTAMP WHERE id_envio=?")) {
                statement.setString(1, idEnvio);
                if (statement.executeUpdate() == 0) throw new RepositoryException("Envío inexistente: " + idEnvio);
                cerrarAsignacionesSiTerminado(connection, idEnvio);
                connection.commit();
            } catch (SQLException | RuntimeException ex) {
                connection.rollback();
                throw ex;
            }
        } catch (SQLException ex) {
            throw new RepositoryException("No se pudo cancelar el envío " + idEnvio, ex);
        }
    }

    /**
     * Cuando el envío queda ENTREGADO o CANCELADO, libera sus contenedores
     * cerrando la asignación. La fecha de cierre es la entrega real (si existe)
     * o la última actualización del envío, nunca anterior a la asignación.
     */
    private static void cerrarAsignacionesSiTerminado(Connection c, String idEnvio) throws SQLException {
        execute(c, """
                UPDATE envio_contenedor ec
                SET fecha_desasignacion = GREATEST(
                        ec.fecha_asignacion,
                        COALESCE(CASE WHEN e.estado = 'ENTREGADO' THEN e.fecha_entrega_real END,
                                 e.fecha_ultima_actualizacion))
                FROM envio e
                WHERE e.id_envio = ec.id_envio
                  AND ec.id_envio = ?
                  AND e.estado IN ('ENTREGADO', 'CANCELADO')
                  AND ec.fecha_desasignacion IS NULL
                """, idEnvio);
    }

    private static void bindEnvio(PreparedStatement s, Envio e) throws SQLException {
        s.setString(1, e.idEnvio());
        s.setObject(2, e.idCliente());
        s.setString(3, e.codigoSeguimiento());
        s.setObject(4, e.fechaCreacion());
        s.setTimestamp(5, timestamp(e.fechaDespachoPlanificada()));
        s.setTimestamp(6, timestamp(e.fechaDespachoReal()));
        s.setTimestamp(7, timestamp(e.fechaEntregaPlanificada()));
        s.setTimestamp(8, timestamp(e.fechaEntregaReal()));
        s.setString(9, e.origen());
        s.setString(10, e.origenPais());
        s.setString(11, e.destino());
        s.setString(12, e.destinoPais());
        s.setString(13, e.estado());
        s.setString(14, e.prioridad());
        s.setBigDecimal(15, e.peso());
        s.setBigDecimal(16, e.volumen());
        s.setBigDecimal(17, e.costoTotal());
        s.setTimestamp(18, timestamp(e.fechaUltimaActualizacion()));
    }

    private static void upsertChildren(Connection c, EnvioAggregate a) throws SQLException {
        for (EnvioContenedor item : a.asignacionesContenedores()) {
            execute(c, "INSERT INTO envio_contenedor VALUES (?, ?, ?, ?)",
                    item.idEnvio(), item.idContenedor(), timestamp(item.fechaAsignacion()), timestamp(item.fechaDesasignacion()));
        }
        for (Tramo item : a.tramos()) {
            execute(c, """
                    INSERT INTO tramo (id_tramo, id_envio, orden, medio_transporte, origen, destino,
                    origen_pais, destino_pais,
                    fecha_salida_planificada, fecha_salida_real, fecha_llegada_estimada, fecha_llegada_real,
                    estado, costo, id_operador_logistico, id_proveedor, costo_operador, costo_proveedor)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                    """, item.idTramo(), item.idEnvio(), item.orden(), item.medioTransporte(),
                    item.origen(), item.destino(), item.origenPais(), item.destinoPais(),
                    timestamp(item.fechaSalidaPlanificada()), timestamp(item.fechaSalidaReal()),
                    timestamp(item.fechaLlegadaEstimada()), timestamp(item.fechaLlegadaReal()), item.estado(), item.costo(),
                    item.idOperadorLogistico(), item.idProveedor(), item.costoOperador(), item.costoProveedor());
        }
    }

    private static void execute(Connection c, String sql, Object... values) throws SQLException {
        try (PreparedStatement s = c.prepareStatement(sql)) {
            for (int i = 0; i < values.length; i++) s.setObject(i + 1, values[i]);
            s.executeUpdate();
        }
    }

    private static void deleteChildren(Connection c, String id) throws SQLException {
        execute(c, "DELETE FROM tramo WHERE id_envio=?", id);
        execute(c, "DELETE FROM envio_contenedor WHERE id_envio=?", id);
    }

    private static EnvioAggregate loadAggregate(Connection c, Envio e) throws SQLException {
        List<Contenedor> containers = new ArrayList<>();
        List<Sensor> sensors = new ArrayList<>();
        List<EnvioContenedor> assignments = new ArrayList<>();
        List<ContenedorSensor> sensorAssignments = new ArrayList<>();
        List<Tramo> segments = new ArrayList<>();
        try (PreparedStatement s = c.prepareStatement("""
                SELECT DISTINCT c.* FROM contenedor c JOIN envio_contenedor ec ON ec.id_contenedor=c.id_contenedor
                WHERE ec.id_envio=? AND (ec.fecha_desasignacion IS NULL OR ? IN ('ENTREGADO', 'CANCELADO'))
                """)) {
            s.setString(1, e.idEnvio());
            s.setString(2, e.estado());
            try (ResultSet r = s.executeQuery()) {
                while (r.next()) containers.add(mapContainer(r));
            }
        }
        try (PreparedStatement s = c.prepareStatement("SELECT * FROM envio_contenedor WHERE id_envio=?")) {
            s.setString(1, e.idEnvio());
            try (ResultSet r = s.executeQuery()) {
                while (r.next()) assignments.add(new EnvioContenedor(r.getString(1), r.getString(2),
                        r.getTimestamp(3).toLocalDateTime(), localDateTime(r.getTimestamp(4))));
            }
        }
        try (PreparedStatement s = c.prepareStatement("SELECT * FROM tramo WHERE id_envio=? ORDER BY orden")) {
            s.setString(1, e.idEnvio());
            try (ResultSet r = s.executeQuery()) {
                while (r.next()) segments.add(new Tramo(r.getString("id_tramo"), r.getString("id_envio"),
                        r.getInt("orden"), r.getString("medio_transporte"),
                        r.getString("origen"), r.getString("origen_pais"),
                        r.getString("destino"), r.getString("destino_pais"),
                        localDateTime(r.getTimestamp("fecha_salida_planificada")),
                        localDateTime(r.getTimestamp("fecha_salida_real")),
                        localDateTime(r.getTimestamp("fecha_llegada_estimada")),
                        localDateTime(r.getTimestamp("fecha_llegada_real")),
                        r.getString("estado"),
                        (Integer) r.getObject("id_operador_logistico"), r.getBigDecimal("costo_operador"),
                        (Integer) r.getObject("id_proveedor"), r.getBigDecimal("costo_proveedor")));
            }
        }
        return new EnvioAggregate(e, containers, sensors, assignments, sensorAssignments, segments);
    }

    private static Envio mapEnvio(ResultSet r) throws SQLException {
        return new Envio(r.getString("id_envio"), r.getInt("id_cliente"), r.getString("codigo_seguimiento"),
                r.getObject("fecha_creacion", java.time.LocalDate.class),
                localDateTime(r.getTimestamp("fecha_despacho_planificada")),
                localDateTime(r.getTimestamp("fecha_despacho_real")),
                localDateTime(r.getTimestamp("fecha_entrega_planificada")),
                localDateTime(r.getTimestamp("fecha_entrega_real")), r.getString("origen"),
                r.getString("origen_pais"), r.getString("destino"), r.getString("destino_pais"),
                r.getString("estado"), r.getString("prioridad"), r.getBigDecimal("peso"),
                r.getBigDecimal("volumen"), r.getBigDecimal("costo_total"),
                localDateTime(r.getTimestamp("fecha_ultima_actualizacion")));
    }

    private static Contenedor mapContainer(ResultSet r) throws SQLException {
        return new Contenedor(r.getString("id_contenedor"), r.getString("codigo_internacional"),
                r.getString("tipo"), r.getString("capacidad"), r.getString("estado"));
    }

    private static Sensor mapSensor(ResultSet r) throws SQLException {
        java.math.BigDecimal battery = r.getBigDecimal("bateria_actual");
        return new Sensor(r.getString("id_sensor"), r.getString("numero_serie"), r.getString("tipo"),
                r.getString("fabricante"), r.getString("modelo"), localDateTime(r.getTimestamp("fecha_instalacion")),
                localDateTime(r.getTimestamp("fecha_ultima_lectura")), r.getString("estado_actual"),
                battery == null ? null : battery.doubleValue());
    }

    private static void validateAggregate(EnvioAggregate a) {
        if (a == null || a.envio() == null) throw new IllegalArgumentException("El envío es obligatorio");
        if (a.envio().idEnvio() == null || a.envio().idEnvio().isBlank()) throw new IllegalArgumentException("El ID del envío es obligatorio");
    }

    private static Timestamp timestamp(java.time.LocalDateTime value) {
        return value == null ? null : Timestamp.valueOf(value);
    }

    private static java.time.LocalDateTime localDateTime(Timestamp value) {
        return value == null ? null : value.toLocalDateTime();
    }
}
