-- Usuarios y sesiones de demostración (IDs 9201-9204 y 9001-9005). Idempotente.
-- Contraseña de prueba de todos los usuarios: Demo-2026 (SHA-256, como la aplicación).
-- Las fechas usan la hora de Argentina, la misma zona que la sesión JDBC de la aplicación;
-- el contenedor de PostgreSQL corre en UTC.

SET TIME ZONE 'America/Argentina/Buenos_Aires';

BEGIN;

INSERT INTO usuario (id_usuario, id_cliente, id_rol, nombre, apellido, email, contrasena_encriptada, fecha_registro, estado)
VALUES
    (9201, NULL, 2, 'Ana', 'Administradora', 'admin.test@logistica.local', encode(sha256(convert_to('Demo-2026', 'UTF8')), 'hex'), '2026-01-10 09:00', 'ACTIVO'),
    (9202, NULL, 1, 'Bruno', 'Operaciones', 'empleado.test.1@logistica.local', encode(sha256(convert_to('Demo-2026', 'UTF8')), 'hex'), '2026-02-01 09:00', 'ACTIVO'),
    (9203, NULL, 1, 'Carla', 'Monitoreo', 'empleado.test.2@logistica.local', encode(sha256(convert_to('Demo-2026', 'UTF8')), 'hex'), '2026-03-15 09:00', 'ACTIVO'),
    (9204, NULL, 1, 'Diego', 'Exempleado', 'empleado.test.3@logistica.local', encode(sha256(convert_to('Demo-2026', 'UTF8')), 'hex'), '2026-01-20 09:00', 'INACTIVO')
ON CONFLICT (id_usuario) DO UPDATE SET
    id_rol = EXCLUDED.id_rol, nombre = EXCLUDED.nombre, apellido = EXCLUDED.apellido, email = EXCLUDED.email,
    contrasena_encriptada = EXCLUDED.contrasena_encriptada, estado = EXCLUDED.estado;

-- Cierra sesiones abiertas desde la terminal por estos usuarios para no chocar
-- con el índice único de sesión activa al restaurar las de demostración.
UPDATE sesion SET estado = 'CERRADA', fecha_fin = GREATEST(LOCALTIMESTAMP, fecha_inicio)
WHERE id_usuario BETWEEN 9201 AND 9204 AND id_sesion NOT BETWEEN 9001 AND 9005 AND estado = 'ACTIVA';

INSERT INTO sesion (id_sesion, id_usuario, fecha_inicio, fecha_fin, estado)
VALUES
    (9001, 9201, LOCALTIMESTAMP - INTERVAL '2 hours', NULL, 'ACTIVA'),
    (9002, 9202, LOCALTIMESTAMP - INTERVAL '30 hours', NULL, 'ACTIVA'),   -- olvidada: la expira la opción [6] con 8 h
    (9003, 9203, LOCALTIMESTAMP - INTERVAL '1 day 6 hours', LOCALTIMESTAMP - INTERVAL '1 day', 'CERRADA'),
    (9004, 9202, LOCALTIMESTAMP - INTERVAL '3 days 8 hours', LOCALTIMESTAMP - INTERVAL '3 days', 'EXPIRADA'),
    (9005, 9204, '2026-03-02 08:30', '2026-03-02 17:45', 'CERRADA')
ON CONFLICT (id_sesion) DO UPDATE SET
    id_usuario = EXCLUDED.id_usuario, fecha_inicio = EXCLUDED.fecha_inicio,
    fecha_fin = EXCLUDED.fecha_fin, estado = EXCLUDED.estado;

SELECT setval(pg_get_serial_sequence('usuario', 'id_usuario'), GREATEST((SELECT MAX(id_usuario) FROM usuario), 1));
SELECT setval(pg_get_serial_sequence('sesion', 'id_sesion'), GREATEST((SELECT MAX(id_sesion) FROM sesion), 1));

COMMIT;
