package com.uade.tpo.cli;

import com.uade.tpo.config.AppConfig;
import com.uade.tpo.config.DatabaseConnectionManager;
import com.uade.tpo.config.DatabaseConnectionManager.HealthCheckResult;

import java.util.Map;
import java.util.Scanner;

/**
 * Menu interactivo por consola de la plataforma logistica poliglota.
 * Disenado exclusivamente con caracteres ASCII puros para compatibilidad
 * con terminales Windows PowerShell y CMD.
 */
public class MenuPrincipal {

    public void iniciar() {
        mostrarBanner();
        System.out.println("Ejecutando diagnostico inicial de conectividad a los motores...");
        verificarConexiones();

        try (Scanner scanner = new Scanner(System.in)) {
            boolean salir = false;
            while (!salir) {
                mostrarOpciones();
                System.out.print(ConsoleUtils.BOLD + "Seleccione una opcion: " + ConsoleUtils.RESET);
                
                if (!scanner.hasNextLine()) {
                    break;
                }
                String input = scanner.nextLine().trim();

                switch (input) {
                    case "1" -> verificarConexiones();
                    case "2" -> mostrarConfiguracion();
                    case "3" -> ConsoleUtils.printWarning("Modulo Cross-DB: pendiente de implementacion de Repositorios y Orquestador.");
                    case "4" -> ConsoleUtils.printWarning("Modulo Procesos Periodicos: pendiente de implementacion.");
                    case "0" -> {
                        ConsoleUtils.printInfo("Cerrando recursos y finalizando aplicacion...");
                        DatabaseConnectionManager.getInstance().close();
                        salir = true;
                        System.exit(0);
                    }
                    default -> ConsoleUtils.printError("Opcion no valida. Intente nuevamente.");
                }
            }
            DatabaseConnectionManager.getInstance().close();
            System.exit(0);
        } catch (Exception e) {
            ConsoleUtils.printError("Error inesperado en la interfaz de consola: " + e.getMessage());
            System.exit(1);
        }
    }

    public void verificarConexiones() {
        ConsoleUtils.printHeader("DIAGNOSTICO DE CONECTIVIDAD MULTI-MOTOR (CROSS-DB)");

        Map<String, HealthCheckResult> resultados = DatabaseConnectionManager.getInstance().verificarTodasLasConexiones();

        System.out.println("  +--------------------------+----------------+--------------------------------------+");
        System.out.println("  | Motor de Base de Datos   | Estado         | Detalle / Version / Latencia         |");
        System.out.println("  +--------------------------+----------------+--------------------------------------+");

        boolean todoOk = true;

        for (Map.Entry<String, HealthCheckResult> entry : resultados.entrySet()) {
            HealthCheckResult res = entry.getValue();
            String textoEstado = res.ok() ? "CONECTADO [OK]" : "FALLO [ERROR]";
            String color = res.ok() ? ConsoleUtils.GREEN : ConsoleUtils.RED;
            String celdaEstado = color + String.format("%-14s", textoEstado) + ConsoleUtils.RESET;

            String detalleStr = res.ok()
                    ? String.format("%s (%d ms)", (res.detalles() != null ? res.detalles() : "OK"), res.latenciaMs())
                    : String.format("Err: %s (%d ms)", res.error(), res.latenciaMs());

            if (detalleStr.length() > 36) {
                detalleStr = detalleStr.substring(0, 33) + "...";
            }

            System.out.printf("  | %-24s | %s | %-36s |%n", res.motor(), celdaEstado, detalleStr);
            if (!res.ok()) {
                todoOk = false;
            }
        }

        System.out.println("  +--------------------------+----------------+--------------------------------------+");

        if (todoOk) {
            ConsoleUtils.printSuccess("Los 3 motores estan operativos y listos para persistencia poliglota.");
        } else {
            ConsoleUtils.printWarning("Uno o mas motores presentan fallas de conexion. Verifique Docker.");
        }
        System.out.println();
    }

    private void mostrarConfiguracion() {
        ConsoleUtils.printHeader("PARAMETROS DE CONFIGURACION DE CONEXIONES");
        System.out.println(ConsoleUtils.BOLD + "1. PostgreSQL (Relacional):" + ConsoleUtils.RESET);
        System.out.println("   * URL:      " + AppConfig.getPostgresUrl());
        System.out.println("   * Usuario:  " + AppConfig.getPostgresUser());
        System.out.println();
        System.out.println(ConsoleUtils.BOLD + "2. MongoDB (Documental):" + ConsoleUtils.RESET);
        System.out.println("   * URI:      " + AppConfig.getMongoUri());
        System.out.println("   * Base:     " + AppConfig.getMongoDatabase());
        System.out.println();
        System.out.println(ConsoleUtils.BOLD + "3. Neo4j (Grafos):" + ConsoleUtils.RESET);
        System.out.println("   * URI Bolt: " + AppConfig.getNeo4jUri());
        System.out.println("   * Usuario:  " + AppConfig.getNeo4jUser());
        System.out.println();
    }

    private void mostrarOpciones() {
        System.out.println(ConsoleUtils.BOLD + "==================================================" + ConsoleUtils.RESET);
        System.out.println("           MENU DE COMANDOS DEL SISTEMA           ");
        System.out.println(ConsoleUtils.BOLD + "==================================================" + ConsoleUtils.RESET);
        System.out.println(" [1] Probar y verificar conectividad a los 3 motores");
        System.out.println(" [2] Ver configuracion actual de conexiones");
        System.out.println(" [3] Consultas Cross-DB (Ficha 360, Tracking) [En construccion]");
        System.out.println(" [4] Reportes Analiticos y Procesos Periodicos [En construccion]");
        System.out.println(" [0] Salir de la aplicacion");
        System.out.println("==================================================");
    }

    private void mostrarBanner() {
        System.out.println(ConsoleUtils.CYAN + """
           ____       _ _       _       _          ___     _____ 
          |  _ \\ ___ | (_) __ _| | ___ | |_ __ _  |_ _|___|_   _|
          | |_) / _ \\| | |/ _` | |/ _ \\| __/ _` |  | |/ _ \\ | |  
          |  __/ (_) | | | (_| | | (_) | || (_| |  | | (_) || |  
          |_|   \\___/|_|_|\\__, |_|\\___/ \\__\\__,_| |___\\___/ |_|  
                          |___/                                  
        """ + ConsoleUtils.RESET);
        System.out.println(ConsoleUtils.BOLD + " Plataforma de Logistica Internacional y Monitoreo IoT" + ConsoleUtils.RESET);
        System.out.println(" UADE - Ingenieria de Datos II | Arquitectura Poliglota");
        System.out.println(" Motores: PostgreSQL (5432) | MongoDB (27017) | Neo4j (7687)");
        System.out.println("==============================================================================");
    }
}
