package com.uade.tpo.service;

import com.uade.tpo.model.dto.analitica.EnvioResumen;
import com.uade.tpo.model.dto.analitica.FiltroEnvios;
import com.uade.tpo.model.dto.analitica.IncidenteFechado;
import com.uade.tpo.model.dto.analitica.SeguimientoEnvio;
import com.uade.tpo.model.dto.analitica.SeguimientoTramo;
import com.uade.tpo.model.dto.analitica.SituacionTramo;
import com.uade.tpo.model.dto.analitica.TramoEnvio;
import com.uade.tpo.model.dto.analitica.UbicacionGps;
import com.uade.tpo.repository.AnaliticaRepository;
import com.uade.tpo.repository.TelemetriaAnaliticaRepository;
import com.uade.tpo.repository.jdbc.JdbcAnaliticaRepository;
import com.uade.tpo.repository.mongo.MongoTelemetriaAnaliticaRepository;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Seguimiento de los tramos de un envío. 1) PostgreSQL: envío, tramos y nombres de
 * operador/proveedor. 2) MongoDB: incidentes y última posición GPS del envío.
 * 3) En memoria: situación de cada tramo según sus fechas reales, incidentes
 * atribuidos a la ventana [salida real, llegada real] (o abierta si sigue en curso)
 * y el tramo en el que estaba el envío según la última posición GPS.
 * Consulta un motor después del otro, sin eventos.
 */
public class SeguimientoService {
    private static final BigDecimal SEGUNDOS_POR_DIA = BigDecimal.valueOf(86_400);

    private final AnaliticaRepository relacional;
    private final TelemetriaAnaliticaRepository telemetria;

    public SeguimientoService() {
        this(new JdbcAnaliticaRepository(), new MongoTelemetriaAnaliticaRepository());
    }

    public SeguimientoService(AnaliticaRepository relacional, TelemetriaAnaliticaRepository telemetria) {
        this.relacional = Objects.requireNonNull(relacional);
        this.telemetria = Objects.requireNonNull(telemetria);
    }

    /** Envíos disponibles para elegir, ordenados por fecha de creación (PostgreSQL). */
    public List<EnvioResumen> listarEnvios() {
        return relacional.envios(FiltroEnvios.todos());
    }

    /**
     * Seguimiento por tramos del envío indicado.
     *
     * @param ahora momento de referencia para la demora de los tramos en curso
     * @throws IllegalArgumentException si el envío no existe
     */
    public SeguimientoEnvio seguir(String idEnvio, LocalDateTime ahora) {
        if (idEnvio == null || idEnvio.isBlank()) {
            throw new IllegalArgumentException("Debe indicar el ID del envío");
        }
        EnvioResumen envio = relacional.enviosPorId(List.of(idEnvio.trim())).stream().findFirst()
                .orElseThrow(() -> new IllegalArgumentException("No existe el envío " + idEnvio));
        List<TramoEnvio> tramos = relacional.tramosDeEnvio(envio.idEnvio());
        List<IncidenteFechado> incidentes = telemetria.incidentesConFecha(List.of(envio.idEnvio()));
        Optional<UbicacionGps> ubicacion = telemetria.ultimaUbicacion(envio.idEnvio());

        Map<String, Long> incidentesPorTramo = new HashMap<>();
        long sinTramo = 0;
        for (IncidenteFechado incidente : incidentes) {
            TramoEnvio tramo = tramoEn(tramos, incidente.fechaInicio());
            if (tramo == null) {
                sinTramo++;
            } else {
                incidentesPorTramo.merge(tramo.idTramo(), 1L, Long::sum);
            }
        }

        List<SeguimientoTramo> filas = new ArrayList<>();
        for (TramoEnvio tramo : tramos) {
            filas.add(new SeguimientoTramo(tramo, situacion(tramo), demora(tramo, ahora),
                    incidentesPorTramo.getOrDefault(tramo.idTramo(), 0L)));
        }

        UbicacionGps gps = ubicacion.orElse(null);
        TramoEnvio tramoUbicacion = gps == null ? null : tramoEn(tramos, gps.fecha());
        return new SeguimientoEnvio(envio, filas, gps,
                tramoUbicacion == null ? null : tramoUbicacion.idTramo(), sinTramo);
    }

    /** PENDIENTE sin salida real; COMPLETADO con llegada real; EN_CURSO en otro caso. */
    static SituacionTramo situacion(TramoEnvio tramo) {
        if (tramo.llegadaReal() != null) {
            return SituacionTramo.COMPLETADO;
        }
        return tramo.salidaReal() == null ? SituacionTramo.PENDIENTE : SituacionTramo.EN_CURSO;
    }

    /**
     * Días de demora frente a la llegada estimada, nunca negativos. Para un tramo
     * completado usa la llegada real; para uno en curso, el momento de referencia.
     * Nula si no hay llegada estimada o el tramo no salió.
     */
    static BigDecimal demora(TramoEnvio tramo, LocalDateTime ahora) {
        if (tramo.llegadaEstimada() == null) {
            return null;
        }
        LocalDateTime fin = tramo.llegadaReal() != null ? tramo.llegadaReal()
                : tramo.salidaReal() != null ? ahora : null;
        if (fin == null) {
            return null;
        }
        long segundos = Math.max(0, Duration.between(tramo.llegadaEstimada(), fin).getSeconds());
        return BigDecimal.valueOf(segundos).divide(SEGUNDOS_POR_DIA, 2, RoundingMode.HALF_UP);
    }

    /**
     * Tramo cuya ventana contiene el momento: salida real <= momento y, si ya llegó,
     * momento <= llegada real. Si hay varios, el de salida más temprana.
     */
    static TramoEnvio tramoEn(List<TramoEnvio> tramos, LocalDateTime momento) {
        if (momento == null) {
            return null;
        }
        return tramos.stream()
                .filter(t -> t.salidaReal() != null && !momento.isBefore(t.salidaReal()))
                .filter(t -> t.llegadaReal() == null || !momento.isAfter(t.llegadaReal()))
                .min((a, b) -> a.salidaReal().compareTo(b.salidaReal()))
                .orElse(null);
    }
}
