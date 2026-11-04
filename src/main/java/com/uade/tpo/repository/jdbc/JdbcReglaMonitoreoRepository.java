package com.uade.tpo.repository.jdbc;

import com.uade.tpo.config.DatabaseConnectionManager;
import com.uade.tpo.model.relacional.ReglaMonitoreo;
import com.uade.tpo.repository.ReglaMonitoreoRepository;
import com.uade.tpo.repository.RepositoryException;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcReglaMonitoreoRepository implements ReglaMonitoreoRepository {
    private final DatabaseConnectionManager connections;

    public JdbcReglaMonitoreoRepository() {
        this(DatabaseConnectionManager.getInstance());
    }

    public JdbcReglaMonitoreoRepository(DatabaseConnectionManager connections) {
        this.connections = connections;
    }

    public ReglaMonitoreo create(ReglaMonitoreo regla) {
        execute("""
                INSERT INTO regla_monitoreo
                    (id_regla, tipo_sensor, variable, operador, valor_umbral, unidad,
                     severidad, estado, fecha_vigencia_desde, fecha_vigencia_hasta)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """, regla, false);
        return regla;
    }

    public Optional<ReglaMonitoreo> findById(String id) {
        try (Connection c = connections.getPostgresConnection();
             PreparedStatement s = c.prepareStatement(select() + " WHERE id_regla=?")) {
            s.setString(1, id);
            try (ResultSet r = s.executeQuery()) {
                return r.next() ? Optional.of(map(r)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new RepositoryException("No se pudo consultar la regla " + id, e);
        }
    }

    public List<ReglaMonitoreo> findAll() {
        List<ReglaMonitoreo> result = new ArrayList<>();
        try (Connection c = connections.getPostgresConnection();
             PreparedStatement s = c.prepareStatement(select() + " ORDER BY id_regla");
             ResultSet r = s.executeQuery()) {
            while (r.next()) result.add(map(r));
            return result;
        } catch (SQLException e) {
            throw new RepositoryException("No se pudieron consultar las reglas", e);
        }
    }

    public ReglaMonitoreo update(ReglaMonitoreo regla) {
        execute("""
                UPDATE regla_monitoreo SET tipo_sensor=?, variable=?, operador=?,
                    valor_umbral=?, unidad=?, severidad=?, estado=?,
                    fecha_vigencia_desde=?, fecha_vigencia_hasta=?
                WHERE id_regla=?
                """, regla, true);
        return regla;
    }

    public void delete(String id) {
        try (Connection c = connections.getPostgresConnection();
             PreparedStatement s = c.prepareStatement(
                     "UPDATE regla_monitoreo SET estado='INACTIVO' WHERE id_regla=?")) {
            s.setString(1, id);
            if (s.executeUpdate() == 0) throw new RepositoryException("Regla inexistente: " + id);
        } catch (SQLException e) {
            throw new RepositoryException("No se pudo desactivar la regla " + id, e);
        }
    }

    private void execute(String sql, ReglaMonitoreo r, boolean update) {
        try (Connection c = connections.getPostgresConnection();
             PreparedStatement s = c.prepareStatement(sql)) {
            s.setString(1, r.tipoSensor());
            s.setString(2, r.variable());
            s.setString(3, r.operador());
            s.setDouble(4, r.valorUmbral());
            s.setString(5, r.unidad());
            s.setString(6, r.severidad());
            s.setString(7, r.estado());
            s.setTimestamp(8, Timestamp.valueOf(r.fechaVigenciaDesde()));
            s.setTimestamp(9, r.fechaVigenciaHasta() == null ? null : Timestamp.valueOf(r.fechaVigenciaHasta()));
            if (update) s.setString(10, r.idRegla());
            s.executeUpdate();
        } catch (SQLException e) {
            throw new RepositoryException("No se pudo persistir la regla " + r.idRegla(), e);
        }
    }

    private static String select() {
        return "SELECT id_regla, tipo_sensor, variable, operador, valor_umbral, unidad, severidad, estado, fecha_vigencia_desde, fecha_vigencia_hasta FROM regla_monitoreo";
    }

    private static ReglaMonitoreo map(ResultSet r) throws SQLException {
        return new ReglaMonitoreo(r.getString(1), r.getString(2), r.getString(3),
                r.getString(4), r.getDouble(5), r.getString(6), r.getString(7),
                r.getString(8), r.getTimestamp(9).toLocalDateTime(),
                r.getTimestamp(10) == null ? null : r.getTimestamp(10).toLocalDateTime());
    }
}
