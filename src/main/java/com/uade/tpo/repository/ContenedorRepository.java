package com.uade.tpo.repository;

import com.uade.tpo.model.dto.ContenedorAggregate;

import java.time.LocalDateTime;
import java.util.Optional;

public interface ContenedorRepository extends CrudRepository<ContenedorAggregate, String> {
    Optional<String> findEnvioId(String idContenedor, LocalDateTime fecha);
}
