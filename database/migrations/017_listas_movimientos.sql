CREATE TABLE IF NOT EXISTS listas_movimientos (
    id TEXT NOT NULL PRIMARY KEY,
    nombre TEXT NOT NULL CHECK(length(nombre) BETWEEN 1 AND 80),
    clave TEXT NOT NULL UNIQUE CHECK(length(clave) BETWEEN 1 AND 80)
);
CREATE TABLE IF NOT EXISTS movimientos_en_lista (
    lista_id TEXT NOT NULL REFERENCES listas_movimientos(id) ON DELETE CASCADE,
    movimiento_id TEXT NOT NULL REFERENCES movimientos(id) ON DELETE CASCADE,
    PRIMARY KEY (lista_id,movimiento_id)
);
CREATE INDEX IF NOT EXISTS movimientos_en_lista_por_movimiento ON movimientos_en_lista(movimiento_id);
