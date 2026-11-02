package com.uade.tpo.repository.neo4j;

import com.uade.tpo.config.DatabaseConnectionManager;
import com.uade.tpo.model.dto.ContenedorAggregate;
import com.uade.tpo.model.relacional.ContenedorSensor;
import com.uade.tpo.model.relacional.Sensor;
import com.uade.tpo.repository.Neo4jContainerProjectionRepository;
import com.uade.tpo.repository.RepositoryException;
import org.neo4j.driver.Session;

import java.util.HashMap;
import java.util.Map;

public class Neo4jContainerProjectionRepositoryImpl implements Neo4jContainerProjectionRepository {
    private final DatabaseConnectionManager connections;

    public Neo4jContainerProjectionRepositoryImpl() {
        this(DatabaseConnectionManager.getInstance());
    }

    public Neo4jContainerProjectionRepositoryImpl(DatabaseConnectionManager connections) {
        this.connections = connections;
    }

    @Override
    public void upsert(ContenedorAggregate aggregate) {
        try (Session session = connections.getNeo4jDriver().session()) {
            run(session, """
                    MERGE (c:Contenedor {id_contenedor:$id})
                    SET c.codigo_internacional=$code, c.tipo=$type,
                        c.capacidad=$capacity, c.estado=$state
                    """, params("id", aggregate.contenedor().idContenedor(),
                    "code", aggregate.contenedor().codigoInternacional(),
                    "type", aggregate.contenedor().tipo(), "capacity", aggregate.contenedor().capacidad(),
                    "state", aggregate.contenedor().estado()));
            run(session, """
                    MATCH (c:Contenedor {id_contenedor:$id})
                    OPTIONAL MATCH (c)-[r:TIENE_SENSOR]->()
                    DELETE r
                    """, params("id", aggregate.contenedor().idContenedor()));
            for (Sensor sensor : aggregate.sensores()) {
                run(session, """
                        MERGE (s:Sensor {id_sensor:$id})
                        SET s.tipo=$type, s.estado_actual=$state, s.bateria_actual=$battery
                        """, params("id", sensor.idSensor(), "type", sensor.tipo(),
                        "state", sensor.estadoActual(), "battery", sensor.bateriaActual()));
            }
            for (ContenedorSensor relation : aggregate.asignacionesSensores()) {
                run(session, """
                        MATCH (c:Contenedor {id_contenedor:$container}),
                              (s:Sensor {id_sensor:$sensor})
                        MERGE (c)-[:TIENE_SENSOR]->(s)
                        """, params("container", relation.idContenedor(), "sensor", relation.idSensor()));
            }
        } catch (RuntimeException ex) {
            throw new RepositoryException("No se pudo proyectar el contenedor en Neo4j", ex);
        }
    }

    @Override
    public void deactivate(String idContenedor) {
        try (Session session = connections.getNeo4jDriver().session()) {
            run(session, "MATCH (c:Contenedor {id_contenedor:$id}) SET c.estado='INACTIVO'",
                    params("id", idContenedor));
        } catch (RuntimeException ex) {
            throw new RepositoryException("No se pudo dar de baja el contenedor en Neo4j", ex);
        }
    }

    private static void run(Session session, String cypher, Map<String, Object> parameters) {
        session.run(cypher, parameters).consume();
    }

    private static Map<String, Object> params(Object... values) {
        Map<String, Object> result = new HashMap<>();
        for (int i = 0; i < values.length; i += 2) result.put((String) values[i], values[i + 1]);
        return result;
    }
}
