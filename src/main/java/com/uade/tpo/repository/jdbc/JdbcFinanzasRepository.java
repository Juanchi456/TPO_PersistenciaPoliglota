package com.uade.tpo.repository.jdbc;

import com.uade.tpo.config.DatabaseConnectionManager;
import com.uade.tpo.model.dto.EnvioAggregate;
import com.uade.tpo.model.relacional.CuentaCorriente;
import com.uade.tpo.model.relacional.CierreMensualProveedor;
import com.uade.tpo.model.relacional.Pago;
import com.uade.tpo.model.relacional.MovimientoCuenta;
import com.uade.tpo.repository.RepositoryException;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Persistencia de facturación, cuentas corrientes, movimientos y pagos.
 * Las operaciones que forman parte del alta de un envío reciben la conexión
 * del repositorio de envíos para compartir la misma transacción.
 */
public class JdbcFinanzasRepository {
    private final DatabaseConnectionManager connections;

    public JdbcFinanzasRepository() {
        this(DatabaseConnectionManager.getInstance());
    }

    public JdbcFinanzasRepository(DatabaseConnectionManager connections) {
        this.connections = connections;
    }

    public void registrarGeneracion(Connection connection, EnvioAggregate aggregate) throws SQLException {
        if (aggregate.envio().costoTotal() == null || aggregate.envio().costoTotal().signum() <= 0) {
            throw new IllegalArgumentException("El costo total del envío debe ser mayor que cero para facturar");
        }
        LocalDate fecha = aggregate.envio().fechaCreacion();
        int cuentaCliente = obtenerCuenta(connection, aggregate.envio().idCliente(), "CLIENTE");
        int factura = crearFactura(connection, aggregate, fecha);
        insertarMovimiento(connection, cuentaCliente, fecha.atStartOfDay(), "DEBITO",
                "Factura del envío " + aggregate.envio().idEnvio(), aggregate.envio().costoTotal(), factura,
                aggregate.envio().idEnvio());
        insertarDetalle(connection, factura, aggregate, fecha);

        for (var tramo : aggregate.tramos()) {
            if (tramo.costo() == null || tramo.costo().signum() <= 0) {
                continue;
            }
            if (tramo.idProveedor() != null) {
                int cuentaProveedor = obtenerCuenta(connection, tramo.idProveedor(), "PROVEEDOR");
                insertarMovimiento(connection, cuentaProveedor, fecha.atStartOfDay(), "DEBITO",
                        "Obligación del tramo " + tramo.idTramo(), tramo.costo(), null, aggregate.envio().idEnvio());
            }
            if (tramo.idOperadorLogistico() != null) {
                int cuentaOperador = obtenerCuenta(connection, tramo.idOperadorLogistico(), "OPERADOR_LOGISTICO");
                insertarMovimiento(connection, cuentaOperador, fecha.atStartOfDay(), "DEBITO",
                        "Obligación del tramo " + tramo.idTramo(), tramo.costo(), null, aggregate.envio().idEnvio());
            }
        }
    }

    public List<CuentaCorriente> listarCuentas() {
        try (Connection connection = connections.getPostgresConnection();
             PreparedStatement statement = connection.prepareStatement("""
                     SELECT id_cuenta, COALESCE(id_tercero, id_cliente), tipo_cuenta, moneda,
                            saldo, fecha_actualizacion
                     FROM cuenta_corriente ORDER BY tipo_cuenta, id_cuenta
                     """);
             ResultSet rows = statement.executeQuery()) {
            List<CuentaCorriente> result = new ArrayList<>();
            while (rows.next()) {
                result.add(new CuentaCorriente(rows.getInt(1), (Integer) rows.getObject(2),
                        rows.getString(3), rows.getString(4), rows.getBigDecimal(5),
                        rows.getTimestamp(6).toLocalDateTime()));
            }
            return result;
        } catch (SQLException ex) {
            throw new RepositoryException("No se pudieron consultar las cuentas corrientes", ex);
        }
    }

