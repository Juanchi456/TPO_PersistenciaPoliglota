package com.uade.tpo.repository.jdbc;

import com.uade.tpo.config.DatabaseConnectionManager;
import com.uade.tpo.model.dto.analitica.AgrupacionTiempo;
import com.uade.tpo.model.dto.analitica.CostoTransporte;
import com.uade.tpo.model.dto.analitica.EnvioResumen;
import com.uade.tpo.model.dto.analitica.FiltroEnvios;
import com.uade.tpo.model.dto.analitica.GastoMensualCliente;
import com.uade.tpo.model.dto.analitica.HistorialAtraso;
import com.uade.tpo.model.dto.analitica.PeriodoConsulta;
import com.uade.tpo.model.dto.analitica.RankingClienteVolumen;
import com.uade.tpo.model.dto.analitica.TiempoEnvioCliente;
import com.uade.tpo.model.dto.analitica.TiempoPromedioEntrega;
import com.uade.tpo.model.dto.analitica.TramoCompletado;
import com.uade.tpo.model.dto.analitica.TramoEnvio;
import com.uade.tpo.repository.AnaliticaRepository;
import com.uade.tpo.repository.RepositoryException;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Implementación JDBC de las consultas analíticas que solo dependen de
 * PostgreSQL (fuente de verdad de envíos, tramos y facturación).
 */
public class JdbcAnaliticaRepository implements AnaliticaRepository {
    /** Días entre dos timestamps, con dos decimales. */
    private static final String DIAS = "ROUND(CAST(EXTRACT(EPOCH FROM (%s - %s)) / 86400 AS NUMERIC), 2)";
    private static final String DURACION = String.format(DIAS, "e.fecha_entrega_real", "e.fecha_despacho_real");
    private static final String DEMORA = String.format(DIAS, "e.fecha_entrega_real", "e.fecha_entrega_planificada");
    /** Filtro de período sobre una columna fecha; los extremos nulos no limitan. */
    private static final String EN_PERIODO = """
            CAST(%1$s AS DATE) >= COALESCE(CAST(? AS DATE), DATE '-infinity')
            AND CAST(%1$s AS DATE) <= COALESCE(CAST(? AS DATE), DATE 'infinity')""";
    private static final String ENTREGADO = """
            e.estado = 'ENTREGADO'
            AND e.fecha_despacho_real IS NOT NULL
            AND e.fecha_entrega_real IS NOT NULL""";

    private final DatabaseConnectionManager connections;

    public JdbcAnaliticaRepository() {
        this(DatabaseConnectionManager.getInstance());
    }

    public JdbcAnaliticaRepository(DatabaseConnectionManager connections) {
        this.connections = connections;
    }

    @Override
    public List<RankingClienteVolumen> volumenPorCliente(PeriodoConsulta periodo) {
        String sql = """
                SELECT e.id_cliente, c.razon_social,
                       COUNT(*) AS envios,
                       COALESCE(SUM(contenedores.cantidad), 0) AS contenedores,
                       COALESCE(SUM(e.peso), 0) AS peso,
                       COALESCE(SUM(e.volumen), 0) AS volumen
                FROM envio e
                JOIN tercero c ON c.id_tercero = e.id_cliente
                LEFT JOIN LATERAL (
                    SELECT COUNT(DISTINCT ec.id_contenedor) AS cantidad
                    FROM envio_contenedor ec
                    WHERE ec.id_envio = e.id_envio
                ) contenedores ON TRUE
                WHERE e.estado <> 'CANCELADO'
                  AND %s
                GROUP BY e.id_cliente, c.razon_social
                """.formatted(EN_PERIODO.formatted("e.fecha_creacion"));
        return query(sql, periodo(periodo), r -> new RankingClienteVolumen(0, r.getInt("id_cliente"),
                r.getString("razon_social"), r.getLong("envios"), r.getLong("contenedores"),
                r.getBigDecimal("peso"), r.getBigDecimal("volumen")));
    }

