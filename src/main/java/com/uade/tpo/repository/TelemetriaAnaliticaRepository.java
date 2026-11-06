package com.uade.tpo.repository;

import com.uade.tpo.model.dto.analitica.ConteoIncidentes;
import com.uade.tpo.model.dto.analitica.IncidenteFechado;
import com.uade.tpo.model.dto.analitica.LecturaAnomala;
import com.uade.tpo.model.dto.analitica.PeriodoConsulta;
import com.uade.tpo.model.dto.analitica.UbicacionGps;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Consultas agregadas sobre MongoDB (incidentes, lecturas y alertas) para
 * combinarlas con los datos relacionales de PostgreSQL.
 */
public interface TelemetriaAnaliticaRepository {
    /** Incidentes agrupados por envío, solo para los envíos indicados. Los envíos sin incidentes no aparecen. */
    Map<String, ConteoIncidentes> incidentesPorEnvio(Collection<String> idsEnvio);

    /** Incidentes cuya lectura no pudo asociarse a un envío (contenedor sin asignar). */
    ConteoIncidentes incidentesSinEnvio();

    /**
     * Lecturas de sensores de temperatura con |z| >= umbralZ respecto de su sensor,
     * en el período por fecha de lectura. Se ignoran sensores con menos de minimoLecturas.
     */
    java.util.List<LecturaAnomala> anomaliasTemperatura(PeriodoConsulta periodo, double umbralZ, int minimoLecturas);

    /** Subconjunto de lecturas que ya generaron una alerta por regla. */
    Set<String> lecturasConAlerta(Collection<String> idsLectura);

    /** Incidentes de los envíos indicados con su fecha de inicio, para atribuirlos a tramos. */
    java.util.List<IncidenteFechado> incidentesConFecha(Collection<String> idsEnvio);

    /** Lectura GPS más reciente (con fecha y coordenadas) de un envío, si existe. */
    Optional<UbicacionGps> ultimaUbicacion(String idEnvio);

    /** Alertas e incidentes de los envíos indicados, con su fecha, para atribuirlos a tramos. */
    default java.util.List<com.uade.tpo.model.dto.analitica.EventoMonitoreo> eventosDeEnvios(
            Collection<String> idsEnvio) {
        throw new UnsupportedOperationException("eventosDeEnvios");
    }
}
