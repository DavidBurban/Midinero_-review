-- Herramientas de negocio locales. Las vinculaciones anotan movimientos existentes; no crean apuntes.
CREATE TABLE IF NOT EXISTS negocio_productos (
    id INTEGER PRIMARY KEY, nombre TEXT NOT NULL COLLATE NOCASE UNIQUE
    CHECK(length(trim(nombre)) BETWEEN 1 AND 80)
);
CREATE TABLE IF NOT EXISTS negocio_margen (
    producto_id INTEGER NOT NULL REFERENCES negocio_productos(id) ON DELETE CASCADE,
    movimiento_id TEXT NOT NULL REFERENCES movimientos(id) ON DELETE CASCADE,
    cent INTEGER NOT NULL CHECK(typeof(cent)='integer' AND cent BETWEEN 1 AND 99999999999999),
    PRIMARY KEY(producto_id,movimiento_id)
);
CREATE INDEX IF NOT EXISTS negocio_margen_movimiento ON negocio_margen(movimiento_id);
CREATE TABLE IF NOT EXISTS negocio_lotes (
    id INTEGER PRIMARY KEY,
    producto_id INTEGER NOT NULL REFERENCES negocio_productos(id),
    nota TEXT NOT NULL CHECK(length(nota)<=100),
    fecha TEXT NOT NULL,
    unidades INTEGER NOT NULL CHECK(typeof(unidades)='integer' AND unidades BETWEEN 1 AND 1000000),
    costo_unitario_cent INTEGER NOT NULL CHECK(typeof(costo_unitario_cent)='integer' AND costo_unitario_cent BETWEEN 0 AND 99999999999)
);
CREATE TABLE IF NOT EXISTS negocio_salidas (
    id INTEGER PRIMARY KEY,
    lote_id INTEGER NOT NULL REFERENCES negocio_lotes(id),
    fecha TEXT NOT NULL,
    unidades INTEGER NOT NULL CHECK(typeof(unidades)='integer' AND unidades BETWEEN 1 AND 1000000)
);
CREATE INDEX IF NOT EXISTS negocio_lotes_producto ON negocio_lotes(producto_id);
CREATE INDEX IF NOT EXISTS negocio_salidas_lote ON negocio_salidas(lote_id);

CREATE TABLE IF NOT EXISTS negocio_ventas (
    id INTEGER PRIMARY KEY, referencia TEXT NOT NULL CHECK(length(trim(referencia)) BETWEEN 1 AND 100),
    fecha TEXT NOT NULL, total_cent INTEGER NOT NULL CHECK(typeof(total_cent)='integer' AND total_cent BETWEEN 1 AND 99999999999999)
);
CREATE TABLE IF NOT EXISTS negocio_cobros (
    venta_id INTEGER NOT NULL REFERENCES negocio_ventas(id) ON DELETE CASCADE,
    movimiento_id TEXT NOT NULL REFERENCES movimientos(id) ON DELETE CASCADE,
    cent INTEGER NOT NULL CHECK(typeof(cent)='integer' AND cent BETWEEN 1 AND 99999999999999),
    PRIMARY KEY(venta_id,movimiento_id)
);
CREATE INDEX IF NOT EXISTS negocio_cobros_movimiento ON negocio_cobros(movimiento_id);

CREATE VIEW IF NOT EXISTS negocio_mov_valido AS
SELECT m.id,m.tipo,m.fecha,m.motivo,m.monto_cent,m.cuenta_destino_id FROM movimientos m
WHERE m.estado='completo' AND m.eliminado_ms IS NULL AND m.transferencia_id IS NULL
AND m.tipo IN('ingreso','gasto') AND COALESCE(m.canal_legacy,'')<>'Conciliación'
AND NOT EXISTS (SELECT 1 FROM monedas_movimientos m2 WHERE m2.movimiento_id=m.id AND m2.moneda<>'COP');

CREATE VIEW IF NOT EXISTS negocio_margen_vigente AS
SELECT n.producto_id,n.movimiento_id,n.cent,m.tipo,m.fecha FROM negocio_margen n
JOIN negocio_mov_valido m ON m.id=n.movimiento_id
WHERE m.monto_cent>=(SELECT SUM(x.cent) FROM negocio_margen x WHERE x.movimiento_id=m.id);

