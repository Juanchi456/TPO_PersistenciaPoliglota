package com.uade.tpo.repository.jdbc;

import com.uade.tpo.config.DatabaseConnectionManager;
import com.uade.tpo.model.dto.EnvioAggregate;
import com.uade.tpo.model.dto.finanzas.CierreMensualCuenta;
import com.uade.tpo.model.dto.finanzas.FacturaPendiente;
import com.uade.tpo.model.relacional.CuentaCorriente;
import com.uade.tpo.model.relacional.MovimientoCuenta;
import com.uade.tpo.model.relacional.Pago;
import com.uade.tpo.repository.RepositoryException;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Persistencia de facturación, cuentas corrientes, movimientos, cobros y pagos.
 *
 * <p>Los saldos se expresan desde el punto de vista de la empresa: positivo = a
 * favor (el tercero nos debe), negativo = en contra (le debemos). Un DEBITO suma
 * al saldo y un CREDITO resta:
 * <ul>
 *   <li>Cliente: la factura es DEBITO y el cobro es CREDITO.</li>
 *   <li>Proveedor / operador: el servicio contratado es CREDITO y el pago es DEBITO.</li>
 * </ul>
 *
 * <p>Las operaciones que forman parte del alta de un envío reciben la conexión
 * del repositorio de envíos para compartir la misma transacción.
 */
public class JdbcFinanzasRepository {
    public static final String CLIENTE = "CLIENTE";
    public static final String PROVEEDOR = "PROVEEDOR";
    public static final String OPERADOR = "OPERADOR_LOGISTICO";
    private static final Set<String> TERCEROS_A_PAGAR = Set.of(PROVEEDOR, OPERADOR);

    private final DatabaseConnectionManager connections;

    public JdbcFinanzasRepository() {
        this(DatabaseConnectionManager.getInstance());
    }

    public JdbcFinanzasRepository(DatabaseConnectionManager connections) {
        this.connections = connections;
    }

    /**
     * Efectos financieros del alta de un envío: factura al cliente (DEBITO en su
     * cuenta) y, por cada tramo, el servicio contratado al operador y al proveedor
     * (CREDITO en la cuenta de cada uno, por su propio costo).
     */
    public void registrarGeneracion(Connection connection, EnvioAggregate aggregate) throws SQLException {
        if (aggregate.envio().costoTotal() == null || aggregate.envio().costoTotal().signum() <= 0) {
            throw new IllegalArgumentException("El costo total del envío debe ser mayor que cero para facturar");
        }
        LocalDate fecha = aggregate.envio().fechaCreacion();
        String idEnvio = aggregate.envio().idEnvio();
        int cuentaCliente = obtenerCuenta(connection, aggregate.envio().idCliente(), CLIENTE);
        int factura = crearFactura(connection, aggregate, fecha);
        insertarMovimiento(connection, cuentaCliente, fecha.atStartOfDay(), "DEBITO",
                "Factura del envío " + idEnvio, aggregate.envio().costoTotal(), factura, idEnvio);
        insertarDetalle(connection, factura, aggregate, fecha);

        for (var tramo : aggregate.tramos()) {
            if (tramo.idOperadorLogistico() != null && positivo(tramo.costoOperador())) {
                int cuenta = obtenerCuenta(connection, tramo.idOperadorLogistico(), OPERADOR);
                insertarMovimiento(connection, cuenta, fecha.atStartOfDay(), "CREDITO",
                        "Servicio contratado: tramo " + tramo.idTramo(), tramo.costoOperador(), null, idEnvio);
            }
            if (tramo.idProveedor() != null && positivo(tramo.costoProveedor())) {
                int cuenta = obtenerCuenta(connection, tramo.idProveedor(), PROVEEDOR);
                insertarMovimiento(connection, cuenta, fecha.atStartOfDay(), "CREDITO",
                        "Servicio contratado: tramo " + tramo.idTramo(), tramo.costoProveedor(), null, idEnvio);
            }
        }
    }

