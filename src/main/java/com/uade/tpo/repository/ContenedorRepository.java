package com.uade.tpo.repository;

import com.uade.tpo.model.dto.ContenedorAggregate;

import java.time.LocalDateTime;
import java.util.Optional;

public interface ContenedorRepository extends CrudRepository<ContenedorAggregate, String> {
    Optional<String> findEnvioId(String idContenedor, LocalDateTime fecha);

    /**
     * Retira un sensor del contenedor: cierra su vínculo vigente (fecha_hasta y motivo)
     * y lo deja INACTIVO. Sin vínculo vigente, falla.
     */
    void retirarSensor(String idContenedor, String idSensor, String motivo, LocalDateTime fecha);
}
