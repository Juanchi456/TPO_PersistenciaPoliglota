package com.uade.tpo.service;

import com.uade.tpo.config.Fechas;
import com.uade.tpo.model.dto.mensajeria.Direccion;
import com.uade.tpo.model.dto.mensajeria.MensajeChat;
import com.uade.tpo.model.dto.mensajeria.Parte;
import com.uade.tpo.model.dto.mensajeria.ResumenConversacion;
import com.uade.tpo.model.dto.mensajeria.TipoParte;
import com.uade.tpo.model.relacional.Cliente;
import com.uade.tpo.model.relacional.Tercero;
import com.uade.tpo.repository.ClienteRepository;
import com.uade.tpo.repository.MensajeRepository;
import com.uade.tpo.repository.OperadorLogisticoRepository;
import com.uade.tpo.repository.ProveedorRepository;
import com.uade.tpo.repository.jdbc.JdbcClienteRepository;
import com.uade.tpo.repository.jdbc.JdbcTerceroRepository;
import com.uade.tpo.repository.mongo.MongoMensajeRepository;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Mensajería de la empresa con sus clientes, proveedores y operadores logísticos.
 * Las partes se validan en PostgreSQL y los mensajes se guardan en MongoDB
 * (colección Mensajes), una consulta después de la otra.
 */
public class MensajeriaService {
    static final int LONGITUD_MAXIMA = 1000;
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(MensajeriaService.class);

    private final ClienteRepository clientes;
    private final ProveedorRepository proveedores;
    private final OperadorLogisticoRepository operadores;
    private final MensajeRepository mensajes;
    private final Clock clock;

    public MensajeriaService() {
        this(new JdbcClienteRepository(), new JdbcTerceroRepository("PROVEEDOR"),
                new JdbcTerceroRepository("OPERADOR_LOGISTICO"), new MongoMensajeRepository(), Clock.system(Fechas.ZONA));
    }

    public MensajeriaService(ClienteRepository clientes, ProveedorRepository proveedores,
                             OperadorLogisticoRepository operadores, MensajeRepository mensajes, Clock clock) {
        this.clientes = Objects.requireNonNull(clientes);
        this.proveedores = Objects.requireNonNull(proveedores);
        this.operadores = Objects.requireNonNull(operadores);
        this.mensajes = Objects.requireNonNull(mensajes);
        this.clock = Objects.requireNonNull(clock);
    }

    /** Partes activas de un tipo, para elegir con quién conversar. */
    public List<Parte> partesActivas(TipoParte tipo) {
        List<Parte> partes = switch (tipo) {
            case CLIENTE -> clientes.findAll().stream().map(MensajeriaService::parte).toList();
            case PROVEEDOR -> proveedores.findAll().stream().map(t -> parte(TipoParte.PROVEEDOR, t)).toList();
            case OPERADOR_LOGISTICO -> operadores.findAll().stream()
                    .map(t -> parte(TipoParte.OPERADOR_LOGISTICO, t)).toList();
        };
        return partes.stream().filter(Parte::activa).toList();
    }

    /** Parte existente en PostgreSQL; falla si no existe. */
    public Parte parte(TipoParte tipo, int id) {
        return buscar(tipo, id).orElseThrow(() ->
                new IllegalArgumentException(tipo.etiqueta() + " inexistente: " + id));
    }

    /** Envía un mensaje a una parte activa y lo guarda en el historial. */
    public MensajeChat enviar(TipoParte tipo, int id, String texto) {
        String contenido = validarTexto(texto);
        Parte destinatario = parte(tipo, id);
        if (!destinatario.activa()) {
            throw new IllegalArgumentException(destinatario.descripcion() + " está inactivo");
        }
        MensajeChat mensaje = new MensajeChat(nuevoId("MSG-"), tipo, id, Direccion.ENVIADO, contenido,
                LocalDateTime.now(clock).withNano(0));
        mensajes.guardar(mensaje);
        log.info("Mensaje {} enviado a {} {}", mensaje.idMensaje(), tipo, id);
        return mensaje;
    }

    /**
     * Envío masivo: el mismo mensaje a todas las partes activas de los tipos indicados.
     * 1) PostgreSQL: destinatarios activos. 2) MongoDB: un mensaje por destinatario en su
     * conversación, todos con el mismo id_difusion, en una sola inserción.
     *
     * @return los mensajes guardados (vacío si no hay destinatarios activos)
     */
    public List<MensajeChat> enviarATodos(Set<TipoParte> tipos, String texto) {
        String contenido = validarTexto(texto);
        if (tipos == null || tipos.isEmpty()) {
            throw new IllegalArgumentException("Debe elegir al menos un tipo de destinatario");
        }
        LocalDateTime fecha = LocalDateTime.now(clock).withNano(0);
        List<MensajeChat> lote = new ArrayList<>();
        for (TipoParte tipo : TipoParte.values()) {
            if (tipos.contains(tipo)) {
                for (Parte p : partesActivas(tipo)) {
                    lote.add(new MensajeChat(nuevoId("MSG-"), tipo, p.id(), Direccion.ENVIADO, contenido, fecha));
                }
            }
        }
        String idDifusion = nuevoId("DIF-");
        mensajes.guardarDifusion(idDifusion, lote);
        log.info("Envío masivo {} a {}: {} destinatario(s)", idDifusion, tipos, lote.size());
        return lote;
    }

    private static String validarTexto(String texto) {
        String contenido = texto == null ? "" : texto.trim();
        if (contenido.isEmpty()) {
            throw new IllegalArgumentException("El mensaje no puede estar vacío");
        }
        if (contenido.length() > LONGITUD_MAXIMA) {
            throw new IllegalArgumentException("El mensaje no puede superar " + LONGITUD_MAXIMA + " caracteres");
        }
        return contenido;
    }

    private static String nuevoId(String prefijo) {
        return prefijo + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    /** Historial completo con una parte, en orden cronológico. */
    public List<MensajeChat> conversacion(TipoParte tipo, int id) {
        parte(tipo, id);
        return mensajes.conversacion(tipo, id);
    }

    /** Conversaciones existentes, la más reciente primero, con el nombre de cada parte. */
    public List<ResumenConversacion> conversaciones() {
        return mensajes.resumenes().stream()
                .map(r -> new ResumenConversacion(r.tipoParte(), r.idParte(),
                        buscar(r.tipoParte(), r.idParte()).map(Parte::nombre).orElse("(no existe)"),
                        r.mensajes(), r.ultimoMensaje(), r.ultimaDireccion(), r.ultimoTexto()))
                .toList();
    }

    private Optional<Parte> buscar(TipoParte tipo, int id) {
        return switch (tipo) {
            case CLIENTE -> clientes.findById(id).map(MensajeriaService::parte);
            case PROVEEDOR -> proveedores.findById(id).map(t -> parte(TipoParte.PROVEEDOR, t));
            case OPERADOR_LOGISTICO -> operadores.findById(id).map(t -> parte(TipoParte.OPERADOR_LOGISTICO, t));
        };
    }

    private static Parte parte(Cliente c) {
        return new Parte(TipoParte.CLIENTE, c.getIdCliente(), c.getRazonSocial(), c.getEstado());
    }

    private static Parte parte(TipoParte tipo, Tercero t) {
        return new Parte(tipo, t.idTercero(), t.razonSocial(), t.estado());
    }
}
