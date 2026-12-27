-- Información de crédito auxiliar; estos registros no crean asientos.
CREATE TABLE IF NOT EXISTS credito_compra (
    compra_id TEXT PRIMARY KEY NOT NULL REFERENCES movimientos(id) ON DELETE CASCADE,
    capital_cent INTEGER NOT NULL CHECK(typeof(capital_cent)='integer' AND capital_cent BETWEEN 1 AND 99999999999999),
    moneda TEXT NOT NULL CHECK(length(moneda) BETWEEN 3 AND 8)
);
CREATE TABLE IF NOT EXISTS credito_cuota (
    id INTEGER PRIMARY KEY,
    compra_id TEXT NOT NULL REFERENCES credito_compra(compra_id) ON DELETE CASCADE,
    vence TEXT NOT NULL CHECK(vence GLOB '[0-9][0-9][0-9][0-9]-[0-9][0-9]-[0-9][0-9]'),
    capital_cent INTEGER NOT NULL CHECK(typeof(capital_cent)='integer' AND capital_cent BETWEEN 1 AND 99999999999999),
    UNIQUE (compra_id,vence),
    UNIQUE (compra_id,id)
);
CREATE TRIGGER IF NOT EXISTS credito_cuota_tope
BEFORE INSERT ON credito_cuota
WHEN NEW.capital_cent+COALESCE((SELECT SUM(q.capital_cent) FROM credito_cuota q
    WHERE q.compra_id=NEW.compra_id),0)>
    (SELECT capital_cent FROM credito_compra WHERE compra_id=NEW.compra_id)
BEGIN SELECT RAISE(ABORT,'Las cuotas superan el capital financiado'); END;
CREATE TABLE IF NOT EXISTS credito_abono (
    pago_id TEXT PRIMARY KEY NOT NULL REFERENCES movimientos(id) ON DELETE CASCADE,
    compra_id TEXT NOT NULL REFERENCES credito_compra(compra_id) ON DELETE CASCADE,
    cuota_id INTEGER,
    capital_cent INTEGER NOT NULL CHECK(typeof(capital_cent)='integer' AND capital_cent BETWEEN 0 AND 99999999999999),
    interes_cent INTEGER NOT NULL CHECK(typeof(interes_cent)='integer' AND interes_cent BETWEEN 0 AND 99999999999999),
    comision_cent INTEGER NOT NULL CHECK(typeof(comision_cent)='integer' AND comision_cent BETWEEN 0 AND 99999999999999),
    CHECK (pago_id<>compra_id AND capital_cent+interes_cent+comision_cent>0),
    FOREIGN KEY (compra_id,cuota_id) REFERENCES credito_cuota(compra_id,id) ON DELETE CASCADE
);
CREATE TRIGGER IF NOT EXISTS credito_compra_validar
BEFORE INSERT ON credito_compra
WHEN NOT EXISTS(SELECT 1 FROM movimientos m LEFT JOIN monedas_movimientos mm ON m.id=mm.movimiento_id
    WHERE m.id=NEW.compra_id AND m.tipo='gasto' AND m.estado='completo' AND m.eliminado_ms IS NULL
    AND m.transferencia_id IS NULL AND COALESCE(m.canal_legacy,'')<>'Conciliación'
    AND NEW.capital_cent<=m.monto_cent AND NEW.moneda=COALESCE(mm.moneda,'COP')
    AND NOT EXISTS(SELECT 1 FROM credito_abono a WHERE a.pago_id=m.id))
BEGIN SELECT RAISE(ABORT,'Compra no compatible'); END;
CREATE INDEX IF NOT EXISTS credito_abono_compra ON credito_abono(compra_id);
CREATE TRIGGER IF NOT EXISTS credito_abono_validar
BEFORE INSERT ON credito_abono
WHEN NOT EXISTS(SELECT 1 FROM movimientos p JOIN movimientos m ON m.id=NEW.compra_id
    JOIN credito_compra c ON c.compra_id=m.id LEFT JOIN monedas_movimientos mm ON mm.movimiento_id=p.id
    WHERE p.id=NEW.pago_id AND p.tipo IN ('gasto','transferencia') AND p.estado='completo' AND p.eliminado_ms IS NULL
    AND p.transferencia_id IS NULL AND COALESCE(p.canal_legacy,'')<>'Conciliación' AND p.fecha>=m.fecha
    AND m.estado='completo' AND m.eliminado_ms IS NULL AND COALESCE(mm.moneda,'COP')=c.moneda
    AND NOT EXISTS(SELECT 1 FROM credito_compra z WHERE z.compra_id=p.id)
    AND NEW.capital_cent+NEW.interes_cent+NEW.comision_cent<=p.monto_cent
    AND NEW.capital_cent+COALESCE((SELECT SUM(a.capital_cent) FROM credito_abono a
        WHERE a.compra_id=c.compra_id AND a.pago_id<>NEW.pago_id),0)<=c.capital_cent
    AND (NEW.cuota_id IS NULL OR NEW.capital_cent+COALESCE((SELECT SUM(a.capital_cent) FROM credito_abono a
        WHERE a.cuota_id=NEW.cuota_id AND a.pago_id<>NEW.pago_id),0)
        <=(SELECT capital_cent FROM credito_cuota q WHERE q.id=NEW.cuota_id AND q.compra_id=c.compra_id)))
