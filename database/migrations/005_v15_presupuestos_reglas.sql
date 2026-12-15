CREATE TABLE IF NOT EXISTS presupuestos (
    categoria_id TEXT NOT NULL REFERENCES categorias(id),
    mes TEXT NOT NULL CHECK (mes GLOB '[0-9][0-9][0-9][0-9]-[0-9][0-9]' AND substr(mes,6,2) BETWEEN '01' AND '12'),
    limite_cent INTEGER NOT NULL CHECK (limite_cent BETWEEN 1 AND 99999999999999),
    PRIMARY KEY (categoria_id,mes)
);
CREATE TABLE IF NOT EXISTS alias_avisos (
    id TEXT PRIMARY KEY NOT NULL,
    palabra TEXT NOT NULL UNIQUE CHECK (length(palabra) BETWEEN 2 AND 80),
    categoria_id TEXT REFERENCES categorias(id),
    cuenta_id TEXT REFERENCES cuentas(id),
    CHECK (categoria_id IS NOT NULL OR cuenta_id IS NOT NULL)
);
CREATE TABLE IF NOT EXISTS duplicados_descartados (
    primero_id TEXT NOT NULL REFERENCES movimientos(id),
    segundo_id TEXT NOT NULL REFERENCES movimientos(id),
    PRIMARY KEY (primero_id,segundo_id),
    CHECK (primero_id < segundo_id)
);
CREATE INDEX IF NOT EXISTS claves_aviso_movimiento ON claves_aviso_android(movimiento_id);
