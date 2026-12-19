-- La columna contexto_personal se agrega una sola vez desde el migrador.
CREATE TABLE IF NOT EXISTS apartados_ingreso (
    movimiento_id TEXT PRIMARY KEY NOT NULL REFERENCES movimientos(id) ON DELETE CASCADE,
    cuenta_id TEXT NOT NULL REFERENCES cuentas(id),
    nombre TEXT NOT NULL CHECK (length(trim(nombre)) BETWEEN 1 AND 60),
    monto_cent INTEGER NOT NULL CHECK (typeof(monto_cent)='integer' AND monto_cent>0)
);

CREATE TRIGGER IF NOT EXISTS apartados_ingreso_insertar
BEFORE INSERT ON apartados_ingreso
WHEN NOT EXISTS (
    SELECT 1 FROM movimientos WHERE id=NEW.movimiento_id AND tipo='ingreso'
    AND estado='completo' AND eliminado_ms IS NULL AND transferencia_id IS NULL
    AND COALESCE(canal_legacy,'')<>'Conciliación'
    AND cuenta_destino_id=NEW.cuenta_id AND monto_cent>=NEW.monto_cent
)
BEGIN
    SELECT RAISE(ABORT,'apartado incompatible con su ingreso');
END;

CREATE TRIGGER IF NOT EXISTS apartados_ingreso_actualizar
BEFORE UPDATE ON apartados_ingreso
WHEN NOT EXISTS (
    SELECT 1 FROM movimientos WHERE id=NEW.movimiento_id AND tipo='ingreso'
    AND estado='completo' AND eliminado_ms IS NULL AND transferencia_id IS NULL
    AND COALESCE(canal_legacy,'')<>'Conciliación'
    AND cuenta_destino_id=NEW.cuenta_id AND monto_cent>=NEW.monto_cent
)
BEGIN
    SELECT RAISE(ABORT,'apartado incompatible con su ingreso');
END;

-- Impedir que una corrección deje un apartado inválido. Primero se libera el apartado.
CREATE TRIGGER IF NOT EXISTS apartados_ingreso_proteger
BEFORE UPDATE OF tipo,estado,cuenta_destino_id,monto_cent,transferencia_id,canal_legacy ON movimientos
WHEN EXISTS (
    SELECT 1 FROM apartados_ingreso WHERE movimiento_id=OLD.id
    AND (NEW.tipo<>'ingreso' OR NEW.estado<>'completo' OR NEW.transferencia_id IS NOT NULL
    OR COALESCE(NEW.canal_legacy,'')='Conciliación' OR NEW.cuenta_destino_id IS NOT cuenta_id
    OR NEW.monto_cent<monto_cent)
)
BEGIN
    SELECT RAISE(ABORT,'quita primero el apartado virtual del ingreso');
END;
