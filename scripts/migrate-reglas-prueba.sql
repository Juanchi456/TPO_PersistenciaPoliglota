INSERT INTO regla_monitoreo
    (id_regla, tipo_sensor, variable, operador, valor_umbral, unidad,
     severidad, estado, fecha_vigencia_desde, fecha_vigencia_hasta)
VALUES
    ('TEST-REGLA-TEMP', 'TEMP', 'temperatura', '>', 8.0, 'C',
     'ALTA', 'ACTIVO', CURRENT_TIMESTAMP, NULL),
    ('TEST-REGLA-TEMPERATURA', 'TEMPERATURA', 'temperatura', '>', 8.0, 'C',
     'ALTA', 'ACTIVO', CURRENT_TIMESTAMP, NULL),
    ('TEST-REGLA-HUMEDAD', 'HUMEDAD', 'humedad', '>', 90.0, '%',
     'MEDIA', 'ACTIVO', CURRENT_TIMESTAMP, NULL)
ON CONFLICT (id_regla) DO NOTHING;
