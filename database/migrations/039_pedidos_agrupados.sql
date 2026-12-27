-- Pedido interno de varias líneas (no factura fiscal), una venta y un ingreso por operación.
-- La cabecera final se inserta tras todas las líneas y salidas, dentro de la misma transacción.
CREATE TABLE IF NOT EXISTS negocio_pedido_lineas (
    venta_id INTEGER NOT NULL REFERENCES negocio_ventas(id) ON DELETE RESTRICT,
    posicion INTEGER NOT NULL CHECK(typeof(posicion)='integer' AND posicion BETWEEN 1 AND 20),
    clave_linea TEXT NOT NULL CHECK(length(clave_linea) BETWEEN 1 AND 160),
    clase TEXT NOT NULL CHECK(clase IN('producto','servicio')),
    concepto TEXT NOT NULL CHECK(length(trim(concepto)) BETWEEN 1 AND 90),
    cantidad INTEGER NOT NULL CHECK(typeof(cantidad)='integer' AND cantidad BETWEEN 1 AND 1000000),
    precio_cent INTEGER NOT NULL CHECK(typeof(precio_cent)='integer' AND precio_cent BETWEEN 1 AND 99999999999999),
    lote_id INTEGER REFERENCES negocio_lotes(id) ON DELETE RESTRICT,
    salida_id INTEGER UNIQUE REFERENCES negocio_salidas(id) ON DELETE RESTRICT,
    CHECK(cantidad<=99999999999999/precio_cent),
    CHECK((clase='producto' AND lote_id IS NOT NULL AND salida_id IS NOT NULL
        AND clave_linea='lote:'||lote_id) OR (clase='servicio' AND lote_id IS NULL AND salida_id IS NULL
        AND substr(clave_linea,1,9)='servicio:')),
    PRIMARY KEY(venta_id,posicion),
    UNIQUE(venta_id,clave_linea)
);
CREATE TABLE IF NOT EXISTS negocio_pedidos (
    venta_id INTEGER PRIMARY KEY REFERENCES negocio_ventas(id) ON DELETE RESTRICT,
    token TEXT NOT NULL UNIQUE CHECK(length(token)=36),
    cliente TEXT NOT NULL CHECK(length(trim(cliente)) BETWEEN 1 AND 80),
    cantidad_lineas INTEGER NOT NULL CHECK(typeof(cantidad_lineas)='integer' AND cantidad_lineas BETWEEN 2 AND 20),
    movimiento_original_id TEXT UNIQUE
);
CREATE TABLE IF NOT EXISTS negocio_operaciones_pedido (
    token TEXT PRIMARY KEY CHECK(length(token)=36),
    tipo TEXT NOT NULL CHECK(tipo IN('pedido','abono')),
    huella TEXT NOT NULL CHECK(length(huella)=64),
    importe_cent INTEGER NOT NULL CHECK(typeof(importe_cent)='integer' AND importe_cent BETWEEN 0 AND 99999999999999),
    fecha TEXT NOT NULL,
    cuenta_id TEXT REFERENCES cuentas(id) ON DELETE RESTRICT,
    venta_id INTEGER REFERENCES negocio_ventas(id) ON DELETE RESTRICT,
    movimiento_id TEXT UNIQUE,
    CHECK(tipo='pedido' OR importe_cent>0),
    CHECK((importe_cent=0 AND cuenta_id IS NULL) OR (importe_cent>0 AND cuenta_id IS NOT NULL)),
    CHECK(movimiento_id IS NULL OR venta_id IS NOT NULL)
);
CREATE TRIGGER IF NOT EXISTS negocio_pedido_linea_coherente
BEFORE INSERT ON negocio_pedido_lineas
WHEN EXISTS(SELECT 1 FROM negocio_pedidos p WHERE p.venta_id=NEW.venta_id)
    OR NOT EXISTS(SELECT 1 FROM negocio_ventas v WHERE v.id=NEW.venta_id
      AND (NEW.clase='servicio' OR EXISTS(SELECT 1 FROM negocio_salidas s
        WHERE s.id=NEW.salida_id AND s.lote_id=NEW.lote_id AND s.unidades=NEW.cantidad AND s.fecha=v.fecha)))
