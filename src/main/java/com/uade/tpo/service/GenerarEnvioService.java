package com.uade.tpo.service;

import com.uade.tpo.model.dto.EnvioAggregate;
import com.uade.tpo.repository.*;
import com.uade.tpo.repository.jdbc.*;
import com.uade.tpo.repository.neo4j.Neo4jShipmentProjectionRepositoryImpl;

/**
 * Caso de uso de generación de un envío.
 *
 * <p>La operación confirma primero el agregado operativo en PostgreSQL y
 * recién después actualiza la proyección de Neo4j.</p>
 */
public class GenerarEnvioService {
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(GenerarEnvioService.class);
    private final EnvioRepository shipments;
    private final Neo4jShipmentProjectionRepository graph;
    private final EnvioValidator validator;

    public GenerarEnvioService(EnvioRepository shipments, ClienteRepository clients,
                               ProveedorRepository suppliers, OperadorLogisticoRepository operators,
                               ContenedorRepository containers,
                               Neo4jShipmentProjectionRepository graph) {
        this.shipments = shipments;
        this.graph = graph;
        this.validator = new EnvioValidator(shipments, clients, suppliers, operators, containers);
    }

    public static GenerarEnvioService fromDatabase() {
        return new GenerarEnvioService(
                new JdbcEnvioRepository(),
                new JdbcClienteRepository(),
                new JdbcTerceroRepository("PROVEEDOR"),
                new JdbcTerceroRepository("OPERADOR_LOGISTICO"),
                new JdbcContenedorRepository(),
                new Neo4jShipmentProjectionRepositoryImpl());
    }

    public EnvioAggregate ejecutar(EnvioAggregate aggregate) {
        validator.validate(aggregate, false);
        EnvioAggregate created = shipments.create(aggregate);
        log.info("Envío {} generado para el cliente {}: {} tramo(s), costo {} (PostgreSQL + facturación)",
                created.envio().idEnvio(), created.envio().idCliente(), created.tramos().size(),
                created.envio().costoTotal());
        graph.upsert(created);
        log.info("Envío {} proyectado en Neo4j", created.envio().idEnvio());
        return created;
    }
}
