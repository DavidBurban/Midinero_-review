CREATE TABLE IF NOT EXISTS recurrencias (
    id TEXT PRIMARY KEY NOT NULL,
    origen_id TEXT REFERENCES movimientos(id) ON DELETE SET NULL,
    nombre TEXT NOT NULL CHECK(length(nombre) BETWEEN 1 AND 200),
    tipo TEXT NOT NULL CHECK(tipo IN ('ingreso','gasto')),
    cuenta_id TEXT REFERENCES cuentas(id),
    categoria_id TEXT REFERENCES categorias(id),
    monto_cent INTEGER NOT NULL CHECK(monto_cent BETWEEN 1 AND 99999999999999),
    moneda TEXT NOT NULL,
    frecuencia TEXT NOT NULL CHECK(frecuencia IN ('DIARIA','SEMANAL','DOS_SEMANAS','MENSUAL','BIMESTRAL','TRIMESTRAL','ANUAL')),
    inicio TEXT NOT NULL,
    hasta TEXT CHECK(hasta IS NULL OR hasta>=inicio),
    siguiente INTEGER NOT NULL DEFAULT 0 CHECK(siguiente>=0),
    activa INTEGER NOT NULL DEFAULT 1 CHECK(activa IN (0,1)),
    confirmar INTEGER NOT NULL DEFAULT 0 CHECK(confirmar IN (0,1)),
    omitidos INTEGER NOT NULL DEFAULT 0 CHECK(omitidos>=0)
);
CREATE TABLE IF NOT EXISTS ocurrencias_recurrentes (
    recurrencia_id TEXT NOT NULL REFERENCES recurrencias(id),
    fecha TEXT NOT NULL,
    movimiento_id TEXT NOT NULL UNIQUE REFERENCES movimientos(id),
    PRIMARY KEY(recurrencia_id,fecha)
);
