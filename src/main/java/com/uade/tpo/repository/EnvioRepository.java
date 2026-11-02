package com.uade.tpo.repository;

import com.uade.tpo.model.dto.EnvioAggregate;

import java.util.List;
import java.util.Optional;

public interface EnvioRepository {
    EnvioAggregate create(EnvioAggregate aggregate);
    Optional<EnvioAggregate> findById(String idEnvio);
    List<EnvioAggregate> findAll();
    EnvioAggregate update(EnvioAggregate aggregate);
    void delete(String idEnvio);
}