    public List<MovimientoCuenta> listarMovimientos(int idCuenta) {
        try (Connection connection = connections.getPostgresConnection();
             PreparedStatement statement = connection.prepareStatement("""
                     SELECT id_movimiento, id_cuenta, fecha, tipo, concepto, importe,
                            id_envio, saldo_resultante
                     FROM movimiento_cuenta
                     WHERE id_cuenta=?
                     ORDER BY fecha, id_movimiento
                     """)) {
            statement.setInt(1, idCuenta);
            try (ResultSet rows = statement.executeQuery()) {
                List<MovimientoCuenta> result = new ArrayList<>();
                while (rows.next()) {
                    result.add(new MovimientoCuenta(rows.getLong(1), rows.getInt(2),
                            rows.getTimestamp(3).toLocalDateTime(), rows.getString(4),
                            rows.getString(5), rows.getBigDecimal(6), rows.getString(7),
                            rows.getBigDecimal(8)));
                }
                return result;
            }
        } catch (SQLException ex) {
            throw new RepositoryException("No se pudieron consultar los movimientos de la cuenta", ex);
        }
    }

    public List<MovimientoCuenta> listarMovimientos(int idCuenta, LocalDate desde, LocalDate hasta) {
        if (desde == null || hasta == null || hasta.isBefore(desde)) {
            throw new IllegalArgumentException("El período de consulta no es válido");
        }

        try (Connection connection = connections.getPostgresConnection();
             PreparedStatement statement = connection.prepareStatement("""
                     SELECT id_movimiento, id_cuenta, fecha, tipo, concepto, importe,
                            id_envio, saldo_resultante
                     FROM movimiento_cuenta
                     WHERE id_cuenta=?
                       AND fecha >= ?
                       AND fecha < (?::date + INTERVAL '1 day')
                     ORDER BY fecha, id_movimiento
                     """)) {
            statement.setInt(1, idCuenta);
            statement.setObject(2, desde);
            statement.setObject(3, hasta);
            try (ResultSet rows = statement.executeQuery()) {
                List<MovimientoCuenta> result = new ArrayList<>();
                while (rows.next()) {
                    result.add(new MovimientoCuenta(rows.getLong(1), rows.getInt(2),
                            rows.getTimestamp(3).toLocalDateTime(), rows.getString(4),
                            rows.getString(5), rows.getBigDecimal(6), rows.getString(7),
                            rows.getBigDecimal(8)));
                }
                return result;
            }
        } catch (SQLException ex) {
            throw new RepositoryException("No se pudieron consultar los movimientos del período", ex);
        }
    }

    public List<CierreMensualProveedor> cerrarMesProveedores(LocalDate desde, LocalDate hasta) {
        if (desde == null || hasta == null || hasta.isBefore(desde)) {
            throw new IllegalArgumentException("El período de cierre no es válido");
        }
        try (Connection connection = connections.getPostgresConnection()) {
            connection.setAutoCommit(false);
            try {
                List<CierreMensualProveedor> result = new ArrayList<>();
                try (PreparedStatement query = connection.prepareStatement("""
                        SELECT COALESCE(cc.id_tercero, cc.id_cliente),
                               COALESCE(SUM(CASE WHEN mc.tipo='DEBITO' THEN mc.importe ELSE 0 END), 0),
                               COALESCE(SUM(CASE WHEN mc.tipo='CREDITO' THEN mc.importe ELSE 0 END), 0)
                        FROM cuenta_corriente cc
                        LEFT JOIN movimiento_cuenta mc
                          ON mc.id_cuenta=cc.id_cuenta
                         AND mc.fecha >= ?
                         AND mc.fecha < (?::date + INTERVAL '1 day')
                        WHERE cc.tipo_cuenta='PROVEEDOR'
                        GROUP BY COALESCE(cc.id_tercero, cc.id_cliente)
                        ORDER BY 1
                        """)) {
                    query.setObject(1, desde);
                    query.setObject(2, hasta);
                    try (ResultSet rows = query.executeQuery()) {
                        while (rows.next()) {
                            int tercero = rows.getInt(1);
                            BigDecimal debitos = rows.getBigDecimal(2);
                            BigDecimal creditos = rows.getBigDecimal(3);
                            BigDecimal pendiente = debitos.subtract(creditos);
                            try (PreparedStatement upsert = connection.prepareStatement("""
                                    INSERT INTO cierre_mensual_proveedor
                                        (id_tercero, periodo_desde, periodo_hasta,
                                         total_debitos, total_creditos, saldo_pendiente, fecha_cierre)
                                    VALUES (?, ?, ?, ?, ?, ?, CURRENT_TIMESTAMP)
                                    ON CONFLICT (id_tercero, periodo_desde, periodo_hasta)
                                    DO UPDATE SET total_debitos=EXCLUDED.total_debitos,
                                                  total_creditos=EXCLUDED.total_creditos,
                                                  saldo_pendiente=EXCLUDED.saldo_pendiente,
                                                  fecha_cierre=CURRENT_TIMESTAMP
                                    """)) {
                                upsert.setInt(1, tercero);
                                upsert.setObject(2, desde);
                                upsert.setObject(3, hasta);
                                upsert.setBigDecimal(4, debitos);
                                upsert.setBigDecimal(5, creditos);
                                upsert.setBigDecimal(6, pendiente);
                                upsert.executeUpdate();
                            }
                            result.add(new CierreMensualProveedor(
                                    tercero, desde, hasta, debitos, creditos, pendiente));
                        }
                    }
                }
                connection.commit();
                return result;
            } catch (SQLException | RuntimeException ex) {
                connection.rollback();
                throw ex;
            }
        } catch (SQLException ex) {
            throw new RepositoryException("No se pudo cerrar el período de proveedores", ex);
        }
    }

