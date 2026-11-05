package com.uade.tpo.service;

import com.uade.tpo.model.dto.analitica.ContenidoReporte;
import com.uade.tpo.model.dto.analitica.FacturaEmitida;
import com.uade.tpo.model.dto.analitica.ParametrosReporte;
import com.uade.tpo.model.dto.analitica.ReporteGenerado;
import com.uade.tpo.model.dto.analitica.SolicitudReporteResumen;
import com.uade.tpo.model.dto.analitica.TipoReporteFacturable;
import com.uade.tpo.model.relacional.Cliente;
import com.uade.tpo.model.relacional.SolicitudReporte;
import com.uade.tpo.repository.ClienteRepository;
import com.uade.tpo.repository.ReporteDocumentalRepository;
import com.uade.tpo.repository.SolicitudReporteRepository;
import com.uade.tpo.repository.jdbc.JdbcClienteRepository;
import com.uade.tpo.repository.jdbc.JdbcSolicitudReporteRepository;
import com.uade.tpo.repository.mongo.MongoReporteRepository;
import org.bson.Document;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.BiFunction;

/**
 * Solicitud de reportes parametrizados facturables. Sin eventos ni sagas: los
 * motores se escriben uno tras otro y una falla deja la solicitud en ERROR.
 * <ol>
 *   <li>PostgreSQL y MongoDB — se genera el contenido en memoria (solo lecturas).</li>
 *   <li>PostgreSQL — solicitud_reporte en PENDIENTE.</li>
 *   <li>MongoDB — documento en Reportes.</li>
 *   <li>PostgreSQL, una transacción — factura EMITIDA, débito en la cuenta corriente
 *       del cliente y solicitud en GENERADO con id_reporte e id_factura.</li>
 * </ol>
 */
public class SolicitudReporteService {
    private final BiFunction<TipoReporteFacturable, ParametrosReporte, ContenidoReporte> generador;
    private final ClienteRepository clientes;
    private final SolicitudReporteRepository solicitudes;
    private final ReporteDocumentalRepository documentos;
    private final Clock clock;

    public SolicitudReporteService() {
        this(new GeneradorReportesFacturables()::generar, new JdbcClienteRepository(),
                new JdbcSolicitudReporteRepository(), new MongoReporteRepository(), Clock.systemDefaultZone());
    }

    public SolicitudReporteService(BiFunction<TipoReporteFacturable, ParametrosReporte, ContenidoReporte> generador,
                                   ClienteRepository clientes, SolicitudReporteRepository solicitudes,
                                   ReporteDocumentalRepository documentos, Clock clock) {
        this.generador = Objects.requireNonNull(generador);
        this.clientes = Objects.requireNonNull(clientes);
        this.solicitudes = Objects.requireNonNull(solicitudes);
        this.documentos = Objects.requireNonNull(documentos);
        this.clock = Objects.requireNonNull(clock);
    }

    public record Resultado(String idSolicitud, ReporteGenerado reporte, FacturaEmitida factura) {
    }

    public Resultado solicitar(Integer idUsuario, TipoReporteFacturable tipo, ParametrosReporte parametros) {
        Objects.requireNonNull(tipo, "El tipo de reporte es obligatorio");
        Objects.requireNonNull(parametros, "Los parámetros son obligatorios");
        Cliente cliente = clientes.findById(parametros.idCliente())
                .orElseThrow(() -> new IllegalArgumentException("Cliente inexistente: " + parametros.idCliente()));
        if (!"ACTIVO".equalsIgnoreCase(cliente.getEstado())) {
            throw new IllegalArgumentException("El cliente " + parametros.idCliente() + " no está activo");
        }

        ContenidoReporte contenido = generador.apply(tipo, parametros);
        if (contenido.vacio()) {
            throw new IllegalArgumentException("El reporte no tiene datos para los parámetros elegidos: "
                    + "no se registra la solicitud ni se factura.");
        }

        String sufijo = UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        String idSolicitud = "SOL-" + sufijo;
        String idReporte = "REP-" + sufijo;
        LocalDateTime ahora = LocalDateTime.now(clock).withNano(0);
        var mapa = new LinkedHashMap<>(parametros.comoMapa());
        solicitudes.crear(new SolicitudReporte(idSolicitud, idUsuario, parametros.idCliente(), tipo.name(),
                new Document(new LinkedHashMap<String, Object>(mapa)).toJson(), ahora, "PENDIENTE", tipo.tarifa(),
                null, null, null));

        ReporteGenerado reporte = new ReporteGenerado(idReporte, idSolicitud, parametros.idCliente(), tipo, mapa,
                tipo.tarifa(), LocalDateTime.now(clock.withZone(ZoneOffset.UTC)).withNano(0), contenido);
        try {
            documentos.guardar(reporte);
        } catch (RuntimeException ex) {
            solicitudes.marcarError(idSolicitud);
            throw new IllegalStateException("No se pudo guardar el reporte en MongoDB. La solicitud " + idSolicitud
                    + " quedó en ERROR y no se facturó.", ex);
        }

        try {
            FacturaEmitida factura = solicitudes.completarYFacturar(idSolicitud, idReporte, parametros.idCliente(),
                    tipo.descripcion() + " (" + idSolicitud + ")", tipo.tarifa(), LocalDate.now(clock));
            return new Resultado(idSolicitud, reporte, factura);
        } catch (RuntimeException ex) {
            solicitudes.marcarError(idSolicitud);
            throw new IllegalStateException("No se pudo facturar la solicitud " + idSolicitud + ". El reporte "
                    + idReporte + " quedó guardado en MongoDB sin factura y la solicitud quedó en ERROR.", ex);
        }
    }

    public List<SolicitudReporteResumen> listar(Integer idCliente) {
        return solicitudes.listar(idCliente);
    }

    public Optional<ReporteGenerado> verReporte(String idReporteOSolicitud) {
        return documentos.buscar(idReporteOSolicitud);
    }
}