    public List<CuentaCorriente> listarCuentas() {
        try (Connection connection = connections.getPostgresConnection();
             PreparedStatement statement = connection.prepareStatement("""
                     SELECT cc.id_cuenta, COALESCE(cc.id_tercero, cc.id_cliente), cc.tipo_cuenta, cc.moneda,
                            cc.saldo, cc.fecha_actualizacion, t.razon_social
                     FROM cuenta_corriente cc
                     LEFT JOIN tercero t ON t.id_tercero = COALESCE(cc.id_tercero, cc.id_cliente)
                     ORDER BY CASE cc.tipo_cuenta WHEN 'CLIENTE' THEN 1 WHEN 'PROVEEDOR' THEN 2 ELSE 3 END,
                              COALESCE(cc.id_tercero, cc.id_cliente)
                     """);
             ResultSet rows = statement.executeQuery()) {
            List<CuentaCorriente> result = new ArrayList<>();
            while (rows.next()) {
                CuentaCorriente cuenta = new CuentaCorriente(rows.getInt(1), (Integer) rows.getObject(2),
                        rows.getString(3), rows.getString(4), rows.getBigDecimal(5),
                        rows.getTimestamp(6).toLocalDateTime());
                cuenta.setRazonSocial(rows.getString(7));
                result.add(cuenta);
            }
            return result;
        } catch (SQLException ex) {
            throw new RepositoryException("No se pudieron consultar las cuentas corrientes", ex);
        }
    }

    public List<MovimientoCuenta> listarMovimientos(int idCuenta) {
        return consultarMovimientos(idCuenta, null, null);
    }

    public List<MovimientoCuenta> listarMovimientos(int idCuenta, LocalDate desde, LocalDate hasta) {
        if (desde == null || hasta == null || hasta.isBefore(desde)) {
            throw new IllegalArgumentException("El período de consulta no es válido");
        }
        return consultarMovimientos(idCuenta, desde, hasta);
    }

