-- Valor del proyecto del 25-nov-2026. La bandera habilita el dato local por vigencia.
UPDATE uvt
SET valor_cent=5567300,fuente='DIAN 2027 (proyecto 25-nov-2026)',verificada=1
WHERE anio=2027 AND desde='2027-01-01' AND hasta='2028-01-01' AND verificada=0;
INSERT OR IGNORE INTO uvt(id,anio,desde,hasta,valor_cent,fuente,verificada)
SELECT 'dian_2027',2027,'2027-01-01','2028-01-01',5567300,'DIAN 2027 (proyecto 25-nov-2026)',1
WHERE NOT EXISTS (SELECT 1 FROM uvt WHERE desde<'2028-01-01' AND hasta>'2027-01-01');
