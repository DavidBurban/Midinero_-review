CREATE TABLE IF NOT EXISTS importaciones_resumen (
    id INTEGER PRIMARY KEY,
    fecha_ms INTEGER NOT NULL CHECK(fecha_ms>=0),
    aceptados INTEGER NOT NULL CHECK(aceptados>=0),
    rechazados INTEGER NOT NULL CHECK(rechazados>=0),
    omitidos INTEGER NOT NULL CHECK(omitidos>=0)
);
CREATE TABLE IF NOT EXISTS fechas_comerciales (
    movimiento_id TEXT PRIMARY KEY REFERENCES movimientos(id) ON DELETE CASCADE,
    fecha_compra TEXT,
    fecha_contabilizacion TEXT,
    CHECK(fecha_compra IS NOT NULL OR fecha_contabilizacion IS NOT NULL),
    CHECK(fecha_compra IS NULL OR fecha_contabilizacion IS NULL OR fecha_compra<=fecha_contabilizacion)
);
CREATE TABLE IF NOT EXISTS autorizaciones_tarjeta (
    movimiento_id TEXT PRIMARY KEY REFERENCES movimientos(id) ON DELETE CASCADE,
    creada_ms INTEGER NOT NULL CHECK(creada_ms>=0)
);
CREATE TABLE IF NOT EXISTS cargos_autorizados (
    autorizacion_id TEXT PRIMARY KEY REFERENCES autorizaciones_tarjeta(movimiento_id),
    cargo_id TEXT NOT NULL UNIQUE REFERENCES movimientos(id),
    vinculada_ms INTEGER NOT NULL CHECK(vinculada_ms>=0),
    CHECK(autorizacion_id<>cargo_id)
);
CREATE TRIGGER IF NOT EXISTS autorizacion_alta_valida
BEFORE INSERT ON autorizaciones_tarjeta
WHEN NOT EXISTS (
    SELECT 1 FROM movimientos m WHERE m.id=NEW.movimiento_id AND m.tipo='gasto'
    AND m.estado IN ('parcial','por_confirmar') AND m.cuenta_origen_id IS NOT NULL
    AND m.eliminado_ms IS NULL AND m.transferencia_id IS NULL AND COALESCE(m.canal_legacy,'')<>'Conciliación'
    AND NOT EXISTS(SELECT 1 FROM cargos_autorizados c WHERE c.cargo_id=m.id)
)
BEGIN
    SELECT RAISE(ABORT,'la autorización debe ser un gasto temporal pendiente con cuenta');
END;
CREATE TRIGGER IF NOT EXISTS autorizacion_no_confirma
BEFORE UPDATE OF estado,tipo,cuenta_origen_id,transferencia_id,canal_legacy ON movimientos
WHEN EXISTS(SELECT 1 FROM autorizaciones_tarjeta a WHERE a.movimiento_id=OLD.id)
    AND (NEW.estado='completo' OR NEW.tipo<>'gasto' OR NEW.cuenta_origen_id IS NOT OLD.cuenta_origen_id
         OR NEW.transferencia_id IS NOT NULL OR COALESCE(NEW.canal_legacy,'')='Conciliación')
BEGIN
    SELECT RAISE(ABORT,'una autorización no se incluye en el saldo; vincula el cargo registrado');
END;
CREATE TRIGGER IF NOT EXISTS cargo_autorizado_valido
BEFORE INSERT ON cargos_autorizados
WHEN NOT EXISTS(
    SELECT 1 FROM movimientos a JOIN movimientos c ON c.id=NEW.cargo_id
    WHERE a.id=NEW.autorizacion_id AND a.id<>c.id AND a.eliminado_ms IS NULL AND c.eliminado_ms IS NULL
    AND a.tipo='gasto' AND a.estado IN ('parcial','por_confirmar') AND c.tipo='gasto' AND c.estado='completo'
    AND a.cuenta_origen_id=c.cuenta_origen_id AND a.transferencia_id IS NULL AND c.transferencia_id IS NULL
    AND COALESCE(c.canal_legacy,'')<>'Conciliación'
    AND COALESCE((SELECT moneda FROM monedas_movimientos WHERE movimiento_id=a.id),'COP') =
        COALESCE((SELECT moneda FROM monedas_movimientos WHERE movimiento_id=c.id),'COP')
    AND NOT EXISTS(SELECT 1 FROM autorizaciones_tarjeta x WHERE x.movimiento_id=c.id)
)
BEGIN
    SELECT RAISE(ABORT,'selecciona un cargo confirmado de la misma cuenta y moneda');
END;
CREATE TRIGGER IF NOT EXISTS cargo_autorizado_proteger
BEFORE UPDATE OF estado,tipo,cuenta_origen_id,transferencia_id,canal_legacy ON movimientos
WHEN EXISTS(SELECT 1 FROM cargos_autorizados c WHERE c.cargo_id=OLD.id)
    AND (NEW.estado<>'completo' OR NEW.tipo<>'gasto' OR NEW.cuenta_origen_id IS NOT OLD.cuenta_origen_id
         OR NEW.transferencia_id IS NOT NULL OR COALESCE(NEW.canal_legacy,'')='Conciliación')
BEGIN
    SELECT RAISE(ABORT,'el vínculo con la autorización requiere que el cargo permanezca confirmado');
END;
