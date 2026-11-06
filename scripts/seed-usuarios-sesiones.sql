-- Usuarios y sesiones de demostración (IDs 9201-9208 y 9001-9010). Idempotente.
-- Contraseña de prueba de todos los usuarios: Demo-2026 (SHA-256, como la aplicación).
-- Las fechas usan la hora de Argentina, la misma zona que la sesión JDBC de la aplicación;
-- el contenedor de PostgreSQL corre en UTC.

SET TIME ZONE 'America/Argentina/Buenos_Aires';

BEGIN;

INSERT INTO usuario (id_usuario, id_cliente, id_rol, nombre, apellido, email, contrasena_encriptada, fecha_registro, estado)
VALUES
    (9201, NULL, 2, 'Mariana', 'Gómez', 'mariana.gomez@polilog.com.ar', encode(sha256(convert_to('Demo-2026', 'UTF8')), 'hex'), '2026-01-10 09:00', 'ACTIVO'),
    (9202, NULL, 1, 'Javier', 'Romero', 'javier.romero@polilog.com.ar', encode(sha256(convert_to('Demo-2026', 'UTF8')), 'hex'), '2026-02-01 09:00', 'ACTIVO'),
    (9203, NULL, 1, 'Carolina', 'Medina', 'carolina.medina@polilog.com.ar', encode(sha256(convert_to('Demo-2026', 'UTF8')), 'hex'), '2026-03-15 09:00', 'ACTIVO'),
    (9204, NULL, 1, 'Diego', 'Sosa', 'diego.sosa@polilog.com.ar', encode(sha256(convert_to('Demo-2026', 'UTF8')), 'hex'), '2026-01-20 09:00', 'INACTIVO'),
    (9205, NULL, 2, 'Federico', 'Acosta', 'federico.acosta@polilog.com.ar', encode(sha256(convert_to('Demo-2026', 'UTF8')), 'hex'), '2026-01-12 09:00', 'ACTIVO'),
    (9206, NULL, 1, 'Valeria', 'Benítez', 'valeria.benitez@polilog.com.ar', encode(sha256(convert_to('Demo-2026', 'UTF8')), 'hex'), '2026-04-06 09:00', 'ACTIVO'),
    (9207, NULL, 1, 'Martín', 'Herrera', 'martin.herrera@polilog.com.ar', encode(sha256(convert_to('Demo-2026', 'UTF8')), 'hex'), '2026-05-18 09:00', 'ACTIVO'),
    (9208, NULL, 1, 'Paula', 'Domínguez', 'paula.dominguez@polilog.com.ar', encode(sha256(convert_to('Demo-2026', 'UTF8')), 'hex'), '2026-08-03 09:00', 'ACTIVO')
ON CONFLICT (id_usuario) DO UPDATE SET
    id_rol = EXCLUDED.id_rol, nombre = EXCLUDED.nombre, apellido = EXCLUDED.apellido, email = EXCLUDED.email,
    contrasena_encriptada = EXCLUDED.contrasena_encriptada, estado = EXCLUDED.estado;

-- Cierra sesiones abiertas desde la terminal por estos usuarios para no chocar
-- con el índice único de sesión activa al restaurar las de demostración.
UPDATE sesion SET estado = 'CERRADA', fecha_fin = GREATEST(LOCALTIMESTAMP, fecha_inicio)
WHERE id_usuario BETWEEN 9201 AND 9208 AND id_sesion NOT BETWEEN 9001 AND 9010 AND estado = 'ACTIVA';

INSERT INTO sesion (id_sesion, id_usuario, fecha_inicio, fecha_fin, estado)
VALUES
    (9001, 9201, LOCALTIMESTAMP - INTERVAL '2 hours', NULL, 'ACTIVA'),
    (9002, 9202, LOCALTIMESTAMP - INTERVAL '30 hours', NULL, 'ACTIVA'),   -- olvidada: la expira la opción [6] con 8 h
    (9003, 9203, LOCALTIMESTAMP - INTERVAL '1 day 6 hours', LOCALTIMESTAMP - INTERVAL '1 day', 'CERRADA'),
    (9004, 9202, LOCALTIMESTAMP - INTERVAL '3 days 8 hours', LOCALTIMESTAMP - INTERVAL '3 days', 'EXPIRADA'),
    (9005, 9204, '2026-03-02 08:30', '2026-03-02 17:45', 'CERRADA'),
    (9006, 9205, LOCALTIMESTAMP - INTERVAL '1 hour', NULL, 'ACTIVA'),
    (9007, 9206, LOCALTIMESTAMP - INTERVAL '1 day 9 hours', LOCALTIMESTAMP - INTERVAL '1 day 1 hour', 'CERRADA'),
    (9008, 9207, LOCALTIMESTAMP - INTERVAL '20 minutes', NULL, 'ACTIVA'),
    (9009, 9206, LOCALTIMESTAMP - INTERVAL '5 days 10 hours', LOCALTIMESTAMP - INTERVAL '5 days 2 hours', 'EXPIRADA'),
    (9010, 9208, LOCALTIMESTAMP - INTERVAL '2 days 9 hours', LOCALTIMESTAMP - INTERVAL '2 days 1 hour', 'CERRADA')
ON CONFLICT (id_sesion) DO UPDATE SET
    id_usuario = EXCLUDED.id_usuario, fecha_inicio = EXCLUDED.fecha_inicio,
    fecha_fin = EXCLUDED.fecha_fin, estado = EXCLUDED.estado;

SELECT setval(pg_get_serial_sequence('usuario', 'id_usuario'), GREATEST((SELECT MAX(id_usuario) FROM usuario), 1));
SELECT setval(pg_get_serial_sequence('sesion', 'id_sesion'), GREATEST((SELECT MAX(id_sesion) FROM sesion), 1));

COMMIT;
