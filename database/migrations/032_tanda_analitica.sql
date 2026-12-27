-- Unidades opcionales para el movimiento original, nunca las filas de su desglose.
CREATE TABLE IF NOT EXISTS movimiento_medida (
  movimiento_id TEXT PRIMARY KEY NOT NULL REFERENCES movimientos(id) ON DELETE CASCADE,
  articulo TEXT NOT NULL CHECK(length(trim(articulo)) BETWEEN 1 AND 70),
  unidad TEXT NOT NULL CHECK(unidad IN ('und','g','kg','ml','l','m','cm','paquete')),
  miles INTEGER NOT NULL CHECK(typeof(miles)='integer' AND miles BETWEEN 1 AND 1000000000)
);
CREATE TRIGGER IF NOT EXISTS medida_gasto_elegible
BEFORE INSERT ON movimiento_medida
WHEN NOT EXISTS(SELECT 1 FROM movimientos m WHERE m.id=NEW.movimiento_id
  AND m.tipo='gasto' AND m.estado='completo' AND m.eliminado_ms IS NULL
  AND m.transferencia_id IS NULL AND COALESCE(m.canal_legacy,'')<>'Conciliación'
  AND NOT EXISTS(SELECT 1 FROM meses_cerrados c WHERE c.mes=substr(m.fecha,1,7)))
BEGIN SELECT RAISE(ABORT,'No se puede asignar una medida a este movimiento'); END;
CREATE TRIGGER IF NOT EXISTS medida_gasto_elegible_actualizar
BEFORE UPDATE ON movimiento_medida
WHEN NOT EXISTS(SELECT 1 FROM movimientos m WHERE m.id=NEW.movimiento_id
  AND m.tipo='gasto' AND m.estado='completo' AND m.eliminado_ms IS NULL
  AND m.transferencia_id IS NULL AND COALESCE(m.canal_legacy,'')<>'Conciliación'
  AND NOT EXISTS(SELECT 1 FROM meses_cerrados c WHERE c.mes=substr(m.fecha,1,7)))
BEGIN SELECT RAISE(ABORT,'No se puede actualizar la medida de este movimiento'); END;
