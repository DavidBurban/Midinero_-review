-- Historial de intentos locales idempotentes; una operación por cada pago.
-- Permite cobro inicial parcial sin alterar las reglas de capacidad de negocio_cobros.
DROP TRIGGER IF EXISTS negocio_comprobante_coherente;
CREATE TRIGGER IF NOT EXISTS negocio_comprobante_coherente
BEFORE INSERT ON negocio_comprobantes
WHEN NOT EXISTS(
    SELECT 1 FROM negocio_ventas v WHERE v.id=NEW.venta_id
    AND NEW.cantidad<=99999999999999/NEW.precio_cent
    AND v.total_cent=NEW.cantidad*NEW.precio_cent
    AND (NEW.clase='servicio' OR EXISTS(SELECT 1 FROM negocio_salidas s WHERE s.id=NEW.salida_id
        AND s.fecha=v.fecha AND s.unidades=NEW.cantidad))
    AND (NEW.movimiento_original_id IS NULL OR EXISTS(
        SELECT 1 FROM negocio_cobros_vigentes c WHERE c.venta_id=v.id
        AND c.movimiento_id=NEW.movimiento_original_id AND c.cent<=v.total_cent AND c.fecha=v.fecha))
)
BEGIN
    SELECT RAISE(ABORT,'El comprobante no coincide con la venta, el inventario o el cobro inicial');
END;

CREATE TABLE IF NOT EXISTS negocio_operaciones_comprobante (
    token TEXT PRIMARY KEY CHECK(length(token)=36),
    tipo TEXT NOT NULL CHECK(tipo IN ('venta','abono')),
    huella TEXT NOT NULL CHECK(length(huella)=64),
    importe_cent INTEGER NOT NULL CHECK(typeof(importe_cent)='integer' AND importe_cent BETWEEN 0 AND 99999999999999),
    fecha TEXT NOT NULL,
    venta_id INTEGER REFERENCES negocio_ventas(id) ON DELETE RESTRICT,
    movimiento_id TEXT UNIQUE,
    CHECK(tipo='venta' OR importe_cent>0),
    CHECK(movimiento_id IS NULL OR venta_id IS NOT NULL)
);
CREATE TRIGGER IF NOT EXISTS negocio_operacion_reservar_primero
BEFORE INSERT ON negocio_operaciones_comprobante
WHEN NEW.venta_id IS NOT NULL OR NEW.movimiento_id IS NOT NULL
BEGIN
    SELECT RAISE(ABORT,'Reserva la operación antes de crear su resultado');
END;
CREATE TRIGGER IF NOT EXISTS negocio_operacion_finalizar_una_vez
BEFORE UPDATE ON negocio_operaciones_comprobante
WHEN OLD.venta_id IS NOT NULL OR NEW.venta_id IS NULL OR OLD.token<>NEW.token
    OR OLD.tipo<>NEW.tipo OR OLD.huella<>NEW.huella OR OLD.importe_cent<>NEW.importe_cent OR OLD.fecha<>NEW.fecha
    OR NOT EXISTS(SELECT 1 FROM negocio_comprobantes c WHERE c.venta_id=NEW.venta_id
        AND (NEW.tipo='abono' OR c.token=NEW.token))
    OR (NEW.importe_cent=0 AND NEW.movimiento_id IS NOT NULL)
    OR (NEW.importe_cent>0 AND (NEW.movimiento_id IS NULL OR NOT EXISTS(
        SELECT 1 FROM negocio_cobros_vigentes c WHERE c.venta_id=NEW.venta_id
        AND c.movimiento_id=NEW.movimiento_id AND c.cent=NEW.importe_cent AND c.fecha=NEW.fecha)))
BEGIN
    SELECT RAISE(ABORT,'Resultado de operación incompatible o ya aplicado');
END;
