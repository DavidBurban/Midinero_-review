INSERT OR IGNORE INTO bancos(id,nombre) VALUES
    ('nequi','Nequi'),('bancolombia','Bancolombia'),('bold','Bold'),('plata_sa','Plata SA');
INSERT OR IGNORE INTO tipos_cuenta(id,banco_id,nombre) VALUES
    ('nequi_bajo','nequi','Depósito de bajo monto'),('nequi_ahorros','nequi','Ahorros'),
    ('bancolombia_corriente','bancolombia','Corriente'),('bancolombia_ahorros','bancolombia','Ahorros'),
    ('bold_bajo','bold','Depósito de bajo monto'),('bold_ordinario','bold','Depósito ordinario'),
    ('plata_especial','plata_sa','Exención especial');
-- Reglas DEMO. Validar los topes y las exenciones con un contador.
INSERT OR IGNORE INTO reglas_gmf(id,tipo_id,desde,hasta,tope_cent,tope_uvt,base,fuente)
VALUES ('demo_nequi','nequi_bajo','2026-01-01','2027-01-01',1800000000,NULL,'exceso','Ejemplo'),
       ('demo_bold','bold_bajo','2026-01-01','2027-01-01',1800000000,NULL,'exceso','Ejemplo'),
       ('demo_bancolombia','bancolombia_ahorros','2026-01-01','2027-01-01',NULL,350,'exceso','Ejemplo'),
       ('demo_plata','plata_especial','2026-01-01','2027-01-01',NULL,NULL,'exencion_especial','Ejemplo');
