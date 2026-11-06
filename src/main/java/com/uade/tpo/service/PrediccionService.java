package com.uade.tpo.service;

import com.uade.tpo.config.Fechas;
import com.uade.tpo.model.dto.analitica.BaseHistorica;
import com.uade.tpo.model.dto.analitica.ConteoIncidentes;
import com.uade.tpo.model.dto.analitica.EnvioResumen;
import com.uade.tpo.model.dto.analitica.FiltroEnvios;
import com.uade.tpo.model.dto.analitica.HistorialAtraso;
import com.uade.tpo.model.dto.analitica.NivelRiesgo;
import com.uade.tpo.model.dto.analitica.PrediccionAtraso;
import com.uade.tpo.model.dto.analitica.ReportePrediccionFila;
import com.uade.tpo.repository.AnaliticaRepository;
import com.uade.tpo.repository.PrediccionRepository;
import com.uade.tpo.repository.TelemetriaAnaliticaRepository;
import com.uade.tpo.repository.jdbc.JdbcAnaliticaRepository;
import com.uade.tpo.repository.mongo.MongoPrediccionRepository;
import com.uade.tpo.repository.mongo.MongoTelemetriaAnaliticaRepository;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Predicción fija de atrasos (modelo FIJO-v1, ver {@link PrediccionAtraso}).
 * Cálculo: PostgreSQL (historial y envíos activos) -> MongoDB (incidentes sin
 * resolver) -> cálculo en memoria -> MongoDB (PrediccionesRiesgo).
 * Reporte: MongoDB (predicciones) -> PostgreSQL (estado actual del envío).
 */
public class PrediccionService {
    static final BigDecimal PESO_HISTORICO = new BigDecimal("0.7");
    static final BigDecimal PESO_OPERATIVO = new BigDecimal("0.3");
    static final BigDecimal RIESGO_POR_INCIDENTE = new BigDecimal("0.2");
    static final int MINIMO_CASOS_CLIENTE = 2;
    private static final Set<String> TERMINADOS = Set.of("ENTREGADO", "CANCELADO");

    private final AnaliticaRepository relacional;
    private final TelemetriaAnaliticaRepository telemetria;
    private final PrediccionRepository predicciones;
    private final Clock clock;

    public PrediccionService() {
        this(new JdbcAnaliticaRepository(), new MongoTelemetriaAnaliticaRepository(),
                new MongoPrediccionRepository(), Clock.system(Fechas.ZONA));
    }

    public PrediccionService(AnaliticaRepository relacional, TelemetriaAnaliticaRepository telemetria,
                             PrediccionRepository predicciones, Clock clock) {
        this.relacional = Objects.requireNonNull(relacional);
        this.telemetria = Objects.requireNonNull(telemetria);
        this.predicciones = Objects.requireNonNull(predicciones);
        this.clock = Objects.requireNonNull(clock);
    }

    /** Calcula y guarda la predicción de cada envío activo; devuelve de mayor a menor probabilidad. */
    public List<PrediccionAtraso> calcularYGuardar() {
        List<HistorialAtraso> historial = relacional.historialAtrasos();
        List<EnvioResumen> activos = relacional.envios(FiltroEnvios.todos()).stream()
                .filter(e -> !TERMINADOS.contains(e.estado().toUpperCase()))
                .toList();
        if (activos.isEmpty()) {
            return List.of();
        }
        Map<String, ConteoIncidentes> incidentes = telemetria.incidentesPorEnvio(AnaliticaService.ids(activos));
        LocalDateTime ahora = LocalDateTime.now(clock).withNano(0);
        List<PrediccionAtraso> resultado = activos.stream()
                .map(e -> predecir(e, historial,
                        incidentes.getOrDefault(e.idEnvio(), ConteoIncidentes.NINGUNO).sinResolver(), ahora))
                .sorted(porProbabilidad())
                .toList();
        predicciones.guardar(resultado);
        return resultado;
    }

