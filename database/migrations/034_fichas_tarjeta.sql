-- Fichas informativas, no forman parte del saldo ni del historial de cupo al corte.
CREATE TABLE IF NOT EXISTS ficha_tarjeta (
    id TEXT PRIMARY KEY NOT NULL,
    nombre TEXT NOT NULL CHECK(length(trim(nombre)) BETWEEN 1 AND 60),
    clase TEXT NOT NULL CHECK(clase IN ('credito','debito')),
    moneda TEXT NOT NULL CHECK(moneda GLOB '[A-Z][A-Z][A-Z]'),
    fecha_observada TEXT NOT NULL CHECK(fecha_observada GLOB '[0-9][0-9][0-9][0-9]-[0-9][0-9]-[0-9][0-9]'),
    limite_cent INTEGER CHECK(limite_cent IS NULL OR (typeof(limite_cent)='integer' AND limite_cent BETWEEN 0 AND 99999999999999)),
    observacion_cent INTEGER CHECK(observacion_cent IS NULL OR (typeof(observacion_cent)='integer' AND observacion_cent BETWEEN 0 AND 99999999999999)),
    origen_observacion TEXT CHECK(origen_observacion IS NULL OR origen_observacion IN ('usado','extracto')),
    fondos_cent INTEGER CHECK(fondos_cent IS NULL OR (typeof(fondos_cent)='integer' AND fondos_cent BETWEEN 0 AND 99999999999999)),
    tasa_e6 INTEGER CHECK(tasa_e6 IS NULL OR (typeof(tasa_e6)='integer' AND tasa_e6 BETWEEN 0 AND 9999999999)),
    base_tasa TEXT CHECK(base_tasa IS NULL OR base_tasa IN ('ea','mensual')),
    manejo_cent INTEGER CHECK(manejo_cent IS NULL OR (typeof(manejo_cent)='integer' AND manejo_cent BETWEEN 0 AND 99999999999999)),
    periodo_manejo TEXT CHECK(periodo_manejo IS NULL OR periodo_manejo IN ('mes','trimestre','semestre','anio','otro')),
    retiro_cent INTEGER CHECK(retiro_cent IS NULL OR (typeof(retiro_cent)='integer' AND retiro_cent BETWEEN 0 AND 99999999999999)),
    CHECK ((tasa_e6 IS NULL)=(base_tasa IS NULL)),
    CHECK ((manejo_cent IS NULL)=(periodo_manejo IS NULL)),
    CHECK ((observacion_cent IS NULL)=(origen_observacion IS NULL)),
    CHECK ((clase='credito' AND fondos_cent IS NULL)
        OR (clase='debito' AND limite_cent IS NULL AND observacion_cent IS NULL AND tasa_e6 IS NULL))
);
