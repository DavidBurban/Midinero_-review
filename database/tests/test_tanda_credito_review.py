import sqlite3
import unittest
from pathlib import Path
from test_integracion import MIGRACIONES, aplicar
from test_migracion_review import CONSULTAS, crear_fixture_20
ROOT=Path(__file__).resolve().parents[2]

class TandaCredito(unittest.TestCase):
    def setUp(self):
        self.c=sqlite3.connect(":memory:")
        self.addCleanup(self.c.close)
        crear_fixture_20(self.c)
        for m in MIGRACIONES[20:22]:
            aplicar(self.c,m)
        aplicar(self.c,ROOT/"database/migrations/026_tanda_credito.sql")
        self.c.execute("""INSERT INTO movimientos(id,tipo,fecha,registrado_ms,monto_cent,cuenta_origen_id,
                cuenta_destino_id,estado) VALUES
            ('abono','transferencia','2026-12-19',9,8000,'catalogo_nequi_bajo','catalogo_bold_ordinario','completo'),
            ('uno','gasto','2026-12-20',10,8000,'catalogo_nequi_bajo',NULL,'completo'),
            ('otro','gasto','2026-12-21',11,8000,'catalogo_nequi_bajo',NULL,'completo')""")
        self.control=self.proyecciones()
    def proyecciones(self):
        return [self.c.execute(q).fetchall() for q in CONSULTAS]
    def test_compras_cuotas_abonos_sin_asiento_extra(self):
        c=self.c
        c.execute("INSERT INTO credito_compra VALUES ('gasto',10000,'COP')")
        c.execute("INSERT INTO credito_cuota VALUES (1,'gasto','2027-01-31',5000)")
        c.execute("INSERT INTO credito_cuota VALUES (2,'gasto','2027-02-28',5000)")
        with self.assertRaises(sqlite3.IntegrityError):
            c.execute("INSERT INTO credito_cuota VALUES (3,'gasto','2027-03-31',1000)")
        c.execute("INSERT INTO credito_abono VALUES ('abono','gasto',1,5000,900,300)")
        with self.assertRaises(sqlite3.IntegrityError):
            c.execute("INSERT INTO credito_abono VALUES ('otro','gasto',1,50,0,0)")
        c.execute("INSERT INTO credito_abono VALUES ('uno','gasto',2,4500,600,100)")
        with self.assertRaises(sqlite3.IntegrityError):
            c.execute("INSERT INTO credito_abono VALUES ('otro','gasto',NULL,501,0,0)")
        with self.assertRaises(sqlite3.IntegrityError):
            c.execute("INSERT INTO credito_compra VALUES ('uno',4500,'COP')")
        self.assertEqual(c.execute("SELECT SUM(capital_cent),SUM(interes_cent),SUM(comision_cent) FROM credito_abono").fetchone(),(9500,1500,400))
        self.assertEqual(self.proyecciones(),self.control)
    def test_montos_moneda_y_referencias(self):
        c=self.c
        with self.assertRaises(sqlite3.IntegrityError):
            c.execute("INSERT INTO credito_compra VALUES ('gasto',20000,'COP')")
        with self.assertRaises(sqlite3.IntegrityError):
            c.execute("INSERT INTO credito_compra VALUES ('aviso',100,'COP')")
        c.execute("INSERT INTO credito_compra VALUES ('gasto',10000,'COP')")
        with self.assertRaises(sqlite3.IntegrityError):
            c.execute("INSERT INTO monedas_movimientos VALUES ('gasto','USD')")
        with self.assertRaises(sqlite3.IntegrityError):
            c.execute("UPDATE movimientos SET monto_cent=9000 WHERE id='gasto'")
        c.execute("INSERT INTO credito_abono VALUES ('abono','gasto',NULL,5000,900,300)")
        with self.assertRaises(sqlite3.IntegrityError):
            c.execute("INSERT INTO credito_abono VALUES ('abono','gasto',NULL,2000,0,0)")
        c.execute("DELETE FROM credito_abono WHERE pago_id='abono'")
        self.assertEqual(self.proyecciones(),self.control)

    def test_cargos_y_cortes_historicos_en_copia(self):
        c=self.c
        c.execute("INSERT INTO credito_cargo VALUES (1,'catalogo_nequi_bajo','2026-12-16','COP','comision',1000,1500,'Nota ficticia')")
        c.execute("INSERT INTO credito_corte VALUES ('catalogo_nequi_bajo','2026-12-16','COP',100000,120000)")
        with self.assertRaises(sqlite3.IntegrityError):
            c.execute("INSERT INTO credito_corte VALUES ('catalogo_nequi_bajo','2026-12-16','COP',100000,20000)")
        self.assertEqual(c.execute("SELECT cobrado_cent-esperado_cent FROM credito_cargo").fetchone(),(500,))
        self.assertEqual(self.proyecciones(),self.control)
        c.commit()
        with sqlite3.connect(":memory:") as otra:
            c.backup(otra)
            self.assertEqual(otra.execute("SELECT limite_cent,usado_cent FROM credito_corte").fetchone(),(100000,120000))
            self.assertEqual(otra.execute("PRAGMA foreign_key_check").fetchall(),[])
            self.assertEqual(otra.execute("PRAGMA integrity_check").fetchall(),[("ok",)])

    def test_ruta_de_review_y_ausencia_de_asiento(self):
        raiz=ROOT/"src/main/java/co/registro/movimientos"
        ui=(raiz/"Inicio.java").read_text()
        fuente=(raiz/"TandaCredito.java").read_text()
        self.assertIn('TandaCredito.disponible(this)',ui)
        self.assertIn('Herramientas de crédito',ui)
        self.assertIn('CanalApp.esPruebas(c)',fuente)
        self.assertNotIn('Registro.guardar(',fuente)
