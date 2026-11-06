package com.uade.tpo.service;

import com.uade.tpo.model.dto.sesion.SesionDetalle;
import com.uade.tpo.model.relacional.Estado;
import com.uade.tpo.model.relacional.EstadoSesion;
import com.uade.tpo.model.relacional.Usuario;
import com.uade.tpo.repository.SesionRepository;
import com.uade.tpo.repository.UsuarioRepository;
import com.uade.tpo.repository.jdbc.JdbcSesionRepository;
import com.uade.tpo.repository.jdbc.JdbcUsuarioRepository;
import com.uade.tpo.seguridad.ContrasenaHasher;

import java.util.List;

/**
 * ABM de sesiones activas (solo PostgreSQL).
 * Alta = iniciar sesión con email y contraseña; baja = cerrar la sesión;
 * modificación = cambiar su estado (cerrar todas las de un usuario o expirar
 * las que llevan abiertas más de N horas). Un usuario tiene como máximo una
 * sesión activa, garantizado también por un índice único parcial.
 */
public class SesionService {
    public static final int HORAS_EXPIRACION_POR_DEFECTO = 8;
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(SesionService.class);

    private final SesionRepository sesiones;
    private final UsuarioRepository usuarios;

    public SesionService(SesionRepository sesiones, UsuarioRepository usuarios) {
        this.sesiones = sesiones;
        this.usuarios = usuarios;
    }

    public static SesionService fromDatabase() {
        return new SesionService(new JdbcSesionRepository(), new JdbcUsuarioRepository());
    }

    public SesionDetalle iniciarSesion(String email, String contrasena) {
        if (email == null || email.isBlank()) throw new IllegalArgumentException("El email es obligatorio.");
        Usuario usuario = usuarios.findByEmail(email.trim())
                .filter(u -> ContrasenaHasher.coincide(contrasena, u.getContrasenaEncriptada()))
                .orElseThrow(() -> new IllegalArgumentException("Email o contraseña incorrectos."));
        if (Estado.fromValue(usuario.getEstado()) != Estado.ACTIVO) {
            throw new IllegalStateException("El usuario " + usuario.getIdUsuario() + " está inactivo.");
        }
        sesiones.activaDeUsuario(usuario.getIdUsuario()).ifPresent(s -> {
            throw new IllegalStateException("El usuario " + usuario.getIdUsuario()
                    + " ya tiene la sesión activa " + s.idSesion() + ". Ciérrela antes de iniciar otra.");
        });
        SesionDetalle abierta = sesiones.abrir(usuario.getIdUsuario());
        log.info("Sesión {} iniciada por el usuario {}", abierta.idSesion(), abierta.idUsuario());
        return abierta;
    }

    public List<SesionDetalle> sesionesActivas() {
        return sesiones.activas();
    }

    public List<SesionDetalle> historialDeUsuario(int idUsuario) {
        usuarios.findById(idUsuario).orElseThrow(() -> new IllegalArgumentException("Usuario inexistente: " + idUsuario));
        return sesiones.historialDeUsuario(idUsuario);
    }

    public SesionDetalle cerrarSesion(int idSesion) {
        SesionDetalle sesion = sesiones.findById(idSesion)
                .orElseThrow(() -> new IllegalArgumentException("Sesión inexistente: " + idSesion));
        if (sesion.estado() != EstadoSesion.ACTIVA || !sesiones.cerrar(idSesion, EstadoSesion.CERRADA)) {
            throw new IllegalStateException("La sesión " + idSesion + " no está activa.");
        }
        log.info("Sesión {} cerrada", idSesion);
        return sesiones.findById(idSesion).orElseThrow();
    }

    public int cerrarSesionesDeUsuario(int idUsuario) {
        usuarios.findById(idUsuario).orElseThrow(() -> new IllegalArgumentException("Usuario inexistente: " + idUsuario));
        int cerradas = sesiones.cerrarDeUsuario(idUsuario);
        log.info("{} sesión(es) del usuario {} cerrada(s)", cerradas, idUsuario);
        return cerradas;
    }

    public int expirarSesiones(int horas) {
        if (horas < 1) throw new IllegalArgumentException("Las horas deben ser al menos 1.");
        int expiradas = sesiones.expirarIniciadasHaceMasDe(horas);
        log.info("{} sesión(es) con más de {} hora(s) expirada(s)", expiradas, horas);
        return expiradas;
    }
}
