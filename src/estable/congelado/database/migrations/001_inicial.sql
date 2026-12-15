-- Fechas civiles ISO en America/Bogota. Importes en centavos COP.
CREATE TABLE IF NOT EXISTS bancos (
    id TEXT PRIMARY KEY NOT NULL,
    nombre TEXT NOT NULL UNIQUE,
    activo INTEGER NOT NULL DEFAULT 1 CHECK (activo IN (0,1))
);
CREATE TABLE IF NOT EXISTS tipos_cuenta (
    id TEXT PRIMARY KEY NOT NULL,
    banco_id TEXT NOT NULL REFERENCES bancos(id),
    nombre TEXT NOT NULL,
    activo INTEGER NOT NULL DEFAULT 1 CHECK (activo IN (0,1)),
    UNIQUE (banco_id,nombre)
);
CREATE TABLE IF NOT EXISTS cuentas (
    id TEXT PRIMARY KEY NOT NULL,
    tipo_id TEXT NOT NULL REFERENCES tipos_cuenta(id),
    nombre TEXT NOT NULL,
    activa INTEGER NOT NULL DEFAULT 1 CHECK (activa IN (0,1))
);
CREATE TABLE IF NOT EXISTS categorias (
    id TEXT PRIMARY KEY NOT NULL,
    nombre TEXT NOT NULL UNIQUE
);
CREATE TABLE IF NOT EXISTS uvt (
    id TEXT PRIMARY KEY NOT NULL,
    anio INTEGER NOT NULL,
    desde TEXT NOT NULL,
    hasta TEXT NOT NULL CHECK (hasta > desde),
    valor_cent INTEGER NOT NULL CHECK (valor_cent > 0),
    fuente TEXT NOT NULL,
    verificada INTEGER NOT NULL DEFAULT 0 CHECK (verificada IN (0,1)),
    CHECK (desde >= printf('%04d-01-01',anio) AND hasta <= printf('%04d-01-01',anio+1)),
    UNIQUE (anio,desde,hasta)
);
CREATE TABLE IF NOT EXISTS reglas_gmf (
    id TEXT PRIMARY KEY NOT NULL,
    tipo_id TEXT NOT NULL REFERENCES tipos_cuenta(id),
    desde TEXT NOT NULL,
    hasta TEXT NOT NULL CHECK (hasta > desde),
    tope_cent INTEGER CHECK (tope_cent >= 0),
    tope_uvt INTEGER CHECK (tope_uvt >= 0),
    base TEXT NOT NULL CHECK (base IN ('exceso','debito','exencion_especial')),
    tarifa_por_mil INTEGER NOT NULL DEFAULT 4 CHECK (tarifa_por_mil BETWEEN 0 AND 1000),
    fuente TEXT NOT NULL,
    verificada INTEGER NOT NULL DEFAULT 0 CHECK (verificada IN (0,1)),
    CHECK ((tope_cent IS NULL OR tope_uvt IS NULL)
        AND (base != 'exceso' OR tope_cent IS NOT NULL OR tope_uvt IS NOT NULL)),
    UNIQUE (tipo_id,desde,hasta)
);
CREATE TABLE IF NOT EXISTS movimientos (
    id TEXT PRIMARY KEY NOT NULL,
    tipo TEXT NOT NULL CHECK (tipo IN ('ingreso','gasto','transferencia')),
    fecha TEXT NOT NULL,
    registrado_ms INTEGER NOT NULL,
    monto_cent INTEGER NOT NULL CHECK (monto_cent BETWEEN 1 AND 99999999999999),
    cuenta_origen_id TEXT REFERENCES cuentas(id),
    cuenta_destino_id TEXT REFERENCES cuentas(id),
    categoria_id TEXT REFERENCES categorias(id),
    motivo TEXT,
    estado TEXT NOT NULL CHECK (estado IN ('completo','parcial','por_confirmar')),
    eliminado_ms INTEGER,
    fusionado_en_id TEXT REFERENCES movimientos(id),
    transferencia_id TEXT REFERENCES movimientos(id),
    banco_legacy TEXT,
    emisor_legacy TEXT,
    banco_origen_legacy TEXT,
    canal_legacy TEXT,
    medio_legacy TEXT,
    CHECK (cuenta_origen_id IS NULL OR cuenta_destino_id IS NULL OR cuenta_origen_id != cuenta_destino_id),
    CHECK (fusionado_en_id IS NULL OR (fusionado_en_id != id AND eliminado_ms IS NOT NULL)),
    CHECK (transferencia_id IS NULL OR (tipo = 'gasto' AND transferencia_id != id)),
    CHECK (estado != 'completo' OR
        ((tipo = 'ingreso' OR cuenta_origen_id IS NOT NULL)
         AND (tipo = 'gasto' OR cuenta_destino_id IS NOT NULL)))
);
CREATE INDEX IF NOT EXISTS movimientos_fecha ON movimientos(fecha) WHERE eliminado_ms IS NULL;
CREATE INDEX IF NOT EXISTS movimientos_origen ON movimientos(cuenta_origen_id,fecha) WHERE eliminado_ms IS NULL;
CREATE INDEX IF NOT EXISTS movimientos_cargos ON movimientos(transferencia_id);
CREATE TABLE IF NOT EXISTS snapshots_gmf (
    movimiento_id TEXT PRIMARY KEY NOT NULL REFERENCES movimientos(id),
    regla_id TEXT REFERENCES reglas_gmf(id),
    uvt_id TEXT REFERENCES uvt(id),
    anio INTEGER NOT NULL,
    uvt_cent INTEGER,
    tope_cent INTEGER,
    acumulado_previo_cent INTEGER,
    base TEXT,
    base_gravable_cent INTEGER CHECK (base_gravable_cent >= 0),
    impuesto_cent INTEGER CHECK (impuesto_cent >= 0),
    tarifa_por_mil INTEGER,
    estado TEXT NOT NULL CHECK (estado IN ('exento','gravado','por_confirmar')),
    es_estimacion INTEGER NOT NULL CHECK (es_estimacion IN (0,1)),
    CHECK ((estado = 'por_confirmar' AND impuesto_cent IS NULL)
        OR (estado != 'por_confirmar' AND impuesto_cent IS NOT NULL))
);
CREATE TABLE IF NOT EXISTS cierres_anuales (
    anio INTEGER PRIMARY KEY,
    cerrado_ms INTEGER NOT NULL
);
CREATE TRIGGER IF NOT EXISTS snapshot_no_reescribir BEFORE UPDATE ON snapshots_gmf
BEGIN SELECT RAISE(ABORT,'El snapshot es histórico'); END;
CREATE TRIGGER IF NOT EXISTS snapshot_no_borrar BEFORE DELETE ON snapshots_gmf
BEGIN SELECT RAISE(ABORT,'El snapshot es histórico'); END;
CREATE TRIGGER IF NOT EXISTS cierre_no_editar BEFORE UPDATE ON cierres_anuales
BEGIN SELECT RAISE(ABORT,'El cierre es histórico'); END;
CREATE TRIGGER IF NOT EXISTS cierre_no_borrar BEFORE DELETE ON cierres_anuales
BEGIN SELECT RAISE(ABORT,'El cierre es histórico'); END;
CREATE TRIGGER IF NOT EXISTS cierre_snapshot_nuevo BEFORE INSERT ON snapshots_gmf
WHEN EXISTS (SELECT 1 FROM cierres_anuales WHERE anio = NEW.anio)
BEGIN SELECT RAISE(ABORT,'Año fiscal cerrado'); END;
CREATE TABLE IF NOT EXISTS preferencias (
    clave TEXT PRIMARY KEY NOT NULL,
    valor TEXT NOT NULL
);
INSERT OR IGNORE INTO preferencias VALUES ('login_google','false'),('sincronizacion_automatica','false');
