-- Preparación del modelo para Analítica, Reportes y Predicciones.
-- Idempotente: puede ejecutarse sobre volúmenes existentes y nuevos.

-- Particiones del año siguiente para facturas y pagos (reportes facturables).
CREATE TABLE IF NOT EXISTS factura_2027 PARTITION OF factura
    FOR VALUES FROM ('2027-01-01') TO ('2028-01-01');

CREATE TABLE IF NOT EXISTS pago_2027 PARTITION OF pago
    FOR VALUES FROM ('2027-01-01') TO ('2028-01-01');

-- Solicitud de reportes facturables: cliente al que se factura y factura emitida.
ALTER TABLE solicitud_reporte ADD COLUMN IF NOT EXISTS id_cliente INT;
ALTER TABLE solicitud_reporte ADD COLUMN IF NOT EXISTS costo NUMERIC(14,2);
ALTER TABLE solicitud_reporte ADD COLUMN IF NOT EXISTS id_factura INT;
ALTER TABLE solicitud_reporte ADD COLUMN IF NOT EXISTS fecha_emision_factura DATE;

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'solicitud_reporte_cliente_fk') THEN
        ALTER TABLE solicitud_reporte ADD CONSTRAINT solicitud_reporte_cliente_fk
            FOREIGN KEY (id_cliente) REFERENCES cliente(id_cliente);
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'solicitud_reporte_factura_fk') THEN
        ALTER TABLE solicitud_reporte ADD CONSTRAINT solicitud_reporte_factura_fk
            FOREIGN KEY (id_factura, fecha_emision_factura)
            REFERENCES factura(id_factura, fecha_emision);
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'solicitud_reporte_estado_ck') THEN
        ALTER TABLE solicitud_reporte ADD CONSTRAINT solicitud_reporte_estado_ck
            CHECK (estado IN ('PENDIENTE', 'GENERADO', 'ERROR'));
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'solicitud_reporte_costo_ck') THEN
        ALTER TABLE solicitud_reporte ADD CONSTRAINT solicitud_reporte_costo_ck
            CHECK (costo IS NULL OR costo >= 0);
    END IF;
END $$;

CREATE INDEX IF NOT EXISTS idx_solicitud_reporte_cliente
    ON solicitud_reporte(id_cliente, fecha_solicitud);

-- Prioridades fuera del catálogo PrioridadEnvio (NORMAL, ALTA, URGENTE).
UPDATE envio SET prioridad = 'NORMAL'
WHERE prioridad NOT IN ('NORMAL', 'ALTA', 'URGENTE');

-- Cierra las asignaciones de contenedores de envíos terminados para que la
-- resolución temporal de lecturas no las atribuya a un envío finalizado.
UPDATE envio_contenedor ec
SET fecha_desasignacion = GREATEST(
        ec.fecha_asignacion,
        COALESCE(CASE WHEN e.estado = 'ENTREGADO' THEN e.fecha_entrega_real END,
                 e.fecha_ultima_actualizacion))
FROM envio e
WHERE e.id_envio = ec.id_envio
  AND e.estado IN ('ENTREGADO', 'CANCELADO')
  AND ec.fecha_desasignacion IS NULL;

-- Repara terceros de clientes corrompidos por una versión anterior de
-- JdbcClienteRepository.update, que desplazaba los campos (razón social en el
-- CUIT, etc.). cliente conserva los valores correctos.
UPDATE tercero t
SET razon_social = c.razon_social, cuit = c.cuit, email = c.email,
    telefono = c.telefono, direccion = c.direccion, pais = c.pais, estado = c.estado
FROM cliente c
WHERE t.id_tercero = c.id_cliente
  AND (t.cuit IS DISTINCT FROM c.cuit OR t.razon_social IS DISTINCT FROM c.razon_social
       OR t.estado IS DISTINCT FROM c.estado);
