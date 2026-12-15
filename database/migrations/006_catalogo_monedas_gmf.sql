-- SFC sr9n-792w. Consulta del 13 de diciembre de 2026. Tipos 1, 4, 32 y 128.
-- Los tipos de producto son opciones de registro. No describen la oferta ni la exención de cada entidad.
INSERT OR IGNORE INTO bancos(id,nombre) VALUES
    ('sfc_1_1','Banco de Bogotá'),
    ('sfc_1_2','Banco Popular'),
    ('sfc_1_6','Itaú Colombia'),
    ('bancolombia','Bancolombia'),
    ('sfc_1_9','Citibank Colombia'),
    ('sfc_1_12','Banco GNB Sudameris'),
    ('sfc_1_13','BBVA Colombia'),
    ('sfc_1_23','Banco de Occidente'),
    ('sfc_1_30','Banco Caja Social'),
    ('sfc_1_39','Davivienda'),
    ('sfc_1_42','Lambda Bank'),
    ('sfc_1_43','Banco Agrario'),
    ('sfc_1_49','Banco AV Villas'),
    ('sfc_1_51','Ban100'),
    ('sfc_1_52','Bancamía'),
    ('sfc_1_53','Banco W'),
    ('sfc_1_54','Bancoomeva'),
    ('sfc_1_55','Banco Finandina BIC'),
    ('sfc_1_56','Banco Falabella'),
    ('sfc_1_57','Banco Pichincha'),
    ('sfc_1_58','Coopcentral'),
    ('sfc_1_59','Banco Santander Colombia'),
    ('sfc_1_60','Banco Mundo Mujer'),
    ('sfc_1_62','Mibanco'),
    ('sfc_1_63','Banco Serfinanza'),
    ('sfc_1_64','J.P. Morgan Colombia'),
    ('sfc_1_65','Lulo Bank'),
    ('sfc_1_66','Banco BTG Pactual Colombia'),
    ('sfc_1_67','Banco Unión'),
    ('sfc_1_68','Banco Contactar'),
    ('sfc_1_69','Revolut Bank Colombia'),
    ('sfc_4_26','Tuya'),
    ('sfc_4_31','GM Financial Colombia'),
    ('sfc_4_46','Coltefinanciera'),
    ('sfc_4_108','Iris CF'),
    ('sfc_4_117','Credifamilia'),
    ('sfc_4_118','Crezcamos'),
    ('sfc_4_120','La Hipotecaria'),
    ('sfc_4_121','Financiera Juriscoop'),
    ('sfc_4_122','RCI Colombia'),
    ('sfc_4_123','Ualá · Bancar Tecnología CO'),
    ('sfc_4_124','RappiPay'),
    ('sfc_4_126','Mercado Pago'),
    ('bold','Bold'),
    ('sfc_4_128','Nu Colombia'),
    ('sfc_4_129','KOA CF'),
    ('nequi','Nequi'),
    ('sfc_4_131','Addi'),
    ('plata_sa','Plata SA'),
    ('sfc_32_1','CFA Cooperativa Financiera'),
    ('sfc_32_2','JFK Cooperativa Financiera'),
    ('sfc_32_4','Cotrafa'),
    ('sfc_32_5','Confiar'),
    ('sfc_128_1','Movii'),
    ('sfc_128_2','Pagos GDE'),
    ('sfc_128_3','dale!'),
    ('sfc_128_4','Tecnipagos'),
    ('sfc_128_5','Coink'),
    ('sfc_128_6','Global66'),
    ('sfc_128_7','StoneX Colombia'),
    ('sfc_128_8','RIA Money Transfer Colombia'),
    ('sfc_128_9','Paycash'),
    ('sfc_22_1','Bancóldex'),
    ('sfc_22_8','Fondo Nacional del Ahorro'),
    ('sfc_108_1','Banco de la República'),
    ('daviplata','DaviPlata');
