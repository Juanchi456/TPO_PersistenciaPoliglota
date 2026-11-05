package com.uade.tpo.service;

import com.uade.tpo.model.dto.analitica.ClientesConectados;
import com.uade.tpo.model.dto.analitica.RelacionClienteTercero;
import com.uade.tpo.model.dto.analitica.RolTercero;
import com.uade.tpo.model.dto.analitica.VinculoRed;
import com.uade.tpo.repository.RedRelacionesRepository;
import com.uade.tpo.repository.neo4j.Neo4jRedRelacionesRepositoryImpl;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Red de relaciones entre clientes, operadores logísticos, proveedores y envíos.
 * Se resuelve completamente en Neo4j, que es la proyección de relaciones del
 * modelo; PostgreSQL sigue siendo la fuente de verdad de los datos.
 */
public class RedRelacionesService {
    private final RedRelacionesRepository repository;

    public RedRelacionesService() {
        this(new Neo4jRedRelacionesRepositoryImpl());
    }

    public RedRelacionesService(RedRelacionesRepository repository) {
        this.repository = Objects.requireNonNull(repository);
    }

    /** Operadores y proveedores de un cliente: primero operadores, luego proveedores, por envíos. */
    public List<VinculoRed> tercerosDeCliente(int idCliente, boolean incluirCancelados) {
        return ordenar(repository.tercerosDeCliente(idCliente, incluirCancelados));
    }

    /** Clientes de un operador o proveedor (un tercero puede cumplir ambos roles). */
    public List<VinculoRed> clientesDeTercero(int idTercero, boolean incluirCancelados) {
        return ordenar(repository.clientesDeTercero(idTercero, incluirCancelados));
    }

    /** Mapa completo agrupado por cliente, conservando el orden de la consulta. */
    public Map<String, List<RelacionClienteTercero>> mapaPorCliente(boolean incluirCancelados) {
        return repository.relaciones(incluirCancelados).stream()
                .sorted(Comparator.comparingInt(RelacionClienteTercero::idCliente)
                        .thenComparing(RelacionClienteTercero::rol)
                        .thenComparing(Comparator.comparingLong(RelacionClienteTercero::envios).reversed())
                        .thenComparingInt(RelacionClienteTercero::idTercero))
                .collect(Collectors.groupingBy(r -> r.idCliente() + " - " + r.cliente(),
                        LinkedHashMap::new, Collectors.toList()));
    }

    /** Pares de clientes que comparten operadores (o proveedores), del más al menos conectado. */
    public List<ClientesConectados> clientesConectados(RolTercero rol, boolean incluirCancelados) {
        return repository.clientesConectados(rol == null ? RolTercero.OPERADOR_LOGISTICO : rol, incluirCancelados)
                .stream()
                .sorted(Comparator.comparingInt((ClientesConectados c) -> c.tercerosEnComun().size()).reversed()
                        .thenComparingInt(ClientesConectados::idClienteA)
                        .thenComparingInt(ClientesConectados::idClienteB))
                .toList();
    }

    private static List<VinculoRed> ordenar(List<VinculoRed> vinculos) {
        return vinculos.stream()
                .sorted(Comparator.comparing(VinculoRed::rol)
                        .thenComparing(Comparator.comparingLong(VinculoRed::envios).reversed())
                        .thenComparingInt(VinculoRed::id))
                .toList();
    }
}
