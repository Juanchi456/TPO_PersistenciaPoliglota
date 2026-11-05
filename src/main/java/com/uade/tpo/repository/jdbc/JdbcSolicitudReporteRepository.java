package com.uade.tpo.repository.jdbc;

import com.uade.tpo.config.DatabaseConnectionManager;
import com.uade.tpo.model.dto.analitica.FacturaEmitida;
import com.uade.tpo.model.dto.analitica.SolicitudReporteResumen;
import com.uade.tpo.model.relacional.SolicitudReporte;
import com.uade.tpo.repository.RepositoryException;
import com.uade.tpo.repository.SolicitudReporteRepository;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class JdbcSolicitudReporteRepository implements SolicitudReporteRepository {
    private final DatabaseConnectionManager connections;
    private final JdbcFinanzasRepository finanzas;

    public JdbcSolicitudReporteRepository() {
        this(DatabaseConnectionManager.getInstance(), new JdbcFinanzasRepository());
    }

    public JdbcSolicitudReporteRepository(DatabaseConnectionManager connections, JdbcFinanzasRepository finanzas) {
        this.connections = connections;
        this.finanzas = finanzas;
    }

    @Override
    public void crear(SolicitudReporte s) {
        try (Connection connection = connections.getPostgresConnection();
             PreparedStatement statement = connection.prepareStatement("""
                     INSERT INTO solicitud_reporte (id_solicitud, id_usuario, id_cliente, tipo_reporte, parametros,
                         fecha_solicitud, estado, costo)
                     VALUES (?, ?, ?, ?, CAST(? AS JSONB), ?, 'PENDIENTE', ?)
                     """)) {
            statement.setString(1, s.idSolicitud());
            if (s.idUsuario() == null) statement.setNull(2, Types.INTEGER); else statement.setInt(2, s.idUsuario());
            statement.setInt(3, s.idCliente());
            statement.setString(4, s.tipoReporte());
            statement.setString(5, s.parametros());
            statement.setTimestamp(6, Timestamp.valueOf(s.fechaSolicitud()));
            statement.setBigDecimal(7, s.costo());
            statement.executeUpdate();
        } catch (SQLException ex) {
            throw new RepositoryException("No se pudo registrar la solicitud de reporte"
                    + (ex.getMessage() != null && ex.getMessage().contains("id_usuario") ? ": usuario inexistente" : ""), ex);
        }
    }

    @Override
    public void marcarError(String idSolicitud) {
        try (Connection connection = connections.getPostgresConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "UPDATE solicitud_reporte SET estado='ERROR' WHERE id_solicitud=? AND estado='PENDIENTE'")) {
            statement.setString(1, idSolicitud);
            statement.executeUpdate();
        } catch (SQLException ex) {
            throw new RepositoryException("No se pudo marcar la solicitud " + idSolicitud + " con error", ex);
        }
    }

    @Override
    public FacturaEmitida completarYFacturar(String idSolicitud, String idReporte, int idCliente, String concepto,
                                             BigDecimal importe, LocalDate fecha) {
        try (Connection connection = connections.getPostgresConnection()) {
            connection.setAutoCommit(false);
            try {
                FacturaEmitida factura = finanzas.facturarReporte(connection, idCliente, concepto, importe, fecha);
                try (PreparedStatement statement = connection.prepareStatement("""
                        UPDATE solicitud_reporte
                        SET estado='GENERADO', id_reporte=?, id_factura=?, fecha_emision_factura=?
                        WHERE id_solicitud=? AND estado='PENDIENTE'
                        """)) {
                    statement.setString(1, idReporte);
                    statement.setInt(2, factura.idFactura());
                    statement.setObject(3, factura.fechaEmision());
                    statement.setString(4, idSolicitud);
                    if (statement.executeUpdate() == 0) {
                        throw new SQLException("La solicitud " + idSolicitud + " no está pendiente");
                    }
                }
                connection.commit();
                return factura;
            } catch (SQLException | RuntimeException ex) {
                connection.rollback();
                throw ex;
            }
        } catch (SQLException ex) {
            throw new RepositoryException("No se pudo facturar la solicitud " + idSolicitud, ex);
        }
    }

    @Override
    public List<SolicitudReporteResumen> listar(Integer idCliente) {
        try (Connection connection = connections.getPostgresConnection();
             PreparedStatement statement = connection.prepareStatement("""
                     SELECT s.*, c.razon_social
                     FROM solicitud_reporte s
                     LEFT JOIN cliente c ON c.id_cliente = s.id_cliente
                     WHERE (CAST(? AS INTEGER) IS NULL OR s.id_cliente = CAST(? AS INTEGER))
                     ORDER BY s.fecha_solicitud DESC, s.id_solicitud
                     """)) {
            for (int i = 1; i <= 2; i++) {
                if (idCliente == null) statement.setNull(i, Types.INTEGER); else statement.setInt(i, idCliente);
            }
            try (ResultSet r = statement.executeQuery()) {
                List<SolicitudReporteResumen> result = new ArrayList<>();
                while (r.next()) {
                    result.add(new SolicitudReporteResumen(new SolicitudReporte(r.getString("id_solicitud"),
                            (Integer) r.getObject("id_usuario"), (Integer) r.getObject("id_cliente"),
                            r.getString("tipo_reporte"), r.getString("parametros"),
                            r.getTimestamp("fecha_solicitud").toLocalDateTime(), r.getString("estado"),
                            r.getBigDecimal("costo"), r.getString("id_reporte"), (Integer) r.getObject("id_factura"),
                            r.getObject("fecha_emision_factura", LocalDate.class)), r.getString("razon_social")));
                }
                return result;
            }
        } catch (SQLException ex) {
            throw new RepositoryException("No se pudieron listar las solicitudes de reportes", ex);
        }
    }
}
