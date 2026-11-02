package com.uade.tpo.cli;

import com.uade.tpo.config.AppConfig;
import com.uade.tpo.config.DatabaseConnectionManager;
import com.uade.tpo.config.DatabaseConnectionManager.HealthCheckResult;
import com.uade.tpo.model.relacional.Cliente;
import com.uade.tpo.model.relacional.Tercero;
import com.uade.tpo.model.relacional.Usuario;
import com.uade.tpo.model.dto.EnvioAggregate;
import com.uade.tpo.model.dto.ContenedorAggregate;
import com.uade.tpo.model.relacional.Contenedor;
import com.uade.tpo.model.relacional.ContenedorSensor;
import com.uade.tpo.model.relacional.Envio;
import com.uade.tpo.model.relacional.EnvioContenedor;
import com.uade.tpo.model.relacional.Sensor;
import com.uade.tpo.model.relacional.TipoContenedor;
import com.uade.tpo.model.relacional.TipoSensor;
import com.uade.tpo.model.relacional.EstadoContenedor;
import com.uade.tpo.model.relacional.EstadoEnvio;
import com.uade.tpo.model.relacional.EstadoSensor;
import com.uade.tpo.model.relacional.Estado;
import com.uade.tpo.model.relacional.MedioTransporte;
import com.uade.tpo.model.relacional.PrioridadEnvio;
import com.uade.tpo.model.relacional.TipoPersona;
import com.uade.tpo.model.relacional.Tramo;
import com.uade.tpo.service.AbmEnviosService;
import com.uade.tpo.service.AbmContenedoresService;
import com.uade.tpo.service.AbmMaestrosService;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.List;
import java.util.Scanner;

public class MenuPrincipal {
    public void iniciar() {
        mostrarBanner();
        verificarConexiones();
        try (Scanner scanner = new Scanner(System.in)) {
            AbmMaestrosService abm = AbmMaestrosService.fromDatabase();
            AbmEnviosService envios = AbmEnviosService.fromDatabase();
            AbmContenedoresService contenedores = AbmContenedoresService.fromDatabase();
            boolean salir = false;
            while (!salir) {
                mostrarOpciones();
                String option = read(scanner, "Seleccione una opcion: ");
                try {
                    switch (option) {
                        case "1" -> verificarConexiones();
                        case "2" -> mostrarConfiguracion();
                        case "3" -> menuAbm(scanner, abm, envios, contenedores);
                        case "4" -> ConsoleUtils.printWarning("Modulo Procesos Periodicos: pendiente de implementacion.");
                        case "0" -> salir = true;
                        default -> ConsoleUtils.printError("Opcion no valida.");
                    }
                } catch (RuntimeException e) {
                    ConsoleUtils.printError(e.getMessage() == null ? "No se pudo completar la operacion." : e.getMessage());
                }
            }
        } finally {
            DatabaseConnectionManager.getInstance().close();
        }
    }

    private void menuAbm(Scanner scanner, AbmMaestrosService abm, AbmEnviosService envios,
                         AbmContenedoresService contenedores) {
        boolean back = false;
        while (!back) {
            ConsoleUtils.printHeader("ABM DE MAESTROS");
            System.out.println(" [1] Clientes\n [2] Proveedores\n [3] Operadores logisticos\n [4] Usuarios\n [5] Contenedores (sensores)\n [6] Envios (asignacion y tramos)\n [0] Volver");
            switch (read(scanner, "Seleccione una opcion: ")) {
                case "1" -> menuClientes(scanner, abm);
                case "2" -> menuTerceros(scanner, abm, true);
                case "3" -> menuTerceros(scanner, abm, false);
                case "4" -> menuUsuarios(scanner, abm);
                case "5" -> menuContenedores(scanner, contenedores);
                case "6" -> menuEnvios(scanner, envios);
                case "0" -> back = true;
                default -> ConsoleUtils.printError("Opcion no valida.");
            }
        }
    }

