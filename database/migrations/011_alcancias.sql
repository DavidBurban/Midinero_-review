CREATE TABLE IF NOT EXISTS alcancias (
    id TEXT PRIMARY KEY NOT NULL,
    nombre TEXT NOT NULL CHECK(length(trim(nombre)) BETWEEN 1 AND 60),
    objetivo_cent INTEGER NOT NULL CHECK(objetivo_cent BETWEEN 1 AND 99999999999999),
    guardado_cent INTEGER NOT NULL DEFAULT 0 CHECK(guardado_cent BETWEEN 0 AND 99999999999999),
    fecha_limite TEXT NOT NULL,
    icono TEXT NOT NULL,
    moneda TEXT NOT NULL CHECK(length(moneda) BETWEEN 1 AND 12)
);
