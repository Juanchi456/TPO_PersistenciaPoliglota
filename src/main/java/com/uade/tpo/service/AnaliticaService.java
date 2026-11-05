package com.uade.tpo.service;

import com.uade.tpo.model.dto.analitica.AnomaliaTemperatura;
import com.uade.tpo.model.dto.analitica.ConteoIncidentes;
import com.uade.tpo.model.dto.analitica.CriterioVolumen;
import com.uade.tpo.model.dto.analitica.EnvioResumen;
import com.uade.tpo.model.dto.analitica.FiltroEnvios;
import com.uade.tpo.model.dto.analitica.LecturaAnomala;
import com.uade.tpo.model.dto.analitica.PeriodoConsulta;
import com.uade.tpo.model.dto.analitica.RankingClienteVolumen;
import com.uade.tpo.model.dto.analitica.RankingRutaIncidentes;
import com.uade.tpo.repository.AnaliticaRepository;
import com.uade.tpo.repository.TelemetriaAnaliticaRepository;
import com.uade.tpo.repository.jdbc.JdbcAnaliticaRepository;
import com.uade.tpo.repository.mongo.MongoTelemetriaAnaliticaRepository;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Análisis y predicciones. Los análisis cross-db consultan un motor después del
 * otro (PostgreSQL y MongoDB) y combinan los resultados en memoria, sin eventos.
 */
public class AnaliticaService {
    private final AnaliticaRepository repository;
    private final TelemetriaAnaliticaRepository telemetria;

    public AnaliticaService() {
        this(new JdbcAnaliticaRepository(), new MongoTelemetriaAnaliticaRepository());
    }

    /** Solo para análisis de PostgreSQL; los cross-db requieren el repositorio de telemetría. */
    public AnaliticaService(AnaliticaRepository repository) {
        this(repository, null);
    }

    public AnaliticaService(AnaliticaRepository repository, TelemetriaAnaliticaRepository telemetria) {
        this.repository = Objects.requireNonNull(repository);
        this.telemetria = telemetria;
    }

    /**
     * Ranking de clientes por volumen transportado en envíos no cancelados.
     * Ordena por el criterio elegido y desempata por los otros dos y por ID de cliente.
     */
    public List<RankingClienteVolumen> rankingClientesPorVolumen(PeriodoConsulta periodo, CriterioVolumen criterio,
                                                                 int limite) {
        if (limite <= 0) {
            throw new IllegalArgumentException("La cantidad de posiciones debe ser mayor que cero");
        }
        CriterioVolumen orden = criterio == null ? CriterioVolumen.PESO : criterio;
        List<RankingClienteVolumen> filas = new ArrayList<>(repository.volumenPorCliente(periodo));
        filas.sort(comparador(orden));
        List<RankingClienteVolumen> ranking = new ArrayList<>();
        for (int i = 0; i < filas.size() && i < limite; i++) {
            ranking.add(filas.get(i).conPosicion(i + 1));
        }
        return ranking;
    }

    /**
     * Ranking de rutas (origen -> destino) por cantidad de incidentes.
     * 1) PostgreSQL: envíos creados en el período. 2) MongoDB: incidentes de esos
     * envíos. 3) Se agrupa por ruta en memoria. Incluye rutas sin incidentes al final.
     */
    public List<RankingRutaIncidentes> rankingRutasPorIncidentes(PeriodoConsulta periodo, int limite) {
        if (limite <= 0) {
            throw new IllegalArgumentException("La cantidad de posiciones debe ser mayor que cero");
        }
        List<EnvioResumen> envios = repository.envios(
                new FiltroEnvios(periodo, null, null, null, false, false));
        Map<String, ConteoIncidentes> incidentes = telemetria().incidentesPorEnvio(ids(envios));

        Map<String, List<EnvioResumen>> porRuta = envios.stream()
                .collect(Collectors.groupingBy(EnvioResumen::ruta, LinkedHashMap::new, Collectors.toList()));
        List<RankingRutaIncidentes> filas = new ArrayList<>();
        porRuta.forEach((ruta, enviosRuta) -> {
            ConteoIncidentes total = ConteoIncidentes.NINGUNO;
            long conIncidentes = 0;
            for (EnvioResumen envio : enviosRuta) {
                ConteoIncidentes delEnvio = incidentes.getOrDefault(envio.idEnvio(), ConteoIncidentes.NINGUNO);
                total = total.sumar(delEnvio);
                if (delEnvio.total() > 0) {
                    conIncidentes++;
                }
            }
            filas.add(new RankingRutaIncidentes(0, ruta, enviosRuta.size(), conIncidentes, total,
                    promedio(total.total(), enviosRuta.size())));
        });
        filas.sort(Comparator.comparingLong((RankingRutaIncidentes r) -> r.incidentes().total()).reversed()
                .thenComparing(RankingRutaIncidentes::promedioPorEnvio, Comparator.reverseOrder())
                .thenComparing(RankingRutaIncidentes::ruta));
        List<RankingRutaIncidentes> ranking = new ArrayList<>();
        for (int i = 0; i < filas.size() && i < limite; i++) {
            RankingRutaIncidentes fila = filas.get(i);
            ranking.add(new RankingRutaIncidentes(i + 1, fila.ruta(), fila.envios(), fila.enviosConIncidentes(),
                    fila.incidentes(), fila.promedioPorEnvio()));
        }
        return ranking;
    }

