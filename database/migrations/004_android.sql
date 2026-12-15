CREATE TABLE IF NOT EXISTS claves_aviso_android (
    clave TEXT PRIMARY KEY NOT NULL,
    movimiento_id TEXT NOT NULL REFERENCES movimientos(id)
);
-- Crear solo las cuentas predeterminadas de este esquema al repetir la migración.
INSERT OR IGNORE INTO cuentas(id,tipo_id,nombre)
SELECT 'catalogo_' || id,id,'Principal' FROM tipos_cuenta
WHERE id IN ('nequi_bajo','nequi_ahorros','bancolombia_corriente','bancolombia_ahorros',
             'bold_bajo','bold_ordinario','plata_especial');
INSERT OR IGNORE INTO categorias(id,nombre) VALUES
    ('mercado','Mercado'),('transporte','Transporte'),('salario','Salario'),
    ('servicios','Servicios'),('ventas','Ventas'),('otros','Otros');
