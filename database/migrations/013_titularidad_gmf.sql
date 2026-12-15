CREATE TABLE IF NOT EXISTS titularidad_cuenta (
    cuenta_id TEXT NOT NULL REFERENCES cuentas(id),
    desde TEXT NOT NULL,
    titular_clave TEXT NOT NULL DEFAULT '',
    PRIMARY KEY (cuenta_id, desde)
);
CREATE TABLE IF NOT EXISTS titularidad_movimiento_gmf (
    movimiento_id TEXT PRIMARY KEY NOT NULL REFERENCES movimientos(id),
    titular_clave TEXT NOT NULL
);
INSERT OR IGNORE INTO titularidad_movimiento_gmf(movimiento_id,titular_clave)
SELECT id,'' FROM movimientos WHERE estado='completo' AND cuenta_origen_id IS NOT NULL;
CREATE TRIGGER IF NOT EXISTS titular_gmf_al_insertar AFTER INSERT ON movimientos
WHEN NEW.estado='completo' AND NEW.cuenta_origen_id IS NOT NULL
BEGIN
    INSERT OR IGNORE INTO titularidad_movimiento_gmf(movimiento_id,titular_clave)
    SELECT NEW.id,COALESCE((SELECT titular_clave FROM titularidad_cuenta
        WHERE cuenta_id=NEW.cuenta_origen_id AND desde<=NEW.fecha ORDER BY desde DESC LIMIT 1),'');
END;
CREATE TRIGGER IF NOT EXISTS titular_gmf_al_confirmar AFTER UPDATE OF estado,cuenta_origen_id ON movimientos
WHEN NEW.estado='completo' AND OLD.estado<>'completo' AND NEW.cuenta_origen_id IS NOT NULL
BEGIN
    INSERT OR IGNORE INTO titularidad_movimiento_gmf(movimiento_id,titular_clave)
    SELECT NEW.id,COALESCE((SELECT titular_clave FROM titularidad_cuenta
        WHERE cuenta_id=NEW.cuenta_origen_id AND desde<=NEW.fecha ORDER BY desde DESC LIMIT 1),'');
END;
