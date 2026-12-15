CREATE TABLE IF NOT EXISTS cuentas_favoritas (
    posicion INTEGER PRIMARY KEY CHECK (posicion BETWEEN 1 AND 5),
    cuenta_id TEXT NOT NULL UNIQUE REFERENCES cuentas(id)
);
CREATE TABLE IF NOT EXISTS cuentas_saldo_inicial (
    cuenta_id TEXT PRIMARY KEY NOT NULL REFERENCES cuentas(id),
    fecha TEXT NOT NULL,
    monto_cent INTEGER NOT NULL CHECK (monto_cent BETWEEN -99999999999999 AND 99999999999999)
);
CREATE TABLE IF NOT EXISTS bolsillos_cuenta (
    id TEXT PRIMARY KEY NOT NULL,
    cuenta_id TEXT NOT NULL REFERENCES cuentas(id),
    nombre TEXT NOT NULL COLLATE NOCASE,
    monto_cent INTEGER NOT NULL CHECK (monto_cent BETWEEN 0 AND 99999999999999),
    UNIQUE(cuenta_id,nombre)
);
CREATE INDEX IF NOT EXISTS movimientos_destino
    ON movimientos(cuenta_destino_id,fecha) WHERE eliminado_ms IS NULL;
CREATE VIEW IF NOT EXISTS apuntes_de_cuenta AS
SELECT m.cuenta_destino_id AS cuenta_id,m.fecha,m.monto_cent
FROM movimientos m
WHERE m.cuenta_destino_id IS NOT NULL AND m.tipo IN ('ingreso','transferencia')
  AND m.estado='completo' AND m.eliminado_ms IS NULL
UNION ALL
SELECT m.cuenta_origen_id,m.fecha,-m.monto_cent
FROM movimientos m
WHERE m.cuenta_origen_id IS NOT NULL AND m.tipo IN ('gasto','transferencia')
  AND m.estado='completo' AND m.eliminado_ms IS NULL;