    public void registrarPago(Pago pago) {
        if (pago.getIdTercero() == null || pago.getTipoPago() == null ||
                !"PAGO".equalsIgnoreCase(pago.getTipoPago())) {
            throw new IllegalArgumentException("El pago debe identificar un tercero y tener tipo PAGO");
        }

        if (pago.getMonto() == null || pago.getMonto().signum() <= 0) {
            throw new IllegalArgumentException("El monto del pago debe ser mayor que cero");
        }
        try (Connection connection = connections.getPostgresConnection()) {
            connection.setAutoCommit(false);
            try {
                int cuenta = obtenerCuentaExistenteParaPago(connection, pago.getIdTercero());
                BigDecimal saldo = saldo(connection, cuenta);
                if (pago.getMonto().compareTo(saldo) > 0) {
                    throw new IllegalArgumentException("El pago supera el saldo pendiente de la cuenta");
                }
                LocalDate fecha = pago.getFechaPago() == null ? LocalDate.now() : pago.getFechaPago();
                insertarPago(connection, pago, cuenta, fecha);
                insertarMovimiento(connection, cuenta, fecha.atStartOfDay(), "CREDITO",
                        "Pago a tercero " + pago.getIdTercero(), pago.getMonto(), pago.getIdFactura(), null);
                connection.commit();
            } catch (SQLException | RuntimeException ex) {
                connection.rollback();
                throw ex;
            }
        } catch (SQLException ex) {
            throw new RepositoryException("No se pudo registrar el pago", ex);
        }
    }

    /**
     * Factura al cliente un reporte solicitado: factura EMITIDA sin envío, su
     * detalle y el débito en la cuenta corriente del cliente. Usa la conexión del
     * llamador para compartir la transacción con la actualización de la solicitud.
     */
    public com.uade.tpo.model.dto.analitica.FacturaEmitida facturarReporte(Connection c, int idCliente, String concepto,
                                                                         BigDecimal importe, LocalDate fecha)
            throws SQLException {
        if (importe == null || importe.signum() <= 0) {
            throw new IllegalArgumentException("El importe del reporte debe ser mayor que cero");
        }
        int cuentaCliente = obtenerCuenta(c, idCliente, "CLIENTE");
        int factura;
        try (PreparedStatement statement = c.prepareStatement("""
                INSERT INTO factura (id_cliente, id_tercero, tipo_factura, periodo, id_envio,
                    fecha_emision, importe_total, estado)
                VALUES (?, ?, 'EMITIDA', ?, NULL, ?, ?, 'Pendiente')
                RETURNING id_factura
                """)) {
            statement.setInt(1, idCliente);
            statement.setInt(2, idCliente);
            statement.setString(3, fecha.toString().substring(0, 7));
            statement.setObject(4, fecha);
            statement.setBigDecimal(5, importe);
            try (ResultSet row = statement.executeQuery()) {
                row.next();
                factura = row.getInt(1);
            }
        }
        try (PreparedStatement statement = c.prepareStatement("""
                INSERT INTO factura_detalle
                    (id_factura, fecha_emision_factura, id_envio, concepto, cantidad, precio_unitario, subtotal)
                VALUES (?, ?, NULL, ?, 1, ?, ?)
                """)) {
            statement.setInt(1, factura);
            statement.setObject(2, fecha);
            statement.setString(3, concepto);
            statement.setBigDecimal(4, importe);
            statement.setBigDecimal(5, importe);
            statement.executeUpdate();
        }
        insertarMovimiento(c, cuentaCliente, LocalDateTime.now(), "DEBITO", concepto, importe, factura, null);
        return new com.uade.tpo.model.dto.analitica.FacturaEmitida(factura, fecha, importe);
    }

