CREATE TABLE IF NOT EXISTS seguimiento_extractos (
    cuenta_id TEXT NOT NULL REFERENCES cuentas(id),
    fecha_corte TEXT NOT NULL,
    saldo_extracto INTEGER NOT NULL,
    nota TEXT NOT NULL CHECK(length(nota)<=160),
    PRIMARY KEY(cuenta_id,fecha_corte)
);
CREATE TABLE IF NOT EXISTS seguimiento_prestamos (
    principal_id TEXT PRIMARY KEY REFERENCES movimientos(id),
    nombre TEXT NOT NULL CHECK(length(trim(nombre)) BETWEEN 1 AND 80)
);
CREATE TABLE IF NOT EXISTS seguimiento_abonos (
    ingreso_id TEXT PRIMARY KEY REFERENCES movimientos(id),
    principal_id TEXT NOT NULL REFERENCES seguimiento_prestamos(principal_id),
    monto_cent INTEGER NOT NULL CHECK(monto_cent>0 AND typeof(monto_cent)='integer')
);
CREATE TABLE IF NOT EXISTS seguimiento_disputas (
    cargo_id TEXT PRIMARY KEY REFERENCES movimientos(id),
    referencia TEXT NOT NULL CHECK(length(referencia)<=100),
    fecha_inicio TEXT NOT NULL,
    estado TEXT NOT NULL CHECK(estado IN ('abierta','en_revision','resuelta','cerrada'))
);
CREATE TABLE IF NOT EXISTS seguimiento_ventas (
    ingreso_id TEXT PRIMARY KEY REFERENCES movimientos(id),
    bruto INTEGER NOT NULL CHECK(typeof(bruto)='integer' AND bruto>0),
    comisiones INTEGER NOT NULL CHECK(typeof(comisiones)='integer' AND comisiones>=0 AND comisiones<=bruto)
);
CREATE TRIGGER IF NOT EXISTS seguimiento_prestamo_valido
BEFORE INSERT ON seguimiento_prestamos
WHEN NOT EXISTS(SELECT 1 FROM movimientos p WHERE p.id=NEW.principal_id AND p.tipo='gasto'
    AND p.estado='completo' AND p.eliminado_ms IS NULL AND p.transferencia_id IS NULL
    AND COALESCE(p.canal_legacy,'')<>'Conciliación')
BEGIN
    SELECT RAISE(ABORT,'Selecciona un gasto confirmado para el principal');
END;
CREATE TRIGGER IF NOT EXISTS seguimiento_abono_valido
BEFORE INSERT ON seguimiento_abonos
WHEN NOT EXISTS(
    SELECT 1 FROM movimientos i,movimientos p WHERE p.id=NEW.principal_id AND i.id=NEW.ingreso_id
    AND p.tipo='gasto' AND i.tipo='ingreso' AND p.estado='completo' AND i.estado='completo'
    AND p.eliminado_ms IS NULL AND i.eliminado_ms IS NULL AND p.transferencia_id IS NULL
    AND i.transferencia_id IS NULL AND COALESCE(i.canal_legacy,'')<>'Conciliación'
    AND i.fecha>=p.fecha AND NEW.monto_cent<=i.monto_cent
    AND NOT EXISTS(SELECT 1 FROM reembolsos_movimiento r WHERE r.ingreso_id=i.id)
    AND COALESCE((SELECT moneda FROM monedas_movimientos WHERE movimiento_id=i.id),'COP') =
        COALESCE((SELECT moneda FROM monedas_movimientos WHERE movimiento_id=p.id),'COP')
    AND NEW.monto_cent + COALESCE((SELECT SUM(a.monto_cent) FROM seguimiento_abonos a
        JOIN movimientos m ON m.id=a.ingreso_id WHERE a.principal_id=p.id AND m.eliminado_ms IS NULL),0)<=p.monto_cent
)
BEGIN
    SELECT RAISE(ABORT,'El abono excede el ingreso o el saldo del préstamo');
END;
CREATE TRIGGER IF NOT EXISTS seguimiento_disputa_valida
BEFORE INSERT ON seguimiento_disputas
WHEN NOT EXISTS(SELECT 1 FROM movimientos m WHERE m.id=NEW.cargo_id AND m.tipo='gasto'
    AND m.estado='completo' AND m.eliminado_ms IS NULL AND m.transferencia_id IS NULL
    AND COALESCE(m.canal_legacy,'')<>'Conciliación')
BEGIN
    SELECT RAISE(ABORT,'Selecciona un cargo confirmado');
END;
CREATE TRIGGER IF NOT EXISTS seguimiento_venta_valida
BEFORE INSERT ON seguimiento_ventas
WHEN NOT EXISTS(SELECT 1 FROM movimientos m WHERE m.id=NEW.ingreso_id AND m.tipo='ingreso'
    AND m.estado='completo' AND m.eliminado_ms IS NULL AND m.transferencia_id IS NULL
    AND COALESCE(m.canal_legacy,'')<>'Conciliación')
BEGIN
    SELECT RAISE(ABORT,'Selecciona el ingreso confirmado de la venta');
END;
CREATE TRIGGER IF NOT EXISTS seguimiento_evitar_reembolso_doble
BEFORE INSERT ON reembolsos_movimiento
WHEN EXISTS(SELECT 1 FROM seguimiento_abonos a WHERE a.ingreso_id=NEW.ingreso_id)
BEGIN
    SELECT RAISE(ABORT,'El mismo ingreso ya tiene seguimiento como abono de préstamo');
END;