    private void menuContenedores(Scanner scanner, AbmContenedoresService service) {
        switch (crudOption(scanner, "CONTENEDORES")) {
            case "1" -> {
                ContenedorAggregate created = service.alta(readContenedorAggregate(scanner, null));
                ConsoleUtils.printSuccess("Contenedor creado con " + created.sensores().size() + " sensor(es).");
            }
            case "2" -> service.listar().forEach(this::printContenedor);
            case "3" -> {
                String id = read(scanner, "ID contenedor: ");
                service.modificar(readContenedorAggregate(scanner, service.buscar(id)));
                ConsoleUtils.printSuccess("Contenedor y sensores modificados.");
            }
            case "4" -> {
                service.baja(read(scanner, "ID contenedor: "));
                ConsoleUtils.printSuccess("Contenedor dado de baja logicamente.");
            }
            case "0" -> { }
            default -> ConsoleUtils.printError("Opcion no valida.");
        }
    }

    private ContenedorAggregate readContenedorAggregate(Scanner scanner, ContenedorAggregate current) {
        Contenedor old = current == null ? null : current.contenedor();
        String id = read(scanner, "ID contenedor: ", old == null ? null : old.idContenedor());
        Contenedor container = new Contenedor(id,
                read(scanner, "Codigo internacional: ", old == null ? null : old.codigoInternacional()),
                chooseValue(scanner, "Tipo de contenedor", values(TipoContenedor.values()),
                        old == null ? null : old.tipo()),
                read(scanner, "Capacidad: ", old == null ? null : old.capacidad()),
                chooseValue(scanner, "Estado de contenedor", values(EstadoContenedor.values()),
                        old == null ? "ACTIVO" : old.estado()));
        int count = readInt(scanner, "Cantidad de sensores: ");
        List<Sensor> sensors = new java.util.ArrayList<>();
        List<ContenedorSensor> relations = new java.util.ArrayList<>();
        LocalDateTime now = LocalDateTime.now();
        for (int i = 0; i < count; i++) {
            String sensorId = read(scanner, "ID sensor " + (i + 1) + ": ");
            sensors.add(new Sensor(sensorId, read(scanner, "Numero de serie: "),
                    chooseValue(scanner, "Tipo de sensor", values(TipoSensor.values()), null),
                    read(scanner, "Fabricante: "),
                    read(scanner, "Modelo: "), now, null,
                    chooseValue(scanner, "Estado de sensor", values(EstadoSensor.values()), "ACTIVO"), 100.0));
            relations.add(new ContenedorSensor(id, sensorId, now, null, null));
        }
        return new ContenedorAggregate(container, sensors, relations);
    }

    private void printContenedor(ContenedorAggregate aggregate) {
        System.out.println(aggregate.contenedor());
        aggregate.sensores().forEach(sensor -> System.out.println("  Sensor: " + sensor));
    }

    private String chooseValue(Scanner scanner, String title, List<String> options, String defaultValue) {
        System.out.println(title + ":");
        for (int i = 0; i < options.size(); i++) {
            System.out.println(" [" + (i + 1) + "] " + options.get(i));
        }
        String defaultOption = defaultValue == null ? null
                : Integer.toString(options.indexOf(defaultValue.toUpperCase()) + 1);
        int selected = readInt(scanner, "Seleccione una opcion", defaultOption);
        if (selected < 1 || selected > options.size()) {
            throw new IllegalArgumentException("Opcion fuera de rango para " + title);
        }
        return options.get(selected - 1);
    }

    private static List<String> values(Enum<?>[] options) {
        return java.util.Arrays.stream(options).map(Enum::name).toList();
    }

