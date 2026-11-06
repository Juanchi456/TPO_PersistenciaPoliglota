package com.uade.tpo.repository;

import com.uade.tpo.model.dto.sesion.SesionDetalle;
import com.uade.tpo.model.relacional.EstadoSesion;

import java.util.List;
import java.util.Optional;

/**
 * Sesiones de usuarios en PostgreSQL. Las fechas de inicio y fin las pone el
 * reloj de la base (LOCALTIMESTAMP) para que todas las sesiones usen el mismo.
 */
public interface SesionRepository {
    SesionDetalle abrir(int idUsuario);

    Optional<SesionDetalle> findById(int idSesion);

    Optional<SesionDetalle> activaDeUsuario(int idUsuario);

    List<SesionDetalle> activas();

    List<SesionDetalle> historialDeUsuario(int idUsuario);

    /** Cierra la sesión si sigue activa; devuelve false si no estaba activa. */
    boolean cerrar(int idSesion, EstadoSesion estadoFinal);

    int cerrarDeUsuario(int idUsuario);

    /** Marca EXPIRADA toda sesión activa iniciada hace más de las horas indicadas. */
    int expirarIniciadasHaceMasDe(int horas);
}
