CREATE TABLE IF NOT EXISTS uvt_dian_local (
    anio INTEGER PRIMARY KEY CHECK(anio BETWEEN 1900 AND 9999),
    valor_pesos INTEGER NOT NULL CHECK(valor_pesos BETWEEN 1000 AND 1000000),
    documento TEXT NOT NULL,
    resolucion INTEGER NOT NULL CHECK(resolucion > 0),
    anio_resolucion INTEGER NOT NULL CHECK(anio_resolucion BETWEEN 1900 AND 9999)
);