    private void menuEnvios(Scanner scanner, AbmEnviosService service) {
                switch (crudOption(scanner, "ENVIOS")) {
                    case "1" -> {
                        EnvioAggregate created = service.alta(readEnvioAggregate(scanner, null));
                        ConsoleUtils.printSuccess("Envío creado: " + created.envio().idEnvio() + ". Relaciones proyectadas en Neo4j.");
                    }
                    case "2" -> {
                        for (EnvioAggregate item : service.listar()) printEnvio(item);
                    }
                    case "3" -> {
                        String id = read(scanner, "ID del envío: ");
                        EnvioAggregate existing = service.buscar(id);
                        service.modificar(readEnvioAggregate(scanner, existing));
                        ConsoleUtils.printSuccess("Envío y sus relaciones modificados.");
                    }
                    case "4" -> {
                        service.baja(read(scanner, "ID del envío: "));
                        ConsoleUtils.printSuccess("Envío cancelado lógicamente y actualizado en Neo4j.");
                    }
                    case "0" -> { }
                    default -> ConsoleUtils.printError("Opcion no valida.");
                }
            }

    private EnvioAggregate readEnvioAggregate(Scanner s, EnvioAggregate current) {
                Envio old = current == null ? null : current.envio();
                String id = read(s, "ID envío: ", old == null ? "ENV-" + System.currentTimeMillis() : old.idEnvio());
                Envio envio = new Envio(id,
                        readNullableInt(s, "ID cliente: ", old == null ? null : old.idCliente()),
                        read(s, "Código de seguimiento: ", old == null ? null : old.codigoSeguimiento()),
                        readDate(s, "Fecha creación (AAAA-MM-DD): ", old == null ? LocalDate.now() : old.fechaCreacion()),
                        readDateTime(s, "Despacho planificado (AAAA-MM-DDTHH:MM): ", old == null ? null : old.fechaDespachoPlanificada()),
                        readDateTime(s, "Despacho real (AAAA-MM-DDTHH:MM): ", old == null ? null : old.fechaDespachoReal()),
                        readDateTime(s, "Entrega planificada (AAAA-MM-DDTHH:MM): ", old == null ? null : old.fechaEntregaPlanificada()),
                        readDateTime(s, "Entrega real (AAAA-MM-DDTHH:MM): ", old == null ? null : old.fechaEntregaReal()),
                        read(s, "Origen: ", old == null ? null : old.origen()),
                        read(s, "País origen: ", old == null ? null : old.origenPais()),
                        read(s, "Destino: ", old == null ? null : old.destino()),
                        read(s, "País destino: ", old == null ? null : old.destinoPais()),
                        chooseValue(s, "Estado de envío", values(EstadoEnvio.values()), old == null ? "PENDIENTE" : old.estado()),
                        chooseValue(s, "Prioridad", values(PrioridadEnvio.values()), old == null ? "NORMAL" : old.prioridad()),
                        readDecimal(s, "Peso: ", old == null ? null : old.peso()),
                        readDecimal(s, "Volumen: ", old == null ? null : old.volumen()),
                        readDecimal(s, "Costo total: ", old == null ? null : old.costoTotal()),
                        LocalDateTime.now());
                if (current != null) {
                    return new EnvioAggregate(envio, current.contenedores(), current.sensores(),
                            current.asignacionesContenedores(), current.asignacionesSensores(), current.tramos());
                }
                int containerCount = readInt(s, "Cantidad de contenedores a asignar: ");
                List<Contenedor> containers = new java.util.ArrayList<>();
                List<EnvioContenedor> containerRelations = new java.util.ArrayList<>();
                LocalDateTime now = LocalDateTime.now();
                for (int i = 0; i < containerCount; i++) {
                    String containerId = read(s, "ID de contenedor existente " + (i + 1) + ": ");
                    containers.add(new Contenedor(containerId, null, null, null, null));
                    containerRelations.add(new EnvioContenedor(id, containerId, now, null));
                }
                int segmentCount = readInt(s, "Cantidad de tramos: ");
                List<Tramo> segments = new java.util.ArrayList<>();
                for (int i = 1; i <= segmentCount; i++) {
                    segments.add(new Tramo(read(s, "ID tramo " + i + ": "), id, i,
                            chooseValue(s, "Medio de transporte", values(MedioTransporte.values()), null), null, null,
                            readDateTime(s, "Salida planificada: ", null), null,
                            readDateTime(s, "Llegada estimada: ", null), null, "PENDIENTE",
                            readDecimal(s, "Costo del tramo: ", null),
                            readNullableInt(s, "ID operador logístico (opcional): ", null),
                            readNullableInt(s, "ID proveedor (opcional): ", null)));
                }
                return new EnvioAggregate(envio, containers, List.of(), containerRelations, List.of(), segments);
            }