    private int obtenerCuenta(Connection c, int tercero, String tipo) throws SQLException {
        try (PreparedStatement query = c.prepareStatement("""
                SELECT id_cuenta FROM cuenta_corriente
                WHERE COALESCE(id_tercero, id_cliente)=? AND tipo_cuenta=?
                FOR UPDATE
                """)) {
            query.setInt(1, tercero);
            query.setString(2, tipo);
            try (ResultSet row = query.executeQuery()) {
                if (row.next()) return row.getInt(1);
            }
        }
        return insertarCuenta(c, tercero, tipo);
    }

    private int obtenerCuentaExistenteParaPago(Connection c, int tercero) throws SQLException {
        try (PreparedStatement query = c.prepareStatement("""
                SELECT id_cuenta FROM cuenta_corriente
                WHERE COALESCE(id_tercero, id_cliente)=?
                  AND tipo_cuenta IN ('PROVEEDOR', 'OPERADOR_LOGISTICO')
                ORDER BY CASE tipo_cuenta WHEN 'PROVEEDOR' THEN 1 ELSE 2 END
                LIMIT 1
                FOR UPDATE
                """)) {
            query.setInt(1, tercero);
            try (ResultSet row = query.executeQuery()) {
                if (row.next()) return row.getInt(1);
            }
        }
        throw new IllegalArgumentException("No existe una cuenta de proveedor u operador para el tercero " + tercero);
    }

    private int insertarCuenta(Connection c, int tercero, String tipo) throws SQLException {
        try (PreparedStatement insert = c.prepareStatement("""
                INSERT INTO cuenta_corriente (id_cliente, id_tercero, tipo_cuenta, moneda, saldo, fecha_actualizacion)
                VALUES (?, ?, ?, 'ARS', 0, CURRENT_TIMESTAMP)
                RETURNING id_cuenta
                """)) {
            if ("CLIENTE".equals(tipo)) insert.setInt(1, tercero); else insert.setNull(1, Types.INTEGER);
            insert.setInt(2, tercero);
            insert.setString(3, tipo);
            try (ResultSet row = insert.executeQuery()) {
                row.next();
                return row.getInt(1);
            }
        }
    }

    private int crearFactura(Connection c, EnvioAggregate a, LocalDate fecha) throws SQLException {
        try (PreparedStatement statement = c.prepareStatement("""
                INSERT INTO factura (id_cliente, id_tercero, tipo_factura, periodo, id_envio,
                    fecha_emision, importe_total, estado)
                VALUES (?, ?, 'EMITIDA', ?, ?, ?, ?, 'Pendiente')
                ON CONFLICT (id_envio, fecha_emision) DO UPDATE
                    SET importe_total=EXCLUDED.importe_total
                RETURNING id_factura
                """)) {
            statement.setInt(1, a.envio().idCliente());
            statement.setInt(2, a.envio().idCliente());
            statement.setString(3, fecha.toString().substring(0, 7));
            statement.setString(4, a.envio().idEnvio());
            statement.setObject(5, fecha);
            statement.setBigDecimal(6, a.envio().costoTotal());
            try (ResultSet row = statement.executeQuery()) {
                row.next();
                return row.getInt(1);
            }
        }
    }

    private void insertarDetalle(Connection c, int factura, EnvioAggregate a, LocalDate fecha) throws SQLException {
        try (PreparedStatement statement = c.prepareStatement("""
                INSERT INTO factura_detalle
                    (id_factura, fecha_emision_factura, id_envio, concepto, cantidad, precio_unitario, subtotal)
                SELECT ?, ?, ?, 'Servicio logístico', 1, ?, ?
                WHERE NOT EXISTS (SELECT 1 FROM factura_detalle WHERE id_factura=? AND id_envio=?)
                """)) {
            statement.setInt(1, factura);
            statement.setObject(2, fecha);
            statement.setString(3, a.envio().idEnvio());
            statement.setBigDecimal(4, a.envio().costoTotal());
            statement.setBigDecimal(5, a.envio().costoTotal());
            statement.setInt(6, factura);
            statement.setString(7, a.envio().idEnvio());
            statement.executeUpdate();
        }
    }

