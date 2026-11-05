package com.uade.tpo.service;

import com.uade.tpo.model.dto.analitica.ContenidoReporte;
import com.uade.tpo.model.dto.analitica.FacturaEmitida;
import com.uade.tpo.model.dto.analitica.ParametrosReporte;
import com.uade.tpo.model.dto.analitica.PeriodoConsulta;
import com.uade.tpo.model.dto.analitica.ReporteGenerado;
import com.uade.tpo.model.dto.analitica.SolicitudReporteResumen;
import com.uade.tpo.model.dto.analitica.TipoReporteFacturable;
import com.uade.tpo.model.relacional.Cliente;
import com.uade.tpo.model.relacional.SolicitudReporte;
import com.uade.tpo.repository.ClienteRepository;
import com.uade.tpo.repository.ReporteDocumentalRepository;
import com.uade.tpo.repository.SolicitudReporteRepository;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class SolicitudReporteServiceTest {
    private static final ContenidoReporte CON_DATOS = new ContenidoReporte("Reporte", List.of("País", "Envíos"),
            List.of(List.of("Portugal", "3")), Map.of("Envíos", "3"));
    private static final ContenidoReporte VACIO = new ContenidoReporte("Reporte", List.of("País"), List.of(), Map.of());

    private final List<String> pasos = new ArrayList<>();
    private final FakeSolicitudes solicitudes = new FakeSolicitudes();
    private final FakeDocumentos documentos = new FakeDocumentos();
    private final FakeClientes clientes = new FakeClientes();
    private ContenidoReporte contenido = CON_DATOS;

    private SolicitudReporteService servicio() {
        return new SolicitudReporteService((tipo, p) -> {
            pasos.add("generar");
            return contenido;
        }, clientes, solicitudes, documentos, Clock.fixed(Instant.parse("2026-11-05T15:00:00Z"), ZoneOffset.UTC));
    }

    @Test
    void solicitudGeneraGuardaEnMongoYFacturaEnEseOrden() {
        clientes.agregar(9002, "ACTIVO");
        ParametrosReporte parametros = new ParametrosReporte(9002,
                new PeriodoConsulta(LocalDate.of(2026, 1, 1), null), "Portugal");

        SolicitudReporteService.Resultado r = servicio().solicitar(7, TipoReporteFacturable.OPERATIVO_ENVIOS, parametros);

        assertEquals(List.of("generar", "crear", "guardar", "facturar"), pasos);
        SolicitudReporte creada = solicitudes.creadas.get(0);
        assertEquals("PENDIENTE", creada.estado());
        assertEquals(7, creada.idUsuario());
        assertEquals(new BigDecimal("150.00"), creada.costo());
        assertTrue(creada.parametros().contains("\"pais_destino\": \"Portugal\""), creada.parametros());
        assertEquals(r.idSolicitud(), creada.idSolicitud());
        assertEquals(r.reporte().idReporte(), solicitudes.reporteFacturado);
        assertEquals(r.idSolicitud(), r.reporte().idSolicitud());
        assertEquals(9002, solicitudes.clienteFacturado);
        assertEquals(new BigDecimal("150.00"), r.factura().importe());
        assertEquals(LocalDate.of(2026, 11, 5), r.factura().fechaEmision());
        assertTrue(solicitudes.errores.isEmpty());
    }

    @Test
    void clienteInexistenteOInactivoNoRegistraNada() {
        clientes.agregar(5, "INACTIVO");
        SolicitudReporteService servicio = servicio();
        ParametrosReporte inexistente = new ParametrosReporte(99, null, null);
        ParametrosReporte inactivo = new ParametrosReporte(5, null, null);

        assertThrows(IllegalArgumentException.class,
                () -> servicio.solicitar(null, TipoReporteFacturable.GASTO_MENSUAL, inexistente));
        assertThrows(IllegalArgumentException.class,
                () -> servicio.solicitar(null, TipoReporteFacturable.GASTO_MENSUAL, inactivo));
        assertTrue(pasos.isEmpty());
    }

    @Test
    void reporteSinDatosNoSeRegistraNiSeFactura() {
        clientes.agregar(1, "ACTIVO");
        contenido = VACIO;
        assertThrows(IllegalArgumentException.class,
                () -> servicio().solicitar(null, TipoReporteFacturable.GASTO_MENSUAL, new ParametrosReporte(1, null, null)));
        assertEquals(List.of("generar"), pasos);
    }

    @Test
    void fallaDeMongoDejaLaSolicitudEnErrorSinFacturar() {
        clientes.agregar(1, "ACTIVO");
        documentos.fallar = true;
        assertThrows(IllegalStateException.class,
                () -> servicio().solicitar(null, TipoReporteFacturable.GASTO_MENSUAL, new ParametrosReporte(1, null, null)));
        assertEquals(List.of("generar", "crear", "guardar"), pasos);
        assertEquals(1, solicitudes.errores.size());
    }

    @Test
    void fallaDeFacturacionDejaLaSolicitudEnErrorYConservaElReporte() {
        clientes.agregar(1, "ACTIVO");
        solicitudes.fallarFacturacion = true;
        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> servicio().solicitar(null, TipoReporteFacturable.GASTO_MENSUAL, new ParametrosReporte(1, null, null)));
        assertTrue(error.getMessage().contains("sin factura"));
        assertEquals(1, documentos.guardados.size());
        assertEquals(List.of(solicitudes.creadas.get(0).idSolicitud()), solicitudes.errores);
    }

    private final class FakeSolicitudes implements SolicitudReporteRepository {
        private final List<SolicitudReporte> creadas = new ArrayList<>();
        private final List<String> errores = new ArrayList<>();
        private boolean fallarFacturacion;
        private String reporteFacturado;
        private int clienteFacturado;

        @Override
        public void crear(SolicitudReporte solicitud) {
            pasos.add("crear");
            creadas.add(solicitud);
        }

        @Override
        public void marcarError(String idSolicitud) {
            errores.add(idSolicitud);
        }

        @Override
        public FacturaEmitida completarYFacturar(String idSolicitud, String idReporte, int idCliente, String concepto,
                                                 BigDecimal importe, LocalDate fecha) {
            pasos.add("facturar");
            if (fallarFacturacion) {
                throw new IllegalStateException("PostgreSQL no disponible");
            }
            reporteFacturado = idReporte;
            clienteFacturado = idCliente;
            return new FacturaEmitida(123, fecha, importe);
        }

        @Override
        public List<SolicitudReporteResumen> listar(Integer idCliente) {
            return List.of();
        }
    }

    private final class FakeDocumentos implements ReporteDocumentalRepository {
        private final List<ReporteGenerado> guardados = new ArrayList<>();
        private boolean fallar;

        @Override
        public void guardar(ReporteGenerado reporte) {
            pasos.add("guardar");
            if (fallar) {
                throw new IllegalStateException("MongoDB no disponible");
            }
            guardados.add(reporte);
        }

        @Override
        public Optional<ReporteGenerado> buscar(String id) {
            return guardados.stream().filter(r -> r.idReporte().equals(id) || r.idSolicitud().equals(id)).findFirst();
        }
    }

    private static final class FakeClientes implements ClienteRepository {
        private final Map<Integer, Cliente> datos = new HashMap<>();

        void agregar(int id, String estado) {
            datos.put(id, new Cliente(id, "Cliente " + id, "20-" + id, id + "@mail.com", "1", "Dir", "Argentina", estado));
        }

        @Override public Cliente create(Cliente entity) { return entity; }
        @Override public Optional<Cliente> findById(Integer id) { return Optional.ofNullable(datos.get(id)); }
        @Override public List<Cliente> findAll() { return List.copyOf(datos.values()); }
        @Override public Cliente update(Cliente entity) { return entity; }
        @Override public void delete(Integer id) { }
    }
}