    private void printEnvio(EnvioAggregate aggregate) {
                System.out.println(aggregate.envio());
                System.out.println("  Contenedores: " + aggregate.contenedores().size()
                        + " | Sensores: " + aggregate.sensores().size()
                        + " | Tramos: " + aggregate.tramos().size());
                aggregate.contenedores().forEach(item -> System.out.println("    " + item));
                aggregate.tramos().forEach(item -> System.out.println("    " + item));
            }

    private LocalDate readDate(Scanner s, String prompt, LocalDate defaultValue) {
                String value = read(s, prompt, defaultValue == null ? null : defaultValue.toString());
                return value == null || value.isBlank() ? null : LocalDate.parse(value);
            }

    private LocalDateTime readDateTime(Scanner s, String prompt, LocalDateTime defaultValue) {
                String value = read(s, prompt, defaultValue == null ? null : defaultValue.toString());
                return value == null || value.isBlank() ? null : LocalDateTime.parse(value);
            }

    private BigDecimal readDecimal(Scanner s, String prompt, BigDecimal defaultValue) {
                String value = read(s, prompt, defaultValue == null ? null : defaultValue.toString());
                return value == null || value.isBlank() ? null : new BigDecimal(value);
            }

    private void menuClientes(Scanner scanner, AbmMaestrosService abm) {
        switch (crudOption(scanner, "CLIENTES")) {
            case "1" -> {
                Cliente c = abm.altaCliente(readCliente(scanner, null));
                ConsoleUtils.printSuccess("Cliente creado con ID " + c.getIdCliente() + " y proyectado en Neo4j.");
            }
            case "2" -> printAll(abm.listarClientes());
            case "3" -> {
                int id = readInt(scanner, "ID: ");
                Cliente current = abm.listarClientes().stream().filter(c -> id == c.getIdCliente()).findFirst()
                        .orElseThrow(() -> new IllegalArgumentException("Cliente inexistente."));
                abm.modificarCliente(readCliente(scanner, current));
                ConsoleUtils.printSuccess("Cliente modificado y proyectado en Neo4j.");
            }
            case "4" -> {
                abm.bajaCliente(readInt(scanner, "ID: "));
                ConsoleUtils.printSuccess("Cliente dado de baja logicamente y actualizado en Neo4j.");
            }
            case "0" -> { }
            default -> ConsoleUtils.printError("Opcion no valida.");
        }
    }

    private void menuTerceros(Scanner scanner, AbmMaestrosService abm, boolean proveedor) {
        String title = proveedor ? "PROVEEDORES" : "OPERADORES LOGISTICOS";
        switch (crudOption(scanner, title)) {
            case "1" -> {
                Tercero input = readTercero(scanner, null);
                Tercero created = proveedor ? abm.altaProveedor(input) : abm.altaOperador(input);
                ConsoleUtils.printSuccess("Registro creado con ID " + created.idTercero() + " y proyectado en Neo4j.");
            }
            case "2" -> printAll(proveedor ? abm.listarProveedores() : abm.listarOperadores());
            case "3" -> {
                int id = readInt(scanner, "ID: ");
                Tercero current = (proveedor ? abm.listarProveedores() : abm.listarOperadores()).stream()
                        .filter(t -> id == t.idTercero()).findFirst()
                        .orElseThrow(() -> new IllegalArgumentException("Registro inexistente."));
                Tercero updated = proveedor ? abm.modificarProveedor(readTercero(scanner, current))
                        : abm.modificarOperador(readTercero(scanner, current));
                ConsoleUtils.printSuccess("Registro modificado con ID " + updated.idTercero() + ".");
            }
            case "4" -> {
                int id = readInt(scanner, "ID: ");
                if (proveedor) abm.bajaProveedor(id); else abm.bajaOperador(id);
                ConsoleUtils.printSuccess("Registro dado de baja logicamente y actualizado en Neo4j.");
            }
            case "0" -> { }
            default -> ConsoleUtils.printError("Opcion no valida.");
        }
    }

