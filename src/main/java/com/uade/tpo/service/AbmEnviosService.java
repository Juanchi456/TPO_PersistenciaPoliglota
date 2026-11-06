package com.uade.tpo.service;

import com.uade.tpo.model.dto.EnvioAggregate;
import com.uade.tpo.model.relacional.*;
import com.uade.tpo.repository.*;
import com.uade.tpo.repository.jdbc.JdbcClienteRepository;
import com.uade.tpo.repository.jdbc.JdbcContenedorRepository;
import com.uade.tpo.repository.jdbc.JdbcEnvioRepository;
import com.uade.tpo.repository.jdbc.JdbcTerceroRepository;
import com.uade.tpo.repository.neo4j.Neo4jShipmentProjectionRepositoryImpl;

import java.util.List;

public class AbmEnviosService {
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(AbmEnviosService.class);
    private final EnvioRepository shipments;
    private final Neo4jShipmentProjectionRepository graph;
    private final EnvioValidator validator;
    private final GenerarEnvioService generator;

    public AbmEnviosService(EnvioRepository shipments, ClienteRepository clients,
                            ProveedorRepository suppliers, OperadorLogisticoRepository operators,
                            Neo4jShipmentProjectionRepository graph) {
        this(shipments, clients, suppliers, operators, null, graph);
    }

    public AbmEnviosService(EnvioRepository shipments, ClienteRepository clients,
                            ProveedorRepository suppliers, OperadorLogisticoRepository operators,
                            ContenedorRepository containers, Neo4jShipmentProjectionRepository graph) {
        this.shipments = shipments;
        this.graph = graph;
        this.validator = new EnvioValidator(shipments, clients, suppliers, operators, containers);
        this.generator = new GenerarEnvioService(shipments, clients, suppliers, operators, containers, graph);
    }

    public static AbmEnviosService fromDatabase() {
        return new AbmEnviosService(new JdbcEnvioRepository(), new JdbcClienteRepository(),
                new JdbcTerceroRepository("PROVEEDOR"), new JdbcTerceroRepository("OPERADOR_LOGISTICO"),
                new JdbcContenedorRepository(),
                new Neo4jShipmentProjectionRepositoryImpl());
    }

    public EnvioAggregate alta(EnvioAggregate aggregate) {
        return generator.ejecutar(aggregate);
    }

    public EnvioAggregate modificar(EnvioAggregate aggregate) {
        validator.validate(aggregate, true);
        EnvioAggregate updated = shipments.update(aggregate);
        graph.upsert(updated);
        log.info("Envío {} modificado (estado {})", updated.envio().idEnvio(), updated.envio().estado());
        return updated;
    }

    public List<EnvioAggregate> listar() {
        return shipments.findAll();
    }

    public EnvioAggregate buscar(String idEnvio) {
        return shipments.findById(idEnvio).orElseThrow(() -> new IllegalArgumentException("Envío inexistente: " + idEnvio));
    }

    public void baja(String idEnvio) {
        EnvioAggregate existing = buscar(idEnvio);
        if ("ENTREGADO".equals(existing.envio().estado())) {
            throw new IllegalStateException("No se puede cancelar un envío entregado");
        }
        shipments.delete(idEnvio);
        graph.deactivate(idEnvio);
        log.info("Envío {} cancelado", idEnvio);
    }

}
