package com.uade.tpo.repository;

import com.uade.tpo.model.dto.ContenedorAggregate;

public interface Neo4jContainerProjectionRepository {
    void upsert(ContenedorAggregate aggregate);
    void deactivate(String idContenedor);
}