BEGIN
    SELECT RAISE(ABORT,'La línea no coincide con la venta o su salida de inventario');
END;
CREATE TRIGGER IF NOT EXISTS negocio_pedido_cabecera_coherente
BEFORE INSERT ON negocio_pedidos
WHEN NOT EXISTS(
    SELECT 1 FROM negocio_ventas v WHERE v.id=NEW.venta_id
    AND NOT EXISTS(SELECT 1 FROM negocio_comprobantes c WHERE c.venta_id=v.id)
    AND EXISTS(SELECT 1 FROM negocio_operaciones_pedido o WHERE o.token=NEW.token AND o.tipo='pedido'
      AND o.venta_id IS NULL AND o.fecha=v.fecha AND ((NEW.movimiento_original_id IS NULL AND o.importe_cent=0)
      OR EXISTS(SELECT 1 FROM negocio_cobros c JOIN negocio_mov_valido m ON m.id=c.movimiento_id WHERE c.venta_id=v.id
        AND c.movimiento_id=NEW.movimiento_original_id AND c.cent=o.importe_cent AND m.cuenta_destino_id=o.cuenta_id)))
    AND (SELECT COUNT(*) FROM negocio_pedido_lineas l WHERE l.venta_id=v.id)=NEW.cantidad_lineas
    AND (SELECT MIN(posicion) FROM negocio_pedido_lineas l WHERE l.venta_id=v.id)=1
    AND (SELECT MAX(posicion) FROM negocio_pedido_lineas l WHERE l.venta_id=v.id)=NEW.cantidad_lineas
    AND (SELECT SUM(l.cantidad*l.precio_cent) FROM negocio_pedido_lineas l WHERE l.venta_id=v.id)=v.total_cent
    AND ((NEW.movimiento_original_id IS NULL AND NOT EXISTS(SELECT 1 FROM negocio_cobros c WHERE c.venta_id=v.id))
      OR (NEW.movimiento_original_id IS NOT NULL AND (SELECT COUNT(*) FROM negocio_cobros c WHERE c.venta_id=v.id)=1
        AND EXISTS(SELECT 1 FROM negocio_cobros_vigentes c JOIN negocio_mov_valido m ON m.id=c.movimiento_id
          WHERE c.venta_id=v.id AND c.movimiento_id=NEW.movimiento_original_id AND c.fecha=v.fecha
          AND c.cent=m.monto_cent AND c.cent<=v.total_cent)))
)
BEGIN
    SELECT RAISE(ABORT,'Cabecera, líneas, inventario o cobro inicial no coinciden');
END;
CREATE TRIGGER IF NOT EXISTS negocio_pedido_no_editar
BEFORE UPDATE ON negocio_pedidos
BEGIN
    SELECT RAISE(ABORT,'El pedido interno conserva su historial');
END;
CREATE TRIGGER IF NOT EXISTS negocio_pedido_no_borrar
BEFORE DELETE ON negocio_pedidos
BEGIN
    SELECT RAISE(ABORT,'El pedido interno conserva su historial');
END;
CREATE TRIGGER IF NOT EXISTS negocio_pedido_linea_no_editar
BEFORE UPDATE ON negocio_pedido_lineas
BEGIN
    SELECT RAISE(ABORT,'La línea del pedido es histórica');
END;
CREATE TRIGGER IF NOT EXISTS negocio_pedido_linea_no_borrar
BEFORE DELETE ON negocio_pedido_lineas
WHEN EXISTS(SELECT 1 FROM negocio_pedidos p WHERE p.venta_id=OLD.venta_id)
BEGIN
    SELECT RAISE(ABORT,'La línea del pedido es histórica');
END;
CREATE TRIGGER IF NOT EXISTS negocio_pedido_venta_no_editar
BEFORE UPDATE ON negocio_ventas
WHEN EXISTS(SELECT 1 FROM negocio_pedidos p WHERE p.venta_id=OLD.id)
BEGIN
    SELECT RAISE(ABORT,'La venta de un pedido es histórica');
