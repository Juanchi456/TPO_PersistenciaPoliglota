package com.uade.tpo.repository.neo4j;

import com.uade.tpo.config.DatabaseConnectionManager;
import com.uade.tpo.model.dto.analitica.ClientesConectados;
import com.uade.tpo.model.dto.analitica.RelacionClienteTercero;
import com.uade.tpo.model.dto.analitica.RolTercero;
import com.uade.tpo.model.dto.analitica.VinculoRed;
import com.uade.tpo.repository.RedRelacionesRepository;
import com.uade.tpo.repository.RepositoryException;
import org.neo4j.driver.Record;
import org.neo4j.driver.Session;
import org.neo4j.driver.Value;
import org.neo4j.driver.exceptions.Neo4jException;

import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * Recorridos de la red de relaciones en Neo4j. Los nombres faltantes (nodos
 * creados solo por la proyección de envíos) se muestran con el ID.
 */
public class Neo4jRedRelacionesRepositoryImpl implements RedRelacionesRepository {
    /** Camino base de la red. $incluirCancelados controla el filtro por estado del envío. */
    private static final String CAMINO = """
            MATCH (c:Cliente)-[:SOLICITA]->(e:Envio)-[:TIENE_TRAMO]->(t:Tramo)-[r:REALIZADO_POR|PROVISTO_POR]->(x:Tercero)
            WHERE ($incluirCancelados OR coalesce(e.estado, '') <> 'CANCELADO')
            """;
    private static final String NOMBRE_CLIENTE = "coalesce(c.razon_social, 'Cliente ' + toString(c.id_cliente))";
    private static final String NOMBRE_TERCERO = "coalesce(x.razon_social, 'Tercero ' + toString(x.id_tercero))";

    private final DatabaseConnectionManager connections;

    public Neo4jRedRelacionesRepositoryImpl() {
        this(DatabaseConnectionManager.getInstance());
    }

    public Neo4jRedRelacionesRepositoryImpl(DatabaseConnectionManager connections) {
        this.connections = connections;
    }

    @Override
    public List<VinculoRed> tercerosDeCliente(int idCliente, boolean incluirCancelados) {
        String cypher = CAMINO + """
                  AND c.id_cliente = $id
                RETURN x.id_tercero AS id, %s AS nombre, type(r) AS relacion,
                       count(DISTINCT e) AS envios, count(DISTINCT t) AS tramos,
                       collect(DISTINCT e.id_envio) AS ids
                ORDER BY relacion, envios DESC, id
                """.formatted(NOMBRE_TERCERO);
        return query(cypher, Map.of("id", idCliente, "incluirCancelados", incluirCancelados),
                Neo4jRedRelacionesRepositoryImpl::vinculo);
    }

    @Override
    public List<VinculoRed> clientesDeTercero(int idTercero, boolean incluirCancelados) {
        String cypher = CAMINO + """
                  AND x.id_tercero = $id
                RETURN c.id_cliente AS id, %s AS nombre, type(r) AS relacion,
                       count(DISTINCT e) AS envios, count(DISTINCT t) AS tramos,
                       collect(DISTINCT e.id_envio) AS ids
                ORDER BY relacion, envios DESC, id
                """.formatted(NOMBRE_CLIENTE);
        return query(cypher, Map.of("id", idTercero, "incluirCancelados", incluirCancelados),
                Neo4jRedRelacionesRepositoryImpl::vinculo);
    }

    @Override
    public List<RelacionClienteTercero> relaciones(boolean incluirCancelados) {
        String cypher = CAMINO + """
                RETURN c.id_cliente AS idCliente, %s AS cliente,
                       x.id_tercero AS idTercero, %s AS tercero, type(r) AS relacion,
                       count(DISTINCT e) AS envios, count(DISTINCT t) AS tramos
                ORDER BY idCliente, relacion, envios DESC, idTercero
                """.formatted(NOMBRE_CLIENTE, NOMBRE_TERCERO);
        return query(cypher, Map.of("incluirCancelados", incluirCancelados), row -> new RelacionClienteTercero(
                row.get("idCliente").asInt(), row.get("cliente").asString(),
                row.get("idTercero").asInt(), row.get("tercero").asString(),
                RolTercero.desdeRelacion(row.get("relacion").asString()),
                row.get("envios").asLong(), row.get("tramos").asLong()));
    }

    @Override
    public List<ClientesConectados> clientesConectados(RolTercero rol, boolean incluirCancelados) {
        // El tipo de relación se toma del enum (valor fijo), no de la entrada del usuario.
        String rel = rol.relacion();
        String cypher = """
                MATCH (a:Cliente)-[:SOLICITA]->(ea:Envio)-[:TIENE_TRAMO]->(:Tramo)-[:%1$s]->(x:Tercero)
                      <-[:%1$s]-(:Tramo)<-[:TIENE_TRAMO]-(eb:Envio)<-[:SOLICITA]-(b:Cliente)
                WHERE a.id_cliente < b.id_cliente
                  AND ($incluirCancelados OR (coalesce(ea.estado, '') <> 'CANCELADO'
                                               AND coalesce(eb.estado, '') <> 'CANCELADO'))
                WITH a, b, x
                ORDER BY x.id_tercero
                RETURN a.id_cliente AS idA, coalesce(a.razon_social, 'Cliente ' + toString(a.id_cliente)) AS nombreA,
                       b.id_cliente AS idB, coalesce(b.razon_social, 'Cliente ' + toString(b.id_cliente)) AS nombreB,
                       collect(DISTINCT toString(x.id_tercero) + ' - ' + %2$s) AS terceros
                ORDER BY size(terceros) DESC, idA, idB
                """.formatted(rel, NOMBRE_TERCERO);
        return query(cypher, Map.of("incluirCancelados", incluirCancelados), row -> new ClientesConectados(
                row.get("idA").asInt(), row.get("nombreA").asString(),
                row.get("idB").asInt(), row.get("nombreB").asString(),
                row.get("terceros").asList(Value::asString)));
    }

    private static VinculoRed vinculo(Record row) {
        return new VinculoRed(row.get("id").asInt(), row.get("nombre").asString(),
                RolTercero.desdeRelacion(row.get("relacion").asString()),
                row.get("envios").asLong(), row.get("tramos").asLong(),
                row.get("ids").asList(Value::asString));
    }

    private <T> List<T> query(String cypher, Map<String, Object> parametros, Function<Record, T> mapper) {
        try (Session session = connections.getNeo4jDriver().session()) {
            return session.run(cypher, parametros).list(mapper::apply);
        } catch (Neo4jException ex) {
            throw new RepositoryException("No se pudo consultar la red de relaciones en Neo4j", ex);
        }
    }
}
