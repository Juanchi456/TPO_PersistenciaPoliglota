package com.uade.tpo;

import com.uade.tpo.cli.MenuPrincipal;
import com.uade.tpo.config.DatabaseConnectionManager;

/**
 * Punto de entrada para la aplicacion de terminal de Persistencia Poliglota.
 * Proyecto: Persistencia Poliglota en Plataforma de logistica mediante IoT (UADE).
 */
public class Main {
    public static void main(String[] args) {
        // Fuerza salida UTF-8 para que las tildes y la ñ se vean bien en la consola de Windows
        System.setOut(new java.io.PrintStream(new java.io.FileOutputStream(java.io.FileDescriptor.out), true, java.nio.charset.StandardCharsets.UTF_8));
        System.setErr(new java.io.PrintStream(new java.io.FileOutputStream(java.io.FileDescriptor.err), true, java.nio.charset.StandardCharsets.UTF_8));
        // Zona única de la aplicación: PostgreSQL (TIMESTAMP sin zona) y MongoDB (instantes)
        // se comparan en hora de Argentina (ver Fechas).
        java.util.TimeZone.setDefault(java.util.TimeZone.getTimeZone(com.uade.tpo.config.Fechas.ZONA));
        // Shutdown hook para asegurar el cierre de conexiones ante Ctrl+C
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            try {
                DatabaseConnectionManager.getInstance().close();
            } catch (Exception ignored) {
            }
        }));

        MenuPrincipal menu = new MenuPrincipal();
        menu.iniciar();
    }
}