    @Override
    public List<TiempoEnvioCliente> tiemposPorCliente(PeriodoConsulta periodo) {
        String sql = """
                SELECT e.id_cliente, c.razon_social, COUNT(*) AS entregados,
                       MIN(%1$s) AS minimo, MAX(%1$s) AS maximo, ROUND(AVG(%1$s), 2) AS promedio,
                       (ARRAY_AGG(e.id_envio ORDER BY %1$s, e.id_envio))[1] AS mas_rapido,
                       (ARRAY_AGG(e.id_envio ORDER BY %1$s DESC, e.id_envio))[1] AS mas_lento
                FROM envio e
                JOIN tercero c ON c.id_tercero = e.id_cliente
                WHERE %2$s
                  AND %3$s
                GROUP BY e.id_cliente, c.razon_social
                ORDER BY promedio, e.id_cliente
                """.formatted(DURACION, ENTREGADO, EN_PERIODO.formatted("e.fecha_entrega_real"));
        return query(sql, periodo(periodo), r -> new TiempoEnvioCliente(r.getInt("id_cliente"),
                r.getString("razon_social"), r.getLong("entregados"), r.getBigDecimal("minimo"),
                r.getBigDecimal("maximo"), r.getBigDecimal("promedio"), r.getString("mas_rapido"),
                r.getString("mas_lento")));
    }

    @Override
    public List<TiempoPromedioEntrega> tiemposPromedioEntrega(PeriodoConsulta periodo, AgrupacionTiempo agrupacion) {
        String sql = """
                SELECT %1$s AS grupo, COUNT(*) AS entregados,
                       ROUND(AVG(%2$s), 2) AS promedio,
                       ROUND(AVG(%3$s), 2) AS demora,
                       COUNT(*) FILTER (WHERE e.fecha_entrega_planificada IS NOT NULL
                                          AND e.fecha_entrega_real > e.fecha_entrega_planificada) AS atrasados
                FROM envio e
                WHERE %4$s
                  AND %5$s
                GROUP BY 1
                ORDER BY promedio DESC, grupo
                """.formatted(agrupacion.expresionSql(), DURACION, DEMORA, ENTREGADO,
                EN_PERIODO.formatted("e.fecha_entrega_real"));
        return query(sql, periodo(periodo), r -> new TiempoPromedioEntrega(r.getString("grupo"),
                r.getLong("entregados"), r.getBigDecimal("promedio"), r.getBigDecimal("demora"),
                r.getLong("atrasados")));
    }

    @Override
    public List<CostoTransporte> costosPorMedioTransporte(PeriodoConsulta periodo) {
        String sql = """
                SELECT t.medio_transporte, COUNT(*) AS tramos, SUM(t.costo) AS total,
                       ROUND(AVG(t.costo), 2) AS promedio, MIN(t.costo) AS minimo, MAX(t.costo) AS maximo
                FROM tramo t
                JOIN envio e ON e.id_envio = t.id_envio
                WHERE e.estado <> 'CANCELADO'
                  AND t.costo IS NOT NULL
                  AND %s
                GROUP BY t.medio_transporte
                """.formatted(EN_PERIODO.formatted("e.fecha_creacion"));
        return query(sql, periodo(periodo), r -> new CostoTransporte(r.getString("medio_transporte"),
                r.getLong("tramos"), r.getBigDecimal("total"), r.getBigDecimal("promedio"),
                r.getBigDecimal("minimo"), r.getBigDecimal("maximo"), null));
    }

    @Override
    public List<GastoMensualCliente> gastoMensualPorCliente(PeriodoConsulta periodo, Integer idCliente) {
        String sql = """
                SELECT c.id_tercero AS id_cliente, c.razon_social,
                       TO_CHAR(f.fecha_emision, 'YYYY-MM') AS periodo,
                       COUNT(*) AS facturas, SUM(f.importe_total) AS total
                FROM factura f
                JOIN tercero c ON c.id_tercero = COALESCE(f.id_tercero, f.id_cliente)
                WHERE COALESCE(f.tipo_factura, 'EMITIDA') = 'EMITIDA'
                  AND %s
                  AND (CAST(? AS INTEGER) IS NULL OR c.id_tercero = CAST(? AS INTEGER))
                GROUP BY c.id_tercero, c.razon_social, TO_CHAR(f.fecha_emision, 'YYYY-MM')
                ORDER BY c.id_tercero, periodo
                """.formatted(EN_PERIODO.formatted("f.fecha_emision"));
        return query(sql, conCliente(periodo(periodo), idCliente), r -> new GastoMensualCliente(r.getInt("id_cliente"),
                r.getString("razon_social"), r.getString("periodo"), r.getLong("facturas"),
                r.getBigDecimal("total")));
    }

