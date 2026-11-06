package com.uade.tpo.service;

import com.uade.tpo.model.dto.analitica.EnvioResumen;
import com.uade.tpo.model.dto.analitica.IncidenteFechado;
import com.uade.tpo.model.dto.analitica.SeguimientoEnvio;
import com.uade.tpo.model.dto.analitica.SeguimientoTramo;
import com.uade.tpo.model.dto.analitica.SituacionTramo;
import com.uade.tpo.model.dto.analitica.TramoEnvio;
import com.uade.tpo.model.dto.analitica.UbicacionGps;
import com.uade.tpo.repository.AnaliticaRepository;
import com.uade.tpo.repository.TelemetriaAnaliticaRepository;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class SeguimientoServiceTest {
    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 11, 6, 12, 0);

    private final TramoEnvio completado = tramo("T1", 1, "Camion", "2026-11-01T08:00", "2026-11-01T08:00",
            "2026-11-02T08:00", "2026-11-03T08:00", "ENTREGADO");
    private final TramoEnvio enCurso = tramo("T2", 2, "Barco", "2026-11-03T12:00", "2026-11-03T12:00",
            "2026-11-04T12:00", null, "EN_TRANSITO");
    private final TramoEnvio pendiente = tramo("T3", 3, "Tren", null, null, null, null, "PENDIENTE");

    @Test
    void calculaSituacionDemoraIncidentesYTramoDeLaUltimaPosicion() {
        AnaliticaRepository relacional = fake(AnaliticaRepository.class, Map.of(
                "enviosPorId", List.of(envio("E1")),
                "tramosDeEnvio", List.of(completado, enCurso, pendiente)));
        TelemetriaAnaliticaRepository telemetria = fake(TelemetriaAnaliticaRepository.class, Map.of(
                "incidentesConFecha", List.of(
                        new IncidenteFechado("I1", "E1", LocalDateTime.of(2026, 11, 1, 10, 0), "ALTA"),
                        new IncidenteFechado("I2", "E1", LocalDateTime.of(2026, 10, 31, 9, 0), "BAJA"),
                        new IncidenteFechado("I3", "E1", LocalDateTime.of(2026, 11, 5, 9, 0), "MEDIA")),
                "ultimaUbicacion", Optional.of(new UbicacionGps(LocalDateTime.of(2026, 11, 5, 9, 0),
                        -58.4, -34.6, "C1", "S1"))));

        SeguimientoEnvio seguido = new SeguimientoService(relacional, telemetria).seguir("E1", AHORA);

        List<SeguimientoTramo> tramos = seguido.tramos();
        assertEquals(List.of(SituacionTramo.COMPLETADO, SituacionTramo.EN_CURSO, SituacionTramo.PENDIENTE),
                tramos.stream().map(SeguimientoTramo::situacion).toList());
        assertEquals(new BigDecimal("1.00"), tramos.get(0).demora(), "llegada real vs estimada");
        assertEquals(new BigDecimal("2.00"), tramos.get(1).demora(), "en curso: referencia vs estimada");
        assertNull(tramos.get(2).demora(), "pendiente sin demora");
        assertEquals(1, tramos.get(0).incidentes());
        assertEquals(1, tramos.get(1).incidentes());
        assertEquals(0, tramos.get(2).incidentes());
        assertEquals(1, seguido.incidentesSinTramo(), "el incidente previo a la primera salida no tiene tramo");
        assertEquals("T2", seguido.idTramoUbicacion());
    }

    @Test
    void demoraNuncaEsNegativaYLlegadaTempranaDaCero() {
        TramoEnvio llegoAntes = tramo("T9", 1, "Camion", "2026-11-01T08:00", "2026-11-01T08:00",
                "2026-11-05T08:00", "2026-11-04T08:00", "ENTREGADO");

        assertEquals(new BigDecimal("0.00"), SeguimientoService.demora(llegoAntes, AHORA));
    }

    @Test
    void envioSinGpsNiTramosNoFalla() {
        AnaliticaRepository relacional = fake(AnaliticaRepository.class, Map.of(
                "enviosPorId", List.of(envio("E2")),
                "tramosDeEnvio", List.of()));
        TelemetriaAnaliticaRepository telemetria = fake(TelemetriaAnaliticaRepository.class, Map.of(
                "incidentesConFecha", List.of(),
                "ultimaUbicacion", Optional.empty()));

        SeguimientoEnvio seguido = new SeguimientoService(relacional, telemetria).seguir("E2", AHORA);

        assertTrue(seguido.tramos().isEmpty());
        assertNull(seguido.ultimaUbicacion());
        assertNull(seguido.idTramoUbicacion());
        assertEquals(0, seguido.incidentesSinTramo());
    }

    @Test
    void listaLosEnviosDePostgresParaElegir() {
        AnaliticaRepository relacional = fake(AnaliticaRepository.class, Map.of(
                "envios", List.of(envio("E1"), envio("E2"))));
        TelemetriaAnaliticaRepository telemetria = fake(TelemetriaAnaliticaRepository.class, Map.of());

        assertEquals(List.of("E1", "E2"), new SeguimientoService(relacional, telemetria).listarEnvios().stream()
                .map(EnvioResumen::idEnvio).toList());
    }

    @Test
    void conservaOrigenYDestinoDeCadaTramo() {
        AnaliticaRepository relacional = fake(AnaliticaRepository.class, Map.of(
                "enviosPorId", List.of(envio("E1")),
                "tramosDeEnvio", List.of(completado, enCurso)));
        TelemetriaAnaliticaRepository telemetria = fake(TelemetriaAnaliticaRepository.class, Map.of(
                "incidentesConFecha", List.of(), "ultimaUbicacion", Optional.empty()));

        List<SeguimientoTramo> tramos = new SeguimientoService(relacional, telemetria).seguir("E1", AHORA).tramos();

        assertEquals(List.of("Origen 1", "Origen 2"), tramos.stream().map(t -> t.tramo().origen()).toList());
        assertEquals(List.of("Destino 1", "Destino 2"), tramos.stream().map(t -> t.tramo().destino()).toList());
    }

    @Test
    void envioInexistenteLanzaError() {
        AnaliticaRepository relacional = fake(AnaliticaRepository.class, Map.of("enviosPorId", List.of()));
        TelemetriaAnaliticaRepository telemetria = fake(TelemetriaAnaliticaRepository.class, Map.of());

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> new SeguimientoService(relacional, telemetria).seguir("NO-EXISTE", AHORA));
        assertTrue(error.getMessage().contains("NO-EXISTE"));
    }

    /** Objeto que devuelve, para cada método, el valor configurado por nombre; los demás fallan. */
    @SuppressWarnings("unchecked")
    private static <T> T fake(Class<T> tipo, Map<String, Object> respuestas) {
        return (T) Proxy.newProxyInstance(tipo.getClassLoader(), new Class<?>[]{tipo}, (proxy, method, args) -> {
            if (!respuestas.containsKey(method.getName())) {
                throw new UnsupportedOperationException(method.getName() + " no configurado en el fake");
            }
            return respuestas.get(method.getName());
        });
    }

    private static EnvioResumen envio(String id) {
        return new EnvioResumen(id, 1, "Cliente SA", "Rosario", "Argentina", "Valencia", "España",
                "EN_TRANSITO", "NORMAL", LocalDate.of(2026, 10, 30), null, null, null);
    }

    private static TramoEnvio tramo(String id, int orden, String medio, String salidaPlan, String salidaReal,
                                    String llegadaEst, String llegadaReal, String estado) {
        return new TramoEnvio(id, orden, medio, "Origen " + orden, "Destino " + orden, null, null, null, null, estado,
                fecha(salidaPlan), fecha(salidaReal), fecha(llegadaEst), fecha(llegadaReal), BigDecimal.TEN);
    }

    private static LocalDateTime fecha(String valor) {
        return valor == null ? null : LocalDateTime.parse(valor.length() == 10 ? valor + "T00:00" : valor);
    }
}