END;
CREATE TRIGGER IF NOT EXISTS negocio_pedido_cobro_exclusivo
BEFORE INSERT ON negocio_cobros
WHEN EXISTS(SELECT 1 FROM negocio_pedidos p WHERE p.venta_id=NEW.venta_id)
    AND (NOT EXISTS(SELECT 1 FROM negocio_mov_valido m WHERE m.id=NEW.movimiento_id AND m.monto_cent=NEW.cent AND m.tipo='ingreso')
      OR EXISTS(SELECT 1 FROM negocio_cobros c WHERE c.movimiento_id=NEW.movimiento_id)
      OR NOT EXISTS(SELECT 1 FROM negocio_operaciones_pedido o JOIN negocio_mov_valido m ON m.id=NEW.movimiento_id
          WHERE o.tipo='abono' AND o.venta_id IS NULL AND o.importe_cent=NEW.cent AND o.fecha=m.fecha AND o.cuenta_id=m.cuenta_destino_id))
BEGIN
    SELECT RAISE(ABORT,'El cobro del pedido requiere el importe completo de un ingreso no vinculado');
END;
CREATE TRIGGER IF NOT EXISTS negocio_pedido_cobro_no_quitar
BEFORE DELETE ON negocio_cobros
WHEN EXISTS(SELECT 1 FROM negocio_pedidos p WHERE p.venta_id=OLD.venta_id)
BEGIN
    SELECT RAISE(ABORT,'El cobro del pedido conserva su historial; revisa el movimiento original');
END;
CREATE TRIGGER IF NOT EXISTS negocio_pedido_operacion_reservar
BEFORE INSERT ON negocio_operaciones_pedido
WHEN NEW.venta_id IS NOT NULL OR NEW.movimiento_id IS NOT NULL
    OR EXISTS(SELECT 1 FROM negocio_operaciones_comprobante o WHERE o.token=NEW.token)
    OR EXISTS(SELECT 1 FROM negocio_comprobantes c WHERE c.token=NEW.token)
BEGIN
    SELECT RAISE(ABORT,'Reserva la operación una sola vez antes de crear su resultado');
END;
CREATE TRIGGER IF NOT EXISTS negocio_pedido_operacion_finalizar
BEFORE UPDATE ON negocio_operaciones_pedido
WHEN OLD.venta_id IS NOT NULL OR NEW.venta_id IS NULL OR OLD.token<>NEW.token
    OR OLD.tipo<>NEW.tipo OR OLD.huella<>NEW.huella OR OLD.importe_cent<>NEW.importe_cent OR OLD.fecha<>NEW.fecha
    OR OLD.cuenta_id IS NOT NEW.cuenta_id
    OR NOT EXISTS(SELECT 1 FROM negocio_pedidos p WHERE p.venta_id=NEW.venta_id
        AND (NEW.tipo='abono' OR (p.token=NEW.token AND p.movimiento_original_id IS NEW.movimiento_id)))
    OR (NEW.importe_cent=0 AND NEW.movimiento_id IS NOT NULL)
    OR (NEW.importe_cent>0 AND (NEW.movimiento_id IS NULL OR NOT EXISTS(
        SELECT 1 FROM negocio_cobros_vigentes c JOIN negocio_mov_valido m ON m.id=c.movimiento_id
        WHERE c.venta_id=NEW.venta_id AND c.movimiento_id=NEW.movimiento_id
        AND c.cent=NEW.importe_cent AND c.cent=m.monto_cent AND c.fecha=NEW.fecha AND c.cuenta_destino_id=NEW.cuenta_id)))
BEGIN
    SELECT RAISE(ABORT,'Resultado de operación incompatible o ya aplicado');
END;
CREATE TRIGGER IF NOT EXISTS negocio_pedido_operacion_no_borrar
BEFORE DELETE ON negocio_operaciones_pedido
BEGIN
    SELECT RAISE(ABORT,'La operación de pedido conserva su historial');
END;
CREATE TRIGGER IF NOT EXISTS negocio_comprobante_token_no_reutilizar_pedido
BEFORE INSERT ON negocio_operaciones_comprobante
WHEN EXISTS(SELECT 1 FROM negocio_operaciones_pedido o WHERE o.token=NEW.token)
BEGIN
    SELECT RAISE(ABORT,'La operación ya pertenece a un pedido agrupado');
END;
