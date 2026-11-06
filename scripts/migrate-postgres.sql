-- =============================================================================
-- PostgreSQL: cambios de esquema para bases creadas antes del 2026-11-06.
-- init-postgres.sql solo crea lo que no existe, así que no agrega columnas ni
-- quita restricciones en tablas ya creadas. Este script lo hace.
-- Idempotente: puede ejecutarse varias veces. Lo ejecuta migrate-postgres.ps1
-- después de init-postgres.sql.
-- =============================================================================
BEGIN;

-- Saldos con signo (+ a favor, - en contra): ya no se exige saldo >= 0.
ALTER TABLE cuenta_corriente DROP CONSTRAINT IF EXISTS cuenta_corriente_saldo_ck;

-- Costo de cada tercero del tramo (G17) y países del tramo.
ALTER TABLE tramo ADD COLUMN IF NOT EXISTS costo_proveedor NUMERIC(14,2);
ALTER TABLE tramo ADD COLUMN IF NOT EXISTS costo_operador NUMERIC(14,2);
ALTER TABLE tramo ADD COLUMN IF NOT EXISTS origen_pais VARCHAR(80);
ALTER TABLE tramo ADD COLUMN IF NOT EXISTS destino_pais VARCHAR(80);

-- Tramos anteriores: el costo total se reparte 60 % operador / 40 % proveedor,
-- como en los seeds. Los que no tienen tercero no reciben su parte.
UPDATE tramo
SET costo_operador = CASE WHEN id_operador_logistico IS NULL THEN NULL
                          WHEN id_proveedor IS NULL THEN costo
                          ELSE ROUND(costo * 0.6, 2) END,
    costo_proveedor = CASE WHEN id_proveedor IS NULL THEN NULL
                           WHEN id_operador_logistico IS NULL THEN costo
                           ELSE costo - ROUND(costo * 0.6, 2) END
WHERE costo IS NOT NULL AND costo_operador IS NULL AND costo_proveedor IS NULL;

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'tramo_costo_proveedor_ck') THEN
        ALTER TABLE tramo ADD CONSTRAINT tramo_costo_proveedor_ck
            CHECK (costo_proveedor IS NULL OR costo_proveedor >= 0);
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'tramo_costo_operador_ck') THEN
        ALTER TABLE tramo ADD CONSTRAINT tramo_costo_operador_ck
            CHECK (costo_operador IS NULL OR costo_operador >= 0);
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'tramo_costo_total_ck') THEN
        ALTER TABLE tramo ADD CONSTRAINT tramo_costo_total_ck CHECK (
            costo IS NULL OR costo = COALESCE(costo_proveedor, 0) + COALESCE(costo_operador, 0));
    END IF;
END $$;

COMMIT;

-- Nota: los movimientos de cuenta corriente anteriores usaban otra convención de
-- signos (obligaciones con terceros como DEBITO). Para datos de prueba, volver a
-- cargar los seeds; para empezar de cero, recrear las bases (ver README).
