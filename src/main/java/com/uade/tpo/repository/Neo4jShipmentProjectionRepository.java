package com.uade.tpo.repository;

import com.uade.tpo.model.dto.EnvioAggregate;

public interface Neo4jShipmentProjectionRepository {
    void upsert(EnvioAggregate aggregate);
    void deactivate(String idEnvio);
}