    private List<MovimientoCuenta> consultarMovimientos(int idCuenta, LocalDate desde, LocalDate hasta) {
        try (Connection connection = connections.getPostgresConnection();
             PreparedStatement statement = connection.prepareStatement("""
                     SELECT id_movimiento, id_cuenta, fecha, tipo, concepto, importe,
                            id_envio, saldo_resultante
                     FROM movimiento_cuenta
                     WHERE id_cuenta=?
                       AND (?::date IS NULL OR fecha >= ?::date)
                       AND (?::date IS NULL OR fecha < (?::date + INTERVAL '1 day'))
                     ORDER BY fecha, id_movimiento
                     """)) {
            statement.setInt(1, idCuenta);
            statement.setObject(2, desde);
            statement.setObject(3, desde);
            statement.setObject(4, hasta);
            statement.setObject(5, hasta);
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

    /** Facturas del cliente que todavía tienen importe sin cobrar, de la más antigua a la más nueva. */
    public List<FacturaPendiente> facturasPendientes(int idCliente) {
        try (Connection connection = connections.getPostgresConnection();
             PreparedStatement statement = connection.prepareStatement(FACTURAS_CON_COBRADO + """
                     WHERE f.id_tercero = ? AND f.importe_total - COALESCE(c.cobrado, 0) > 0
                     ORDER BY f.fecha_emision, f.id_factura
                     """)) {
            statement.setInt(1, idCliente);
            try (ResultSet rows = statement.executeQuery()) {
                List<FacturaPendiente> result = new ArrayList<>();
                while (rows.next()) {
                    result.add(mapFactura(rows));
                }
                return result;
            }
        } catch (SQLException ex) {
            throw new RepositoryException("No se pudieron consultar las facturas pendientes", ex);
        }
    }

    /**
     * Cierre de las cuentas de proveedores y operadores en el período: servicios
     * contratados, pagos realizados y saldo al final del período.
     */
    public List<CierreMensualCuenta> cerrarMes(LocalDate desde, LocalDate hasta) {
        if (desde == null || hasta == null || hasta.isBefore(desde)) {
            throw new IllegalArgumentException("El período de cierre no es válido");
        }
        try (Connection connection = connections.getPostgresConnection();
             PreparedStatement query = connection.prepareStatement("""
                     SELECT COALESCE(cc.id_tercero, cc.id_cliente) AS tercero, t.razon_social, cc.tipo_cuenta,
                            COALESCE(SUM(mc.importe) FILTER (WHERE mc.tipo='CREDITO'
                                AND mc.fecha >= ? AND mc.fecha < (?::date + INTERVAL '1 day')), 0) AS contratado,
                            COALESCE(SUM(mc.importe) FILTER (WHERE mc.tipo='DEBITO'
                                AND mc.fecha >= ? AND mc.fecha < (?::date + INTERVAL '1 day')), 0) AS pagado,
                            COALESCE(SUM(CASE WHEN mc.tipo='DEBITO' THEN mc.importe ELSE -mc.importe END)
                                FILTER (WHERE mc.fecha < (?::date + INTERVAL '1 day')), 0) AS saldo_al_cierre
                     FROM cuenta_corriente cc
                     LEFT JOIN tercero t ON t.id_tercero = COALESCE(cc.id_tercero, cc.id_cliente)
                     LEFT JOIN movimiento_cuenta mc ON mc.id_cuenta = cc.id_cuenta
                     WHERE cc.tipo_cuenta IN ('PROVEEDOR', 'OPERADOR_LOGISTICO')
                     GROUP BY 1, 2, 3
                     ORDER BY CASE cc.tipo_cuenta WHEN 'PROVEEDOR' THEN 1 ELSE 2 END, 1
                     """)) {
            query.setObject(1, desde);
            query.setObject(2, hasta);
            query.setObject(3, desde);
            query.setObject(4, hasta);
            query.setObject(5, hasta);
            List<CierreMensualCuenta> result = new ArrayList<>();
            try (ResultSet rows = query.executeQuery()) {
                while (rows.next()) {
                    BigDecimal contratado = rows.getBigDecimal("contratado");
                    BigDecimal pagado = rows.getBigDecimal("pagado");
                    result.add(new CierreMensualCuenta(rows.getInt("tercero"), rows.getString("razon_social"),
                            rows.getString("tipo_cuenta"), desde, hasta, contratado, pagado,
                            pagado.subtract(contratado), rows.getBigDecimal("saldo_al_cierre")));
                }
            }
            return result;
        } catch (SQLException ex) {
            throw new RepositoryException("No se pudo calcular el cierre mensual", ex);
        }
    }

    /**
     * Pago a un proveedor u operador: DEBITO en su cuenta. No puede superar lo
     * que se le debe (el saldo negativo de la cuenta).
     */
    public void registrarPago(Pago pago, String tipoCuenta) {
        if (!TERCEROS_A_PAGAR.contains(tipoCuenta)) {
            throw new IllegalArgumentException("El pago debe ser a un proveedor o a un operador logístico");
        }
        validarImporte(pago);
        try (Connection connection = connections.getPostgresConnection()) {
            connection.setAutoCommit(false);
            try {
                int cuenta = cuentaExistente(connection, pago.getIdTercero(), tipoCuenta);
                BigDecimal adeudado = saldo(connection, cuenta).negate();
                if (adeudado.signum() <= 0) {
                    throw new IllegalArgumentException("No hay deuda pendiente con el tercero " + pago.getIdTercero());
                }
                if (pago.getMonto().compareTo(adeudado) > 0) {
                    throw new IllegalArgumentException("El pago supera lo adeudado al tercero (" + adeudado + ")");
                }
                LocalDate fecha = pago.getFechaPago() == null ? LocalDate.now() : pago.getFechaPago();
                insertarPago(connection, pago, "PAGO", cuenta, fecha, null);
                insertarMovimiento(connection, cuenta, fecha.atStartOfDay(), "DEBITO",
                        "Pago a " + descripcion(tipoCuenta) + " " + pago.getIdTercero(), pago.getMonto(), null, null);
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
     * Cobro a un cliente: CREDITO en su cuenta. No puede superar lo que el cliente
     * debe; si se imputa a una factura, tampoco puede superar lo que falta cobrar
     * de ella, y la factura pasa a Pagado cuando queda saldada.
     */
    public void registrarCobro(Pago cobro) {
        validarImporte(cobro);
        try (Connection connection = connections.getPostgresConnection()) {
            connection.setAutoCommit(false);
            try {
                int cuenta = cuentaExistente(connection, cobro.getIdTercero(), CLIENTE);
                BigDecimal adeudado = saldo(connection, cuenta);
                if (adeudado.signum() <= 0) {
                    throw new IllegalArgumentException("El cliente " + cobro.getIdTercero() + " no tiene deuda pendiente");
                }
                if (cobro.getMonto().compareTo(adeudado) > 0) {
                    throw new IllegalArgumentException("El cobro supera lo que debe el cliente (" + adeudado + ")");
                }
                FacturaPendiente factura = null;
                if (cobro.getIdFactura() != null) {
                    factura = facturaDelCliente(connection, cobro.getIdFactura(), cobro.getIdTercero());
                    if (cobro.getMonto().compareTo(factura.pendiente()) > 0) {
                        throw new IllegalArgumentException("El cobro supera lo pendiente de la factura "
                                + factura.idFactura() + " (" + factura.pendiente() + ")");
                    }
                }
                LocalDate fecha = cobro.getFechaPago() == null ? LocalDate.now() : cobro.getFechaPago();
                insertarPago(connection, cobro, "COBRO", cuenta, fecha, factura);
                insertarMovimiento(connection, cuenta, fecha.atStartOfDay(), "CREDITO",
                        factura == null ? "Cobro al cliente " + cobro.getIdTercero()
                                : "Cobro de la factura " + factura.idFactura(),
                        cobro.getMonto(), factura == null ? null : factura.idFactura(),
                        factura == null ? null : factura.idEnvio());
                if (factura != null && cobro.getMonto().compareTo(factura.pendiente()) == 0) {
                    marcarPagada(connection, factura);
                }
                connection.commit();
            } catch (SQLException | RuntimeException ex) {
                connection.rollback();
                throw ex;
            }
        } catch (SQLException ex) {
            throw new RepositoryException("No se pudo registrar el cobro", ex);
        }
    }

    private static final String FACTURAS_CON_COBRADO = """
            SELECT f.id_factura, f.fecha_emision, f.id_envio, f.importe_total,
                   COALESCE(c.cobrado, 0) AS cobrado,
                   f.importe_total - COALESCE(c.cobrado, 0) AS pendiente
            FROM factura f
            LEFT JOIN (
                SELECT id_factura, fecha_emision_factura, SUM(monto) AS cobrado
                FROM pago WHERE tipo_pago = 'COBRO' AND id_factura IS NOT NULL
                GROUP BY id_factura, fecha_emision_factura
            ) c ON c.id_factura = f.id_factura AND c.fecha_emision_factura = f.fecha_emision
            """;

    private static FacturaPendiente mapFactura(ResultSet rows) throws SQLException {
        return new FacturaPendiente(rows.getInt("id_factura"), rows.getObject("fecha_emision", LocalDate.class),
                rows.getString("id_envio"), rows.getBigDecimal("importe_total"),
                rows.getBigDecimal("cobrado"), rows.getBigDecimal("pendiente"));
    }

    private FacturaPendiente facturaDelCliente(Connection c, int idFactura, int idCliente) throws SQLException {
        try (PreparedStatement query = c.prepareStatement(FACTURAS_CON_COBRADO
                + " WHERE f.id_factura = ? AND f.id_tercero = ?")) {
            query.setInt(1, idFactura);
            query.setInt(2, idCliente);
            try (ResultSet row = query.executeQuery()) {
                if (!row.next()) {
                    throw new IllegalArgumentException("La factura " + idFactura + " no es del cliente " + idCliente);
                }
                FacturaPendiente factura = mapFactura(row);
                if (factura.pendiente().signum() <= 0) {
                    throw new IllegalArgumentException("La factura " + idFactura + " ya está cobrada");
                }
                return factura;
            }
        }
    }

    private void marcarPagada(Connection c, FacturaPendiente factura) throws SQLException {
        try (PreparedStatement update = c.prepareStatement(
                "UPDATE factura SET estado='Pagado' WHERE id_factura=? AND fecha_emision=?")) {
            update.setInt(1, factura.idFactura());
            update.setObject(2, factura.fechaEmision());
            update.executeUpdate();
        }
    }

    private static void validarImporte(Pago pago) {
        if (pago.getIdTercero() == null) {
            throw new IllegalArgumentException("Debe indicar el tercero");
        }
        if (pago.getMonto() == null || pago.getMonto().signum() <= 0) {
            throw new IllegalArgumentException("El monto debe ser mayor que cero");
        }
    }

    private static boolean positivo(BigDecimal value) {
        return value != null && value.signum() > 0;
    }

    private static String descripcion(String tipoCuenta) {
        return PROVEEDOR.equals(tipoCuenta) ? "proveedor" : "operador logístico";
    }

    private int obtenerCuenta(Connection c, int tercero, String tipo) throws SQLException {
        Integer cuenta = buscarCuenta(c, tercero, tipo);
        return cuenta != null ? cuenta : insertarCuenta(c, tercero, tipo);
    }

    private int cuentaExistente(Connection c, int tercero, String tipo) throws SQLException {
        Integer cuenta = buscarCuenta(c, tercero, tipo);
        if (cuenta == null) {
            throw new IllegalArgumentException("El tercero " + tercero + " no tiene cuenta corriente de tipo " + tipo);
        }
        return cuenta;
    }

    private Integer buscarCuenta(Connection c, int tercero, String tipo) throws SQLException {
        try (PreparedStatement query = c.prepareStatement("""
                SELECT id_cuenta FROM cuenta_corriente
                WHERE COALESCE(id_tercero, id_cliente)=? AND tipo_cuenta=?
                FOR UPDATE
                """)) {
            query.setInt(1, tercero);
            query.setString(2, tipo);
            try (ResultSet row = query.executeQuery()) {
                return row.next() ? row.getInt(1) : null;
            }
        }
    }

    private int insertarCuenta(Connection c, int tercero, String tipo) throws SQLException {
        try (PreparedStatement insert = c.prepareStatement("""
                INSERT INTO cuenta_corriente (id_cliente, id_tercero, tipo_cuenta, moneda, saldo, fecha_actualizacion)
                VALUES (?, ?, ?, 'ARS', 0, CURRENT_TIMESTAMP)
                RETURNING id_cuenta
                """)) {
            if (CLIENTE.equals(tipo)) insert.setInt(1, tercero); else insert.setNull(1, Types.INTEGER);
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

    /** DEBITO suma al saldo y CREDITO resta; el saldo puede quedar negativo. */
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

    private void insertarPago(Connection c, Pago pago, String tipo, int cuenta, LocalDate fecha,
                              FacturaPendiente factura) throws SQLException {
        try (PreparedStatement statement = c.prepareStatement("""
                INSERT INTO pago (id_factura, fecha_emision_factura, fecha_pago, monto, medio_pago, id_tercero, tipo_pago, id_cuenta)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """)) {
            if (factura == null) statement.setNull(1, Types.INTEGER); else statement.setInt(1, factura.idFactura());
            if (factura == null) statement.setNull(2, Types.DATE); else statement.setObject(2, factura.fechaEmision());
            statement.setObject(3, fecha);
            statement.setBigDecimal(4, pago.getMonto());
            statement.setString(5, pago.getMedioPago());
            statement.setInt(6, pago.getIdTercero());
            statement.setString(7, tipo);
            statement.setInt(8, cuenta);
            statement.executeUpdate();
        }
    }
}
