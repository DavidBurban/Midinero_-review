-- Un corte civil por tarjeta. Un borrador incompleto no es un compromiso.
CREATE TABLE IF NOT EXISTS tarjeta_ciclo (
    id TEXT PRIMARY KEY NOT NULL,
    ficha_id TEXT NOT NULL REFERENCES ficha_tarjeta(id) ON DELETE RESTRICT,
    fecha_corte TEXT CHECK(fecha_corte IS NULL OR fecha_corte GLOB '[0-9][0-9][0-9][0-9]-[0-9][0-9]-[0-9][0-9]'),
    fecha_limite TEXT CHECK(fecha_limite IS NULL OR fecha_limite GLOB '[0-9][0-9][0-9][0-9]-[0-9][0-9]-[0-9][0-9]'),
    pago_cent INTEGER CHECK(pago_cent IS NULL OR (typeof(pago_cent)='integer' AND pago_cent BETWEEN 0 AND 99999999999999)),
    estado TEXT NOT NULL CHECK(estado IN ('borrador','pendiente','pagado','vinculado')),
    manual_id TEXT UNIQUE,
    UNIQUE(ficha_id,fecha_corte),
    CHECK(fecha_corte IS NULL OR fecha_limite IS NULL OR fecha_limite>=fecha_corte),
    CHECK(estado='borrador' OR (fecha_corte IS NOT NULL AND fecha_limite IS NOT NULL AND pago_cent IS NOT NULL AND pago_cent>0)),
    CHECK((estado='vinculado')=(manual_id IS NOT NULL))
);
CREATE UNIQUE INDEX IF NOT EXISTS tarjeta_un_borrador_sin_corte ON tarjeta_ciclo(ficha_id) WHERE fecha_corte IS NULL;
CREATE TRIGGER IF NOT EXISTS tarjeta_ciclo_credito
BEFORE INSERT ON tarjeta_ciclo
WHEN NOT EXISTS(SELECT 1 FROM ficha_tarjeta WHERE id=NEW.ficha_id AND clase='credito')
BEGIN SELECT RAISE(ABORT,'Solo tarjetas de crédito pueden tener ciclos'); END;
CREATE TRIGGER IF NOT EXISTS tarjeta_ciclo_identidad_historica
BEFORE UPDATE ON tarjeta_ciclo
WHEN NEW.ficha_id<>OLD.ficha_id OR NEW.id<>OLD.id OR OLD.estado IN ('pagado','vinculado')
  OR (OLD.estado='pendiente' AND (NEW.estado NOT IN ('pendiente','pagado') OR NEW.fecha_corte<>OLD.fecha_corte))
BEGIN SELECT RAISE(ABORT,'Este ciclo no admite cambios históricos'); END;
CREATE TRIGGER IF NOT EXISTS tarjeta_ciclo_no_borrar_historial
BEFORE DELETE ON tarjeta_ciclo WHEN OLD.estado<>'borrador'
BEGIN SELECT RAISE(ABORT,'Se conserva el historial de ciclos'); END;