    /** Incidentes que no pudieron asociarse a un envío (no entran en ningún ranking por ruta). */
    public ConteoIncidentes incidentesSinEnvio() {
        return telemetria().incidentesSinEnvio();
    }

    /**
     * Detección de anomalías de temperatura por puntaje z respecto de cada sensor.
     * 1) MongoDB: lecturas anómalas. 2) PostgreSQL: envío y tipo de contenedor.
     * 3) MongoDB: si la lectura ya fue alertada por una regla de umbral fijo.
     * Ordena de mayor a menor |z|.
     */
    public List<AnomaliaTemperatura> anomaliasTemperatura(PeriodoConsulta periodo, double umbralZ, int minimoLecturas) {
        if (umbralZ <= 0) {
            throw new IllegalArgumentException("El umbral de puntaje z debe ser mayor que cero");
        }
        if (minimoLecturas < 2) {
            throw new IllegalArgumentException("Se necesitan al menos 2 lecturas por sensor para calcular el desvío");
        }
        List<LecturaAnomala> lecturas = telemetria().anomaliasTemperatura(periodo, umbralZ, minimoLecturas);
        if (lecturas.isEmpty()) {
            return List.of();
        }
        Set<String> idsEnvio = lecturas.stream().map(LecturaAnomala::idEnvio).filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Set<String> idsContenedor = lecturas.stream().map(LecturaAnomala::idContenedor).filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<String, EnvioResumen> envios = repository.enviosPorId(idsEnvio).stream()
                .collect(Collectors.toMap(EnvioResumen::idEnvio, Function.identity()));
        Map<String, String> tipos = repository.tiposDeContenedor(idsContenedor);
        Set<String> alertadas = telemetria().lecturasConAlerta(
                lecturas.stream().map(LecturaAnomala::idLectura).toList());

        return lecturas.stream()
                .map(l -> new AnomaliaTemperatura(l, tipos.get(l.idContenedor()),
                        l.idEnvio() == null ? null : envios.get(l.idEnvio()), alertadas.contains(l.idLectura())))
                .sorted(Comparator.comparingDouble((AnomaliaTemperatura a) -> Math.abs(a.lectura().puntajeZ()))
                        .reversed()
                        .thenComparing(a -> a.lectura().idLectura()))
                .toList();
    }

    static BigDecimal promedio(long cantidad, long envios) {
        if (envios == 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return BigDecimal.valueOf(cantidad).divide(BigDecimal.valueOf(envios), 2, RoundingMode.HALF_UP);
    }

    static List<String> ids(List<EnvioResumen> envios) {
        return envios.stream().map(EnvioResumen::idEnvio).toList();
    }

    private TelemetriaAnaliticaRepository telemetria() {
        if (telemetria == null) {
            throw new IllegalStateException("Este análisis requiere MongoDB y no hay repositorio de telemetría configurado");
        }
        return telemetria;
    }

    private static Comparator<RankingClienteVolumen> comparador(CriterioVolumen criterio) {
        Comparator<RankingClienteVolumen> peso = Comparator.comparing(r -> valor(r.pesoTotal()));
        Comparator<RankingClienteVolumen> volumen = Comparator.comparing(r -> valor(r.volumenTotal()));
        Comparator<RankingClienteVolumen> envios = Comparator.comparingLong(RankingClienteVolumen::envios);
        Comparator<RankingClienteVolumen> principal = switch (criterio) {
            case PESO -> peso.thenComparing(volumen).thenComparing(envios);
            case VOLUMEN -> volumen.thenComparing(peso).thenComparing(envios);
            case ENVIOS -> envios.thenComparing(peso).thenComparing(volumen);
        };
        return principal.reversed().thenComparingInt(RankingClienteVolumen::idCliente);
    }

    private static BigDecimal valor(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }
}
