package com.uade.tpo.cli;

import com.uade.tpo.config.AppConfig;
import com.uade.tpo.config.DatabaseConnectionManager;
import com.uade.tpo.config.Fechas;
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
import com.uade.tpo.model.relacional.RolUsuario;
import com.uade.tpo.model.relacional.Tramo;
import com.uade.tpo.model.relacional.CuentaCorriente;
import com.uade.tpo.model.dto.finanzas.CierreMensualCuenta;
import com.uade.tpo.model.dto.finanzas.FacturaPendiente;
import com.uade.tpo.model.dto.finanzas.ResumenCuentaPropia;
import com.uade.tpo.model.relacional.MovimientoCuenta;
import com.uade.tpo.model.relacional.Pago;
import com.uade.tpo.model.relacional.ReglaMonitoreo;
import com.uade.tpo.service.AbmEnviosService;
import com.uade.tpo.service.SeguimientoService;
import com.uade.tpo.model.dto.analitica.EnvioResumen;
import com.uade.tpo.model.dto.analitica.SeguimientoEnvio;
import com.uade.tpo.model.dto.analitica.SeguimientoTramo;
import com.uade.tpo.model.dto.analitica.SituacionTramo;
import com.uade.tpo.model.dto.analitica.TramoEnvio;
import com.uade.tpo.model.dto.analitica.UbicacionGps;
import com.uade.tpo.service.GenerarEnvioService;
import com.uade.tpo.service.AbmContenedoresService;
import com.uade.tpo.service.AbmMaestrosService;
import com.uade.tpo.service.FinanzasService;
import com.uade.tpo.service.SimuladorIoTService;
import com.uade.tpo.service.AbmReglasMonitoreoService;
import com.uade.tpo.service.MonitoreoService;
import com.uade.tpo.service.AnaliticaService;
import com.uade.tpo.service.ReportesService;
import com.uade.tpo.service.RedRelacionesService;
import com.uade.tpo.service.PrediccionService;
import com.uade.tpo.service.MensajeriaService;
import com.uade.tpo.service.SesionService;
import com.uade.tpo.model.dto.sesion.SesionDetalle;
import com.uade.tpo.model.dto.mensajeria.Direccion;
import com.uade.tpo.model.dto.mensajeria.MensajeChat;
import com.uade.tpo.model.dto.mensajeria.Parte;
import com.uade.tpo.model.dto.mensajeria.ResumenConversacion;
import com.uade.tpo.model.dto.mensajeria.TipoParte;
import com.uade.tpo.model.dto.analitica.HistorialAtraso;
import com.uade.tpo.model.dto.analitica.NivelRiesgo;
import com.uade.tpo.model.dto.analitica.PrediccionAtraso;
import com.uade.tpo.model.dto.analitica.ReportePrediccionFila;
import com.uade.tpo.model.dto.analitica.ClientesConectados;
import com.uade.tpo.model.dto.analitica.ResultadoDesempeno;
import com.uade.tpo.model.dto.analitica.RelacionClienteTercero;
import com.uade.tpo.model.dto.analitica.RolTercero;
import com.uade.tpo.model.dto.analitica.VinculoRed;
import com.uade.tpo.model.dto.analitica.AgrupacionTiempo;
import com.uade.tpo.model.dto.analitica.AnomaliaTemperatura;
import com.uade.tpo.model.dto.analitica.ConteoIncidentes;
import com.uade.tpo.model.dto.analitica.DimensionIncidentes;
import com.uade.tpo.model.dto.analitica.FiltroEnvios;
import com.uade.tpo.model.dto.analitica.PromedioIncidentes;
import com.uade.tpo.model.dto.analitica.RankingRutaIncidentes;
import com.uade.tpo.model.dto.analitica.ReporteEnvioFila;
import com.uade.tpo.model.dto.analitica.CostoTransporte;
import com.uade.tpo.model.dto.analitica.EventoTramo;
import com.uade.tpo.model.dto.analitica.ResultadoRiesgoTramos;
import com.uade.tpo.model.dto.analitica.RiesgoTramo;
import com.uade.tpo.model.dto.analitica.CriterioVolumen;
import com.uade.tpo.model.dto.analitica.GastoMensualCliente;
import com.uade.tpo.model.dto.analitica.PeriodoConsulta;
import com.uade.tpo.model.dto.analitica.RankingClienteVolumen;
import com.uade.tpo.model.dto.analitica.TiempoEnvioCliente;
import com.uade.tpo.model.dto.analitica.TiempoPromedioEntrega;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.Map;
import java.util.List;
import java.util.Scanner;

public class MenuPrincipal {
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(MenuPrincipal.class);
    public void iniciar() {
        log.info("Aplicación iniciada");
        mostrarBanner();
        verificarConexiones();
        try (Scanner scanner = new Scanner(System.in)) {
            AbmMaestrosService abm = AbmMaestrosService.fromDatabase();
            SesionService sesiones = SesionService.fromDatabase();
            AbmEnviosService envios = AbmEnviosService.fromDatabase();
            GenerarEnvioService generarEnvios = GenerarEnvioService.fromDatabase();
            AbmContenedoresService contenedores = AbmContenedoresService.fromDatabase();
            AbmReglasMonitoreoService reglas = new AbmReglasMonitoreoService();
            MonitoreoService monitoreo = new MonitoreoService(
                    DatabaseConnectionManager.getInstance().getMongoDatabase(), reglas, contenedores);
            SimuladorIoTService simuladorIoT = new SimuladorIoTService(contenedores, monitoreo);
            FinanzasService finanzas = new FinanzasService();
            AnaliticaService analitica = new AnaliticaService();
            ReportesService reportes = new ReportesService();
            RedRelacionesService red = new RedRelacionesService();
            PrediccionService prediccion = new PrediccionService();
            MensajeriaService mensajeria = new MensajeriaService();
            SeguimientoService seguimiento = new SeguimientoService();
            boolean salir = false;
            while (!salir) {
                mostrarOpciones();
                String option = read(scanner, "Seleccione una opcion: ");
                try {
                    switch (option) {
                        case "1" -> verificarConexiones();
                        case "2" -> mostrarConfiguracion();
                        case "3" -> menuAbm(scanner, abm, sesiones, envios, generarEnvios, contenedores);
                        case "4" -> menuFinanzas(scanner, finanzas);
                        case "5" -> menuMonitoreo(scanner, simuladorIoT, reglas, monitoreo, seguimiento);
                        case "7" -> menuMensajeria(scanner, mensajeria);
                        case "6" -> menuAnalitica(scanner, analitica, reportes, red, prediccion);
                        case "0" -> salir = true;
                        default -> ConsoleUtils.printError("Opcion no valida.");
                    }
                } catch (RuntimeException e) {
                    ConsoleUtils.printError(messageOf(e));
                }
            }
            log.info("Aplicación finalizada por el usuario");
        } finally {
            DatabaseConnectionManager.getInstance().close();
        }
    }

    /** Resumen de qué representan los datos de cada opción de analítica. */
    private static final Map<String, String> DESCRIPCIONES_ANALITICA = Map.ofEntries(
            Map.entry("1", "Qué clientes mueven más carga: suma de peso, volumen, envíos y contenedores de los"
                    + " envíos no cancelados de cada cliente, ordenados por el criterio elegido."),
            Map.entry("2", "Rutas de envío (país de origen -> país de destino del envío) con más incidentes:"
                    + " cuántos envíos tuvieron incidentes y cuántos siguen sin resolver o son graves."),
            Map.entry("3", "Lecturas de temperatura inusuales para su propio sensor (puntaje z): detecta picos"
                    + " que las reglas de umbral fijo no alertaron."),
            Map.entry("4", "Con quién trabaja cada cliente: operadores y proveedores que realizaron tramos de"
                    + " sus envíos, según el grafo de Neo4j."),
            Map.entry("5", "Cómo cumplieron operadores y proveedores: tramos a tiempo, demora promedio, costo"
                    + " (su parte del tramo) e incidentes ocurridos en sus tramos."),
            Map.entry("6", "Probabilidad de que cada envío activo llegue tarde, según el historial de atrasos"
                    + " del cliente hacia ese país y los incidentes sin resolver del envío. Se recalcula y"
                    + " se guarda cada vez que se elige esta opción."),
            Map.entry("7", "Riesgo de cada tramo entre países (por ejemplo Argentina -> Brasil): cuántos tramos"
                    + " se atrasaron y qué alertas e incidentes ocurrieron mientras un envío lo recorría."
                    + " Mira el pasado por tramo; la opción [6] predice el futuro por envío."),
            Map.entry("8", "Listado de envíos con filtros por país de destino, estado y cliente, marcando los"
                    + " demorados y los que tienen incidentes sin resolver."),
            Map.entry("9", "Para cada cliente, el envío más rápido y el más lento (días entre despacho y"
                    + " entrega) y el promedio, solo de envíos entregados."),
            Map.entry("10", "Cuántos días tarda en promedio una entrega, global o agrupado, y qué parte de"
                    + " las entregas llegó tarde."),
            Map.entry("11", "Incidentes promedio por envío agrupados por país, estado del envío o cliente"
                    + " (los envíos sin incidentes cuentan en el promedio)."),
            Map.entry("12", "Cuánto cuesta cada medio de transporte: suma, promedio, mínimo y máximo del"
                    + " costo de los tramos (operador + proveedor) y su peso en el total."),
            Map.entry("13", "Cuánto le facturamos a cada cliente por mes (facturas emitidas al dar de alta"
                    + " los envíos)."));

    private void menuAnalitica(Scanner scanner, AnaliticaService analitica, ReportesService reportes,
                               RedRelacionesService red, PrediccionService prediccion) {
        boolean volver = false;
        while (!volver) {
            ConsoleUtils.printHeader("ANALITICA, REPORTES Y PREDICCIONES");
            System.out.println(" ANALISIS\n"
                    + " [1]  Ranking de clientes por volumen transportado          (PostgreSQL)\n"
                    + " [2]  Ranking de rutas con mas incidentes                   (PostgreSQL + MongoDB)\n"
                    + " [3]  Deteccion de anomalias de temperatura                 (MongoDB + PostgreSQL)\n"
                    + " [4]  Red de relaciones clientes - operadores - envios      (Neo4j)\n"
                    + " [5]  Desempeno historico de operadores y proveedores       (PostgreSQL + MongoDB)\n"
                    + " PREDICCIONES Y RIESGOS\n"
                    + " [6]  Prediccion de atrasos por envio (calcula y guarda)    (PostgreSQL + MongoDB)\n"
                    + " [7]  Riesgos por tramo: atrasos, alertas e incidentes      (PostgreSQL + MongoDB)\n"
                    + " REPORTES\n"
                    + " [8]  Envios por pais, estado, cliente, demoras e incidentes (PostgreSQL + MongoDB)\n"
                    + " [9]  Tiempos maximos y minimos de envio por cliente        (PostgreSQL)\n"
                    + " [10] Tiempos promedio de entrega                           (PostgreSQL)\n"
                    + " [11] Promedio de incidentes por pais / estado / cliente    (PostgreSQL + MongoDB)\n"
                    + " [12] Costos por tipo de transporte                         (PostgreSQL)\n"
                    + " [13] Gasto mensual por cliente                             (PostgreSQL)\n"
                    + " [0]  Volver");
            try {
                String opcion = read(scanner, "Seleccione una opcion: ");
                if (DESCRIPCIONES_ANALITICA.containsKey(opcion)) {
                    ConsoleUtils.printInfo(DESCRIPCIONES_ANALITICA.get(opcion));
                }
                switch (opcion) {
                    case "1" -> reporteRankingClientes(scanner, analitica);
                    case "2" -> reporteRankingRutas(scanner, analitica);
                    case "3" -> reporteAnomaliasTemperatura(scanner, analitica);
                    case "4" -> menuRedRelaciones(scanner, red);
                    case "5" -> reporteDesempeno(scanner, analitica);
                    case "6" -> prediccionAtrasos(scanner, prediccion);
                    case "7" -> reporteRiesgoTramos(scanner, analitica);
                    case "8" -> reporteEnvios(scanner, reportes);
                    case "9" -> reporteTiemposPorCliente(scanner, reportes);
                    case "10" -> reporteTiemposPromedio(scanner, reportes);
                    case "11" -> reportePromedioIncidentes(scanner, reportes);
                    case "12" -> reporteCostosTransporte(scanner, reportes);
                    case "13" -> reporteGastoMensual(scanner, reportes);
                    case "0" -> volver = true;
                    default -> ConsoleUtils.printError("Opcion no valida.");
                }
            } catch (RuntimeException e) {
                ConsoleUtils.printError(messageOf(e));
            }
        }
    }