    /**
     * Columnas de EnvioResumen. dias_atraso: entregado después de lo planificado,
     * o activo con la entrega planificada ya vencida.
     */
    private static final String RESUMEN_ENVIO = """
            SELECT e.id_envio, e.id_cliente, c.razon_social, e.origen, e.origen_pais,
                   e.destino, e.destino_pais, e.estado, e.prioridad, e.fecha_creacion,
                   e.fecha_entrega_planificada, e.fecha_entrega_real,
                   CASE
                       WHEN e.fecha_entrega_planificada IS NULL THEN NULL
                       WHEN e.estado = 'ENTREGADO' AND e.fecha_entrega_real > e.fecha_entrega_planificada
                           THEN %s
                       WHEN e.estado NOT IN ('ENTREGADO', 'CANCELADO') AND LOCALTIMESTAMP > e.fecha_entrega_planificada
                           THEN %s
                   END AS dias_atraso
            FROM envio e
            JOIN tercero c ON c.id_tercero = e.id_cliente
            """.formatted(DEMORA, String.format(DIAS, "LOCALTIMESTAMP", "e.fecha_entrega_planificada"));

    @Override
    public List<EnvioResumen> envios(FiltroEnvios filtro) {
        FiltroEnvios f = filtro == null ? FiltroEnvios.todos() : filtro;
        String sql = RESUMEN_ENVIO + """
                WHERE %s
                  AND (CAST(? AS VARCHAR) IS NULL OR LOWER(e.destino_pais) = LOWER(CAST(? AS VARCHAR)))
                  AND (CAST(? AS VARCHAR) IS NULL OR e.estado = CAST(? AS VARCHAR))
                  AND (CAST(? AS INTEGER) IS NULL OR e.id_cliente = CAST(? AS INTEGER))
                ORDER BY e.fecha_creacion, e.id_envio
                """.formatted(EN_PERIODO.formatted("e.fecha_creacion"));
        List<Parametro> parametros = periodo(f.periodo());
        String pais = vacioANulo(f.paisDestino());
        String estado = vacioANulo(f.estado());
        parametros.add(new Parametro(pais, Types.VARCHAR));
        parametros.add(new Parametro(pais, Types.VARCHAR));
        parametros.add(new Parametro(estado, Types.VARCHAR));
        parametros.add(new Parametro(estado, Types.VARCHAR));
        conCliente(parametros, f.idCliente());
        return query(sql, parametros, JdbcAnaliticaRepository::mapEnvio);
    }

    @Override
    public List<EnvioResumen> enviosPorId(Collection<String> idsEnvio) {
        if (idsEnvio.isEmpty()) {
            return List.of();
        }
        return queryConIds(RESUMEN_ENVIO + " WHERE e.id_envio = ANY(?) ORDER BY e.id_envio",
                idsEnvio, JdbcAnaliticaRepository::mapEnvio);
    }

    @Override
    public Map<String, String> tiposDeContenedor(Collection<String> idsContenedor) {
        Map<String, String> result = new HashMap<>();
        if (idsContenedor.isEmpty()) {
            return result;
        }
        queryConIds("SELECT id_contenedor, tipo FROM contenedor WHERE id_contenedor = ANY(?)", idsContenedor,
                r -> result.put(r.getString("id_contenedor"), r.getString("tipo")));
        return result;
    }

