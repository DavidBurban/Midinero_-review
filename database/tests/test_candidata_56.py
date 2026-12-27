import sqlite3
import unittest
from pathlib import Path
from test_migracion_review import crear_fixture_20, CONSULTAS
from test_integracion import aplicar, MIGRACIONES
ROOT = Path(__file__).resolve().parents[2]
JAVA=ROOT/"src/main/java/co/registro/movimientos"

class CandidataFinanciera(unittest.TestCase):
    def setUp(self):
        self.db=sqlite3.connect(":memory:")
        self.addCleanup(self.db.close)
        crear_fixture_20(self.db)
        self.anteriores=[self.db.execute(q).fetchall() for q in CONSULTAS]
        for m in MIGRACIONES[20:22]: aplicar(self.db,m)
        aplicar(self.db,MIGRACIONES[21])
        self.db.execute("PRAGMA user_version=22")

    def test_esquema_22_conserva_20_y_21(self):
        self.assertEqual(self.anteriores,[self.db.execute(q).fetchall() for q in CONSULTAS])
        self.assertEqual(self.db.execute("PRAGMA foreign_key_check").fetchall(),[])
        self.assertEqual(self.db.execute("PRAGMA integrity_check").fetchall(),[("ok",)])
        fuente=(JAVA/"BaseLocal.java").read_text()
        valida=(JAVA/"Respaldo.java").read_text()
        self.assertIn("CanalApp.esPruebas(contexto) ? VERSION : 21",fuente)
        self.assertIn("version > BaseLocal.version(contexto)",valida)

    def test_division_incompleta_no_cambia_reportes_y_completa_no_duplica(self):
        c=self.db
        c.execute("UPDATE movimientos SET categoria_id='mercado' WHERE id='gasto'")
        c.execute("INSERT INTO division_movimiento VALUES ('gasto','mercado',6000)")
        self.assertEqual(c.execute("SELECT categoria_id,monto_cent FROM gastos_repartidos WHERE id='gasto'").fetchall(),
                         [("mercado",10100)])
        with self.assertRaises(sqlite3.IntegrityError):
            c.execute("INSERT INTO division_movimiento VALUES ('gasto','transporte',4101)")
        c.execute("INSERT INTO division_movimiento VALUES ('gasto','transporte',4100)")
        self.assertEqual(c.execute("SELECT categoria_id,monto_cent FROM gastos_repartidos WHERE id='gasto' ORDER BY categoria_id").fetchall(),
                         [("mercado",6000),("transporte",4100)])
        self.assertEqual(c.execute("SELECT count(*),sum(monto_cent) FROM movimientos WHERE id='gasto'").fetchone(),(1,10100))
        with self.assertRaises(sqlite3.IntegrityError):
            c.execute("UPDATE movimientos SET monto_cent=9900 WHERE id='gasto'")
        c.execute("DELETE FROM division_movimiento WHERE movimiento_id='gasto'")
        self.assertEqual(c.execute("SELECT categoria_id,monto_cent FROM gastos_repartidos WHERE id='gasto'").fetchall(),
                         [("mercado",10100)])

    def test_reembolso_parcial_enlaces_unicos_y_topes_sin_cambiar_cuenta(self):
        c=self.db
        c.execute("INSERT INTO reembolsos_movimiento VALUES ('cobro','gasto',4600)")
        with self.assertRaises(sqlite3.IntegrityError):
            c.execute("INSERT INTO reembolsos_movimiento VALUES ('cobro','gasto',1)")
        with self.assertRaises(sqlite3.IntegrityError):
            c.execute("UPDATE movimientos SET cuenta_destino_id='catalogo_bold_ordinario' WHERE id='cobro'")
        with self.assertRaises(sqlite3.IntegrityError):
            c.execute("INSERT INTO reembolsos_movimiento VALUES ('borrador','gasto',1)")
        c.execute("""INSERT INTO movimientos(id,tipo,fecha,registrado_ms,monto_cent,cuenta_destino_id,estado)
                     VALUES ('reciente','ingreso','2026-12-06',99,10000,'catalogo_bold_ordinario','completo')""")
        with self.assertRaises(sqlite3.IntegrityError):
            c.execute("INSERT INTO reembolsos_movimiento VALUES ('reciente','gasto',5501)")
        c.execute("INSERT INTO reembolsos_movimiento VALUES ('reciente','gasto',5500)")
        self.assertEqual(c.execute("SELECT SUM(monto_cent) FROM reembolsos_movimiento").fetchone(),(10100,))
        self.assertEqual(c.execute("SELECT SUM(monto_cent) FROM movimientos WHERE id IN ('cobro','gasto','reciente')").fetchone(),(50020100,))
        c.execute("UPDATE movimientos SET eliminado_ms=12 WHERE id='reciente'")
        self.assertEqual(c.execute("SELECT count(*) FROM reembolsos_movimiento r JOIN movimientos m "
                     "ON m.id=r.ingreso_id WHERE m.eliminado_ms IS NULL").fetchone(),(1,))
        c.execute("DELETE FROM reembolsos_movimiento WHERE ingreso_id='reciente'")
        self.assertEqual(c.execute("SELECT monto_cent FROM movimientos WHERE id='reciente'").fetchone(),(10000,))

    def test_vista_previa_reglas_y_categorias_en_reporte(self):
        comparacion=(JAVA/"CompararRespaldo.java").read_text()
        for forbidden in ('execSQL','insertOrThrow','db.update','db.delete','OPEN_READWRITE'):
            self.assertNotIn(forbidden,comparacion)
        self.assertIn('SQLiteDatabase.OPEN_READONLY',comparacion)
        self.assertIn("gastos_repartidos", (JAVA/"PresupuestosPeriodicos.java").read_text())
        self.assertIn("gastos_repartidos", (JAVA/"Registro.java").read_text())
