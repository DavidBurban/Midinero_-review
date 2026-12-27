-- Comprobantes internos: no son factura fiscal. La venta y sus vínculos son locales.
CREATE TABLE IF NOT EXISTS negocio_comprobantes (
    venta_id INTEGER PRIMARY KEY REFERENCES negocio_ventas(id) ON DELETE RESTRICT,
    token TEXT NOT NULL UNIQUE CHECK(length(token)=36),
    cliente TEXT NOT NULL CHECK(length(trim(cliente)) BETWEEN 1 AND 80),
    concepto TEXT NOT NULL CHECK(length(trim(concepto)) BETWEEN 1 AND 90),
    clase TEXT NOT NULL CHECK(clase IN ('producto','servicio')),
    cantidad INTEGER NOT NULL CHECK(typeof(cantidad)='integer' AND cantidad BETWEEN 1 AND 1000000),
    precio_cent INTEGER NOT NULL CHECK(typeof(precio_cent)='integer' AND precio_cent BETWEEN 1 AND 99999999999999),
    salida_id INTEGER UNIQUE REFERENCES negocio_salidas(id) ON DELETE RESTRICT,
    movimiento_original_id TEXT UNIQUE,
    CHECK((clase='producto' AND salida_id IS NOT NULL) OR (clase='servicio' AND salida_id IS NULL))
);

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
        AND c.movimiento_id=NEW.movimiento_original_id AND c.cent=v.total_cent AND c.fecha=v.fecha))
)
BEGIN
    SELECT RAISE(ABORT,'El comprobante no coincide con la venta, la salida de stock o el cobro');
END;

CREATE TRIGGER IF NOT EXISTS negocio_comprobante_no_editar
BEFORE UPDATE ON negocio_comprobantes
BEGIN
    SELECT RAISE(ABORT,'El comprobante interno conserva sus datos históricos');
END;
