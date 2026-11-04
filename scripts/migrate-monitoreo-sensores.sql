UPDATE sensor SET estado_actual = 'ERROR' WHERE estado_actual = 'FALLA';
UPDATE sensor SET estado_actual = 'ALERTA' WHERE estado_actual = 'BATERIA_BAJA';

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'sensor_estado_actual_ck') THEN
        ALTER TABLE sensor ADD CONSTRAINT sensor_estado_actual_ck
            CHECK (estado_actual IN ('ACTIVO', 'INACTIVO', 'ALERTA', 'ERROR'));
    END IF;
END $$;
