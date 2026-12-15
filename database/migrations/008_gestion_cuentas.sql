CREATE TABLE IF NOT EXISTS preferencias_cuenta (
    cuenta_id TEXT PRIMARY KEY NOT NULL REFERENCES cuentas(id),
    prioridad INTEGER CHECK (prioridad >= 0),
    secundaria INTEGER NOT NULL DEFAULT 0 CHECK (secundaria IN (0,1)),
    limite_cent INTEGER CHECK (limite_cent BETWEEN 1 AND 99999999999999)
);
CREATE TABLE IF NOT EXISTS datos_operacion (
    movimiento_id TEXT PRIMARY KEY NOT NULL REFERENCES movimientos(id),
    referencia TEXT NOT NULL DEFAULT '' CHECK (length(referencia)<=120),
    comercio TEXT NOT NULL DEFAULT '',
    saldo_real_cent INTEGER CHECK (saldo_real_cent BETWEEN -99999999999999 AND 99999999999999)
);
CREATE TABLE IF NOT EXISTS meses_cerrados (
    mes TEXT PRIMARY KEY NOT NULL CHECK (mes GLOB '[0-9][0-9][0-9][0-9]-[0-9][0-9]'),
    cerrado_ms INTEGER NOT NULL
);
INSERT OR IGNORE INTO categorias(id,nombre) VALUES
    ('comisiones_banco','Comisiones bancarias'),('rendimientos','Rendimientos'),
    ('domicilios_app','Comida y domicilios'),('ingresos_plataforma','Ingresos de plataforma');

CREATE TRIGGER IF NOT EXISTS movimiento_mes_cerrado_insertar BEFORE INSERT ON movimientos
WHEN EXISTS (SELECT 1 FROM meses_cerrados WHERE mes=substr(NEW.fecha,1,7))
BEGIN SELECT RAISE(ABORT,'Mes contable cerrado'); END;
CREATE TRIGGER IF NOT EXISTS movimiento_mes_cerrado_editar BEFORE UPDATE ON movimientos
WHEN EXISTS (SELECT 1 FROM meses_cerrados WHERE mes IN (substr(OLD.fecha,1,7),substr(NEW.fecha,1,7)))
BEGIN SELECT RAISE(ABORT,'Mes contable cerrado'); END;
CREATE TRIGGER IF NOT EXISTS movimiento_mes_cerrado_borrar BEFORE DELETE ON movimientos
WHEN EXISTS (SELECT 1 FROM meses_cerrados WHERE mes=substr(OLD.fecha,1,7))
BEGIN SELECT RAISE(ABORT,'Mes contable cerrado'); END;
CREATE TRIGGER IF NOT EXISTS apertura_mes_cerrado_insertar BEFORE INSERT ON cuentas_saldo_inicial
WHEN EXISTS (SELECT 1 FROM meses_cerrados WHERE mes>=substr(NEW.fecha,1,7))
BEGIN SELECT RAISE(ABORT,'Mes contable cerrado'); END;
CREATE TRIGGER IF NOT EXISTS apertura_mes_cerrado_editar BEFORE UPDATE ON cuentas_saldo_inicial
WHEN EXISTS (SELECT 1 FROM meses_cerrados WHERE mes>=substr(min(NEW.fecha,OLD.fecha),1,7))
BEGIN SELECT RAISE(ABORT,'Mes contable cerrado'); END;
CREATE TRIGGER IF NOT EXISTS apertura_mes_cerrado_borrar BEFORE DELETE ON cuentas_saldo_inicial
WHEN EXISTS (SELECT 1 FROM meses_cerrados WHERE mes>=substr(OLD.fecha,1,7))
BEGIN SELECT RAISE(ABORT,'Mes contable cerrado'); END;
