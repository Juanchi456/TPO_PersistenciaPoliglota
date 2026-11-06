package com.uade.tpo.service;

import com.uade.tpo.model.dto.analitica.AnomaliaTemperatura;
import com.uade.tpo.model.dto.analitica.ConteoIncidentes;
import com.uade.tpo.model.dto.analitica.CriterioVolumen;
import com.uade.tpo.model.dto.analitica.DesempenoTercero;
import com.uade.tpo.model.dto.analitica.EnvioResumen;
import com.uade.tpo.model.dto.analitica.FiltroEnvios;
import com.uade.tpo.model.dto.analitica.IncidenteFechado;
import com.uade.tpo.model.dto.analitica.LecturaAnomala;
import com.uade.tpo.model.dto.analitica.PeriodoConsulta;
import com.uade.tpo.model.dto.analitica.RankingClienteVolumen;
import com.uade.tpo.model.dto.analitica.RankingRutaIncidentes;
import com.uade.tpo.model.dto.analitica.ResultadoDesempeno;
import com.uade.tpo.model.dto.analitica.RolTercero;
import com.uade.tpo.model.dto.analitica.TramoCompletado;
import com.uade.tpo.model.dto.analitica.EventoMonitoreo;
import com.uade.tpo.model.dto.analitica.EventoTramo;
import com.uade.tpo.model.dto.analitica.NivelRiesgo;
import com.uade.tpo.model.dto.analitica.ResultadoRiesgoTramos;
import com.uade.tpo.model.dto.analitica.RiesgoTramo;
import com.uade.tpo.model.dto.analitica.TramoRuta;
import com.uade.tpo.repository.AnaliticaRepository;
import com.uade.tpo.repository.TelemetriaAnaliticaRepository;
import com.uade.tpo.repository.jdbc.JdbcAnaliticaRepository;
import com.uade.tpo.repository.mongo.MongoTelemetriaAnaliticaRepository;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.YearMonth;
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

    /**
     * Riesgos por tramo: para cada ruta de tramos (país de origen -> país de destino
     * del tramo, por ejemplo Argentina -> Brasil), cuántos tramos se atrasaron y qué
     * alertas e incidentes ocurrieron mientras un envío la recorría.
     * 1) PostgreSQL: tramos de los envíos no cancelados creados en el período.
     * 2) MongoDB: alertas e incidentes de esos envíos.
     * 3) En memoria: cada evento se atribuye al tramo de su envío cuya ventana
     *    [salida real, llegada real] (abierta si sigue en viaje) contiene su fecha.
     * puntaje = 0,6 x tasa de atraso + 0,4 x min(1, eventos graves por tramo);
     * nivel con los mismos cortes que la predicción (0,30 y 0,60).
     */
    public ResultadoRiesgoTramos riesgoPorTramo(PeriodoConsulta periodo) {
        return riesgoPorTramo(periodo, LocalDateTime.now());
    }

    ResultadoRiesgoTramos riesgoPorTramo(PeriodoConsulta periodo, LocalDateTime ahora) {
        List<TramoRuta> tramos = repository.tramosConRuta(periodo);
        if (tramos.isEmpty()) {
            return new ResultadoRiesgoTramos(List.of(), List.of(), 0);
        }
        Map<String, List<TramoRuta>> tramosPorEnvio = tramos.stream()
                .collect(Collectors.groupingBy(TramoRuta::idEnvio));
        List<EventoMonitoreo> eventos = telemetria().eventosDeEnvios(tramosPorEnvio.keySet());

        List<EventoTramo> atribuidos = new ArrayList<>();
        long sinTramo = 0;
        for (EventoMonitoreo evento : eventos) {
            TramoRuta tramo = tramosPorEnvio.getOrDefault(evento.idEnvio(), List.of()).stream()
                    .filter(t -> t.contiene(evento.fecha(), ahora))
                    .min(Comparator.comparingInt(TramoRuta::orden))
                    .orElse(null);
            if (tramo == null) {
                sinTramo++;
            } else {
                atribuidos.add(new EventoTramo(tramo.ruta(), tramo.idTramo(), evento));
            }
        }

        Map<String, List<TramoRuta>> porRuta = tramos.stream()
                .collect(Collectors.groupingBy(TramoRuta::ruta, LinkedHashMap::new, Collectors.toList()));
        Map<String, List<EventoMonitoreo>> eventosPorRuta = atribuidos.stream()
                .collect(Collectors.groupingBy(EventoTramo::ruta,
                        Collectors.mapping(EventoTramo::evento, Collectors.toList())));
        List<RiesgoTramo> filas = new ArrayList<>();
        porRuta.forEach((ruta, tramosRuta) -> {
            List<EventoMonitoreo> deRuta = eventosPorRuta.getOrDefault(ruta, List.of());
            long iniciados = tramosRuta.stream().filter(TramoRuta::iniciado).count();
            long atrasados = tramosRuta.stream().filter(t -> t.atrasado(ahora)).count();
            BigDecimal tasa = iniciados == 0 ? BigDecimal.ZERO.setScale(2)
                    : BigDecimal.valueOf(atrasados).divide(BigDecimal.valueOf(iniciados), 2, RoundingMode.HALF_UP);
            long alertas = deRuta.stream().filter(e -> e.clase() == EventoMonitoreo.Clase.ALERTA).count();
            long alertasActivas = deRuta.stream()
                    .filter(e -> e.clase() == EventoMonitoreo.Clase.ALERTA && e.sinResolver()).count();
            long incidentes = deRuta.size() - alertas;
            long incidentesSinResolver = deRuta.stream()
                    .filter(e -> e.clase() == EventoMonitoreo.Clase.INCIDENTE && e.sinResolver()).count();
            long graves = deRuta.stream().filter(EventoMonitoreo::grave).count();
            BigDecimal gravesPorTramo = iniciados == 0 ? BigDecimal.ZERO
                    : BigDecimal.valueOf(graves).divide(BigDecimal.valueOf(iniciados), 4, RoundingMode.HALF_UP)
                    .min(BigDecimal.ONE);
            BigDecimal puntaje = PESO_ATRASO_TRAMO.multiply(tasa).add(PESO_EVENTOS_TRAMO.multiply(gravesPorTramo))
                    .setScale(2, RoundingMode.HALF_UP);
            filas.add(new RiesgoTramo(ruta, tramosRuta.size(), iniciados, atrasados, tasa, alertas, alertasActivas,
                    incidentes, incidentesSinResolver, graves, puntaje, NivelRiesgo.desde(puntaje)));
        });
        filas.sort(Comparator.comparing(RiesgoTramo::puntaje).reversed()
                .thenComparing(Comparator.comparingLong(RiesgoTramo::incidentes).reversed())
                .thenComparing(RiesgoTramo::ruta));
        atribuidos.sort(Comparator.comparing((EventoTramo e) -> e.evento().fecha(),
                Comparator.nullsLast(Comparator.naturalOrder())));
        return new ResultadoRiesgoTramos(filas, atribuidos, sinTramo);
    }

    static final BigDecimal PESO_ATRASO_TRAMO = new BigDecimal("0.6");
    static final BigDecimal PESO_EVENTOS_TRAMO = new BigDecimal("0.4");

    /**
     * Análisis histórico de desempeño de operadores logísticos y proveedores.
     * 1) PostgreSQL: tramos con salida y llegada reales en el período (por llegada real).
     * 2) MongoDB: incidentes de los envíos de esos tramos, con su fecha de inicio.
     * 3) En memoria: cada incidente se atribuye al tramo de su envío cuya ventana
     *    [salida real, llegada real] contiene la fecha de inicio, y cuenta para el
     *    operador y el proveedor de ese tramo.
     *
     * @param rol    rol a analizar; nulo = ambos
     * @param porMes true = una fila por tercero y mes de llegada; false = total del período
     */
    public ResultadoDesempeno desempenoHistorico(PeriodoConsulta periodo, RolTercero rol, boolean porMes) {
        List<TramoCompletado> tramos = repository.tramosCompletados(periodo);
        if (tramos.isEmpty()) {
            return new ResultadoDesempeno(List.of(), 0);
        }
        Set<String> idsEnvio = tramos.stream().map(TramoCompletado::idEnvio).collect(Collectors.toSet());
        List<IncidenteFechado> incidentes = telemetria().incidentesConFecha(idsEnvio);

        Map<String, List<TramoCompletado>> tramosPorEnvio = tramos.stream()
                .collect(Collectors.groupingBy(TramoCompletado::idEnvio));
        Map<String, Long> incidentesPorTramo = new java.util.HashMap<>();
        long sinTramo = 0;
        for (IncidenteFechado incidente : incidentes) {
            TramoCompletado tramo = tramosPorEnvio.getOrDefault(incidente.idEnvio(), List.of()).stream()
                    .filter(t -> t.contiene(incidente.fechaInicio()))
                    .min(Comparator.comparing(TramoCompletado::salidaReal))
                    .orElse(null);
            if (tramo == null) {
                sinTramo++;
            } else {
                incidentesPorTramo.merge(tramo.idTramo(), 1L, Long::sum);
            }
        }

        Map<String, Acumulado> acumulados = new LinkedHashMap<>();
        for (TramoCompletado tramo : tramos) {
            String periodoFila = porMes ? YearMonth.from(tramo.llegadaReal()).toString() : "TOTAL";
            long incidentesTramo = incidentesPorTramo.getOrDefault(tramo.idTramo(), 0L);
            if ((rol == null || rol == RolTercero.OPERADOR_LOGISTICO) && tramo.idOperador() != null) {
                acumulados.computeIfAbsent(RolTercero.OPERADOR_LOGISTICO + "|" + tramo.idOperador() + "|" + periodoFila,
                        k -> new Acumulado(tramo.idOperador(), tramo.operador(), RolTercero.OPERADOR_LOGISTICO, periodoFila))
                        .sumar(tramo, incidentesTramo);
            }
            if ((rol == null || rol == RolTercero.PROVEEDOR) && tramo.idProveedor() != null) {
                acumulados.computeIfAbsent(RolTercero.PROVEEDOR + "|" + tramo.idProveedor() + "|" + periodoFila,
                        k -> new Acumulado(tramo.idProveedor(), tramo.proveedor(), RolTercero.PROVEEDOR, periodoFila))
                        .sumar(tramo, incidentesTramo);
            }
        }
        Comparator<DesempenoTercero> orden = porMes
                ? Comparator.comparing(DesempenoTercero::rol).thenComparingInt(DesempenoTercero::idTercero)
                        .thenComparing(DesempenoTercero::periodo)
                : Comparator.comparing(DesempenoTercero::rol)
                        .thenComparing(DesempenoTercero::porcentajeATiempo, Comparator.reverseOrder())
                        .thenComparing(DesempenoTercero::demoraPromedioDias)
                        .thenComparing(DesempenoTercero::incidentesPorTramo)
                        .thenComparingInt(DesempenoTercero::idTercero);
        List<DesempenoTercero> filas = acumulados.values().stream().map(Acumulado::fila).sorted(orden).toList();
        return new ResultadoDesempeno(filas, sinTramo);
    }

    /** Totales parciales de un tercero en un período durante la agregación. */
    private static final class Acumulado {
        private final int idTercero;
        private final String nombre;
        private final RolTercero rol;
        private final String periodo;
        private long tramos;
        private long aTiempo;
        private BigDecimal demora = BigDecimal.ZERO;
        private BigDecimal costo = BigDecimal.ZERO;
        private long incidentes;

        private Acumulado(int idTercero, String nombre, RolTercero rol, String periodo) {
            this.idTercero = idTercero;
            this.nombre = nombre == null ? "Tercero " + idTercero : nombre;
            this.rol = rol;
            this.periodo = periodo;
        }

        private void sumar(TramoCompletado tramo, long incidentesTramo) {
            tramos++;
            if (tramo.aTiempo()) {
                aTiempo++;
            }
            demora = demora.add(tramo.diasDemora() == null ? BigDecimal.ZERO : tramo.diasDemora());
            // Cada tercero acumula solo su parte del costo del tramo.
            BigDecimal parte = rol == RolTercero.OPERADOR_LOGISTICO ? tramo.costoOperador() : tramo.costoProveedor();
            costo = costo.add(parte == null ? BigDecimal.ZERO : parte);
            incidentes += incidentesTramo;
        }

        private DesempenoTercero fila() {
            BigDecimal porcentaje = BigDecimal.valueOf(aTiempo * 100L)
                    .divide(BigDecimal.valueOf(tramos), 1, RoundingMode.HALF_UP);
            BigDecimal demoraPromedio = demora.divide(BigDecimal.valueOf(tramos), 2, RoundingMode.HALF_UP);
            return new DesempenoTercero(idTercero, nombre, rol, periodo, tramos, aTiempo, porcentaje,
                    demoraPromedio, costo, incidentes, promedio(incidentes, tramos));
        }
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