CREATE TRIGGER IF NOT EXISTS negocio_margen_capacidad
BEFORE INSERT ON negocio_margen
WHEN NOT EXISTS (
    SELECT 1 FROM negocio_mov_valido m WHERE m.id=NEW.movimiento_id AND
    NEW.cent + COALESCE((SELECT SUM(x.cent) FROM negocio_margen x
       WHERE x.movimiento_id=m.id AND x.producto_id<>NEW.producto_id),0) <= m.monto_cent
)
BEGIN
    SELECT RAISE(ABORT,'La asignación supera el monto confirmado o el movimiento no es apto');
END;

CREATE TRIGGER IF NOT EXISTS negocio_margen_no_editar
BEFORE UPDATE ON negocio_margen
BEGIN
    SELECT RAISE(ABORT,'Reemplaza la asignación de negocio');
END;

CREATE TRIGGER IF NOT EXISTS negocio_salida_stock
BEFORE INSERT ON negocio_salidas
WHEN NOT EXISTS(
    SELECT 1 FROM negocio_lotes l WHERE l.id=NEW.lote_id AND NEW.fecha>=l.fecha
    AND NEW.unidades + COALESCE((SELECT SUM(s.unidades) FROM negocio_salidas s WHERE s.lote_id=l.id),0) <= l.unidades
)
BEGIN
    SELECT RAISE(ABORT,'La salida supera el inventario disponible');
END;

CREATE TRIGGER IF NOT EXISTS negocio_salida_no_editar
BEFORE UPDATE ON negocio_salidas
BEGIN
    SELECT RAISE(ABORT,'La bitácora de inventario no se modifica');
END;

CREATE TRIGGER IF NOT EXISTS negocio_lote_no_editar
BEFORE UPDATE ON negocio_lotes
BEGIN
    SELECT RAISE(ABORT,'El coste y cantidad originales del lote no se modifican');
END;

CREATE VIEW IF NOT EXISTS negocio_cobros_vigentes AS
SELECT n.venta_id,n.movimiento_id,n.cent,m.fecha,m.cuenta_destino_id FROM negocio_cobros n
JOIN negocio_ventas v ON v.id=n.venta_id JOIN negocio_mov_valido m ON m.id=n.movimiento_id
WHERE m.tipo='ingreso' AND m.cuenta_destino_id IS NOT NULL AND m.fecha>=v.fecha
AND m.monto_cent>=(SELECT SUM(c.cent) FROM negocio_cobros c WHERE c.movimiento_id=m.id);

CREATE TRIGGER IF NOT EXISTS negocio_cobro_capacidad
BEFORE INSERT ON negocio_cobros
WHEN NOT EXISTS (
    SELECT 1 FROM negocio_mov_valido m, negocio_ventas v WHERE m.id=NEW.movimiento_id
    AND v.id=NEW.venta_id AND m.fecha>=v.fecha AND m.tipo='ingreso' AND m.cuenta_destino_id IS NOT NULL
    AND NEW.cent + COALESCE((SELECT SUM(x.cent) FROM negocio_cobros x
        WHERE x.movimiento_id=m.id AND x.venta_id<>NEW.venta_id),0)<=m.monto_cent
    AND NEW.cent + COALESCE((SELECT SUM(x.cent) FROM negocio_cobros x
        WHERE x.venta_id=v.id AND x.movimiento_id<>NEW.movimiento_id),0)<=v.total_cent
)
BEGIN
    SELECT RAISE(ABORT,'El cobro supera el ingreso registrado o el saldo de la venta');
END;

CREATE TRIGGER IF NOT EXISTS negocio_cobro_no_editar
BEFORE UPDATE ON negocio_cobros
BEGIN
    SELECT RAISE(ABORT,'Reemplaza el vínculo del cobro');
END;

CREATE TABLE IF NOT EXISTS negocio_recorridos (
    id INTEGER PRIMARY KEY,
    fecha TEXT NOT NULL,
    nota TEXT NOT NULL CHECK(length(nota)<=100),
    distancia_cent_km INTEGER NOT NULL CHECK(typeof(distancia_cent_km)='integer' AND distancia_cent_km BETWEEN 1 AND 99999999999999),
    tarifa_cent_km INTEGER NOT NULL CHECK(typeof(tarifa_cent_km)='integer' AND tarifa_cent_km BETWEEN 0 AND 99999999999999)
);
