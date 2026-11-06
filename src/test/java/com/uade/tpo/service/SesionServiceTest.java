package com.uade.tpo.service;

import com.uade.tpo.model.dto.sesion.SesionDetalle;
import com.uade.tpo.model.relacional.EstadoSesion;
import com.uade.tpo.model.relacional.Usuario;
import com.uade.tpo.repository.SesionRepository;
import com.uade.tpo.repository.UsuarioRepository;
import com.uade.tpo.seguridad.ContrasenaHasher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class SesionServiceTest {
    private static final String CLAVE = "Demo-2026";
    private InMemorySesionRepository sesiones;
    private SesionService service;

    @BeforeEach
    void setUp() {
        sesiones = new InMemorySesionRepository();
        FixedUsuarioRepository usuarios = new FixedUsuarioRepository(List.of(
                usuario(1, "activo@test.local", "ACTIVO"),
                usuario(2, "inactivo@test.local", "INACTIVO")));
        service = new SesionService(sesiones, usuarios);
    }

    @Test
    void iniciarSesionConCredencialesValidasAbreUnaSesionActiva() {
        SesionDetalle sesion = service.iniciarSesion("ACTIVO@test.local", CLAVE);

        assertEquals(1, sesion.idUsuario());
        assertEquals(EstadoSesion.ACTIVA, sesion.estado());
        assertEquals(List.of(sesion), service.sesionesActivas());
    }

    @Test
    void contrasenaIncorrectaOEmailInexistenteNoRevelanCualFallo() {
        IllegalArgumentException mala = assertThrows(IllegalArgumentException.class,
                () -> service.iniciarSesion("activo@test.local", "otra"));
        IllegalArgumentException inexistente = assertThrows(IllegalArgumentException.class,
                () -> service.iniciarSesion("nadie@test.local", CLAVE));
        assertEquals(mala.getMessage(), inexistente.getMessage());
        assertTrue(service.sesionesActivas().isEmpty());
    }

    @Test
    void usuarioInactivoNoPuedeIniciarSesion() {
        assertThrows(IllegalStateException.class, () -> service.iniciarSesion("inactivo@test.local", CLAVE));
    }

    @Test
    void unUsuarioNoPuedeTenerDosSesionesActivas() {
        service.iniciarSesion("activo@test.local", CLAVE);

        assertThrows(IllegalStateException.class, () -> service.iniciarSesion("activo@test.local", CLAVE));
        assertEquals(1, service.sesionesActivas().size());
    }

    @Test
    void cerrarSesionLaSacaDeLasActivasYQuedaEnElHistorial() {
        SesionDetalle sesion = service.iniciarSesion("activo@test.local", CLAVE);

        SesionDetalle cerrada = service.cerrarSesion(sesion.idSesion());

        assertEquals(EstadoSesion.CERRADA, cerrada.estado());
        assertNotNull(cerrada.fechaFin());
        assertTrue(service.sesionesActivas().isEmpty());
        assertEquals(1, service.historialDeUsuario(1).size());
        assertThrows(IllegalStateException.class, () -> service.cerrarSesion(sesion.idSesion()));
        assertThrows(IllegalArgumentException.class, () -> service.cerrarSesion(999));
    }

    @Test
    void cerrarSesionesDeUsuarioYExpirarCambianElEstado() {
        service.iniciarSesion("activo@test.local", CLAVE);
        assertEquals(1, service.cerrarSesionesDeUsuario(1));
        assertEquals(0, service.cerrarSesionesDeUsuario(1));

        SesionDetalle vieja = service.iniciarSesion("activo@test.local", CLAVE);
        sesiones.envejecer(vieja.idSesion(), 10);
        assertEquals(0, service.expirarSesiones(12));
        assertEquals(1, service.expirarSesiones(8));
        assertEquals(EstadoSesion.EXPIRADA, sesiones.findById(vieja.idSesion()).orElseThrow().estado());
        assertThrows(IllegalArgumentException.class, () -> service.expirarSesiones(0));
        assertThrows(IllegalArgumentException.class, () -> service.historialDeUsuario(99));
    }

    private static Usuario usuario(int id, String email, String estado) {
        return new Usuario(id, null, 1, "Nombre" + id, "Apellido", email, ContrasenaHasher.hash(CLAVE),
                LocalDateTime.now(), estado);
    }

    private static final class FixedUsuarioRepository implements UsuarioRepository {
        private final List<Usuario> data;

        FixedUsuarioRepository(List<Usuario> data) { this.data = data; }

        public Usuario create(Usuario value) { throw new UnsupportedOperationException(); }

        public Optional<Usuario> findById(Integer id) {
            return data.stream().filter(u -> id.equals(u.getIdUsuario())).findFirst();
        }

        public List<Usuario> findAll() { return data; }

        public Usuario update(Usuario value) { throw new UnsupportedOperationException(); }

        public void delete(Integer id) { throw new UnsupportedOperationException(); }
    }

    private static final class InMemorySesionRepository implements SesionRepository {
        private final Map<Integer, SesionDetalle> data = new LinkedHashMap<>();
        private int sequence = 1;

        public SesionDetalle abrir(int idUsuario) {
            SesionDetalle s = new SesionDetalle(sequence++, idUsuario, "", "", "EMPLEADO",
                    LocalDateTime.now(), null, EstadoSesion.ACTIVA, 0);
            data.put(s.idSesion(), s);
            return s;
        }

        public Optional<SesionDetalle> findById(int idSesion) { return Optional.ofNullable(data.get(idSesion)); }

        public Optional<SesionDetalle> activaDeUsuario(int idUsuario) {
            return activas().stream().filter(s -> s.idUsuario() == idUsuario).findFirst();
        }

        public List<SesionDetalle> activas() {
            return data.values().stream().filter(s -> s.estado() == EstadoSesion.ACTIVA).toList();
        }

        public List<SesionDetalle> historialDeUsuario(int idUsuario) {
            return data.values().stream().filter(s -> s.idUsuario() == idUsuario).toList();
        }

        public boolean cerrar(int idSesion, EstadoSesion estadoFinal) {
            SesionDetalle s = data.get(idSesion);
            if (s == null || s.estado() != EstadoSesion.ACTIVA) return false;
            data.put(idSesion, new SesionDetalle(s.idSesion(), s.idUsuario(), s.email(), s.nombreCompleto(), s.rol(),
                    s.fechaInicio(), LocalDateTime.now(), estadoFinal, s.minutos()));
            return true;
        }

        public int cerrarDeUsuario(int idUsuario) {
            return (int) activas().stream().filter(s -> s.idUsuario() == idUsuario)
                    .filter(s -> cerrar(s.idSesion(), EstadoSesion.CERRADA)).count();
        }

        public int expirarIniciadasHaceMasDe(int horas) {
            LocalDateTime limite = LocalDateTime.now().minusHours(horas);
            return (int) activas().stream().filter(s -> s.fechaInicio().isBefore(limite))
                    .filter(s -> cerrar(s.idSesion(), EstadoSesion.EXPIRADA)).count();
        }

        void envejecer(int idSesion, int horas) {
            SesionDetalle s = data.get(idSesion);
            data.put(idSesion, new SesionDetalle(s.idSesion(), s.idUsuario(), s.email(), s.nombreCompleto(), s.rol(),
                    s.fechaInicio().minusHours(horas), s.fechaFin(), s.estado(), s.minutos()));
        }
    }
}