    private void insertarMovimiento(Connection c, int cuenta, LocalDateTime fecha, String tipo,
                                    String concepto, BigDecimal importe, Integer factura, String envio)
            throws SQLException {
        BigDecimal saldo = saldo(c, cuenta);
        BigDecimal resultante = "DEBITO".equals(tipo) ? saldo.add(importe) : saldo.subtract(importe);
        try (PreparedStatement statement = c.prepareStatement("""
                INSERT INTO movimiento_cuenta
                    (id_cuenta, fecha, tipo, concepto, importe, id_factura, id_envio, saldo_resultante)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """)) {
            statement.setInt(1, cuenta);
            statement.setTimestamp(2, Timestamp.valueOf(fecha));
            statement.setString(3, tipo);
            statement.setString(4, concepto);
            statement.setBigDecimal(5, importe);
            if (factura == null) statement.setNull(6, Types.INTEGER); else statement.setInt(6, factura);
            if (envio == null) statement.setNull(7, Types.VARCHAR); else statement.setString(7, envio);
            statement.setBigDecimal(8, resultante);
            statement.executeUpdate();
        }
        try (PreparedStatement update = c.prepareStatement("""
                UPDATE cuenta_corriente SET saldo=?, fecha_actualizacion=CURRENT_TIMESTAMP
                WHERE id_cuenta=?
                """)) {
            update.setBigDecimal(1, resultante);
            update.setInt(2, cuenta);
            update.executeUpdate();
        }
    }

    private BigDecimal saldo(Connection c, int cuenta) throws SQLException {
        try (PreparedStatement statement = c.prepareStatement("SELECT saldo FROM cuenta_corriente WHERE id_cuenta=?")) {
            statement.setInt(1, cuenta);
            try (ResultSet row = statement.executeQuery()) {
                if (!row.next()) throw new SQLException("Cuenta corriente inexistente: " + cuenta);
                return row.getBigDecimal(1);
            }
        }
    }

    private BigDecimal saldoInicial(Connection c, int cuenta, LocalDate desde) throws SQLException {
        try (PreparedStatement statement = c.prepareStatement("""
                SELECT COALESCE((
                    SELECT saldo_resultante FROM movimiento_cuenta
                    WHERE id_cuenta=? AND fecha < ?
                    ORDER BY fecha DESC, id_movimiento DESC LIMIT 1
                ), 0)
                """)) {
            statement.setInt(1, cuenta);
            statement.setObject(2, desde);
            try (ResultSet row = statement.executeQuery()) {
                row.next();
                return row.getBigDecimal(1);
            }
        }
    }

    private BigDecimal totalMovimientos(Connection c, int cuenta, String tipo,
                                         LocalDate desde, LocalDate hasta) throws SQLException {
        try (PreparedStatement statement = c.prepareStatement("""
                SELECT COALESCE(SUM(importe), 0) FROM movimiento_cuenta
                WHERE id_cuenta=? AND tipo=? AND fecha >= ? AND fecha < (?::date + INTERVAL '1 day')
                """)) {
            statement.setInt(1, cuenta);
            statement.setString(2, tipo);
            statement.setObject(3, desde);
            statement.setObject(4, hasta);
            try (ResultSet row = statement.executeQuery()) {
                row.next();
                return row.getBigDecimal(1);
            }
        }
    }

    private void insertarPago(Connection c, Pago pago, int cuenta, LocalDate fecha) throws SQLException {
        try (PreparedStatement statement = c.prepareStatement("""
                INSERT INTO pago (id_factura, fecha_emision_factura, fecha_pago, monto, medio_pago, id_tercero, tipo_pago, id_cuenta)
                VALUES (?, ?, ?, ?, ?, ?, 'PAGO', ?)
                """)) {
            if (pago.getIdFactura() == null) statement.setNull(1, Types.INTEGER);
            else statement.setInt(1, pago.getIdFactura());
            if (pago.getFechaEmisionFactura() == null) statement.setNull(2, Types.DATE);
            else statement.setObject(2, pago.getFechaEmisionFactura());
            statement.setObject(3, fecha);
            statement.setBigDecimal(4, pago.getMonto());
            statement.setString(5, pago.getMedioPago());
            statement.setInt(6, pago.getIdTercero());
            statement.setInt(7, cuenta);
            statement.executeUpdate();
        }
    }
}
