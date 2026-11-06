package com.uade.tpo.model.dto.analitica;

import java.time.LocalDateTime;

/** Incidente de MongoDB con su envío y fecha de inicio (hora local), para atribuirlo a un tramo. */
public record IncidenteFechado(String idIncidente, String idEnvio, LocalDateTime fechaInicio, String severidad) {
}