    private void menuUsuarios(Scanner scanner, AbmMaestrosService abm) {
        switch (crudOption(scanner, "USUARIOS")) {
            case "1" -> {
                Usuario u = abm.altaUsuario(readUsuario(scanner, null));
                ConsoleUtils.printSuccess("Usuario creado con ID " + u.getIdUsuario() + ".");
            }
            case "2" -> printAll(abm.listarUsuarios());
            case "3" -> {
                int id = readInt(scanner, "ID: ");
                Usuario current = abm.listarUsuarios().stream().filter(u -> id == u.getIdUsuario()).findFirst()
                        .orElseThrow(() -> new IllegalArgumentException("Usuario inexistente."));
                abm.modificarUsuario(readUsuario(scanner, current));
                ConsoleUtils.printSuccess("Usuario modificado.");
            }
            case "4" -> {
                abm.bajaUsuario(readInt(scanner, "ID: "));
                ConsoleUtils.printSuccess("Usuario dado de baja logicamente.");
            }
            case "0" -> { }
            default -> ConsoleUtils.printError("Opcion no valida.");
        }
    }

    private String crudOption(Scanner scanner, String title) {
        ConsoleUtils.printSubHeader(title);
        System.out.println(" [1] Alta\n [2] Listar\n [3] Modificar\n [4] Baja logica\n [0] Volver");
        return read(scanner, "Seleccione una opcion: ");
    }

    private Cliente readCliente(Scanner s, Cliente current) {
        Cliente c = current == null ? new Cliente() : current;
        c.setRazonSocial(read(s, "Razon social: ", c.getRazonSocial()));
        c.setCuit(read(s, "CUIT: ", c.getCuit()));
        c.setEmail(read(s, "Email: ", c.getEmail()));
        c.setTelefono(read(s, "Telefono: ", c.getTelefono()));
        c.setDireccion(read(s, "Direccion: ", c.getDireccion()));
        c.setPais(read(s, "Pais: ", c.getPais()));
        c.setEstado(chooseValue(s, "Estado de cliente", values(Estado.values()),
                c.getEstado() == null ? "ACTIVO" : c.getEstado()));
        return c;
    }

    private Tercero readTercero(Scanner s, Tercero c) {
        return new Tercero(c == null ? null : c.idTercero(),
                chooseValue(s, "Tipo de persona", values(TipoPersona.values()),
                        c == null ? "JURIDICA" : c.tipoPersona()),
                read(s, "Razon social: ", c == null ? null : c.razonSocial()),
                read(s, "CUIT: ", c == null ? null : c.cuit()),
                read(s, "Email: ", c == null ? null : c.email()),
                read(s, "Telefono: ", c == null ? null : c.telefono()),
                read(s, "Direccion: ", c == null ? null : c.direccion()),
                read(s, "Pais: ", c == null ? null : c.pais()),
                chooseValue(s, "Estado de tercero", values(Estado.values()),
                        c == null ? "ACTIVO" : c.estado()));
    }

