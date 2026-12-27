-- Datos originales de una cuenta portable cuando la representación local requiere adaptaciones.
CREATE TABLE IF NOT EXISTS intercambio_cuentas_meta (
    cuenta_id TEXT PRIMARY KEY NOT NULL REFERENCES cuentas(id) ON DELETE CASCADE,
    nombre TEXT NOT NULL,
    entidad TEXT NOT NULL,
    tipo TEXT NOT NULL CHECK(tipo IN ('efectivo','bajo','ordinario','ahorros','corriente','sin_definir')),
    uso TEXT NOT NULL CHECK(uso IN ('personal','negocio','sin_clasificar')),
    alias_local TEXT NOT NULL,
    entidad_local TEXT NOT NULL,
    tipo_local TEXT NOT NULL,
    saldo_local_cent INTEGER NOT NULL,
    fecha_local TEXT,
    fecha_portable TEXT
);
