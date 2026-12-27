CREATE TABLE IF NOT EXISTS pedidos_contraentrega (
    id INTEGER PRIMARY KEY,
    etiqueta TEXT NOT NULL CHECK(length(trim(etiqueta)) BETWEEN 1 AND 80),
    monto_cent INTEGER NOT NULL CHECK(typeof(monto_cent)='integer' AND monto_cent BETWEEN 1 AND 99999999999999),
    moneda TEXT NOT NULL CHECK(length(moneda) BETWEEN 3 AND 8),
    fecha TEXT NOT NULL,
    estado TEXT NOT NULL CHECK(estado IN ('pedido','entregado','cobrado','cancelado')),
    ingreso_id TEXT UNIQUE REFERENCES movimientos(id),
    CHECK(ingreso_id IS NULL OR estado='cobrado')
);
CREATE TRIGGER IF NOT EXISTS pedido_estado_valido
BEFORE UPDATE OF estado ON pedidos_contraentrega
WHEN NOT (OLD.estado=NEW.estado OR (OLD.estado='pedido' AND NEW.estado IN ('entregado','cancelado'))
    OR (OLD.estado='entregado' AND NEW.estado IN ('cobrado','cancelado')))
BEGIN
    SELECT RAISE(ABORT,'La transición del pedido no está disponible');
END;
CREATE TRIGGER IF NOT EXISTS contraentrega_solo_ingreso_existente
BEFORE UPDATE OF ingreso_id ON pedidos_contraentrega
WHEN NEW.ingreso_id IS NOT NULL AND (OLD.ingreso_id IS NOT NULL OR NOT EXISTS(
    SELECT 1 FROM movimientos m WHERE m.id=NEW.ingreso_id AND m.tipo='ingreso'
    AND m.estado='completo' AND m.eliminado_ms IS NULL AND m.transferencia_id IS NULL
    AND COALESCE(m.canal_legacy,'')<>'Conciliación'
    AND COALESCE((SELECT moneda FROM monedas_movimientos WHERE movimiento_id=m.id),'COP')=NEW.moneda
))
BEGIN
    SELECT RAISE(ABORT,'Selecciona un ingreso confirmado, compatible y sin vínculo previo');
END;
CREATE TRIGGER IF NOT EXISTS contraentrega_no_crea_cobro
BEFORE INSERT ON pedidos_contraentrega
WHEN NEW.estado<>'pedido' OR NEW.ingreso_id IS NOT NULL
BEGIN
    SELECT RAISE(ABORT,'Primero crea un pedido separado del libro de movimientos');
END;
CREATE TABLE IF NOT EXISTS retenciones_ingreso_local (
    ingreso_id TEXT PRIMARY KEY REFERENCES movimientos(id),
    bruto_cent INTEGER NOT NULL CHECK(typeof(bruto_cent)='integer' AND bruto_cent BETWEEN 1 AND 99999999999999),
    retenido_cent INTEGER NOT NULL CHECK(typeof(retenido_cent)='integer' AND retenido_cent>=0),
    neto_cent INTEGER NOT NULL CHECK(typeof(neto_cent)='integer' AND neto_cent>0 AND bruto_cent-retenido_cent=neto_cent)
);
CREATE TRIGGER IF NOT EXISTS retencion_vinculo_valido
BEFORE INSERT ON retenciones_ingreso_local
WHEN NOT EXISTS(
    SELECT 1 FROM movimientos m WHERE m.id=NEW.ingreso_id AND m.tipo='ingreso' AND m.estado='completo'
    AND m.eliminado_ms IS NULL AND m.transferencia_id IS NULL AND m.monto_cent=NEW.neto_cent
    AND COALESCE(m.canal_legacy,'')<>'Conciliación')
BEGIN
    SELECT RAISE(ABORT,'El neto debe ser igual a un ingreso confirmado');
END;
