-- La clasificación inicial usa el producto existente. Los snapshots permanecen intactos.
CREATE TABLE IF NOT EXISTS naturalezas_cuenta (
    cuenta_id TEXT NOT NULL REFERENCES cuentas(id),
    desde TEXT NOT NULL,
    naturaleza TEXT NOT NULL CHECK (naturaleza IN ('DEPOSITO_BAJO_MONTO','DEPOSITO_ORDINARIO')),
    PRIMARY KEY (cuenta_id,desde)
);
CREATE TABLE IF NOT EXISTS uvt_configurada (
    anio INTEGER PRIMARY KEY CHECK (anio BETWEEN 1900 AND 9999),
    valor_pesos INTEGER NOT NULL CHECK (valor_pesos BETWEEN 1 AND 1000000)
);
INSERT OR IGNORE INTO naturalezas_cuenta(cuenta_id,desde,naturaleza)
SELECT c.id,'0001-01-01',CASE WHEN substr(t.id,-5)='_bajo' OR t.nombre='Depósito de bajo monto'
    THEN 'DEPOSITO_BAJO_MONTO' ELSE 'DEPOSITO_ORDINARIO' END
FROM cuentas c JOIN tipos_cuenta t ON t.id=c.tipo_id
LEFT JOIN monedas_cuentas mc ON mc.cuenta_id=c.id
WHERE t.banco_id<>'efectivo' AND COALESCE(mc.moneda,'COP')='COP'
  AND (substr(t.id,-5)='_bajo' OR t.nombre IN ('Depósito de bajo monto','Depósito ordinario','Ahorros','Corriente'));
