package com.uade.tpo.cli;

/**
 * Utilidades para renderizado limpio en la terminal.
 * Utiliza exclusivamente caracteres ASCII estandar para compatibilidad
 * total con la consola de Windows (sin problemas de codificacion/tildes).
 */
public class ConsoleUtils {
    public static final String RESET = "\u001B[0m";
    public static final String BOLD = "\u001B[1m";

    public static final String RED = "\u001B[31m";
    public static final String GREEN = "\u001B[32m";
    public static final String YELLOW = "\u001B[33m";
    public static final String BLUE = "\u001B[34m";
    public static final String CYAN = "\u001B[36m";
    public static final String WHITE = "\u001B[37m";

    public static void printHeader(String title) {
        String bar = "=".repeat(78);
        System.out.println(CYAN + bar + RESET);
        System.out.printf("%s%s  %s%s%n", BOLD, CYAN, title, RESET);
        System.out.println(CYAN + bar + RESET);
    }

    public static void printSubHeader(String subtitle) {
        System.out.println(BOLD + WHITE + "--- " + subtitle + " ---" + RESET);
    }

    public static void printSuccess(String message) {
        System.out.println(GREEN + "[OK] " + RESET + message);
    }

    public static void printError(String message) {
        System.out.println(RED + "[ERROR] " + RESET + message);
    }

    public static void printWarning(String message) {
        System.out.println(YELLOW + "[ALERTA] " + RESET + message);
    }

    public static void printInfo(String message) {
        System.out.println(BLUE + "[INFO] " + RESET + message);
    }

    public static void printRow(String col1, String col2, String col3) {
        System.out.printf("  | %-24s | %-12s | %-36s |%n", col1, col2, col3);
    }
}
