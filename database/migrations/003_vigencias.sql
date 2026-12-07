CREATE TRIGGER IF NOT EXISTS uvt_vigencia_insert BEFORE INSERT ON uvt
WHEN EXISTS (SELECT 1 FROM uvt WHERE id != NEW.id AND desde < NEW.hasta AND hasta > NEW.desde)
BEGIN SELECT RAISE(ABORT,'Vigencia UVT superpuesta'); END;
CREATE TRIGGER IF NOT EXISTS uvt_vigencia_update BEFORE UPDATE ON uvt
WHEN EXISTS (SELECT 1 FROM uvt WHERE id != OLD.id AND desde < NEW.hasta AND hasta > NEW.desde)
BEGIN SELECT RAISE(ABORT,'Vigencia UVT superpuesta'); END;
CREATE TRIGGER IF NOT EXISTS regla_vigencia_insert BEFORE INSERT ON reglas_gmf
WHEN EXISTS (SELECT 1 FROM reglas_gmf
    WHERE id != NEW.id AND tipo_id = NEW.tipo_id AND desde < NEW.hasta AND hasta > NEW.desde)
BEGIN SELECT RAISE(ABORT,'Vigencia GMF superpuesta'); END;
CREATE TRIGGER IF NOT EXISTS regla_vigencia_update BEFORE UPDATE ON reglas_gmf
WHEN EXISTS (SELECT 1 FROM reglas_gmf
    WHERE id != OLD.id AND tipo_id = NEW.tipo_id AND desde < NEW.hasta AND hasta > NEW.desde)
BEGIN SELECT RAISE(ABORT,'Vigencia GMF superpuesta'); END;
