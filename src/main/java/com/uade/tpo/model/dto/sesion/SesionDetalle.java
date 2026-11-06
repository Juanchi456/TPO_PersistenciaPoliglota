package com.uade.tpo.model.dto.sesion;

import com.uade.tpo.model.relacional.EstadoSesion;

import java.time.LocalDateTime;

/** Sesión con los datos del usuario y su duración en minutos (hasta el cierre o hasta ahora si sigue activa). */
public record SesionDetalle(int idSesion, int idUsuario, String email, String nombreCompleto, String rol,
                            LocalDateTime fechaInicio, LocalDateTime fechaFin, EstadoSesion estado,
                            long minutos) {
}