BEGIN SELECT RAISE(ABORT,'Abono supera el cargo, la cuota o el capital pendiente'); END;
CREATE TRIGGER IF NOT EXISTS credito_conservar_importes
BEFORE UPDATE OF monto_cent,tipo,estado,fecha,transferencia_id,canal_legacy ON movimientos
WHEN (EXISTS(SELECT 1 FROM credito_compra c WHERE c.compra_id=OLD.id) OR
      EXISTS(SELECT 1 FROM credito_abono a WHERE a.pago_id=OLD.id))
    AND (NEW.monto_cent<>OLD.monto_cent OR NEW.tipo<>OLD.tipo OR NEW.estado<>OLD.estado
        OR NEW.fecha<>OLD.fecha OR NEW.transferencia_id IS NOT OLD.transferencia_id
        OR NEW.canal_legacy IS NOT OLD.canal_legacy)
BEGIN SELECT RAISE(ABORT,'Quita primero el vínculo de crédito'); END;
CREATE TRIGGER IF NOT EXISTS credito_conservar_moneda_al_cambiar
BEFORE UPDATE OF moneda ON monedas_movimientos
WHEN NEW.moneda<>OLD.moneda AND (EXISTS(SELECT 1 FROM credito_compra c WHERE c.compra_id=OLD.movimiento_id) OR
     EXISTS(SELECT 1 FROM credito_abono a WHERE a.pago_id=OLD.movimiento_id))
BEGIN SELECT RAISE(ABORT,'Quita primero el vínculo de crédito'); END;
CREATE TRIGGER IF NOT EXISTS credito_conservar_moneda_al_insertar
BEFORE INSERT ON monedas_movimientos
WHEN NEW.moneda<>COALESCE(
    (SELECT moneda FROM credito_compra WHERE compra_id=NEW.movimiento_id),
    (SELECT c.moneda FROM credito_abono a JOIN credito_compra c ON c.compra_id=a.compra_id
     WHERE a.pago_id=NEW.movimiento_id),NEW.moneda)
BEGIN SELECT RAISE(ABORT,'Quita primero el vínculo de crédito'); END;
CREATE TRIGGER IF NOT EXISTS credito_conservar_moneda_al_borrar
BEFORE DELETE ON monedas_movimientos
WHEN OLD.moneda<>'COP' AND (EXISTS(SELECT 1 FROM credito_compra c WHERE c.compra_id=OLD.movimiento_id) OR
     EXISTS(SELECT 1 FROM credito_abono a WHERE a.pago_id=OLD.movimiento_id))
BEGIN SELECT RAISE(ABORT,'Quita primero el vínculo de crédito'); END;
CREATE TABLE IF NOT EXISTS credito_cargo (
    id INTEGER PRIMARY KEY,
    cuenta_id TEXT NOT NULL REFERENCES cuentas(id),
    fecha TEXT NOT NULL CHECK(fecha GLOB '[0-9][0-9][0-9][0-9]-[0-9][0-9]-[0-9][0-9]'),
    moneda TEXT NOT NULL,
    clase TEXT NOT NULL CHECK(clase IN ('intereses','comision','otro')),
    esperado_cent INTEGER NOT NULL CHECK(typeof(esperado_cent)='integer' AND esperado_cent BETWEEN 0 AND 99999999999999),
    cobrado_cent INTEGER NOT NULL CHECK(typeof(cobrado_cent)='integer' AND cobrado_cent BETWEEN 0 AND 99999999999999),
    ref TEXT NOT NULL DEFAULT '' CHECK(length(ref)<=64)
);
CREATE TABLE IF NOT EXISTS credito_corte (
    cuenta_id TEXT NOT NULL REFERENCES cuentas(id),
    fecha TEXT NOT NULL CHECK(fecha GLOB '[0-9][0-9][0-9][0-9]-[0-9][0-9]-[0-9][0-9]'),
    moneda TEXT NOT NULL,
    limite_cent INTEGER NOT NULL CHECK(typeof(limite_cent)='integer' AND limite_cent BETWEEN 1 AND 99999999999999),
    usado_cent INTEGER NOT NULL CHECK(typeof(usado_cent)='integer' AND usado_cent BETWEEN 0 AND 99999999999999),
    PRIMARY KEY (cuenta_id,fecha)
);
