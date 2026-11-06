package com.uade.tpo.repository.neo4j;

import com.uade.tpo.config.DatabaseConnectionManager;
import com.uade.tpo.model.dto.EnvioAggregate;
import com.uade.tpo.model.relacional.*;
import com.uade.tpo.repository.Neo4jShipmentProjectionRepository;
import com.uade.tpo.repository.RepositoryException;
import org.neo4j.driver.Session;

import java.util.HashMap;
import java.util.Map;

public class Neo4jShipmentProjectionRepositoryImpl implements Neo4jShipmentProjectionRepository {
    private final DatabaseConnectionManager connections;

    public Neo4jShipmentProjectionRepositoryImpl() {
        this(DatabaseConnectionManager.getInstance());
    }

    public Neo4jShipmentProjectionRepositoryImpl(DatabaseConnectionManager connections) {
        this.connections = connections;
    }

    @Override
    public void upsert(EnvioAggregate aggregate) {
        try (Session session = connections.getNeo4jDriver().session()) {
            Envio e = aggregate.envio();
            run(session, """
                    MATCH (e:Envio {id_envio:$id})-[:TIENE_TRAMO]->(t:Tramo)
                    OPTIONAL MATCH (t)-[partyRelation:REALIZADO_POR|PROVISTO_POR]->()
                    DELETE partyRelation
                    """, params("id", e.idEnvio()));
            run(session, """
                    MATCH (e:Envio {id_envio:$id})
                    OPTIONAL MATCH (e)-[shipmentRelation:USA|TIENE_TRAMO]->()
                    DELETE shipmentRelation
                    """, params("id", e.idEnvio()));
            for (Contenedor container : aggregate.contenedores()) {
                run(session, """
                        MATCH (c:Contenedor {id_contenedor:$id})
                        OPTIONAL MATCH (c)-[sensorRelation:TIENE_SENSOR]->()
                        DELETE sensorRelation
                        """, params("id", container.idContenedor()));
            }
            run(session, """
                    MERGE (e:Envio {id_envio:$id})
                    SET e.codigo_seguimiento=$tracking, e.id_cliente=$client,
                        e.fecha_creacion=$created, e.origen=$origin, e.origen_pais=$originCountry,
                        e.destino=$destination, e.destino_pais=$destinationCountry,
                        e.estado=$state, e.prioridad=$priority, e.peso=$weight,
                        e.volumen=$volume, e.costo_total=$cost
                    WITH e
                    MERGE (c:Cliente {id_cliente:$client})
                    MERGE (c)-[:SOLICITA]->(e)
                    """, params("id", e.idEnvio(), "tracking", e.codigoSeguimiento(),
                    "client", e.idCliente(), "created", e.fechaCreacion().toString(),
                    "origin", e.origen(), "originCountry", e.origenPais(), "destination", e.destino(),
                    "destinationCountry", e.destinoPais(), "state", e.estado(), "priority", e.prioridad(),
                    "weight", number(e.peso()), "volume", number(e.volumen()), "cost", number(e.costoTotal())));
            for (Contenedor container : aggregate.contenedores()) {
                run(session, """
                        MERGE (c:Contenedor {id_contenedor:$id})
                        SET c.codigo_internacional=$code, c.tipo=$type,
                            c.capacidad=$capacity, c.estado=$state
                        MATCH (e:Envio {id_envio:$shipment})
                        MERGE (e)-[:USA]->(c)
                        """, params("id", container.idContenedor(), "code", container.codigoInternacional(),
                        "type", container.tipo(), "capacity", container.capacidad(), "state", container.estado(),
                        "shipment", e.idEnvio()));
            }
            for (Sensor sensor : aggregate.sensores()) {
                run(session, """
                        MERGE (s:Sensor {id_sensor:$id})
                        SET s.numero_serie=$serial, s.tipo=$type, s.fabricante=$manufacturer,
                            s.modelo=$model, s.fecha_instalacion=$installed,
                            s.fecha_ultima_lectura=$lastReading, s.estado_actual=$state,
                            s.bateria_actual=$battery
                        """, params("id", sensor.idSensor(), "serial", sensor.numeroSerie(),
                        "type", sensor.tipo(), "manufacturer", sensor.fabricante(),
                        "model", sensor.modelo(), "installed", temporal(sensor.fechaInstalacion()),
                        "lastReading", temporal(sensor.fechaUltimaLectura()),
                        "state", sensor.estadoActual(), "battery", sensor.bateriaActual()));
            }
            for (ContenedorSensor assignment : aggregate.asignacionesSensores()) {
                run(session, """
                        MATCH (c:Contenedor {id_contenedor:$container}),
                              (s:Sensor {id_sensor:$sensor})
                        MERGE (c)-[:TIENE_SENSOR {fecha_desde:$from}]->(s)
                        """, params("container", assignment.idContenedor(), "sensor", assignment.idSensor(),
                        "from", temporal(assignment.fechaDesde())));
            }
            for (Tramo segment : aggregate.tramos()) {
                run(session, """
                        MERGE (t:Tramo {id_tramo:$id})
                        SET t.orden=$order, t.medio_transporte=$mode, t.estado=$state, t.costo=$cost,
                            t.id_envio=$shipment, t.origen=$from, t.destino=$to,
                            t.origen_pais=$fromCountry, t.destino_pais=$toCountry,
                            t.costo_operador=$operatorCost, t.costo_proveedor=$supplierCost
                        WITH t
                        MATCH (e:Envio {id_envio:$shipment})
                        MERGE (e)-[:TIENE_TRAMO {orden:$order}]->(t)
                        """, params("id", segment.idTramo(), "order", segment.orden(),
                        "mode", segment.medioTransporte(), "state", segment.estado(),
                        "cost", number(segment.costo()), "shipment", segment.idEnvio(),
                        "from", segment.origen(), "to", segment.destino(),
                        "fromCountry", segment.origenPais(), "toCountry", segment.destinoPais(),
                        "operatorCost", number(segment.costoOperador()),
                        "supplierCost", number(segment.costoProveedor())));
                if (segment.idOperadorLogistico() != null) {
                    run(session, """
                            MATCH (t:Tramo {id_tramo:$segment})
                            MERGE (o:Tercero {id_tercero:$operator})
                            MERGE (t)-[:REALIZADO_POR]->(o)
                            """, params("segment", segment.idTramo(), "operator", segment.idOperadorLogistico()));
                }
                if (segment.idProveedor() != null) {
                    run(session, """
                            MATCH (t:Tramo {id_tramo:$segment})
                            MERGE (p:Tercero {id_tercero:$provider})
                            MERGE (t)-[:PROVISTO_POR]->(p)
                            """, params("segment", segment.idTramo(), "provider", segment.idProveedor()));
                }
            }
        } catch (RuntimeException ex) {
            throw new RepositoryException("No se pudo proyectar el envío en Neo4j", ex);
        }
    }

    @Override
    public void deactivate(String idEnvio) {
        try (Session session = connections.getNeo4jDriver().session()) {
            run(session, "MATCH (e:Envio {id_envio:$id}) SET e.estado='CANCELADO'", params("id", idEnvio));
        } catch (RuntimeException ex) {
            throw new RepositoryException("No se pudo cancelar el envío en Neo4j", ex);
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

    private static Double number(java.math.BigDecimal value) {
        return value == null ? null : value.doubleValue();
    }

    private static String temporal(java.time.LocalDateTime value) {
        return value == null ? null : value.toString();
    }
}
