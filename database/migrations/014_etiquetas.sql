CREATE TABLE IF NOT EXISTS etiquetas (
    id TEXT NOT NULL PRIMARY KEY,
    nombre TEXT NOT NULL CHECK(length(nombre) BETWEEN 1 AND 40),
    clave TEXT NOT NULL UNIQUE CHECK(clave <> '')
);
CREATE TABLE IF NOT EXISTS etiquetas_movimiento (
    movimiento_id TEXT NOT NULL REFERENCES movimientos(id) ON DELETE CASCADE,
    etiqueta_id TEXT NOT NULL REFERENCES etiquetas(id) ON DELETE CASCADE,
    PRIMARY KEY(movimiento_id, etiqueta_id)
);
CREATE INDEX IF NOT EXISTS etiquetas_movimiento_etiqueta ON etiquetas_movimiento(etiqueta_id);