INSERT OR IGNORE INTO tipos_cuenta(id,banco_id,nombre)
SELECT b.id || '_' || t.codigo,b.id,t.nombre
FROM bancos b CROSS JOIN (
    SELECT 'ahorros' AS codigo,'Ahorros' AS nombre
    UNION ALL SELECT 'corriente','Corriente'
    UNION ALL SELECT 'bajo','Depósito de bajo monto'
    UNION ALL SELECT 'ordinario','Depósito ordinario'
    UNION ALL SELECT 'prepago','Tarjeta prepago'
    UNION ALL SELECT 'credito','Tarjeta de crédito'
    UNION ALL SELECT 'otro','Otro producto'
) t WHERE b.id IN ('sfc_1_1','sfc_1_2','sfc_1_6','bancolombia','sfc_1_9','sfc_1_12','sfc_1_13','sfc_1_23','sfc_1_30','sfc_1_39','sfc_1_42','sfc_1_43','sfc_1_49','sfc_1_51','sfc_1_52','sfc_1_53','sfc_1_54','sfc_1_55','sfc_1_56','sfc_1_57','sfc_1_58','sfc_1_59','sfc_1_60','sfc_1_62','sfc_1_63','sfc_1_64','sfc_1_65','sfc_1_66','sfc_1_67','sfc_1_68','sfc_1_69','sfc_4_26','sfc_4_31','sfc_4_46','sfc_4_108','sfc_4_117','sfc_4_118','sfc_4_120','sfc_4_121','sfc_4_122','sfc_4_123','sfc_4_124','sfc_4_126','bold','sfc_4_128','sfc_4_129','nequi','sfc_4_131','plata_sa','sfc_32_1','sfc_32_2','sfc_32_4','sfc_32_5','sfc_128_1','sfc_128_2','sfc_128_3','sfc_128_4','sfc_128_5','sfc_128_6','sfc_128_7','sfc_128_8','sfc_128_9','sfc_22_1','sfc_22_8','sfc_108_1','daviplata');

-- COP por omisión para mantener los datos de versiones anteriores.
CREATE TABLE IF NOT EXISTS monedas_cuentas (
    cuenta_id TEXT PRIMARY KEY NOT NULL REFERENCES cuentas(id),
    moneda TEXT NOT NULL CHECK (length(moneda) BETWEEN 3 AND 8 AND moneda GLOB '[A-Z]*' AND moneda NOT GLOB '*[^A-Z0-9]*')
);
CREATE TABLE IF NOT EXISTS monedas_movimientos (
    movimiento_id TEXT PRIMARY KEY NOT NULL REFERENCES movimientos(id),
    moneda TEXT NOT NULL CHECK (length(moneda) BETWEEN 3 AND 8 AND moneda GLOB '[A-Z]*' AND moneda NOT GLOB '*[^A-Z0-9]*')
);

-- Marca declarada por el usuario. La fecha final es exclusiva.
CREATE TABLE IF NOT EXISTS gmf_cuentas_350 (
    cuenta_id TEXT NOT NULL REFERENCES cuentas(id),
    desde TEXT NOT NULL,
    hasta TEXT CHECK (hasta IS NULL OR hasta >= desde),
    PRIMARY KEY (cuenta_id,desde)
);
CREATE UNIQUE INDEX IF NOT EXISTS gmf_cuentas_350_vigente
    ON gmf_cuentas_350(cuenta_id) WHERE hasta IS NULL;

-- Resolución DIAN 000238 del 15 de diciembre de 2025. El snapshot guarda su valor numérico.
INSERT OR IGNORE INTO uvt(id,anio,desde,hasta,valor_cent,fuente,verificada)
SELECT 'dian_2026',2026,'2026-01-01','2027-01-01',5237400,'Resolución DIAN 000238 de 2025',1
WHERE NOT EXISTS (SELECT 1 FROM uvt WHERE desde < '2027-01-01' AND hasta > '2026-01-01');
UPDATE uvt SET valor_cent=5237400,fuente='Resolución DIAN 000238 de 2025',verificada=1
WHERE anio=2026 AND desde='2026-01-01' AND hasta='2027-01-01' AND verificada=0;
