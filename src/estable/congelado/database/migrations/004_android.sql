CREATE TABLE IF NOT EXISTS claves_aviso_android (
    clave TEXT PRIMARY KEY NOT NULL,
    movimiento_id TEXT NOT NULL REFERENCES movimientos(id)
);
INSERT OR IGNORE INTO cuentas(id,tipo_id,nombre) SELECT 'catalogo_' || id,id,'Principal' FROM tipos_cuenta;
INSERT OR IGNORE INTO categorias(id,nombre) VALUES
    ('mercado','Mercado'),('transporte','Transporte'),('salario','Salario'),
    ('servicios','Servicios'),('ventas','Ventas'),('otros','Otros');