    @Override
    public List<TramoCompletado> tramosCompletados(PeriodoConsulta periodo) {
        String sql = """
                SELECT t.id_tramo, t.id_envio, t.medio_transporte,
                       t.id_operador_logistico, o.razon_social AS operador,
                       t.id_proveedor, p.razon_social AS proveedor,
                       t.fecha_salida_real, t.fecha_llegada_real, t.fecha_llegada_estimada, t.costo,
                       t.costo_operador, t.costo_proveedor,
                       CASE
                           WHEN t.fecha_llegada_estimada IS NULL THEN 0
                           ELSE GREATEST(0, %s)
                       END AS dias_demora
                FROM tramo t
                LEFT JOIN tercero o ON o.id_tercero = t.id_operador_logistico
                LEFT JOIN tercero p ON p.id_tercero = t.id_proveedor
                WHERE t.fecha_salida_real IS NOT NULL
                  AND t.fecha_llegada_real IS NOT NULL
                  AND %s
                ORDER BY t.fecha_llegada_real, t.id_tramo
                """.formatted(String.format(DIAS, "t.fecha_llegada_real", "t.fecha_llegada_estimada"),
                EN_PERIODO.formatted("t.fecha_llegada_real"));
        return query(sql, periodo(periodo), r -> new TramoCompletado(r.getString("id_tramo"),
                r.getString("id_envio"), r.getString("medio_transporte"),
                (Integer) r.getObject("id_operador_logistico"), r.getString("operador"),
                (Integer) r.getObject("id_proveedor"), r.getString("proveedor"),
                fecha(r.getTimestamp("fecha_salida_real")), fecha(r.getTimestamp("fecha_llegada_real")),
                fecha(r.getTimestamp("fecha_llegada_estimada")), r.getBigDecimal("costo"),
                r.getBigDecimal("dias_demora"), r.getBigDecimal("costo_operador"),
                r.getBigDecimal("costo_proveedor")));
    }

    @Override
    public List<HistorialAtraso> historialAtrasos() {
        String sql = """
                SELECT e.destino_pais, e.id_cliente, c.razon_social, COUNT(*) AS entregados,
                       COUNT(*) FILTER (WHERE e.fecha_entrega_real > e.fecha_entrega_planificada) AS atrasados
                FROM envio e
                JOIN tercero c ON c.id_tercero = e.id_cliente
                WHERE e.estado = 'ENTREGADO'
                  AND e.fecha_entrega_real IS NOT NULL
                  AND e.fecha_entrega_planificada IS NOT NULL
                GROUP BY e.destino_pais, e.id_cliente, c.razon_social
                ORDER BY e.destino_pais, e.id_cliente
                """;
        return query(sql, List.of(), r -> new HistorialAtraso(r.getString("destino_pais"), r.getInt("id_cliente"),
                r.getString("razon_social"), r.getLong("entregados"), r.getLong("atrasados")));
    }

    @Override
    public List<TramoEnvio> tramosDeEnvio(String idEnvio) {
        String sql = """
                SELECT t.id_tramo, t.orden, t.medio_transporte, t.origen, t.destino,
                       t.id_operador_logistico, o.razon_social AS operador,
                       t.id_proveedor, p.razon_social AS proveedor, t.estado,
                       t.fecha_salida_planificada, t.fecha_salida_real,
                       t.fecha_llegada_estimada, t.fecha_llegada_real, t.costo
                FROM tramo t
                LEFT JOIN tercero o ON o.id_tercero = t.id_operador_logistico
                LEFT JOIN tercero p ON p.id_tercero = t.id_proveedor
                WHERE t.id_envio = ?
                ORDER BY t.orden, t.id_tramo
                """;
        return query(sql, List.of(new Parametro(idEnvio, Types.VARCHAR)), r -> new TramoEnvio(
                r.getString("id_tramo"), r.getInt("orden"), r.getString("medio_transporte"),
                r.getString("origen"), r.getString("destino"),
                (Integer) r.getObject("id_operador_logistico"), r.getString("operador"),
                (Integer) r.getObject("id_proveedor"), r.getString("proveedor"), r.getString("estado"),
                fecha(r.getTimestamp("fecha_salida_planificada")), fecha(r.getTimestamp("fecha_salida_real")),
                fecha(r.getTimestamp("fecha_llegada_estimada")), fecha(r.getTimestamp("fecha_llegada_real")),
                r.getBigDecimal("costo")));
    }