    /**
     * Reporte de análisis predictivo: predicciones guardadas con el estado actual
     * del envío. Si soloVigentes, omite envíos ya entregados o cancelados.
     */
    public List<ReportePrediccionFila> reportePredictivo(NivelRiesgo nivelMinimo, boolean soloVigentes) {
        List<PrediccionAtraso> guardadas = predicciones.listar().stream()
                .filter(p -> nivelMinimo == null || p.nivel().compareTo(nivelMinimo) >= 0)
                .toList();
        Map<String, EnvioResumen> envios = relacional.enviosPorId(
                        guardadas.stream().map(PrediccionAtraso::idEnvio).toList()).stream()
                .collect(Collectors.toMap(EnvioResumen::idEnvio, Function.identity()));
        return guardadas.stream()
                .map(p -> new ReportePrediccionFila(p, envios.get(p.idEnvio())))
                .filter(f -> !soloVigentes || f.vigente())
                .sorted(Comparator.comparing(ReportePrediccionFila::prediccion, porProbabilidad()))
                .toList();
    }

    /**
     * Patrones de atraso cliente -> país ("cada vez que viajo a X con el cliente Y
     * hay atraso"): combinaciones con al menos minimoCasos entregas y tasa >= tasaMinima.
     */
    public List<HistorialAtraso> patronesDeAtraso(int minimoCasos, BigDecimal tasaMinima) {
        return relacional.historialAtrasos().stream()
                .filter(h -> h.entregados() >= minimoCasos && h.tasa().compareTo(tasaMinima) >= 0)
                .sorted(Comparator.comparing(HistorialAtraso::tasa).reversed()
                        .thenComparing(Comparator.comparingLong(HistorialAtraso::entregados).reversed())
                        .thenComparing(HistorialAtraso::destinoPais))
                .toList();
    }

    /** Modelo fijo FIJO-v1. Público en el paquete para probarlo sin bases de datos. */
    static PrediccionAtraso predecir(EnvioResumen envio, List<HistorialAtraso> historial,
                                     long incidentesSinResolver, LocalDateTime ahora) {
        List<HistorialAtraso> delPais = historial.stream()
                .filter(h -> h.destinoPais().equalsIgnoreCase(envio.destinoPais()))
                .toList();
        List<HistorialAtraso> delCliente = delPais.stream()
                .filter(h -> h.idCliente() == envio.idCliente())
                .toList();
        long casosCliente = delCliente.stream().mapToLong(HistorialAtraso::entregados).sum();

        BaseHistorica base;
        List<HistorialAtraso> usado;
        if (envio.demorado()) {
            base = BaseHistorica.YA_DEMORADO;
            usado = casosCliente >= MINIMO_CASOS_CLIENTE ? delCliente : delPais;
        } else if (casosCliente >= MINIMO_CASOS_CLIENTE) {
            base = BaseHistorica.CLIENTE_PAIS;
            usado = delCliente;
        } else if (!delPais.isEmpty()) {
            base = BaseHistorica.PAIS;
            usado = delPais;
        } else {
            base = BaseHistorica.SIN_HISTORIAL;
            usado = List.of();
        }
        long casos = usado.stream().mapToLong(HistorialAtraso::entregados).sum();
        long atrasos = usado.stream().mapToLong(HistorialAtraso::atrasados).sum();
        BigDecimal riesgoHistorico = casos == 0 ? escala(BigDecimal.ZERO)
                : BigDecimal.valueOf(atrasos).divide(BigDecimal.valueOf(casos), 2, RoundingMode.HALF_UP);
        BigDecimal riesgoOperativo = escala(RIESGO_POR_INCIDENTE.multiply(BigDecimal.valueOf(incidentesSinResolver))
                .min(BigDecimal.ONE));
        BigDecimal probabilidad = base == BaseHistorica.YA_DEMORADO ? escala(BigDecimal.ONE)
                : escala(PESO_HISTORICO.multiply(riesgoHistorico).add(PESO_OPERATIVO.multiply(riesgoOperativo))
                .min(BigDecimal.ONE));
        return new PrediccionAtraso(envio.idEnvio(), envio.idCliente(), envio.destinoPais(), base, casos, atrasos,
                riesgoHistorico, incidentesSinResolver, riesgoOperativo, probabilidad,
                NivelRiesgo.desde(probabilidad), ahora);
    }

    private static Comparator<PrediccionAtraso> porProbabilidad() {
        return Comparator.comparing(PrediccionAtraso::probabilidad).reversed()
                .thenComparing(PrediccionAtraso::idEnvio);
    }

    private static BigDecimal escala(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP);
    }
}