    private PeriodoConsulta readPeriodo(Scanner scanner, String referencia) {
        System.out.println("Período por " + referencia + " (vacío = sin límite).");
        LocalDate desde = readDate(scanner, "Desde (AAAA-MM-DD): ", null);
        LocalDate hasta = readDate(scanner, "Hasta (AAAA-MM-DD): ", null);
        return new PeriodoConsulta(desde, hasta);
    }

    private void reporteRankingClientes(Scanner scanner, AnaliticaService analitica) {
        PeriodoConsulta periodo = readPeriodo(scanner, "fecha de creación del envío");
        CriterioVolumen criterio = CriterioVolumen.valueOf(
                chooseValue(scanner, "Ordenar por", values(CriterioVolumen.values()), "PESO"));
        int limite = readInt(scanner, "Cantidad de posiciones: ", "10");
        List<RankingClienteVolumen> ranking = analitica.rankingClientesPorVolumen(periodo, criterio, limite);
        ConsoleUtils.printSubHeader("RANKING DE CLIENTES POR " + criterio + " | " + periodo.descripcion());
        ConsoleUtils.printTable(List.of("#", "Cliente", "Razón social", "Envíos", "Contenedores", "Peso (kg)", "Volumen (m3)"),
                ranking.stream().map(r -> fila(String.valueOf(r.posicion()), String.valueOf(r.idCliente()),
                        r.razonSocial(), String.valueOf(r.envios()), String.valueOf(r.contenedores()),
                        texto(r.pesoTotal()), texto(r.volumenTotal()))).toList());
    }

    private void reporteTiemposPorCliente(Scanner scanner, ReportesService reportes) {
        PeriodoConsulta periodo = readPeriodo(scanner, "fecha de entrega real");
        List<TiempoEnvioCliente> filas = reportes.tiemposPorCliente(periodo);
        ConsoleUtils.printSubHeader("TIEMPOS DE ENVIO POR CLIENTE (días despacho -> entrega) | " + periodo.descripcion());
        ConsoleUtils.printTable(List.of("Cliente", "Razón social", "Entregados", "Mínimo", "Máximo", "Promedio",
                        "Más rápido", "Más lento"),
                filas.stream().map(r -> fila(String.valueOf(r.idCliente()), r.razonSocial(),
                        String.valueOf(r.entregados()), texto(r.minimoDias()), texto(r.maximoDias()),
                        texto(r.promedioDias()), r.envioMasRapido(), r.envioMasLento())).toList());
    }

    private void reporteTiemposPromedio(Scanner scanner, ReportesService reportes) {
        PeriodoConsulta periodo = readPeriodo(scanner, "fecha de entrega real");
        AgrupacionTiempo agrupacion = AgrupacionTiempo.valueOf(
                chooseValue(scanner, "Agrupar por", values(AgrupacionTiempo.values()), "GLOBAL"));
        List<TiempoPromedioEntrega> filas = reportes.tiemposPromedioEntrega(periodo, agrupacion);
        ConsoleUtils.printSubHeader("TIEMPOS PROMEDIO DE ENTREGA POR " + agrupacion.etiqueta().toUpperCase()
                + " | " + periodo.descripcion());
        ConsoleUtils.printTable(List.of(agrupacion.etiqueta(), "Entregados", "Promedio (días)",
                        "Demora prom. (días)", "Atrasados", "% atrasados"),
                filas.stream().map(r -> fila(r.grupo(), String.valueOf(r.entregados()),
                        texto(r.promedioDias()), texto(r.demoraPromedioDias()), String.valueOf(r.atrasados()),
                        texto(r.porcentajeAtrasados()) + "%")).toList());
    }

