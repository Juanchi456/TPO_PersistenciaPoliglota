package com.uade.tpo.service;

import com.uade.tpo.model.dto.ContenedorAggregate;
import com.uade.tpo.model.relacional.TipoContenedor;
import com.uade.tpo.model.relacional.TipoSensor;
import com.uade.tpo.model.relacional.EstadoContenedor;
import com.uade.tpo.model.relacional.EstadoSensor;
import com.uade.tpo.repository.ContenedorRepository;
import com.uade.tpo.repository.jdbc.JdbcContenedorRepository;
import com.uade.tpo.repository.Neo4jContainerProjectionRepository;
import com.uade.tpo.repository.neo4j.Neo4jContainerProjectionRepositoryImpl;

import java.util.List;
import java.time.LocalDateTime;
import java.util.Optional;

public class AbmContenedoresService {
    private final ContenedorRepository containers;
    private final Neo4jContainerProjectionRepository graph;

    public AbmContenedoresService(ContenedorRepository containers) {
        this(containers, null);
    }

    public AbmContenedoresService(ContenedorRepository containers,
                                  Neo4jContainerProjectionRepository graph) {
        this.containers = containers;
        this.graph = graph;
    }

    public static AbmContenedoresService fromDatabase() {
        return new AbmContenedoresService(new JdbcContenedorRepository(),
                new Neo4jContainerProjectionRepositoryImpl());
    }

    public ContenedorAggregate alta(ContenedorAggregate aggregate) {
        if (containers.findById(aggregate.contenedor().idContenedor()).isPresent()) {
            throw new IllegalArgumentException("Ya existe el contenedor: " + aggregate.contenedor().idContenedor());
        }
        validate(aggregate);
        ContenedorAggregate created = containers.create(aggregate);
        if (graph != null) graph.upsert(created);
        return created;
    }

    public ContenedorAggregate modificar(ContenedorAggregate aggregate) {
        validate(aggregate);
        if (containers.findById(aggregate.contenedor().idContenedor()).isEmpty()) {
            throw new IllegalArgumentException("Contenedor inexistente: " + aggregate.contenedor().idContenedor());
        }
        ContenedorAggregate updated = containers.update(aggregate);
        if (graph != null) graph.upsert(updated);
        return updated;
    }

    public List<ContenedorAggregate> listar() {
        return containers.findAll();
    }

    public ContenedorAggregate buscar(String id) {
        return containers.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Contenedor inexistente: " + id));
    }

    public Optional<String> envioId(String idContenedor, LocalDateTime fecha) {
        return containers.findEnvioId(idContenedor, fecha);
    }

    /**
     * Retira (da de baja) un sensor del contenedor. Deja de estar vinculado, por lo que el
     * simulador ya no genera lecturas suyas y no abre incidentes por su estado INACTIVO.
     * No se puede retirar el único sensor GPS del contenedor.
     */
    public void retirarSensor(String idContenedor, String idSensor, String motivo) {
        ContenedorAggregate actual = buscar(idContenedor);
        var sensor = actual.sensores().stream().filter(s -> s.idSensor().equals(idSensor)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("El sensor " + idSensor
                        + " no está vinculado al contenedor " + idContenedor));
        long gps = actual.sensores().stream().filter(s -> "GPS".equalsIgnoreCase(s.tipo())).count();
        if ("GPS".equalsIgnoreCase(sensor.tipo()) && gps <= 1) {
            throw new IllegalArgumentException("No se puede retirar el único sensor GPS del contenedor");
        }
        if (motivo == null || motivo.isBlank()) {
            throw new IllegalArgumentException("Debe indicar el motivo del retiro");
        }
        containers.retirarSensor(idContenedor, idSensor, motivo.trim(), LocalDateTime.now());
        if (graph != null) graph.upsert(buscar(idContenedor));
    }

    /** Registra en PostgreSQL la fecha y la batería de la última lectura del sensor. */
    public void registrarUltimaLectura(String idSensor, LocalDateTime fecha, Double bateria) {
        containers.registrarUltimaLectura(idSensor, fecha, bateria);
    }

    public void baja(String id) {
        containers.delete(id);
        if (graph != null) graph.deactivate(id);
    }

    private static void validate(ContenedorAggregate aggregate) {
        if (aggregate == null || aggregate.contenedor() == null
                || aggregate.contenedor().idContenedor() == null
                || aggregate.contenedor().idContenedor().isBlank()) {
            throw new IllegalArgumentException("El contenedor y su ID son obligatorios");
        }
        if (aggregate.contenedor().codigoInternacional() == null
                || aggregate.contenedor().codigoInternacional().isBlank()) {
            throw new IllegalArgumentException("El código internacional es obligatorio");
        }
        TipoContenedor.fromValue(aggregate.contenedor().tipo());
        EstadoContenedor.fromValue(aggregate.contenedor().estado());
        if (aggregate.sensores().size() != aggregate.asignacionesSensores().size()) {
            throw new IllegalArgumentException("Cada sensor debe estar asignado al contenedor");
        }
        if (aggregate.sensores().stream().noneMatch(sensor -> "GPS".equalsIgnoreCase(sensor.tipo()))) {
            throw new IllegalArgumentException("Cada contenedor debe tener al menos un sensor GPS");
        }
        aggregate.asignacionesSensores().forEach(relation -> {
            if (!aggregate.contenedor().idContenedor().equals(relation.idContenedor())) {
                throw new IllegalArgumentException("La asignación pertenece a otro contenedor");
            }
        });
        aggregate.sensores().forEach(sensor -> {
            TipoSensor.fromValue(sensor.tipo());
            EstadoSensor.fromValue(sensor.estadoActual());
        });
    }
}
