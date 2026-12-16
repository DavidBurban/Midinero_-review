CREATE TABLE IF NOT EXISTS reglas_presupuesto_periodico (
    periodo TEXT NOT NULL CHECK (periodo IN ('SEMANAL','QUINCENAL','MENSUAL','ANUAL')),
    categoria_id TEXT NOT NULL REFERENCES categorias(id),
    desde TEXT NOT NULL CHECK (desde GLOB '[0-9][0-9][0-9][0-9]-[0-9][0-9]-[0-9][0-9]'),
    limite_cent INTEGER NOT NULL CHECK (limite_cent BETWEEN 0 AND 99999999999999),
    arrastra INTEGER NOT NULL CHECK (arrastra IN (0,1)),
    CHECK (limite_cent > 0 OR arrastra = 0),
    PRIMARY KEY (periodo,categoria_id,desde)
);