    private void reporteCostosTransporte(Scanner scanner, ReportesService reportes) {
        PeriodoConsulta periodo = readPeriodo(scanner, "fecha de creación del envío");
        List<CostoTransporte> filas = reportes.costosPorTipoTransporte(periodo);
        ConsoleUtils.printSubHeader("COSTOS POR TIPO DE TRANSPORTE | " + periodo.descripcion());
        ConsoleUtils.printTable(List.of("Medio", "Tramos", "Costo total", "% del total", "Promedio", "Mínimo", "Máximo"),
                filas.stream().map(r -> fila(r.medioTransporte(), String.valueOf(r.tramos()),
                        texto(r.costoTotal()), texto(r.porcentajeDelTotal()) + "%", texto(r.costoPromedio()),
                        texto(r.costoMinimo()), texto(r.costoMaximo()))).toList());
        BigDecimal total = filas.stream().map(CostoTransporte::costoTotal)
                .filter(java.util.Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
        if (!filas.isEmpty()) {
            System.out.println("  Costo total de tramos: " + total.toPlainString());
        }
    }

    private void reporteGastoMensual(Scanner scanner, ReportesService reportes) {
        PeriodoConsulta periodo = readPeriodo(scanner, "fecha de emisión de la factura");
        Integer idCliente = readNullableInt(scanner, "ID cliente (vacío = todos): ", null);
        List<GastoMensualCliente> filas = reportes.gastoMensualPorCliente(periodo, idCliente);
        ConsoleUtils.printSubHeader("GASTO MENSUAL POR CLIENTE | " + periodo.descripcion());
        ConsoleUtils.printTable(List.of("Cliente", "Razón social", "Período", "Facturas", "Total facturado"),
                filas.stream().map(r -> fila(String.valueOf(r.idCliente()), r.razonSocial(), r.periodo(),
                        String.valueOf(r.facturas()), texto(r.total()))).toList());
        java.util.Map<Integer, BigDecimal> totales = new java.util.LinkedHashMap<>();
        filas.forEach(r -> totales.merge(r.idCliente(), r.total() == null ? BigDecimal.ZERO : r.total(), BigDecimal::add));
        totales.forEach((cliente, total) ->
                System.out.println("  Total del cliente " + cliente + ": " + total.toPlainString()));
    }

    private void menuRedRelaciones(Scanner scanner, RedRelacionesService red) {
        boolean volver = false;
        while (!volver) {
            ConsoleUtils.printSubHeader("RED DE RELACIONES (Neo4j)");
            System.out.println(" [1] Operadores y proveedores de un cliente\n"
                    + " [2] Clientes de un operador o proveedor\n"
                    + " [3] Mapa completo cliente -> operadores y proveedores\n"
                    + " [4] Clientes conectados por operadores o proveedores en comun\n"
                    + " [0] Volver");
            try {
                switch (read(scanner, "Seleccione una opcion: ")) {
                    case "1" -> {
                        int idCliente = readInt(scanner, "ID cliente: ");
                        boolean cancelados = readSiNo(scanner, "¿Incluir envíos cancelados? [s/N]: ");
                        imprimirVinculos("TERCEROS DEL CLIENTE " + idCliente, "Tercero",
                                red.tercerosDeCliente(idCliente, cancelados));
                    }
                    case "2" -> {
                        int idTercero = readInt(scanner, "ID operador o proveedor: ");
                        boolean cancelados = readSiNo(scanner, "¿Incluir envíos cancelados? [s/N]: ");
                        imprimirVinculos("CLIENTES DEL TERCERO " + idTercero, "Cliente",
                                red.clientesDeTercero(idTercero, cancelados));
                    }
                    case "3" -> imprimirMapaRed(red.mapaPorCliente(
                            readSiNo(scanner, "¿Incluir envíos cancelados? [s/N]: ")));
                    case "4" -> {
                        RolTercero rol = RolTercero.valueOf(chooseValue(scanner, "Conectar por",
                                values(RolTercero.values()), "OPERADOR_LOGISTICO"));
                        boolean cancelados = readSiNo(scanner, "¿Incluir envíos cancelados? [s/N]: ");
                        List<ClientesConectados> pares = red.clientesConectados(rol, cancelados);
                        ConsoleUtils.printSubHeader("CLIENTES CONECTADOS POR " + rol.etiqueta().toUpperCase()
                                + " EN COMUN");
                        ConsoleUtils.printTable(List.of("Cliente A", "Cliente B", "En común", rol.etiqueta() + "(es)"),
                                pares.stream().map(c -> fila(c.idClienteA() + " - " + c.clienteA(),
                                        c.idClienteB() + " - " + c.clienteB(),
                                        String.valueOf(c.tercerosEnComun().size()),
                                        String.join(", ", c.tercerosEnComun()))).toList());
                        System.out.println("  Camino: Cliente -> Envio -> Tramo -> Tercero <- Tramo <- Envio <- Cliente.");
                    }
                    case "0" -> volver = true;
                    default -> ConsoleUtils.printError("Opcion no valida.");
                }
            } catch (RuntimeException e) {
                ConsoleUtils.printError(messageOf(e));
            }
        }
    }

    private void imprimirVinculos(String titulo, String columna, List<VinculoRed> vinculos) {
        ConsoleUtils.printSubHeader(titulo);
        if (vinculos.isEmpty()) {
            ConsoleUtils.printInfo("No hay relaciones en Neo4j para ese ID. Verifique el ID o que el envío esté proyectado.");
            return;
        }
        ConsoleUtils.printTable(List.of(columna, "Rol", "Envíos", "Tramos", "Envíos compartidos"),
                vinculos.stream().map(v -> fila(v.id() + " - " + v.nombre(), v.rol().etiqueta(),
                        String.valueOf(v.envios()), String.valueOf(v.tramos()),
                        String.join(", ", v.idsEnvio()))).toList());
    }

    private void imprimirMapaRed(Map<String, List<RelacionClienteTercero>> mapa) {
        ConsoleUtils.printSubHeader("MAPA DE LA RED: CLIENTE -> OPERADORES Y PROVEEDORES");
        if (mapa.isEmpty()) {
            ConsoleUtils.printInfo("No hay envíos con tramos proyectados en Neo4j.");
            return;
        }
        mapa.forEach((cliente, relaciones) -> {
            System.out.println("  " + cliente);
            for (RolTercero rol : RolTercero.values()) {
                String terceros = relaciones.stream().filter(r -> r.rol() == rol)
                        .map(r -> r.idTercero() + " - " + r.tercero() + " (" + r.envios() + " env.)")
                        .collect(java.util.stream.Collectors.joining(", "));
                if (!terceros.isEmpty()) {
                    System.out.println("     " + rol.etiqueta() + ": " + terceros);
                }
            }
        });
    }

    private void prediccionAtrasos(Scanner scanner, PrediccionService prediccion) {
        List<String> niveles = new java.util.ArrayList<>(List.of("TODOS"));
        niveles.addAll(values(NivelRiesgo.values()));
        String nivel = chooseValue(scanner, "Nivel mínimo de riesgo a mostrar", niveles, "TODOS");

        List<PrediccionAtraso> calculadas = prediccion.calcularYGuardar();
        ConsoleUtils.printSubHeader("PREDICCION DE ATRASOS POR ENVIO (modelo " + PrediccionAtraso.MODELO + ")");
        if (calculadas.isEmpty()) {
            ConsoleUtils.printInfo("No hay envíos activos para predecir.");
        } else {
            List<ReportePrediccionFila> filas = prediccion.reportePredictivo(
                    "TODOS".equals(nivel) ? null : NivelRiesgo.valueOf(nivel), true);
            imprimirPredicciones(filas, true);
            ConsoleUtils.printSuccess(calculadas.size() + " predicción(es) recalculada(s) y guardada(s) en MongoDB"
                    + " (PrediccionesRiesgo).");
        }
        System.out.println("  probabilidad = 0,7 x tasa histórica de atraso (cliente+país, o país si hay menos de 2 casos)");
        System.out.println("               + 0,3 x riesgo operativo (0,2 por incidente sin resolver, máx. 1).");
        System.out.println("  Envíos ya demorados: probabilidad 1. Niveles: BAJO < 0,30 <= MEDIO < 0,60 <= ALTO.");

        ConsoleUtils.printSubHeader("BASE DE LA PREDICCION: PATRONES DE ATRASO CLIENTE -> PAIS"
                + " (al menos 2 entregas, tasa >= 50%)");
        List<HistorialAtraso> patrones = prediccion.patronesDeAtraso(2, new BigDecimal("0.50"));
        ConsoleUtils.printTable(List.of("Cliente", "País de destino", "Entregados", "Atrasados", "Tasa"),
                patrones.stream().map(h -> fila(h.idCliente() + " - " + h.razonSocial(), h.destinoPais(),
                        String.valueOf(h.entregados()), String.valueOf(h.atrasados()),
                        h.tasa().multiply(BigDecimal.valueOf(100)).stripTrailingZeros().toPlainString() + "%")).toList());
    }

    private void reporteRiesgoTramos(Scanner scanner, AnaliticaService analitica) {
        PeriodoConsulta periodo = readPeriodo(scanner, "fecha de creación del envío");
        ResultadoRiesgoTramos resultado = analitica.riesgoPorTramo(periodo);
        ConsoleUtils.printSubHeader("RIESGOS POR TRAMO (país de origen -> país de destino) | " + periodo.descripcion());
        if (resultado.filas().isEmpty()) {
            ConsoleUtils.printInfo("No hay tramos de envíos en el período.");
            return;
        }
        List<RiesgoTramo> filas = resultado.filas();
        ConsoleUtils.printTable(List.of("#", "Tramo", "Tramos", "Iniciados", "Atrasados", "% atraso", "Alertas",
                        "Alertas activas", "Incidentes", "Incid. sin resolver", "Graves", "Puntaje", "Nivel"),
                java.util.stream.IntStream.range(0, filas.size()).mapToObj(i -> {
                    RiesgoTramo r = filas.get(i);
                    return fila(String.valueOf(i + 1), r.ruta(), String.valueOf(r.tramos()),
                            String.valueOf(r.iniciados()), String.valueOf(r.atrasados()),
                            r.tasaAtraso().multiply(BigDecimal.valueOf(100)).stripTrailingZeros().toPlainString() + "%",
                            String.valueOf(r.alertas()), String.valueOf(r.alertasActivas()),
                            String.valueOf(r.incidentes()), String.valueOf(r.incidentesSinResolver()),
                            String.valueOf(r.eventosGraves()), texto(r.puntaje()), r.nivel().name());
                }).toList());
        System.out.println("  Atrasado = llegó después de lo estimado o sigue en viaje con la llegada vencida.");
        System.out.println("  Cada alerta o incidente se atribuye al tramo de su envío en viaje en esa fecha.");
        System.out.println("  puntaje = 0,6 x tasa de atraso + 0,4 x min(1, eventos graves por tramo iniciado)."
                + " Niveles: BAJO < 0,30 <= MEDIO < 0,60 <= ALTO.");
        if (resultado.eventosSinTramo() > 0) {
            ConsoleUtils.printInfo(resultado.eventosSinTramo() + " alerta(s) o incidente(s) ocurrieron fuera de"
                    + " un tramo en viaje (antes de salir, en un transbordo o tras llegar) y no se atribuyen.");
        }
        while (true) {
            String eleccion = read(scanner, "Número de tramo para ver sus alertas e incidentes (vacío = volver): ", null);
            if (eleccion == null || eleccion.isBlank()) {
                return;
            }
            int posicion;
            try {
                posicion = Integer.parseInt(eleccion.trim());
            } catch (NumberFormatException e) {
                ConsoleUtils.printError("Ingrese un número de la tabla.");
                continue;
            }
            if (posicion < 1 || posicion > filas.size()) {
                ConsoleUtils.printError("Número fuera de rango.");
                continue;
            }
            String ruta = filas.get(posicion - 1).ruta();
            List<EventoTramo> eventos = resultado.eventos().stream().filter(e -> e.ruta().equals(ruta)).toList();
            ConsoleUtils.printSubHeader("ALERTAS E INCIDENTES DEL TRAMO " + ruta);
            if (eventos.isEmpty()) {
                ConsoleUtils.printInfo("No hubo alertas ni incidentes en este tramo.");
                continue;
            }
            ConsoleUtils.printTable(List.of("Fecha", "Tramo", "Envío", "Clase", "Tipo", "Severidad", "Estado", "Detalle"),
                    eventos.stream().map(e -> fila(
                            e.evento().fecha() == null ? null : e.evento().fecha().toString().replace('T', ' '),
                            e.idTramo(), e.evento().idEnvio(), e.evento().clase().name(), e.evento().tipo(),
                            e.evento().severidad(), e.evento().estado(), e.evento().detalle())).toList());
        }
    }

    private void imprimirPredicciones(List<ReportePrediccionFila> filas, boolean conEstadoActual) {
        List<String> columnas = new java.util.ArrayList<>(List.of("Envío", "Cliente", "Destino", "Base histórica",
                "Casos", "Atrasos", "Riesgo hist.", "Incid. sin resolver", "Riesgo oper.", "Probabilidad", "Nivel"));
        if (conEstadoActual) {
            columnas.addAll(List.of("Estado actual", "Entrega plan.", "Calculada"));
        }
        ConsoleUtils.printTable(columnas, filas.stream().map(f -> {
            PrediccionAtraso p = f.prediccion();
            List<String> celdas = new java.util.ArrayList<>(fila(p.idEnvio(),
                    f.envio() == null ? String.valueOf(p.idCliente()) : p.idCliente() + " - " + f.envio().razonSocial(),
                    p.destinoPais(), p.base().name(), String.valueOf(p.casosHistoricos()),
                    String.valueOf(p.atrasosHistoricos()), texto(p.riesgoHistorico()),
                    String.valueOf(p.incidentesSinResolver()), texto(p.riesgoOperativo()),
                    texto(p.probabilidad()), p.nivel().name()));
            if (conEstadoActual) {
                celdas.add(f.envio() == null ? "(no existe)" : f.envio().estado());
                celdas.add(f.envio() == null || f.envio().entregaPlanificada() == null ? null
                        : f.envio().entregaPlanificada().toLocalDate().toString());
                celdas.add(p.fechaCalculo().toString().replace('T', ' '));
            }
            return celdas;
        }).toList());
    }

    private void reporteDesempeno(Scanner scanner, AnaliticaService analitica) {
        PeriodoConsulta periodo = readPeriodo(scanner, "fecha de llegada real del tramo");
        List<String> roles = new java.util.ArrayList<>(List.of("AMBOS"));
        roles.addAll(values(RolTercero.values()));
        String rolElegido = chooseValue(scanner, "Rol", roles, "AMBOS");
        RolTercero rol = "AMBOS".equals(rolElegido) ? null : RolTercero.valueOf(rolElegido);
        boolean porMes = readSiNo(scanner, "¿Detallar por mes? [s/N]: ");
        ResultadoDesempeno resultado = analitica.desempenoHistorico(periodo, rol, porMes);
        ConsoleUtils.printSubHeader("DESEMPENO HISTORICO" + (rol == null ? "" : " DE " + rol.etiqueta().toUpperCase())
                + (porMes ? " POR MES" : "") + " | " + periodo.descripcion());
        ConsoleUtils.printTable(List.of("Tercero", "Rol", "Período", "Tramos", "A tiempo", "% a tiempo",
                        "Demora prom. (días)", "Costo total", "Incidentes", "Incid./tramo"),
                resultado.filas().stream().map(d -> fila(d.idTercero() + " - " + d.nombre(), d.rol().etiqueta(),
                        d.periodo(), String.valueOf(d.tramos()), String.valueOf(d.tramosATiempo()),
                        texto(d.porcentajeATiempo()) + "%", texto(d.demoraPromedioDias()), texto(d.costoTotal()),
                        String.valueOf(d.incidentes()), texto(d.incidentesPorTramo()))).toList());
        if (resultado.incidentesSinTramo() > 0) {
            ConsoleUtils.printInfo(resultado.incidentesSinTramo() + " incidente(s) de estos envíos ocurrieron en tramos "
                    + "todavía en curso, fuera del período o durante un transbordo, y no se atribuyen.");
        }
        System.out.println("  Un tramo está a tiempo si la llegada real no supera la estimada. Cada incidente se");
        System.out.println("  atribuye al tramo de su envío en curso a la fecha del incidente (operador y proveedor).");
    }

    private void reporteRankingRutas(Scanner scanner, AnaliticaService analitica) {
        PeriodoConsulta periodo = readPeriodo(scanner, "fecha de creación del envío");
        int limite = readInt(scanner, "Cantidad de posiciones: ", "10");
        List<RankingRutaIncidentes> ranking = analitica.rankingRutasPorIncidentes(periodo, limite);
        ConsoleUtils.printSubHeader("RANKING DE RUTAS POR INCIDENTES | " + periodo.descripcion());
        ConsoleUtils.printTable(List.of("#", "Ruta", "Envíos", "Con incidentes", "Incidentes", "Sin resolver",
                        "Graves", "Prom./envío"),
                ranking.stream().map(r -> fila(String.valueOf(r.posicion()), r.ruta(), String.valueOf(r.envios()),
                        String.valueOf(r.enviosConIncidentes()), String.valueOf(r.incidentes().total()),
                        String.valueOf(r.incidentes().sinResolver()), String.valueOf(r.incidentes().graves()),
                        texto(r.promedioPorEnvio()))).toList());
        ConteoIncidentes sinEnvio = analitica.incidentesSinEnvio();
        if (sinEnvio.total() > 0) {
            ConsoleUtils.printInfo(sinEnvio.total() + " incidente(s) sin envío asociado (contenedor sin asignar) "
                    + "no se incluyen en el ranking.");
        }
        System.out.println("  Sin resolver = ABIERTO o EN_TRATAMIENTO. Graves = severidad ALTA o CRITICA.");
    }

    private void reporteAnomaliasTemperatura(Scanner scanner, AnaliticaService analitica) {
        PeriodoConsulta periodo = readPeriodo(scanner, "fecha de lectura");
        BigDecimal umbral = readDecimal(scanner, "Umbral de puntaje z (|z| mínimo): ", new BigDecimal("2.0"));
        int minimo = readInt(scanner, "Mínimo de lecturas por sensor: ", "5");
        List<AnomaliaTemperatura> anomalias = analitica.anomaliasTemperatura(periodo,
                umbral == null ? 2.0 : umbral.doubleValue(), minimo);
        ConsoleUtils.printSubHeader("ANOMALIAS DE TEMPERATURA (|z| >= " + (umbral == null ? "2.0" : umbral.toPlainString())
                + ") | " + periodo.descripcion());
        ConsoleUtils.printTable(List.of("Fecha", "Sensor", "Contenedor", "Tipo", "Envío", "Cliente",
                        "Temp. (C)", "Media", "Desvío", "z", "Alerta por regla"),
                anomalias.stream().map(a -> fila(
                        a.lectura().fecha() == null ? null : a.lectura().fecha().toString().replace('T', ' '),
                        a.lectura().idSensor(), a.lectura().idContenedor(), a.tipoContenedor(),
                        a.lectura().idEnvio(), a.envio() == null ? null : a.envio().razonSocial(),
                        decimal(a.lectura().temperatura()), decimal(a.lectura().media()),
                        decimal(a.lectura().desvio()), decimal(a.lectura().puntajeZ()),
                        a.alertadaPorRegla() ? "SI" : "NO")).toList());
        long sinAlerta = anomalias.stream().filter(a -> !a.alertadaPorRegla()).count();
        if (!anomalias.isEmpty()) {
            System.out.println("  Anomalías no detectadas por las reglas de umbral fijo: " + sinAlerta);
        }
        System.out.println("  z = (temperatura - media del sensor) / desvío del sensor en el período.");
    }

    private void reporteEnvios(Scanner scanner, ReportesService reportes) {
        PeriodoConsulta periodo = readPeriodo(scanner, "fecha de creación del envío");
        String pais = read(scanner, "País de destino (vacío = todos): ", null);
        List<String> estados = new java.util.ArrayList<>(List.of("TODOS"));
        estados.addAll(values(EstadoEnvio.values()));
        String estado = chooseValue(scanner, "Estado", estados, "TODOS");
        Integer idCliente = readNullableInt(scanner, "ID cliente (vacío = todos): ", null);
        boolean soloDemorados = readSiNo(scanner, "¿Solo envíos demorados? [s/N]: ");
        boolean soloIncidentes = readSiNo(scanner, "¿Solo envíos con incidentes sin resolver? [s/N]: ");
        List<ReporteEnvioFila> filas = reportes.reporteEnvios(new FiltroEnvios(periodo, pais,
                "TODOS".equals(estado) ? null : estado, idCliente, soloDemorados, soloIncidentes));
        ConsoleUtils.printSubHeader("REPORTE DE ENVIOS | " + periodo.descripcion()
                + (pais == null ? "" : " | destino " + pais) + ("TODOS".equals(estado) ? "" : " | " + estado)
                + (idCliente == null ? "" : " | cliente " + idCliente)
                + (soloDemorados ? " | solo demorados" : "") + (soloIncidentes ? " | con incidentes sin resolver" : ""));
        ConsoleUtils.printTable(List.of("Envío", "Cliente", "Ruta", "Estado", "Prioridad", "Entrega plan.",
                        "Atraso (días)", "Incidentes", "Sin resolver"),
                filas.stream().map(f -> fila(f.envio().idEnvio(), f.envio().idCliente() + " - " + f.envio().razonSocial(),
                        f.envio().ruta(), f.envio().estado(), f.envio().prioridad(),
                        f.envio().entregaPlanificada() == null ? null : f.envio().entregaPlanificada().toLocalDate().toString(),
                        texto(f.envio().diasAtraso()), String.valueOf(f.incidentes().total()),
                        String.valueOf(f.incidentes().sinResolver()))).toList());
        if (!filas.isEmpty()) {
            System.out.printf("  Envíos: %d | demorados: %d | con incidentes: %d | con incidentes sin resolver: %d%n",
                    filas.size(), filas.stream().filter(f -> f.envio().demorado()).count(),
                    filas.stream().filter(f -> f.incidentes().total() > 0).count(),
                    filas.stream().filter(f -> f.incidentes().sinResolver() > 0).count());
        }
        System.out.println("  Demorado = estado DEMORADO, entregado después de lo planificado o activo con la entrega vencida.");
    }

    private void reportePromedioIncidentes(Scanner scanner, ReportesService reportes) {
        PeriodoConsulta periodo = readPeriodo(scanner, "fecha de creación del envío");
        DimensionIncidentes dimension = DimensionIncidentes.valueOf(
                chooseValue(scanner, "Agrupar por", values(DimensionIncidentes.values()), "PAIS_DESTINO"));
        List<PromedioIncidentes> filas = reportes.promedioIncidentes(periodo, dimension);
        ConsoleUtils.printSubHeader("PROMEDIO DE INCIDENTES POR " + dimension.etiqueta().toUpperCase()
                + " | " + periodo.descripcion());
        ConsoleUtils.printTable(List.of(dimension.etiqueta(), "Envíos", "Con incidentes", "Incidentes",
                        "Sin resolver", "Graves", "Prom./envío"),
                filas.stream().map(r -> fila(r.grupo(), String.valueOf(r.envios()),
                        String.valueOf(r.enviosConIncidentes()), String.valueOf(r.incidentes().total()),
                        String.valueOf(r.incidentes().sinResolver()), String.valueOf(r.incidentes().graves()),
                        texto(r.promedioPorEnvio()))).toList());
        System.out.println("  El promedio incluye en el denominador los envíos sin incidentes.");
    }

    private boolean readSiNo(Scanner scanner, String prompt) {
        String answer = read(scanner, prompt, null);
        return answer != null && (answer.equalsIgnoreCase("s") || answer.equalsIgnoreCase("si")
                || answer.equalsIgnoreCase("sí"));
    }

    private static String decimal(double value) {
        return Double.isNaN(value) ? null : String.format(java.util.Locale.ROOT, "%.2f", value);
    }

    /** Fila de tabla que admite celdas nulas (List.of no las acepta). */
    private static List<String> fila(String... celdas) {
        return java.util.Arrays.asList(celdas);
    }

    private static String texto(BigDecimal value) {
        return value == null ? null : value.toPlainString();
    }

    private void menuMensajeria(Scanner scanner, MensajeriaService mensajeria) {
        boolean volver = false;
        while (!volver) {
            ConsoleUtils.printHeader("MENSAJERIA");
            System.out.println(" [1] Conversaciones existentes\n [2] Abrir conversacion (ver historial y escribir)"
                    + "\n [3] Envio masivo (a todos los clientes, proveedores u operadores)\n [0] Volver");
            try {
                switch (read(scanner, "Seleccione una opcion: ")) {
                    case "1" -> {
                        List<ResumenConversacion> conversaciones = mensajeria.conversaciones();
                        ConsoleUtils.printTable(List.of("Parte", "ID", "Nombre", "Mensajes", "Último", "Último mensaje"),
                                conversaciones.stream().map(c -> fila(c.tipoParte().etiqueta(), String.valueOf(c.idParte()),
                                        c.nombre(), String.valueOf(c.mensajes()), fechaMensaje(c.ultimoMensaje()),
                                        (c.ultimaDireccion() == Direccion.ENVIADO ? "Empresa: " : "Parte: ")
                                                + recortar(c.ultimoTexto(), 60))).toList());
                    }
                    case "2" -> abrirConversacion(scanner, mensajeria);
                    case "3" -> envioMasivo(scanner, mensajeria);
                    case "0" -> volver = true;
                    default -> ConsoleUtils.printError("Opcion no valida.");
                }
            } catch (RuntimeException e) {
                ConsoleUtils.printError(messageOf(e));
            }
        }
    }

    private void abrirConversacion(Scanner scanner, MensajeriaService mensajeria) {
        TipoParte tipo = TipoParte.valueOf(chooseValue(scanner, "Tipo de parte", values(TipoParte.values()), null));
        List<Parte> partes = mensajeria.partesActivas(tipo);
        if (partes.isEmpty()) {
            ConsoleUtils.printInfo("No hay partes activas de tipo " + tipo.etiqueta() + ".");
            return;
        }
        partes.forEach(p -> System.out.println("  " + p.id() + " - " + p.nombre()));
        Parte parte = mensajeria.parte(tipo, readInt(scanner, "ID: "));
        ConsoleUtils.printSubHeader("CONVERSACION CON " + parte.descripcion().toUpperCase());
        List<MensajeChat> historial = mensajeria.conversacion(tipo, parte.id());
        if (historial.isEmpty()) {
            ConsoleUtils.printInfo("Todavía no hay mensajes con esta parte.");
        }
        historial.forEach(m -> imprimirMensaje(m, parte));
        while (true) {
            String texto = read(scanner, "Mensaje (vacío = volver): ", null);
            if (texto == null || texto.isBlank()) {
                return;
            }
            try {
                imprimirMensaje(mensajeria.enviar(tipo, parte.id(), texto), parte);
            } catch (RuntimeException e) {
                ConsoleUtils.printError(messageOf(e));
            }
        }
    }

    private void envioMasivo(Scanner scanner, MensajeriaService mensajeria) {
        List<String> opciones = new java.util.ArrayList<>(values(TipoParte.values()));
        opciones.add("TODOS");
        String elegido = chooseValue(scanner, "Destinatarios", opciones, null);
        java.util.Set<TipoParte> tipos = elegido.equals("TODOS")
                ? java.util.EnumSet.allOf(TipoParte.class) : java.util.EnumSet.of(TipoParte.valueOf(elegido));
        int destinatarios = 0;
        for (TipoParte tipo : tipos) {
            int activos = mensajeria.partesActivas(tipo).size();
            System.out.println("  " + tipo.etiqueta() + ": " + activos + " activo(s)");
            destinatarios += activos;
        }
        if (destinatarios == 0) {
            ConsoleUtils.printInfo("No hay destinatarios activos.");
            return;
        }
        String texto = read(scanner, "Mensaje (vacío = cancelar): ", null);
        if (texto == null || texto.isBlank()) {
            return;
        }
        String confirma = read(scanner, "¿Enviar a " + destinatarios + " destinatario(s)? (S/N): ", "N");
        if (!confirma.trim().equalsIgnoreCase("S")) {
            ConsoleUtils.printInfo("Envío cancelado.");
            return;
        }
        List<MensajeChat> enviados = mensajeria.enviarATodos(tipos, texto);
        ConsoleUtils.printSuccess("Mensaje enviado a " + enviados.size() + " destinatario(s).");
    }

    private void imprimirMensaje(MensajeChat m, Parte parte) {
        String autor = m.direccion() == Direccion.ENVIADO ? "Empresa" : parte.nombre();
        System.out.println("  [" + fechaMensaje(m.fecha()) + "] " + autor + ": " + m.texto());
    }

    private static String fechaMensaje(LocalDateTime fecha) {
        return fecha == null ? null : fecha.toString().replace('T', ' ').substring(0, 16);
    }

    private static String recortar(String texto, int maximo) {
        return texto == null || texto.length() <= maximo ? texto : texto.substring(0, maximo - 3) + "...";
    }

    private void menuFinanzas(Scanner scanner, FinanzasService finanzas) {
        boolean back = false;
        while (!back) {
            ConsoleUtils.printHeader("CUENTAS CORRIENTES Y FINANZAS");
            System.out.println(" Saldos desde el punto de vista de la empresa: + a favor (nos deben), - en contra (debemos).");
            System.out.println(" [1] Listar cuentas corrientes\n [2] Ver mi cuenta corriente\n" +
                    " [3] Ver movimientos de una cuenta\n [4] Registrar cobro de un cliente\n" +
                    " [5] Registrar pago a proveedor/operador\n [6] Cierre mensual de proveedores y operadores\n" +
                    " [0] Volver");
            try {
                switch (read(scanner, "Seleccione una opcion: ")) {
                    case "1" -> listarCuentas(finanzas);
                    case "2" -> mostrarCuentaPropia(finanzas);
                    case "3" -> mostrarMovimientos(readInt(scanner, "ID de cuenta corriente: "), finanzas);
                    case "4" -> registrarCobro(scanner, finanzas);
                    case "5" -> registrarPagoTercero(scanner, finanzas);
                    case "6" -> {
                        LocalDate desde = readDate(scanner, "Desde (AAAA-MM-DD): ", LocalDate.now().withDayOfMonth(1));
                        LocalDate hasta = readDate(scanner, "Hasta (AAAA-MM-DD): ",
                                LocalDate.now().withDayOfMonth(LocalDate.now().lengthOfMonth()));
                        mostrarCierreMensual(finanzas, desde, hasta);
                    }
                    case "0" -> back = true;
                    default -> ConsoleUtils.printError("Opcion no valida.");
                }
            } catch (RuntimeException e) {
                ConsoleUtils.printError(messageOf(e));
            }
        }
    }

    private void registrarCobro(Scanner scanner, FinanzasService finanzas) {
        int cliente = readInt(scanner, "ID del cliente: ");
        List<FacturaPendiente> facturas = finanzas.facturasPendientes(cliente);
        if (facturas.isEmpty()) {
            ConsoleUtils.printInfo("El cliente no tiene facturas pendientes de cobro.");
        } else {
            ConsoleUtils.printSubHeader("FACTURAS PENDIENTES DEL CLIENTE " + cliente);
            ConsoleUtils.printTable(List.of("Factura", "Emisión", "Envío", "Importe", "Cobrado", "Pendiente"),
                    facturas.stream().map(f -> fila(String.valueOf(f.idFactura()), f.fechaEmision().toString(),
                            f.idEnvio(), texto(f.importe()), texto(f.cobrado()), texto(f.pendiente()))).toList());
        }
        Pago cobro = new Pago();
        cobro.setIdTercero(cliente);
        cobro.setTipoPago("COBRO");
        cobro.setIdFactura(readNullableInt(scanner, "ID de factura a imputar (vacío = a cuenta): ", null));
        cobro.setFechaPago(readDate(scanner, "Fecha del cobro (AAAA-MM-DD): ", LocalDate.now()));
        cobro.setMonto(new BigDecimal(read(scanner, "Monto: ")));
        cobro.setMedioPago(read(scanner, "Medio de pago: "));
        finanzas.registrarCobro(cobro);
        ConsoleUtils.printSuccess("Cobro registrado correctamente.");
    }

    private void registrarPagoTercero(Scanner scanner, FinanzasService finanzas) {
        String tipo = chooseValue(scanner, "Tipo de tercero", List.of("PROVEEDOR", "OPERADOR_LOGISTICO"), null);
        Pago pago = new Pago();
        pago.setIdTercero(readInt(scanner, "ID del " + ("PROVEEDOR".equals(tipo) ? "proveedor" : "operador") + ": "));
        pago.setTipoPago("PAGO");
        pago.setFechaPago(readDate(scanner, "Fecha del pago (AAAA-MM-DD): ", LocalDate.now()));
        pago.setMonto(new BigDecimal(read(scanner, "Monto: ")));
        pago.setMedioPago(read(scanner, "Medio de pago: "));
        finanzas.registrarPago(pago, tipo);
        ConsoleUtils.printSuccess("Pago registrado correctamente.");
    }

    private void menuMonitoreo(Scanner scanner, SimuladorIoTService simulador,
                               AbmReglasMonitoreoService reglas, MonitoreoService monitoreo,
                               SeguimientoService seguimiento) {
        boolean volver = false;
        while (!volver) {
            ConsoleUtils.printHeader("MONITOREO E IOT");
            System.out.println(" Alertas: las generan las reglas al evaluar las lecturas."
                    + "\n Incidentes: los genera una lectura que informa un sensor en ERROR o INACTIVO.");
            System.out.println(" [1] Simular lecturas de los sensores\n [2] ABM reglas de monitoreo\n" +
                    " [3] Procesar lecturas (alertas por reglas, incidentes por falla de sensor)\n" +
                    " [4] Gestionar alertas activas (ver y resolver)\n" +
                    " [5] Gestionar incidentes sin resolver\n [6] Consultas por contenedor\n" +
                    " [7] Seguimiento de envio por tramos (PostgreSQL + MongoDB)\n [0] Volver");
            try {
                switch (read(scanner, "Seleccione una opcion: ")) {
                    case "1" -> {
                        int cantidad = readInt(scanner, "Cantidad de lecturas por sensor: ");
                        SimuladorIoTService.SimulationResult result = simulador.generar(cantidad);
                        ConsoleUtils.printSuccess(String.format(
                                "Se generaron %d lecturas para %d sensores (%d con falla). Alertas: %d. Incidentes: %d.",
                                result.lecturasGeneradas(), result.sensores(), result.sensoresConFalla(),
                                result.alertasGeneradas(), result.incidentesGenerados()));
                    }
                    case "2" -> menuReglas(scanner, reglas);
                    case "3" -> {
                        MonitoreoService.ProcessingResult result = monitoreo.procesarLecturas();
                        ConsoleUtils.printSuccess(String.format(
                                "Alertas nuevas: %d. Incidentes nuevos: %d. Alertas activas: %d. Incidentes sin resolver: %d.",
                                result.alertasGeneradas(), result.incidentesGenerados(),
                                monitoreo.alertasActivas().size(), monitoreo.incidentesActivos().size()));
                    }
                    case "4" -> gestionarAlertas(scanner, monitoreo);
                    case "5" -> gestionarIncidentes(scanner, monitoreo);
                    case "6" -> menuConsultasMonitoreo(scanner, monitoreo);
                    case "7" -> seguimientoEnvio(scanner, seguimiento);
                    case "0" -> volver = true;
                    default -> ConsoleUtils.printError("Opcion no valida.");
                }
            } catch (RuntimeException e) {
                ConsoleUtils.printError(messageOf(e));
            }
        }
    }

    private void seguimientoEnvio(Scanner scanner, SeguimientoService seguimiento) {
        List<EnvioResumen> envios = seguimiento.listarEnvios();
        if (envios.isEmpty()) {
            ConsoleUtils.printInfo("No hay envíos registrados.");
            return;
        }
        ConsoleUtils.printSubHeader("ENVÍOS");
        ConsoleUtils.printTable(List.of("#", "ID envío", "Cliente", "Ruta", "Estado", "Creación"),
                java.util.stream.IntStream.range(0, envios.size()).mapToObj(i -> {
                    EnvioResumen e = envios.get(i);
                    return fila(String.valueOf(i + 1), e.idEnvio(), e.idCliente() + " - " + e.razonSocial(),
                            e.ruta(), e.estado(), e.fechaCreacion() == null ? "-" : e.fechaCreacion().toString());
                }).toList());
        String eleccion = read(scanner, "Número o ID del envío (vacío para volver): ");
        if (eleccion == null || eleccion.isBlank()) {
            return;
        }
        String id = eleccion.trim();
        if (id.matches("\\d+")) {
            int posicion = Integer.parseInt(id);
            if (posicion >= 1 && posicion <= envios.size()) {
                id = envios.get(posicion - 1).idEnvio();
            }
        }
        SeguimientoEnvio seguido = seguimiento.seguir(id, LocalDateTime.now());
        EnvioResumen envio = seguido.envio();
        ConsoleUtils.printHeader("SEGUIMIENTO DEL ENVÍO " + envio.idEnvio());
        System.out.println("Cliente: " + envio.idCliente() + " - " + envio.razonSocial());
        System.out.println("Ruta: " + envio.ruta());
        System.out.println("Estado: " + envio.estado() + " | Entrega planificada: "
                + fechaHora(envio.entregaPlanificada()) + " | Entrega real: " + fechaHora(envio.entregaReal())
                + " | Atraso (días): " + (envio.diasAtraso() == null ? "-" : texto(envio.diasAtraso())));
        if (seguido.tramos().isEmpty()) {
            ConsoleUtils.printInfo("El envío no tiene tramos registrados.");
        } else {
            ConsoleUtils.printSubHeader("RECORRIDO POR TRAMOS");
            ConsoleUtils.printTable(List.of("Orden", "Medio", "Origen", "Destino", "Situación", "Estado (BD)",
                            "Operador", "Proveedor"),
                    seguido.tramos().stream().map(this::filaRecorrido).toList());
            ConsoleUtils.printSubHeader("TIEMPOS E INCIDENTES POR TRAMO");
            ConsoleUtils.printTable(List.of("Orden", "Salida plan.", "Salida real", "Llegada est.", "Llegada real",
                            "Demora (días)", "Incidentes"),
                    seguido.tramos().stream().map(this::filaTiempos).toList());
        }
        imprimirUbicacion(seguido);
        if (seguido.incidentesSinTramo() > 0) {
            ConsoleUtils.printInfo(seguido.incidentesSinTramo() + " incidente(s) del envío ocurrieron fuera de las "
                    + "ventanas de sus tramos (antes de la primera salida o después de la última llegada).");
        }
    }

    private List<String> filaRecorrido(SeguimientoTramo s) {
        TramoEnvio t = s.tramo();
        return fila(String.valueOf(t.orden()), t.medioTransporte(),
                t.origen() == null ? "(sin dato)" : t.origen(), t.destino() == null ? "(sin dato)" : t.destino(),
                etiquetaSituacion(s.situacion()), t.estado(),
                tercero(t.idOperador(), t.operador()), tercero(t.idProveedor(), t.proveedor()));
    }

    private List<String> filaTiempos(SeguimientoTramo s) {
        TramoEnvio t = s.tramo();
        return fila(String.valueOf(t.orden()), fechaHora(t.salidaPlanificada()), fechaHora(t.salidaReal()),
                fechaHora(t.llegadaEstimada()), fechaHora(t.llegadaReal()),
                s.demora() == null ? "-" : texto(s.demora()), String.valueOf(s.incidentes()));
    }

    private void imprimirUbicacion(SeguimientoEnvio seguido) {
        UbicacionGps gps = seguido.ultimaUbicacion();
        if (gps == null) {
            System.out.println("Sin lecturas GPS para este envío.");
            return;
        }
        String tramo = seguido.idTramoUbicacion() == null ? "ningún tramo con salida registrada"
                : seguido.tramos().stream().filter(s -> s.tramo().idTramo().equals(seguido.idTramoUbicacion()))
                        .findFirst().map(s -> "tramo " + s.tramo().orden() + " (" + s.tramo().medioTransporte() + ")")
                        .orElse(seguido.idTramoUbicacion());
        System.out.printf("Última posición GPS: lat %.6f, lon %.6f (%s) | contenedor %s | sensor %s | en %s%n",
                gps.latitud(), gps.longitud(), fechaHora(gps.fecha()),
                gps.idContenedor(), gps.idSensor(), tramo);
    }

    private static String tercero(Integer id, String nombre) {
        if (id == null) {
            return "-";
        }
        return nombre == null ? String.valueOf(id) : id + " - " + nombre;
    }

    private static String etiquetaSituacion(SituacionTramo situacion) {
        return switch (situacion) {
            case PENDIENTE -> "Pendiente";
            case EN_CURSO -> "En curso";
            case COMPLETADO -> "Completado";
        };
    }

    private static String fechaHora(LocalDateTime value) {
        return value == null ? "-" : value.format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
    }

    // ---------------------------------------------------------------------
    // Tablas de MongoDB: alertas, incidentes, lecturas y posiciones GPS
    // ---------------------------------------------------------------------

    private void imprimirAlertas(String titulo, List<org.bson.Document> alertas) {
        ConsoleUtils.printSubHeader(titulo);
        if (alertas.isEmpty()) {
            ConsoleUtils.printInfo("No hay alertas.");
            return;
        }
        ConsoleUtils.printTable(List.of("ID alerta", "Fecha", "Sensor", "Envío", "Condición", "Valor", "Severidad", "Estado"),
                alertas.stream().map(a -> fila(a.getString("id_alerta"), fechaMongo(a.getDate("fecha")),
                        a.getString("id_sensor"), a.getString("id_envio"),
                        a.get("variable") == null ? a.getString("tipo")
                                : a.get("variable") + " " + a.get("operador") + " " + numero(a.get("umbral")),
                        a.get("valor_observado") == null ? null
                                : numero(a.get("valor_observado")) + " " + java.util.Objects.toString(a.get("unidad"), ""),
                        a.getString("severidad"), a.getString("estado"))).toList());
    }

    private void imprimirIncidentes(String titulo, List<org.bson.Document> incidentes) {
        ConsoleUtils.printSubHeader(titulo);
        if (incidentes.isEmpty()) {
            ConsoleUtils.printInfo("No hay incidentes.");
            return;
        }
        ConsoleUtils.printTable(List.of("ID incidente", "Inicio", "Tipo", "Severidad", "Estado", "Sensor", "Envío", "Descripción"),
                incidentes.stream().map(i -> fila(i.getString("id_incidente"), fechaMongo(i.getDate("fecha_inicio")),
                        i.getString("tipo"), i.getString("severidad"), i.getString("estado"),
                        i.getString("id_sensor"), i.getString("id_envio"), i.getString("descripcion"))).toList());
    }

    private void imprimirLecturas(List<org.bson.Document> lecturas) {
        ConsoleUtils.printSubHeader("LECTURAS HISTÓRICAS");
        if (lecturas.isEmpty()) {
            ConsoleUtils.printInfo("No hay lecturas.");
            return;
        }
        ConsoleUtils.printTable(List.of("Fecha", "Sensor", "Tipo", "Estado sensor", "Temp. (C)", "Humedad (%)",
                        "Vibración", "Batería (%)", "Longitud", "Latitud", "Calidad", "Envío"),
                lecturas.stream().map(l -> {
                    org.bson.Document sensor = l.get("sensor", org.bson.Document.class);
                    List<?> coordenadas = coordenadas(l);
                    return fila(fechaMongo(l.getDate("fecha_y_hora")), l.getString("id_sensor"),
                            l.getString("tipo_sensor"), sensor == null ? null : sensor.getString("estado"),
                            numero(l.get("temperatura")), numero(l.get("humedad")), numero(l.get("vibracion")),
                            numero(l.get("nivel_de_bateria")),
                            coordenadas == null ? null : numero(coordenadas.get(0)),
                            coordenadas == null ? null : numero(coordenadas.get(1)),
                            l.getString("calidad"), l.getString("id_envio"));
                }).toList());
    }

    private void imprimirPosiciones(List<org.bson.Document> posiciones) {
        ConsoleUtils.printSubHeader("RECORRIDO: POSICIONES GPS EN ORDEN CRONOLÓGICO");
        if (posiciones.isEmpty()) {
            ConsoleUtils.printInfo("No hay lecturas de sensores GPS para este contenedor.");
            return;
        }
        ConsoleUtils.printTable(List.of("#", "Fecha", "Sensor", "Longitud", "Latitud", "Envío"),
                java.util.stream.IntStream.range(0, posiciones.size()).mapToObj(n -> {
                    org.bson.Document l = posiciones.get(n);
                    List<?> coordenadas = coordenadas(l);
                    return fila(String.valueOf(n + 1), fechaMongo(l.getDate("fecha_y_hora")), l.getString("id_sensor"),
                            coordenadas == null ? null : numero(coordenadas.get(0)),
                            coordenadas == null ? null : numero(coordenadas.get(1)), l.getString("id_envio"));
                }).toList());
    }

    private static List<?> coordenadas(org.bson.Document lectura) {
        Object posicion = lectura.get("posicion_gps");
        if (posicion instanceof org.bson.Document punto && punto.get("coordinates") instanceof List<?> lista
                && lista.size() == 2) {
            return lista;
        }
        return null;
    }

    private static String fechaMongo(java.util.Date fecha) {
        return fecha == null ? null : fechaHora(Fechas.local(fecha));
    }

    /** Número sin decimales innecesarios (12.0 -> 12, 4.37 -> 4.37). */
    private static String numero(Object value) {
        if (value instanceof Number n) {
            return new BigDecimal(n.toString()).stripTrailingZeros().toPlainString();
        }
        return value == null ? null : value.toString();
    }

    // ---------------------------------------------------------------------
    // Tablas de datos relacionales (antes se imprimía el toString de cada objeto)
    // ---------------------------------------------------------------------

    private void imprimirClientes(List<Cliente> clientes) {
        ConsoleUtils.printSubHeader("CLIENTES");
        if (clientes.isEmpty()) {
            ConsoleUtils.printInfo("No hay registros.");
            return;
        }
        ConsoleUtils.printTable(List.of("ID", "Razón social", "Persona", "CUIT", "Email", "Teléfono", "País", "Estado"),
                clientes.stream().map(c -> fila(String.valueOf(c.getIdCliente()), c.getRazonSocial(),
                        c.getTipoPersona(), c.getCuit(), c.getEmail(), c.getTelefono(), c.getPais(),
                        c.getEstado())).toList());
    }

    private void imprimirTerceros(String titulo, List<Tercero> terceros) {
        ConsoleUtils.printSubHeader(titulo);
        if (terceros.isEmpty()) {
            ConsoleUtils.printInfo("No hay registros.");
            return;
        }
        ConsoleUtils.printTable(List.of("ID", "Razón social", "Persona", "CUIT", "Email", "Teléfono", "País", "Estado"),
                terceros.stream().map(t -> fila(String.valueOf(t.idTercero()), t.razonSocial(), t.tipoPersona(),
                        t.cuit(), t.email(), t.telefono(), t.pais(), t.estado())).toList());
    }

    private void imprimirUsuarios(List<Usuario> usuarios) {
        ConsoleUtils.printSubHeader("USUARIOS");
        if (usuarios.isEmpty()) {
            ConsoleUtils.printInfo("No hay registros.");
            return;
        }
        ConsoleUtils.printTable(List.of("ID", "Nombre", "Email", "Rol", "Cliente", "Registro", "Estado"),
                usuarios.stream().map(u -> fila(String.valueOf(u.getIdUsuario()),
                        u.getNombre() + " " + u.getApellido(), u.getEmail(), rol(u.getIdRol()),
                        u.getIdCliente() == null ? "-" : String.valueOf(u.getIdCliente()),
                        fechaHora(u.getFechaRegistro()), u.getEstado())).toList());
    }

    private static String rol(Integer idRol) {
        try {
            return RolUsuario.fromId(idRol).name();
        } catch (RuntimeException e) {
            return idRol == null ? null : String.valueOf(idRol);
        }
    }

    private void imprimirReglas(List<ReglaMonitoreo> reglas) {
        ConsoleUtils.printSubHeader("REGLAS DE MONITOREO");
        if (reglas.isEmpty()) {
            ConsoleUtils.printInfo("No hay reglas.");
            return;
        }
        ConsoleUtils.printTable(List.of("ID regla", "Tipo de sensor", "Condición", "Severidad", "Estado",
                        "Vigente desde", "Vigente hasta"),
                reglas.stream().map(r -> fila(r.idRegla(), r.tipoSensor(),
                        r.variable() + " " + r.operador() + " " + numero(r.valorUmbral())
                                + (r.unidad() == null ? "" : " " + r.unidad()),
                        r.severidad(), r.estado(), fechaHora(r.fechaVigenciaDesde()),
                        r.fechaVigenciaHasta() == null ? "sin límite" : fechaHora(r.fechaVigenciaHasta()))).toList());
    }

    private void imprimirContenedores(List<ContenedorAggregate> contenedores) {
        ConsoleUtils.printSubHeader("CONTENEDORES");
        if (contenedores.isEmpty()) {
            ConsoleUtils.printInfo("No hay contenedores.");
            return;
        }
        ConsoleUtils.printTable(List.of("ID", "Código internacional", "Tipo", "Capacidad", "Estado", "Sensores"),
                contenedores.stream().map(a -> fila(a.contenedor().idContenedor(), a.contenedor().codigoInternacional(),
                        a.contenedor().tipo(), a.contenedor().capacidad(), a.contenedor().estado(),
                        a.sensores().stream().map(s -> s.idSensor() + " (" + s.tipo() + ", " + s.estadoActual() + ")")
                                .collect(java.util.stream.Collectors.joining(", ")))).toList());
    }

    private void printContenedor(ContenedorAggregate aggregate) {
        Contenedor c = aggregate.contenedor();
        ConsoleUtils.printSubHeader("CONTENEDOR " + c.idContenedor());
        System.out.println("  Código: " + c.codigoInternacional() + " | Tipo: " + c.tipo()
                + " | Capacidad: " + c.capacidad() + " | Estado: " + c.estado());
        imprimirSensores(aggregate.sensores());
    }

    private void imprimirSensores(List<Sensor> sensores) {
        if (sensores.isEmpty()) {
            ConsoleUtils.printInfo("El contenedor no tiene sensores vinculados.");
            return;
        }
        ConsoleUtils.printTable(List.of("Sensor", "Tipo", "Estado", "Batería (%)", "Serie", "Fabricante", "Modelo",
                        "Instalado", "Última lectura"),
                sensores.stream().map(s -> fila(s.idSensor(), s.tipo(), s.estadoActual(), numero(s.bateriaActual()),
                        s.numeroSerie(), s.fabricante(), s.modelo(), fechaHora(s.fechaInstalacion()),
                        s.fechaUltimaLectura() == null ? "-" : fechaHora(s.fechaUltimaLectura()))).toList());
    }

    private void imprimirEnvios(List<EnvioAggregate> envios) {
        ConsoleUtils.printSubHeader("ENVIOS");
        if (envios.isEmpty()) {
            ConsoleUtils.printInfo("No hay envíos.");
            return;
        }
        ConsoleUtils.printTable(List.of("Envío", "Cliente", "Seguimiento", "Ruta", "Estado", "Prioridad", "Creación",
                        "Entrega plan.", "Peso", "Volumen", "Costo", "Contenedores", "Tramos"),
                envios.stream().map(a -> {
                    Envio e = a.envio();
                    return fila(e.idEnvio(), String.valueOf(e.idCliente()), e.codigoSeguimiento(),
                            e.origen() + " (" + e.origenPais() + ") -> " + e.destino() + " (" + e.destinoPais() + ")",
                            e.estado(), e.prioridad(), e.fechaCreacion() == null ? null : e.fechaCreacion().toString(),
                            e.fechaEntregaPlanificada() == null ? null : e.fechaEntregaPlanificada().toLocalDate().toString(),
                            texto(e.peso()), texto(e.volumen()), texto(e.costoTotal()),
                            a.contenedores().stream().map(Contenedor::idContenedor)
                                    .collect(java.util.stream.Collectors.joining(", ")),
                            String.valueOf(a.tramos().size()));
                }).toList());
    }

    private void imprimirTramos(EnvioAggregate aggregate) {
        ConsoleUtils.printSubHeader("TRAMOS DEL ENVIO " + aggregate.envio().idEnvio());
        if (aggregate.tramos().isEmpty()) {
            ConsoleUtils.printInfo("El envío no tiene tramos.");
            return;
        }
        ConsoleUtils.printTable(List.of("Orden", "Tramo", "Medio", "Origen", "Destino", "Estado", "Salida plan.",
                        "Llegada est.", "Operador", "Costo oper.", "Proveedor", "Costo prov.", "Costo total"),
                aggregate.tramos().stream().map(t -> fila(String.valueOf(t.orden()), t.idTramo(), t.medioTransporte(),
                        t.origen() + " (" + t.origenPais() + ")", t.destino() + " (" + t.destinoPais() + ")",
                        t.estado(), fechaHora(t.fechaSalidaPlanificada()), fechaHora(t.fechaLlegadaEstimada()),
                        t.idOperadorLogistico() == null ? "-" : String.valueOf(t.idOperadorLogistico()),
                        texto(t.costoOperador()),
                        t.idProveedor() == null ? "-" : String.valueOf(t.idProveedor()),
                        texto(t.costoProveedor()), texto(t.costo()))).toList());
    }

    private void gestionarAlertas(Scanner scanner, MonitoreoService monitoreo) {
        while (true) {
            List<org.bson.Document> alertas = monitoreo.alertasActivas();
            imprimirAlertas("ALERTAS ACTIVAS", alertas);
            if (alertas.isEmpty()) {
                return;
            }
            String id = read(scanner, "ID de alerta a resolver (vacío = volver): ");
            if (id == null || id.isBlank()) {
                return;
            }
            try {
                monitoreo.resolverAlerta(id);
                ConsoleUtils.printSuccess("Alerta " + id.trim() + " resuelta.");
            } catch (RuntimeException e) {
                ConsoleUtils.printError(messageOf(e));
            }
        }
    }

    private void gestionarIncidentes(Scanner scanner, MonitoreoService monitoreo) {
        List<org.bson.Document> incidentes = monitoreo.incidentesActivos();
        imprimirIncidentes("INCIDENTES SIN RESOLVER (ABIERTO o EN_TRATAMIENTO)", incidentes);
        if (incidentes.isEmpty()) {
            return;
        }
        String id = read(scanner, "ID de incidente a actualizar: ");
        String estado = chooseValue(scanner, "Nuevo estado",
                List.of("ABIERTO", "EN_TRATAMIENTO", "RESUELTO", "CERRADO"), "ABIERTO");
        monitoreo.cambiarEstadoIncidente(id, estado);
        ConsoleUtils.printSuccess("Estado del incidente actualizado correctamente.");
    }

    private void menuConsultasMonitoreo(Scanner scanner, MonitoreoService monitoreo) {
        List<ContenedorAggregate> disponibles = new AbmContenedoresService(
                new com.uade.tpo.repository.jdbc.JdbcContenedorRepository()).listar();
        if (disponibles.isEmpty()) {
            System.out.println("No hay contenedores registrados.");
            return;
        }
        disponibles.forEach(item -> System.out.println(item.contenedor().idContenedor()
                + " | " + item.contenedor().estado()));
        String id = null;
        while (id == null) {
            String candidato = read(scanner, "ID contenedor (0 = volver): ");
            if ("0".equals(candidato)) {
                return;
            }
            try {
                monitoreo.contenedor(candidato);
                id = candidato;
            } catch (RuntimeException e) {
                ConsoleUtils.printError(messageOf(e));
            }
        }
        boolean volver = false;
        while (!volver) {
            ConsoleUtils.printSubHeader("CONSULTAS DEL CONTENEDOR " + id);
            System.out.println(" [1] Sensores y estados\n [2] Lecturas históricas\n" +
                    " [3] Alertas\n [4] Incidentes\n [5] Posiciones GPS\n [0] Volver");
            try {
                switch (read(scanner, "Seleccione una opcion: ")) {
                    case "1" -> {
                        ConsoleUtils.printSubHeader("SENSORES DEL CONTENEDOR " + id);
                        imprimirSensores(monitoreo.contenedor(id).sensores());
                    }
                    case "2" -> imprimirLecturas(monitoreo.lecturas(id));
                    case "3" -> imprimirAlertas("ALERTAS DEL CONTENEDOR " + id, monitoreo.alertas(id));
                    case "4" -> imprimirIncidentes("INCIDENTES DEL CONTENEDOR " + id, monitoreo.incidentes(id));
                    case "5" -> imprimirPosiciones(monitoreo.posicionesGps(id));
                    case "0" -> volver = true;
                    default -> ConsoleUtils.printError("Opcion no valida.");
                }
            } catch (RuntimeException e) {
                ConsoleUtils.printError(messageOf(e));
            }
        }
    }

    private void menuReglas(Scanner scanner, AbmReglasMonitoreoService service) {
        boolean volver = false;
        while (!volver) {
            try {
                switch (crudOption(scanner, "REGLAS DE MONITOREO", "")) {
                    case "1" -> {
                        service.alta(readRegla(scanner, null));
                        ConsoleUtils.printSuccess("Regla creada correctamente.");
                    }
                    case "2" -> imprimirReglas(service.listar());
                    case "3" -> {
                        String id = read(scanner, "ID de regla: ");
                        service.modificar(readRegla(scanner, service.listar().stream()
                                .filter(r -> r.idRegla().equals(id)).findFirst()
                                .orElseThrow(() -> new IllegalArgumentException("Regla inexistente: " + id))));
                        ConsoleUtils.printSuccess("Regla modificada correctamente.");
                    }
                    case "4" -> {
                        service.baja(read(scanner, "ID de regla: "));
                        ConsoleUtils.printSuccess("Regla desactivada correctamente.");
                    }
                    case "0" -> volver = true;
                    default -> ConsoleUtils.printError("Opcion no valida.");
                }
            } catch (RuntimeException e) {
                ConsoleUtils.printError(messageOf(e));
            }
        }
    }

    private ReglaMonitoreo readRegla(Scanner scanner, ReglaMonitoreo old) {
        String id = read(scanner, "ID de regla: ", old == null ? null : old.idRegla());
        String tipo = chooseValue(scanner, "Tipo de sensor", values(TipoSensor.values()),
                old == null ? null : old.tipoSensor());
        String variable = read(scanner, "Variable: ", old == null ? null : old.variable());
        String operador = chooseValue(scanner, "Operador", List.of(">", ">=", "<", "<=", "="),
                old == null ? ">" : old.operador());
        BigDecimal umbralDecimal = readDecimal(scanner, "Valor umbral: ",
                old == null || old.valorUmbral() == null ? null : BigDecimal.valueOf(old.valorUmbral()));
        Double umbral = umbralDecimal == null ? null : umbralDecimal.doubleValue();
        String unidad = read(scanner, "Unidad: ", old == null ? null : old.unidad());
        String severidad = chooseValue(scanner, "Severidad", List.of("BAJA", "MEDIA", "ALTA", "CRITICA"),
                old == null ? "MEDIA" : old.severidad());
        String estado = chooseValue(scanner, "Estado", List.of("ACTIVO", "INACTIVO"),
                old == null ? "ACTIVO" : old.estado());
        LocalDateTime desde = readDateTime(scanner, "Vigencia desde (AAAA-MM-DD): ",
                old == null ? LocalDateTime.now() : old.fechaVigenciaDesde());
        LocalDateTime hasta = readDateTime(scanner, "Vigencia hasta (AAAA-MM-DD, vacío = sin límite): ",
                old == null ? null : old.fechaVigenciaHasta());
        return new ReglaMonitoreo(id, tipo, variable, operador, umbral, unidad, severidad, estado, desde, hasta);
    }

    private void listarCuentas(FinanzasService finanzas) {
        List<CuentaCorriente> cuentas = finanzas.listarCuentasCorrientes();
        if (cuentas.isEmpty()) {
            ConsoleUtils.printInfo("No hay cuentas corrientes.");
            return;
        }
        ConsoleUtils.printSubHeader("CUENTAS CORRIENTES");
        ConsoleUtils.printTable(List.of("Cuenta", "Tipo", "Tercero", "Saldo", "Situación", "Actualizada"),
                cuentas.stream().map(c -> fila(String.valueOf(c.getIdCuenta()), c.getTipoCuenta(),
                        c.getIdTercero() + " - " + (c.getRazonSocial() == null ? "?" : c.getRazonSocial()),
                        importeConSigno(c.getSaldo()) + " " + c.getMoneda(), situacion(c.getSaldo()),
                        c.getFechaActualizacion() == null ? "-" : c.getFechaActualizacion().toLocalDate().toString()))
                        .toList());
    }

    private void mostrarMovimientos(int idCuenta, FinanzasService finanzas) {
        List<MovimientoCuenta> movimientos = finanzas.listarMovimientos(idCuenta);
        if (movimientos.isEmpty()) {
            ConsoleUtils.printInfo("La cuenta no tiene movimientos.");
            return;
        }
        ConsoleUtils.printSubHeader("MOVIMIENTOS DE LA CUENTA " + idCuenta);
        ConsoleUtils.printTable(List.of("Fecha", "Tipo", "Concepto", "Importe", "Saldo", "Situación", "Envío"),
                movimientos.stream().map(m -> fila(m.fecha().toLocalDate().toString(), m.tipo(), m.concepto(),
                        importeConSigno("DEBITO".equals(m.tipo()) ? m.importe() : m.importe().negate()),
                        importeConSigno(m.saldoResultante()), situacion(m.saldoResultante()),
                        m.idEnvio() == null ? "-" : m.idEnvio())).toList());
    }

    private void mostrarCuentaPropia(FinanzasService finanzas) {
        ResumenCuentaPropia resumen = finanzas.cuentaPropia();
        ConsoleUtils.printSubHeader("MI CUENTA CORRIENTE (suma de todas las cuentas)");
        ConsoleUtils.printTable(List.of("Tipo de cuenta", "Cuentas", "Saldo", "Situación"),
                resumen.porTipo().stream().map(t -> fila(t.tipoCuenta(), String.valueOf(t.cuentas()),
                        importeConSigno(t.saldo()), situacion(t.saldo()))).toList());
        System.out.printf("SALDO NETO DE LA EMPRESA: %s (%s)%n", importeConSigno(resumen.neto()), situacion(resumen.neto()));
        if (resumen.neto().signum() < 0) {
            ConsoleUtils.printWarning("El saldo neto es negativo: la empresa debe más de lo que tiene por cobrar.");
        }
    }

    private void mostrarCierreMensual(FinanzasService finanzas, LocalDate desde, LocalDate hasta) {
        List<CierreMensualCuenta> cierres = finanzas.cerrarMes(desde, hasta);
        ConsoleUtils.printSubHeader("CIERRE MENSUAL DE PROVEEDORES Y OPERADORES | " + desde + " a " + hasta);
        if (cierres.isEmpty()) {
            ConsoleUtils.printInfo("No hay proveedores ni operadores con cuenta corriente.");
            return;
        }
        ConsoleUtils.printTable(List.of("Tipo", "Tercero", "Contratado", "Pagado", "Saldo del período",
                        "Saldo al cierre", "Situación"),
                cierres.stream().map(c -> fila(c.tipoCuenta(),
                        c.idTercero() + " - " + (c.razonSocial() == null ? "?" : c.razonSocial()),
                        texto(c.totalContratado()), texto(c.totalPagado()), importeConSigno(c.saldoPeriodo()),
                        importeConSigno(c.saldoAlCierre()), situacion(c.saldoAlCierre()))).toList());
        BigDecimal saldo = cierres.stream().map(CierreMensualCuenta::saldoAlCierre)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        System.out.printf("TOTAL ADEUDADO A PROVEEDORES Y OPERADORES AL %s: %s%n", hasta,
                importeConSigno(saldo.signum() < 0 ? saldo.negate() : BigDecimal.ZERO).replace("+", ""));
    }

    /** Importe con signo explícito: +1500.00, -200.00 o 0.00. */
    static String importeConSigno(BigDecimal value) {
        BigDecimal v = (value == null ? BigDecimal.ZERO : value).setScale(2, java.math.RoundingMode.HALF_UP);
        return (v.signum() > 0 ? "+" : "") + v.toPlainString();
    }

    /** A FAVOR (el tercero nos debe), EN CONTRA (le debemos) o SALDADA. */
    static String situacion(BigDecimal saldo) {
        int signo = saldo == null ? 0 : saldo.signum();
        return signo > 0 ? "A FAVOR" : signo < 0 ? "EN CONTRA" : "SALDADA";
    }

    private void menuAbm(Scanner scanner, AbmMaestrosService abm, SesionService sesiones, AbmEnviosService envios,
                         GenerarEnvioService generarEnvios,
                         AbmContenedoresService contenedores) {
        boolean back = false;
        while (!back) {
            ConsoleUtils.printHeader("ABM DE MAESTROS");
            System.out.println(" [1] Clientes\n [2] Proveedores\n [3] Operadores logisticos\n [4] Usuarios\n [5] Contenedores (sensores)\n [6] Envios (asignacion y tramos)\n [7] Sesiones activas\n [0] Volver");
            try {
                switch (read(scanner, "Seleccione una opcion: ")) {
                    case "1" -> menuClientes(scanner, abm);
                    case "2" -> menuTerceros(scanner, abm, true);
                    case "3" -> menuTerceros(scanner, abm, false);
                    case "4" -> menuUsuarios(scanner, abm);
                    case "5" -> menuContenedores(scanner, contenedores);
                    case "6" -> menuEnvios(scanner, envios, generarEnvios);
                    case "7" -> menuSesiones(scanner, sesiones);
                    case "0" -> back = true;
                    default -> ConsoleUtils.printError("Opcion no valida.");
                }
            } catch (RuntimeException e) {
                ConsoleUtils.printError(messageOf(e));
            }
        }
    }

    private void menuContenedores(Scanner scanner, AbmContenedoresService service) {
        repetirCrud(scanner, "CONTENEDORES", " [5] Retirar un sensor del contenedor\n", opcion -> {
            switch (opcion) {
                case "1" -> {
                    ContenedorAggregate created = service.alta(readContenedorAggregate(scanner, null));
                    ConsoleUtils.printSuccess("Contenedor creado con " + created.sensores().size() + " sensor(es).");
                }
                case "2" -> imprimirContenedores(service.listar());
                case "3" -> {
                    String id = read(scanner, "ID contenedor: ");
                    service.modificar(readContenedorAggregate(scanner, service.buscar(id)));
                    ConsoleUtils.printSuccess("Contenedor y sensores modificados.");
                }
                case "4" -> {
                    service.baja(read(scanner, "ID contenedor: "));
                    ConsoleUtils.printSuccess("Contenedor dado de baja logicamente.");
                }
                case "5" -> {
                    String id = read(scanner, "ID contenedor: ");
                    printContenedor(service.buscar(id));
                    service.retirarSensor(id, read(scanner, "ID del sensor a retirar: "),
                            read(scanner, "Motivo del retiro: "));
                    ConsoleUtils.printSuccess("Sensor retirado: queda INACTIVO, sin vínculo y sin nuevas lecturas.");
                }
                default -> ConsoleUtils.printError("Opcion no valida.");
            }
        });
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

    private void menuEnvios(Scanner scanner, AbmEnviosService service, GenerarEnvioService generator) {
        repetirCrud(scanner, "ENVIOS", opcion -> {
            switch (opcion) {
                case "1" -> generateShipment(scanner, generator);
                case "2" -> {
                    List<EnvioAggregate> envios = service.listar();
                    imprimirEnvios(envios);
                    String elegido = envios.isEmpty() ? null
                            : read(scanner, "ID de envío para ver sus tramos (vacío = volver): ", null);
                    if (elegido != null && !elegido.isBlank()) {
                        imprimirTramos(envios.stream().filter(e -> e.envio().idEnvio().equals(elegido.trim()))
                                .findFirst().orElseThrow(() -> new IllegalArgumentException(
                                        "Envío inexistente: " + elegido.trim())));
                    }
                }
                case "3" -> {
                    modifyShipment(scanner, service);
                }
                case "4" -> {
                    cancelShipment(scanner, service);
                }
                default -> ConsoleUtils.printError("Opcion no valida.");
            }
        });
    }

    private void generateShipment(Scanner scanner, GenerarEnvioService generator) {
        while (true) {
            try {
                EnvioAggregate created = generator.ejecutar(readEnvioAggregate(scanner, null));
                ConsoleUtils.printSuccess("Envío creado: " + created.envio().idEnvio()
                        + ". Relaciones proyectadas en Neo4j.");
                return;
            } catch (RuntimeException e) {
                ConsoleUtils.printError(messageOf(e));
                if (!confirmRetry(scanner)) return;
            }
        }
    }

    private void modifyShipment(Scanner scanner, AbmEnviosService service) {
        while (true) {
            try {
                String id = read(scanner, "ID del envío: ");
                EnvioAggregate existing = service.buscar(id);
                service.modificar(readEnvioAggregate(scanner, existing));
                ConsoleUtils.printSuccess("Envío y sus relaciones modificados.");
                return;
            } catch (RuntimeException e) {
                ConsoleUtils.printError(messageOf(e));
                if (!confirmRetry(scanner)) return;
            }
        }
    }

    private void cancelShipment(Scanner scanner, AbmEnviosService service) {
        while (true) {
            try {
                service.baja(read(scanner, "ID del envío: "));
                ConsoleUtils.printSuccess("Envío cancelado lógicamente y actualizado en Neo4j.");
                return;
            } catch (RuntimeException e) {
                ConsoleUtils.printError(messageOf(e));
                if (!confirmRetry(scanner)) return;
            }
        }
    }

    private EnvioAggregate readEnvioAggregate(Scanner s, EnvioAggregate current) {
                Envio old = current == null ? null : current.envio();
                String id = read(s, "ID envío: ", old == null ? "ENV-" + System.currentTimeMillis() : old.idEnvio());
                Envio envio = new Envio(id,
                        readNullableInt(s, "ID cliente: ", old == null ? null : old.idCliente()),
                        read(s, "Código de seguimiento: ", old == null ? null : old.codigoSeguimiento()),
                        readDate(s, "Fecha creación (AAAA-MM-DD): ", old == null ? LocalDate.now() : old.fechaCreacion()),
                        readDateTime(s, "Despacho planificado (AAAA-MM-DD): ", old == null ? null : old.fechaDespachoPlanificada()),
                        readDateTime(s, "Despacho real (AAAA-MM-DD): ", old == null ? null : old.fechaDespachoReal()),
                        readDateTime(s, "Entrega planificada (AAAA-MM-DD): ", old == null ? null : old.fechaEntregaPlanificada()),
                        readDateTime(s, "Entrega real (AAAA-MM-DD): ", old == null ? null : old.fechaEntregaReal()),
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
                String siguienteOrigen = envio.origen();
                String siguientePais = envio.origenPais();
                for (int i = 1; i <= segmentCount; i++) {
                    String segmentId = read(s, "ID tramo " + i + ": ");
                    String medio = chooseValue(s, "Medio de transporte", values(MedioTransporte.values()), null);
                    String origenTramo = readRequired(s, "Origen del tramo " + i + ": ", siguienteOrigen);
                    String origenPais = readRequired(s, "País de origen del tramo " + i + ": ", siguientePais);
                    String destinoTramo = readRequired(s, "Destino del tramo " + i + ": ",
                            i == segmentCount ? envio.destino() : null);
                    String destinoPais = readRequired(s, "País de destino del tramo " + i + ": ",
                            i == segmentCount ? envio.destinoPais() : null);
                    siguienteOrigen = destinoTramo;
                    siguientePais = destinoPais;
                    LocalDateTime salida = readDateTime(s, "Salida planificada (AAAA-MM-DD): ", null);
                    LocalDateTime llegada = readDateTime(s, "Llegada estimada (AAAA-MM-DD): ", null);
                    Integer operador = readNullableInt(s, "ID operador logístico (opcional): ", null);
                    BigDecimal costoOperador = operador == null ? null
                            : readDecimal(s, "Costo del operador logístico: ", null);
                    Integer proveedor = readNullableInt(s, "ID proveedor (opcional): ", null);
                    BigDecimal costoProveedor = proveedor == null ? null
                            : readDecimal(s, "Costo del proveedor: ", null);
                    segments.add(new Tramo(segmentId, id, i, medio, origenTramo, origenPais, destinoTramo, destinoPais,
                            salida, null, llegada, null, "PENDIENTE",
                            operador, costoOperador, proveedor, costoProveedor));
                }
                return new EnvioAggregate(envio, containers, List.of(), containerRelations, List.of(), segments);
            }

    private LocalDate readDate(Scanner s, String prompt, LocalDate defaultValue) {
                while (true) {
                    String value = read(s, prompt, defaultValue == null ? null : defaultValue.toString());
                    if (value == null || value.isBlank()) return null;
                    try {
                        return LocalDate.parse(value, java.time.format.DateTimeFormatter.ISO_LOCAL_DATE);
                    } catch (DateTimeParseException e) {
                        ConsoleUtils.printError("Formato inválido. Use AAAA-MM-DD.");
                    }
                }
            }

            private LocalDateTime readDateTime(Scanner s, String prompt, LocalDateTime defaultValue) {
                LocalDate defaultDate = defaultValue == null ? null : defaultValue.toLocalDate();
                LocalDate value = readDate(s, prompt, defaultDate);
                return value == null ? null : value.atStartOfDay();
            }

    private BigDecimal readDecimal(Scanner s, String prompt, BigDecimal defaultValue) {
                String value = read(s, prompt, defaultValue == null ? null : defaultValue.toString());
                return value == null || value.isBlank() ? null : new BigDecimal(value);
            }

    private void menuClientes(Scanner scanner, AbmMaestrosService abm) {
        repetirCrud(scanner, "CLIENTES", opcion -> {
            switch (opcion) {
                case "1" -> {
                    Cliente c = abm.altaCliente(readCliente(scanner, null));
                    ConsoleUtils.printSuccess("Cliente creado con ID " + c.getIdCliente() + " y proyectado en Neo4j.");
                }
                case "2" -> imprimirClientes(abm.listarClientes());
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
                default -> ConsoleUtils.printError("Opcion no valida.");
            }
        });
    }

    private void menuTerceros(Scanner scanner, AbmMaestrosService abm, boolean proveedor) {
        String title = proveedor ? "PROVEEDORES" : "OPERADORES LOGISTICOS";
        repetirCrud(scanner, title, opcion -> {
            switch (opcion) {
                case "1" -> {
                    Tercero input = readTercero(scanner, null);
                    Tercero created = proveedor ? abm.altaProveedor(input) : abm.altaOperador(input);
                    ConsoleUtils.printSuccess("Registro creado con ID " + created.idTercero() + " y proyectado en Neo4j.");
                }
                case "2" -> imprimirTerceros(proveedor ? "PROVEEDORES" : "OPERADORES LOGISTICOS",
                        proveedor ? abm.listarProveedores() : abm.listarOperadores());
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
                default -> ConsoleUtils.printError("Opcion no valida.");
            }
        });
    }

    private void menuUsuarios(Scanner scanner, AbmMaestrosService abm) {
        repetirCrud(scanner, "USUARIOS", opcion -> {
            switch (opcion) {
                case "1" -> {
                    Usuario u = abm.altaUsuario(readUsuario(scanner, null));
                    ConsoleUtils.printSuccess("Usuario creado con ID " + u.getIdUsuario() + ".");
                }
                case "2" -> imprimirUsuarios(abm.listarUsuarios());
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
                default -> ConsoleUtils.printError("Opcion no valida.");
            }
        });
    }

    private void menuSesiones(Scanner scanner, SesionService service) {
        while (true) {
            ConsoleUtils.printSubHeader("SESIONES ACTIVAS");
            System.out.println(" [1] Iniciar sesion (alta)\n [2] Listar sesiones activas\n [3] Historial de sesiones de un usuario\n"
                    + " [4] Cerrar sesion (baja)\n [5] Cerrar todas las sesiones de un usuario\n"
                    + " [6] Expirar sesiones abiertas hace mas de N horas\n [0] Volver");
            String opcion = read(scanner, "Seleccione una opcion: ");
            if ("0".equals(opcion)) return;
            try {
                switch (opcion) {
                    case "1" -> {
                        String email = read(scanner, "Email: ");
                        String contrasena = read(scanner, "Contrasena: ");
                        SesionDetalle s = service.iniciarSesion(email, contrasena);
                        ConsoleUtils.printSuccess("Sesion " + s.idSesion() + " iniciada para " + s.nombreCompleto()
                                + " (" + s.rol() + ") el " + FORMATO_FECHA_HORA.format(s.fechaInicio()) + ".");
                    }
                    case "2" -> imprimirSesiones(service.sesionesActivas());
                    case "3" -> imprimirSesiones(service.historialDeUsuario(readInt(scanner, "ID usuario: ")));
                    case "4" -> {
                        SesionDetalle s = service.cerrarSesion(readInt(scanner, "ID sesion: "));
                        ConsoleUtils.printSuccess("Sesion " + s.idSesion() + " cerrada tras " + duracion(s.minutos()) + ".");
                    }
                    case "5" -> ConsoleUtils.printSuccess("Sesiones cerradas: "
                            + service.cerrarSesionesDeUsuario(readInt(scanner, "ID usuario: ")) + ".");
                    case "6" -> ConsoleUtils.printSuccess("Sesiones expiradas: " + service.expirarSesiones(
                            readInt(scanner, "Horas: ", String.valueOf(SesionService.HORAS_EXPIRACION_POR_DEFECTO))) + ".");
                    default -> ConsoleUtils.printError("Opcion no valida.");
                }
            } catch (RuntimeException e) {
                ConsoleUtils.printError(messageOf(e));
            }
        }
    }

    private static final java.time.format.DateTimeFormatter FORMATO_FECHA_HORA =
            java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private void imprimirSesiones(List<SesionDetalle> sesiones) {
        if (sesiones.isEmpty()) {
            ConsoleUtils.printInfo("No hay sesiones.");
            return;
        }
        ConsoleUtils.printTable(List.of("Sesion", "Usuario", "Email", "Nombre", "Rol", "Inicio", "Fin", "Estado", "Duracion"),
                sesiones.stream().map(s -> List.of(String.valueOf(s.idSesion()), String.valueOf(s.idUsuario()),
                        s.email(), s.nombreCompleto(), s.rol(), FORMATO_FECHA_HORA.format(s.fechaInicio()),
                        s.fechaFin() == null ? "-" : FORMATO_FECHA_HORA.format(s.fechaFin()),
                        s.estado().name(), duracion(s.minutos()))).toList());
    }

    private static String duracion(long minutos) {
        return minutos / 60 + "h " + String.format("%02d", minutos % 60) + "m";
    }

    /**
     * Repite un menú de alta, listado, modificación y baja hasta elegir [0].
     * Los errores de una acción se informan sin salir del menú.
     */
    private void repetirCrud(Scanner scanner, String title, java.util.function.Consumer<String> acciones) {
        repetirCrud(scanner, title, "", acciones);
    }

    private void repetirCrud(Scanner scanner, String title, String opcionesExtra,
                             java.util.function.Consumer<String> acciones) {
        while (true) {
            String opcion = crudOption(scanner, title, opcionesExtra);
            if ("0".equals(opcion)) {
                return;
            }
            try {
                acciones.accept(opcion);
            } catch (RuntimeException e) {
                ConsoleUtils.printError(messageOf(e));
            }
        }
    }

    private String crudOption(Scanner scanner, String title, String opcionesExtra) {
        ConsoleUtils.printSubHeader(title);
        System.out.println(" [1] Alta\n [2] Listar\n [3] Modificar\n [4] Baja logica\n" + opcionesExtra + " [0] Volver");
        return read(scanner, "Seleccione una opcion: ");
    }

    private Cliente readCliente(Scanner s, Cliente current) {
        Cliente c = current == null ? new Cliente() : current;
        c.setTipoPersona(chooseValue(s, "Tipo de persona", values(TipoPersona.values()),
                c.getTipoPersona() == null ? "JURIDICA" : c.getTipoPersona()));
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
        String defaultRole = result.getIdRol() == null ? null : RolUsuario.fromId(result.getIdRol()).name();
        result.setIdRol(RolUsuario.valueOf(chooseValue(s, "Rol de usuario",
                values(RolUsuario.values()), defaultRole)).id());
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

    private String readRequired(Scanner s, String prompt, String defaultValue) {
        while (true) {
            String value = read(s, prompt, defaultValue);
            if (value != null && !value.isBlank()) return value;
            ConsoleUtils.printError("El valor es obligatorio.");
        }
    }

    private boolean confirmRetry(Scanner s) {
        String answer = read(s, "¿Reintentar la operación? [S/n]: ", "S");
        return answer == null || answer.isBlank() || answer.equalsIgnoreCase("s")
                || answer.equalsIgnoreCase("si") || answer.equalsIgnoreCase("sí");
    }

    /**
     * Mensaje para mostrar al usuario. Además registra el error: los de validación o
     * regla de negocio (IllegalArgumentException, IllegalStateException) como WARN sin
     * traza; los demás (base de datos, errores inesperados) como ERROR con traza.
     */
    private static String messageOf(RuntimeException error) {
        if (error instanceof IllegalArgumentException || error instanceof IllegalStateException) {
            log.warn("Operación rechazada: {}", error.getMessage());
        } else {
            log.error("Error al ejecutar la operación", error);
        }
        return error.getMessage() == null ? "No se pudo completar la operación." : error.getMessage();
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
        String value = read(s, prompt, defaultValue == null ? null : defaultValue.toString());
        if (value == null || value.isBlank()) return null;
        try { return Integer.valueOf(value); }
        catch (NumberFormatException e) { throw new IllegalArgumentException("El ID debe ser un numero entero."); }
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
        System.out.println(" [3] ABM de clientes, proveedores, operadores, usuarios y sesiones");
        System.out.println(" [4] Cuentas corrientes, facturacion y finanzas");
        System.out.println(" [5] Monitoreo e IoT");
        System.out.println(" [6] Analitica, reportes y predicciones");
        System.out.println(" [7] Mensajeria con clientes, proveedores y operadores");
        System.out.println(" [0] Salir");
    }

    private void mostrarBanner() {
        System.out.println(ConsoleUtils.CYAN + " Plataforma de Logistica Internacional y Monitoreo IoT" + ConsoleUtils.RESET);
        System.out.println(" UADE - Ingenieria de Datos II | Arquitectura Poliglota");
    }
}
