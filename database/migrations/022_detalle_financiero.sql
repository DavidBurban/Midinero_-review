CREATE TABLE IF NOT EXISTS division_movimiento (
    movimiento_id TEXT NOT NULL REFERENCES movimientos(id) ON DELETE CASCADE,
    categoria_id TEXT NOT NULL REFERENCES categorias(id),
    monto_cent INTEGER NOT NULL CHECK (typeof(monto_cent)='integer' AND monto_cent>0),
    PRIMARY KEY (movimiento_id,categoria_id)
);
CREATE TABLE IF NOT EXISTS reembolsos_movimiento (
    ingreso_id TEXT PRIMARY KEY NOT NULL REFERENCES movimientos(id) ON DELETE CASCADE,
    gasto_id TEXT NOT NULL REFERENCES movimientos(id) ON DELETE CASCADE,
    monto_cent INTEGER NOT NULL CHECK (typeof(monto_cent)='integer' AND monto_cent>0),
    CHECK (gasto_id<>ingreso_id)
);
CREATE INDEX IF NOT EXISTS reembolsos_gasto ON reembolsos_movimiento(gasto_id);
CREATE TRIGGER IF NOT EXISTS division_movimiento_valida
BEFORE INSERT ON division_movimiento
WHEN NOT EXISTS (
    SELECT 1 FROM movimientos WHERE id=NEW.movimiento_id AND tipo='gasto' AND estado='completo'
    AND eliminado_ms IS NULL AND transferencia_id IS NULL AND COALESCE(canal_legacy,'')<>'Conciliación'
    AND NEW.monto_cent + COALESCE((SELECT SUM(d.monto_cent) FROM division_movimiento d
        WHERE d.movimiento_id=NEW.movimiento_id AND d.categoria_id<>NEW.categoria_id),0)<=movimientos.monto_cent
)
BEGIN
    SELECT RAISE(ABORT,'partes incompatibles con el gasto');
END;
CREATE TRIGGER IF NOT EXISTS division_movimiento_update
BEFORE UPDATE ON division_movimiento
BEGIN
    SELECT RAISE(ABORT,'reemplaza el reparto completo de forma atómica');
END;
CREATE VIEW IF NOT EXISTS gastos_repartidos AS
WITH valido AS (
    SELECT m.id FROM movimientos m JOIN division_movimiento d ON d.movimiento_id=m.id
    GROUP BY m.id HAVING COUNT(*)>=2 AND SUM(d.monto_cent)=m.monto_cent
)
SELECT m.id,m.fecha,m.tipo,m.estado,m.eliminado_ms,m.canal_legacy,m.categoria_id,m.monto_cent,
       m.monto_cent AS monto_original_cent
FROM movimientos m WHERE NOT EXISTS(SELECT 1 FROM valido v WHERE v.id=m.id)
UNION ALL
SELECT m.id,m.fecha,m.tipo,m.estado,m.eliminado_ms,m.canal_legacy,d.categoria_id,d.monto_cent,m.monto_cent
FROM movimientos m JOIN valido v ON v.id=m.id JOIN division_movimiento d ON d.movimiento_id=m.id;
CREATE TRIGGER IF NOT EXISTS reembolsos_links_valido
BEFORE INSERT ON reembolsos_movimiento
WHEN NOT EXISTS (
    SELECT 1 FROM movimientos g,movimientos i WHERE g.id=NEW.gasto_id AND i.id=NEW.ingreso_id
    AND g.tipo='gasto' AND i.tipo='ingreso'
    AND g.estado='completo' AND i.estado='completo'
    AND g.eliminado_ms IS NULL AND i.eliminado_ms IS NULL
    AND g.transferencia_id IS NULL AND i.transferencia_id IS NULL
    AND COALESCE(g.canal_legacy,'')<>'Conciliación' AND COALESCE(i.canal_legacy,'')<>'Conciliación'
    AND i.fecha>=g.fecha
    AND COALESCE((SELECT mm.moneda FROM monedas_movimientos mm WHERE mm.movimiento_id=g.id),'COP')=
        COALESCE((SELECT mm.moneda FROM monedas_movimientos mm WHERE mm.movimiento_id=i.id),'COP')
    AND NEW.monto_cent<=i.monto_cent
    AND NEW.monto_cent+COALESCE((SELECT SUM(r.monto_cent) FROM reembolsos_movimiento r
        JOIN movimientos cobro ON cobro.id=r.ingreso_id
        WHERE r.gasto_id=NEW.gasto_id AND r.ingreso_id<>NEW.ingreso_id),0)<=g.monto_cent
)
BEGIN
    SELECT RAISE(ABORT,'reembolso incompatible con los movimientos');
END;
CREATE TRIGGER IF NOT EXISTS reembolso_movimiento_update
BEFORE UPDATE ON reembolsos_movimiento
BEGIN
    SELECT RAISE(ABORT,'reemplaza el vínculo de forma atómica');
END;
CREATE TRIGGER IF NOT EXISTS division_proteger_movimiento
BEFORE UPDATE OF monto_cent,tipo,estado,transferencia_id,canal_legacy ON movimientos
WHEN EXISTS(SELECT 1 FROM division_movimiento d WHERE d.movimiento_id=OLD.id)
    AND (NEW.monto_cent<>OLD.monto_cent OR NEW.tipo<>'gasto' OR NEW.estado<>'completo'
      OR NEW.transferencia_id IS NOT NULL OR COALESCE(NEW.canal_legacy,'')='Conciliación')
BEGIN
    SELECT RAISE(ABORT,'quita primero el reparto en categorías del gasto');
END;
CREATE TRIGGER IF NOT EXISTS reembolso_proteger_movimiento
BEFORE UPDATE OF monto_cent,tipo,estado,fecha,transferencia_id,canal_legacy,cuenta_origen_id,cuenta_destino_id ON movimientos
WHEN EXISTS(SELECT 1 FROM reembolsos_movimiento r WHERE r.gasto_id=OLD.id OR r.ingreso_id=OLD.id)
    AND (NEW.monto_cent<>OLD.monto_cent OR NEW.tipo<>OLD.tipo OR NEW.estado<>'completo'
      OR NEW.fecha<>OLD.fecha OR NEW.transferencia_id IS NOT NULL OR COALESCE(NEW.canal_legacy,'')='Conciliación'
      OR NEW.cuenta_origen_id IS NOT OLD.cuenta_origen_id OR NEW.cuenta_destino_id IS NOT OLD.cuenta_destino_id)
BEGIN
    SELECT RAISE(ABORT,'quita primero los vínculos de reembolso');
END;
