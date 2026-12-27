-- Anotaciones de conciliación y análisis; nunca generan ni ajustan movimientos.
CREATE TABLE IF NOT EXISTS sesiones_cuadre (
    id INTEGER PRIMARY KEY,
    cuenta_id TEXT NOT NULL REFERENCES cuentas(id),
    moneda TEXT NOT NULL,
    registrado_ms INTEGER NOT NULL,
    declarado_cent INTEGER NOT NULL,
    registrado_cent INTEGER NOT NULL,
    diferencia_cent INTEGER NOT NULL CHECK(diferencia_cent=declarado_cent-registrado_cent),
    revisar_extracto INTEGER NOT NULL CHECK(revisar_extracto IN (0,1)),
    revisar_movimientos INTEGER NOT NULL CHECK(revisar_movimientos IN (0,1))
);
CREATE INDEX IF NOT EXISTS sesiones_cuadre_cuenta ON sesiones_cuadre(cuenta_id,registrado_ms DESC);
CREATE TABLE IF NOT EXISTS correccion_periodo (
    movimiento_id TEXT PRIMARY KEY NOT NULL REFERENCES movimientos(id) ON DELETE CASCADE,
    mes_original TEXT NOT NULL CHECK(mes_original GLOB '[0-9][0-9][0-9][0-9]-[0-9][0-9]'),
    registrado_ms INTEGER NOT NULL
);
CREATE TRIGGER IF NOT EXISTS correccion_periodo_vinculo_valido
BEFORE INSERT ON correccion_periodo
WHEN NOT EXISTS(
    SELECT 1 FROM movimientos m JOIN meses_cerrados c ON c.mes=NEW.mes_original
    WHERE m.id=NEW.movimiento_id AND m.eliminado_ms IS NULL AND m.estado='completo'
    AND substr(m.fecha,1,7)>c.mes
    AND NOT EXISTS(SELECT 1 FROM meses_cerrados x WHERE x.mes=substr(m.fecha,1,7))
)
BEGIN SELECT RAISE(ABORT,'Corrección no compatible con el periodo'); END;
CREATE TABLE IF NOT EXISTS movimiento_consumo (
    movimiento_id TEXT PRIMARY KEY NOT NULL REFERENCES movimientos(id) ON DELETE CASCADE,
    tipo TEXT NOT NULL CHECK(tipo IN ('esencial','opcional'))
);
CREATE TRIGGER IF NOT EXISTS movimiento_consumo_vinculo_valido
BEFORE INSERT ON movimiento_consumo
WHEN NOT EXISTS(
    SELECT 1 FROM movimientos m WHERE m.id=NEW.movimiento_id AND m.eliminado_ms IS NULL
    AND m.tipo='gasto' AND m.estado='completo' AND COALESCE(m.canal_legacy,'')<>'Conciliación'
    AND NOT EXISTS(SELECT 1 FROM meses_cerrados x WHERE x.mes=substr(m.fecha,1,7))
)
BEGIN SELECT RAISE(ABORT,'Clasificación no disponible para este gasto'); END;