    @Override
    public List<com.uade.tpo.model.dto.analitica.TramoRuta> tramosConRuta(PeriodoConsulta periodo) {
        String sql = """
                SELECT t.id_tramo, t.id_envio, t.orden, t.medio_transporte, t.origen, t.origen_pais,
                       t.destino, t.destino_pais, t.fecha_salida_real, t.fecha_llegada_estimada,
                       t.fecha_llegada_real
                FROM tramo t
                JOIN envio e ON e.id_envio = t.id_envio
                WHERE e.estado <> 'CANCELADO'
                  AND %s
                ORDER BY t.id_envio, t.orden
                """.formatted(EN_PERIODO.formatted("e.fecha_creacion"));
        return query(sql, periodo(periodo), r -> new com.uade.tpo.model.dto.analitica.TramoRuta(
                r.getString("id_tramo"), r.getString("id_envio"), r.getInt("orden"),
                r.getString("medio_transporte"), r.getString("origen"), r.getString("origen_pais"),
                r.getString("destino"), r.getString("destino_pais"),
                fecha(r.getTimestamp("fecha_salida_real")), fecha(r.getTimestamp("fecha_llegada_estimada")),
                fecha(r.getTimestamp("fecha_llegada_real"))));
    }

    private static EnvioResumen mapEnvio(ResultSet r) throws SQLException {
        return new EnvioResumen(r.getString("id_envio"), r.getInt("id_cliente"), r.getString("razon_social"),
                r.getString("origen"), r.getString("origen_pais"), r.getString("destino"),
                r.getString("destino_pais"), r.getString("estado"), r.getString("prioridad"),
                r.getObject("fecha_creacion", java.time.LocalDate.class),
                fecha(r.getTimestamp("fecha_entrega_planificada")), fecha(r.getTimestamp("fecha_entrega_real")),
                r.getBigDecimal("dias_atraso"));
    }

    private static LocalDateTime fecha(Timestamp value) {
        return value == null ? null : value.toLocalDateTime();
    }

    private static String vacioANulo(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    /** Consulta con un único parámetro: un arreglo de IDs para "= ANY(?)". */
    private <T> List<T> queryConIds(String sql, Collection<String> ids, RowMapper<T> mapper) {
        try (Connection connection = connections.getPostgresConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setArray(1, connection.createArrayOf("varchar", ids.toArray()));
            try (ResultSet rows = statement.executeQuery()) {
                List<T> result = new ArrayList<>();
                while (rows.next()) {
                    result.add(mapper.map(rows));
                }
                return result;
            }
        } catch (SQLException ex) {
            throw new RepositoryException("No se pudieron consultar los datos relacionales del reporte", ex);
        }
    }

    private <T> List<T> query(String sql, List<Parametro> parametros, RowMapper<T> mapper) {
        try (Connection connection = connections.getPostgresConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            for (int i = 0; i < parametros.size(); i++) {
                parametros.get(i).bind(statement, i + 1);
            }
            try (ResultSet rows = statement.executeQuery()) {
                List<T> result = new ArrayList<>();
                while (rows.next()) {
                    result.add(mapper.map(rows));
                }
                return result;
            }
        } catch (SQLException ex) {
            throw new RepositoryException("No se pudo generar el reporte analítico", ex);
        }
    }

    /** Parámetros del filtro EN_PERIODO: desde y hasta, nulos si no limitan. */
    private static List<Parametro> periodo(PeriodoConsulta periodo) {
        PeriodoConsulta rango = periodo == null ? PeriodoConsulta.completo() : periodo;
        List<Parametro> parametros = new ArrayList<>();
        parametros.add(new Parametro(rango.desde() == null ? null : Date.valueOf(rango.desde()), Types.DATE));
        parametros.add(new Parametro(rango.hasta() == null ? null : Date.valueOf(rango.hasta()), Types.DATE));
        return parametros;
    }

    /** Agrega los dos parámetros del filtro opcional por cliente. */
    private static List<Parametro> conCliente(List<Parametro> parametros, Integer idCliente) {
        parametros.add(new Parametro(idCliente, Types.INTEGER));
        parametros.add(new Parametro(idCliente, Types.INTEGER));
        return parametros;
    }

    /** Valor tipado: permite enviar nulos con el tipo SQL correcto. */
    private record Parametro(Object valor, int tipoSql) {
        void bind(PreparedStatement statement, int index) throws SQLException {
            if (valor == null) {
                statement.setNull(index, tipoSql);
            } else {
                statement.setObject(index, valor, tipoSql);
            }
        }
    }

    @FunctionalInterface
    private interface RowMapper<T> {
        T map(ResultSet row) throws SQLException;
    }
}
