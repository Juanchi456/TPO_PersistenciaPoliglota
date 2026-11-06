package com.uade.tpo.config;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;

/**
 * Zona horaria única de la aplicación (G14). PostgreSQL guarda TIMESTAMP sin zona en
 * hora de Argentina; MongoDB guarda instantes (Date, UTC). Toda conversión entre
 * ambos pasa por esta clase, así las fechas de los dos motores se comparan en la
 * misma hora local. Main fija esta zona como predeterminada de la JVM y las pruebas
 * la reciben por -Duser.timezone (pom.xml).
 */
public final class Fechas {
    public static final ZoneId ZONA = ZoneId.of("America/Argentina/Buenos_Aires");

    private Fechas() {
    }

    /** Instante de MongoDB a hora local de la aplicación. */
    public static LocalDateTime local(Date fecha) {
        return fecha == null ? null : LocalDateTime.ofInstant(fecha.toInstant(), ZONA);
    }

    /** Hora local de la aplicación a instante para MongoDB. */
    public static Date instante(LocalDateTime fecha) {
        return fecha == null ? null : Date.from(fecha.atZone(ZONA).toInstant());
    }

    public static LocalDateTime ahora() {
        return LocalDateTime.now(ZONA);
    }
}
