-- Read-only chronological evidence of core transaction edits after installing this build.
CREATE TABLE IF NOT EXISTS auditoria_movimientos (
    secuencia INTEGER PRIMARY KEY AUTOINCREMENT,
    movimiento_id TEXT NOT NULL,
    cambiado_ms INTEGER NOT NULL,
    antes_tipo TEXT,
    antes_fecha TEXT,
    antes_monto_cent INTEGER,
    antes_cuenta_origen_id TEXT,
    antes_cuenta_destino_id TEXT,
    antes_categoria_id TEXT,
    antes_motivo TEXT,
    antes_estado TEXT,
    antes_eliminado_ms INTEGER,
    antes_fusionado_en_id TEXT,
    antes_medio_legacy TEXT,
    despues_tipo TEXT,
    despues_fecha TEXT,
    despues_monto_cent INTEGER,
    despues_cuenta_origen_id TEXT,
    despues_cuenta_destino_id TEXT,
    despues_categoria_id TEXT,
    despues_motivo TEXT,
    despues_estado TEXT,
    despues_eliminado_ms INTEGER,
    despues_fusionado_en_id TEXT,
    despues_medio_legacy TEXT
);
CREATE INDEX IF NOT EXISTS auditoria_movimiento_secuencia ON auditoria_movimientos(movimiento_id,secuencia);
CREATE TRIGGER IF NOT EXISTS auditar_movimiento AFTER UPDATE ON movimientos
WHEN OLD.tipo IS NOT NEW.tipo OR OLD.fecha IS NOT NEW.fecha OR OLD.monto_cent IS NOT NEW.monto_cent OR OLD.cuenta_origen_id IS NOT NEW.cuenta_origen_id OR OLD.cuenta_destino_id IS NOT NEW.cuenta_destino_id OR OLD.categoria_id IS NOT NEW.categoria_id OR OLD.motivo IS NOT NEW.motivo OR OLD.estado IS NOT NEW.estado OR OLD.eliminado_ms IS NOT NEW.eliminado_ms OR OLD.fusionado_en_id IS NOT NEW.fusionado_en_id OR OLD.medio_legacy IS NOT NEW.medio_legacy
BEGIN
    INSERT INTO auditoria_movimientos(movimiento_id,cambiado_ms,antes_tipo,antes_fecha,antes_monto_cent,antes_cuenta_origen_id,antes_cuenta_destino_id,antes_categoria_id,antes_motivo,antes_estado,antes_eliminado_ms,antes_fusionado_en_id,antes_medio_legacy,despues_tipo,despues_fecha,despues_monto_cent,despues_cuenta_origen_id,despues_cuenta_destino_id,despues_categoria_id,despues_motivo,despues_estado,despues_eliminado_ms,despues_fusionado_en_id,despues_medio_legacy)
    VALUES(OLD.id,CAST((julianday('now') - 2440587.5) * 86400000 AS INTEGER),OLD.tipo,OLD.fecha,OLD.monto_cent,OLD.cuenta_origen_id,OLD.cuenta_destino_id,OLD.categoria_id,OLD.motivo,OLD.estado,OLD.eliminado_ms,OLD.fusionado_en_id,OLD.medio_legacy,NEW.tipo,NEW.fecha,NEW.monto_cent,NEW.cuenta_origen_id,NEW.cuenta_destino_id,NEW.categoria_id,NEW.motivo,NEW.estado,NEW.eliminado_ms,NEW.fusionado_en_id,NEW.medio_legacy);
END;