    private Usuario readUsuario(Scanner s, Usuario u) {
        Usuario result = u == null ? new Usuario() : u;
        result.setIdCliente(readNullableInt(s, "ID cliente: ", result.getIdCliente()));
        result.setIdRol(readNullableInt(s, "ID rol: ", result.getIdRol()));
        result.setNombre(read(s, "Nombre: ", result.getNombre()));
        result.setApellido(read(s, "Apellido: ", result.getApellido()));
        result.setEmail(read(s, "Email: ", result.getEmail()));
        result.setContrasenaEncriptada(read(s, "Contrasena: ", null));
        result.setFechaRegistro(result.getFechaRegistro() == null ? LocalDateTime.now() : result.getFechaRegistro());
        result.setEstado(chooseValue(s, "Estado de usuario", values(Estado.values()),
                result.getEstado() == null ? "ACTIVO" : result.getEstado()));
        return result;
    }

    private String read(Scanner s, String prompt) { return read(s, prompt, null); }

    private String read(Scanner s, String prompt, String defaultValue) {
        System.out.print(prompt + (defaultValue == null ? "" : "[" + defaultValue + "] "));
        String value = s.nextLine().trim();
        return value.isEmpty() ? defaultValue : value;
    }

    private int readInt(Scanner s, String prompt) {
        try { return Integer.parseInt(read(s, prompt)); }
        catch (NumberFormatException e) { throw new IllegalArgumentException("Debe ingresar un numero entero."); }
    }

    private int readInt(Scanner s, String prompt, String defaultValue) {
        try { return Integer.parseInt(read(s, prompt, defaultValue)); }
        catch (NumberFormatException e) { throw new IllegalArgumentException("Debe ingresar un numero entero."); }
    }

    private Integer readNullableInt(Scanner s, String prompt, Integer defaultValue) {
        String value = read(s, prompt, defaultValue == null ? "" : defaultValue.toString());
        if (value == null || value.isBlank()) return null;
        try { return Integer.valueOf(value); }
        catch (NumberFormatException e) { throw new IllegalArgumentException("El ID debe ser un numero entero."); }
    }

    private void printAll(Iterable<?> values) {
        boolean empty = true;
        for (Object value : values) { empty = false; System.out.println(value); }
        if (empty) ConsoleUtils.printInfo("No hay registros.");
    }

    public void verificarConexiones() {
        ConsoleUtils.printHeader("DIAGNOSTICO DE CONECTIVIDAD MULTI-MOTOR (CROSS-DB)");
        boolean allOk = true;
        for (HealthCheckResult result : DatabaseConnectionManager.getInstance().verificarTodasLasConexiones().values()) {
            String detail = result.ok() ? result.detalles() : "Error: " + result.error();
            System.out.printf("%-28s %-16s %s%n", result.motor(), result.ok() ? "CONECTADO" : "FALLO", detail);
            allOk &= result.ok();
        }
        if (allOk) ConsoleUtils.printSuccess("Los 3 motores estan operativos.");
        else ConsoleUtils.printWarning("Uno o mas motores presentan fallas.");
    }

    private void mostrarConfiguracion() {
        ConsoleUtils.printHeader("CONFIGURACION");
        System.out.println("PostgreSQL: " + AppConfig.getPostgresUrl());
        System.out.println("MongoDB: " + AppConfig.getMongoDatabase());
        System.out.println("Neo4j: " + AppConfig.getNeo4jUri());
    }

    private void mostrarOpciones() {
        System.out.println("\n==================================================");
        System.out.println(" MENU PRINCIPAL");
        System.out.println(" [1] Verificar conectividad");
        System.out.println(" [2] Ver configuracion");
        System.out.println(" [3] ABM de clientes, proveedores, operadores y usuarios");
        System.out.println(" [4] Reportes y procesos periodicos [En construccion]");
        System.out.println(" [0] Salir");
    }

    private void mostrarBanner() {
        System.out.println(ConsoleUtils.CYAN + " Plataforma de Logistica Internacional y Monitoreo IoT" + ConsoleUtils.RESET);
        System.out.println(" UADE - Ingenieria de Datos II | Arquitectura Poliglota");
    }
}
