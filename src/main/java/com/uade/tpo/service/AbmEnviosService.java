package com.uade.tpo.service;

import com.uade.tpo.model.dto.EnvioAggregate;
import com.uade.tpo.model.relacional.*;
import com.uade.tpo.repository.*;
import com.uade.tpo.repository.jdbc.JdbcClienteRepository;
import com.uade.tpo.repository.jdbc.JdbcContenedorRepository;
import com.uade.tpo.repository.jdbc.JdbcEnvioRepository;
import com.uade.tpo.repository.jdbc.JdbcTerceroRepository;
import com.uade.tpo.repository.neo4j.Neo4jShipmentProjectionRepositoryImpl;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class AbmEnviosService {
    private final EnvioRepository shipments;
    private final ClienteRepository clients;
    private final ProveedorRepository suppliers;
    private final OperadorLogisticoRepository operators;
    private final ContenedorRepository containers;
    private final Neo4jShipmentProjectionRepository graph;

    public AbmEnviosService(EnvioRepository shipments, ClienteRepository clients,
                            ProveedorRepository suppliers, OperadorLogisticoRepository operators,
                            Neo4jShipmentProjectionRepository graph) {
        this(shipments, clients, suppliers, operators, null, graph);
    }

    public AbmEnviosService(EnvioRepository shipments, ClienteRepository clients,
                            ProveedorRepository suppliers, OperadorLogisticoRepository operators,
                            ContenedorRepository containers, Neo4jShipmentProjectionRepository graph) {
        this.shipments = shipments;
        this.clients = clients;
        this.suppliers = suppliers;
        this.operators = operators;
        this.containers = containers;
        this.graph = graph;
    }

    public static AbmEnviosService fromDatabase() {
        return new AbmEnviosService(new JdbcEnvioRepository(), new JdbcClienteRepository(),
                new JdbcTerceroRepository("PROVEEDOR"), new JdbcTerceroRepository("OPERADOR_LOGISTICO"),
                new JdbcContenedorRepository(),
                new Neo4jShipmentProjectionRepositoryImpl());
    }

    public EnvioAggregate alta(EnvioAggregate aggregate) {
        validate(aggregate, false);
        EnvioAggregate created = shipments.create(aggregate);
        graph.upsert(created);
        return created;
    }

    public EnvioAggregate modificar(EnvioAggregate aggregate) {
        validate(aggregate, true);
        EnvioAggregate updated = shipments.update(aggregate);
        graph.upsert(updated);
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
    }

    private void validate(EnvioAggregate aggregate, boolean update) {
        if (aggregate == null || aggregate.envio() == null) throw new IllegalArgumentException("El envío es obligatorio");
        Envio e = aggregate.envio();
        if (e.idEnvio() == null || e.idEnvio().isBlank()) throw new IllegalArgumentException("El ID del envío es obligatorio");
        if (!update && shipments.findById(e.idEnvio()).isPresent()) throw new IllegalArgumentException("Ya existe el envío: " + e.idEnvio());
        if (e.codigoSeguimiento() == null || e.codigoSeguimiento().isBlank()) throw new IllegalArgumentException("El código de seguimiento es obligatorio");
        if (e.idCliente() == null || !isActive(clients.findById(e.idCliente()))) throw new IllegalArgumentException("El cliente no existe o está inactivo");
        if (e.fechaCreacion() == null || e.origenPais() == null || e.destinoPais() == null) {
            throw new IllegalArgumentException("Fecha, país de origen y país de destino son obligatorios");
        }
        EstadoEnvio.fromValue(e.estado());
        PrioridadEnvio.fromValue(e.prioridad());
        if (e.peso() != null && e.peso().signum() < 0 || e.volumen() != null && e.volumen().signum() < 0) {
            throw new IllegalArgumentException("Peso y volumen no pueden ser negativos");
        }
        if (e.fechaEntregaPlanificada() != null && e.fechaDespachoPlanificada() != null
                && e.fechaEntregaPlanificada().isBefore(e.fechaDespachoPlanificada())) {
            throw new IllegalArgumentException("La entrega planificada no puede ser anterior al despacho");
        }
        validateContainers(aggregate);
        validateSegments(aggregate);
    }

    private void validateContainers(EnvioAggregate aggregate) {
        Set<String> containerIds = new HashSet<>();
        for (Contenedor item : aggregate.contenedores()) {
            if (item.idContenedor() == null || !containerIds.add(item.idContenedor())) throw new IllegalArgumentException("Contenedores duplicados o sin ID");
            if (containers != null && containers.findById(item.idContenedor()).isEmpty()) {
                throw new IllegalArgumentException("El contenedor no existe: " + item.idContenedor()
                        + ". Debe crearse desde el ABM de contenedores.");
            }
        }
        Set<String> assigned = new HashSet<>();
        for (EnvioContenedor item : aggregate.asignacionesContenedores()) {
            if (!aggregate.envio().idEnvio().equals(item.idEnvio()) || !containerIds.contains(item.idContenedor())
                    || !assigned.add(item.idContenedor())) throw new IllegalArgumentException("Asignación de contenedor inválida");
        }
        if (!aggregate.sensores().isEmpty() || !aggregate.asignacionesSensores().isEmpty()) {
            throw new IllegalArgumentException("Los sensores se administran desde el ABM de contenedores");
        }
    }

    private void validateSegments(EnvioAggregate aggregate) {
        int expectedOrder = 1;
        Set<String> ids = new HashSet<>();
        for (Tramo item : aggregate.tramos().stream().sorted(java.util.Comparator.comparing(Tramo::orden)).toList()) {
            if (!aggregate.envio().idEnvio().equals(item.idEnvio()) || item.idTramo() == null || !ids.add(item.idTramo())
                    || item.orden() == null || item.orden() != expectedOrder++) {
                throw new IllegalArgumentException("Los tramos deben tener IDs y orden consecutivo desde 1");
            }
            if (item.idProveedor() != null && !isActive(suppliers.findById(item.idProveedor()))) {
                throw new IllegalArgumentException("El proveedor del tramo no existe o está inactivo");
            }
            if (item.idOperadorLogistico() != null && !isActive(operators.findById(item.idOperadorLogistico()))) {
                throw new IllegalArgumentException("El operador logístico del tramo no existe o está inactivo");
            }
            MedioTransporte.fromValue(item.medioTransporte());
        }
    }

    private static boolean isActive(java.util.Optional<? extends Object> value) {
        return value.isPresent() && ((value.get() instanceof Cliente c && "ACTIVO".equalsIgnoreCase(c.getEstado()))
                || (value.get() instanceof Tercero t && "ACTIVO".equalsIgnoreCase(t.estado())));
    }
}
