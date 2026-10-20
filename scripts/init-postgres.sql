CREATE TABLE IF NOT EXISTS rol (
    id_rol SERIAL PRIMARY KEY,
    descripcion VARCHAR(255) NOT NULL,
    nivel_permisos INT NOT NULL,
    estado VARCHAR(50) NOT NULL
);

CREATE TABLE IF NOT EXISTS cliente (
    id_cliente SERIAL PRIMARY KEY,
    razon_social VARCHAR(255) NOT NULL,
    cuit VARCHAR(20) UNIQUE NOT NULL,
    email VARCHAR(255) UNIQUE NOT NULL,
    telefono VARCHAR(50),
    direccion TEXT,
    pais VARCHAR(100),
    estado VARCHAR(50) NOT NULL
);

CREATE TABLE IF NOT EXISTS usuario (
    id_usuario SERIAL PRIMARY KEY,
    id_cliente INT REFERENCES cliente(id_cliente) ON DELETE CASCADE,
    id_rol INT REFERENCES rol(id_rol) ON DELETE RESTRICT,
    nombre VARCHAR(100) NOT NULL,
    apellido VARCHAR(100) NOT NULL,
    email VARCHAR(255) UNIQUE NOT NULL,
    contrasena_encriptada VARCHAR(255) NOT NULL,
    fecha_registro TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    estado VARCHAR(50) NOT NULL
);

CREATE TABLE IF NOT EXISTS sesion (
    id_sesion SERIAL PRIMARY KEY,
    id_usuario INT REFERENCES usuario(id_usuario) ON DELETE CASCADE,
    fecha_inicio TIMESTAMP NOT NULL,
    fecha_fin TIMESTAMP,
    estado VARCHAR(50) NOT NULL
);

CREATE TABLE IF NOT EXISTS cuenta_corriente (
    id_cuenta SERIAL PRIMARY KEY,
    id_cliente INT UNIQUE REFERENCES cliente(id_cliente) ON DELETE CASCADE,
    saldo DECIMAL(15, 2) NOT NULL,
    fecha_actualizacion TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS factura (
    id_factura SERIAL,
    id_cliente INT REFERENCES cliente(id_cliente) ON DELETE RESTRICT,
    fecha_emision DATE NOT NULL,
    importe_total DECIMAL(15, 2) NOT NULL CHECK (importe_total > 0),
    estado VARCHAR(50) NOT NULL CHECK (estado IN ('Pendiente', 'Pagado')),
    PRIMARY KEY (id_factura, fecha_emision)
) PARTITION BY RANGE (fecha_emision);

CREATE TABLE IF NOT EXISTS pago (
    id_pago SERIAL,
    id_factura INT,
    fecha_emision_factura DATE,
    fecha_pago DATE NOT NULL,
    monto DECIMAL(15, 2) NOT NULL CHECK (monto > 0),
    medio_pago VARCHAR(100) NOT NULL,
    PRIMARY KEY (id_pago, fecha_pago),
    FOREIGN KEY (id_factura, fecha_emision_factura)
        REFERENCES factura(id_factura, fecha_emision) ON DELETE RESTRICT
) PARTITION BY RANGE (fecha_pago);

CREATE TABLE IF NOT EXISTS factura_2026 PARTITION OF factura
    FOR VALUES FROM ('2026-01-01') TO ('2027-01-01');

CREATE TABLE IF NOT EXISTS pago_2026 PARTITION OF pago
    FOR VALUES FROM ('2026-01-01') TO ('2027-01-01');
