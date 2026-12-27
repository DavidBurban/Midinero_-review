import re
import sqlite3
import unittest
from pathlib import Path
from test_integracion import MIGRACIONES, aplicar
from test_migracion_review import CONSULTAS, crear_fixture_20
ROOT = Path(__file__).resolve().parents[2]
JAVA = ROOT / "src/main/java/co/registro/movimientos"
SQL = ROOT / "database/migrations/025_tanda_calidad.sql"

class TandaCalidad(unittest.TestCase):
    def setUp(self):
        self.db = sqlite3.connect(":memory:")
        self.addCleanup(self.db.close)
        crear_fixture_20(self.db)
        for m in MIGRACIONES[20:22]:
            aplicar(self.db, m)
        self.db.execute("PRAGMA user_version=22")
        self.proyecciones = self.captura()
        aplicar(self.db, SQL)
        self.db.execute("PRAGMA user_version=25")

    def captura(self):
        return [self.db.execute(q).fetchall() for q in CONSULTAS]

    def test_migracion_y_anotacion_sin_escribir_saldos(self):
        d=self.db
        self.assertEqual(self.proyecciones,self.captura())
        d.execute("INSERT INTO sesiones_cuadre VALUES (1,'catalogo_nequi_bajo','COP',2,48000,50000,-2000,1,0)")
        self.assertEqual(d.execute("SELECT diferencia_cent,revisar_extracto,revisar_movimientos FROM sesiones_cuadre").fetchall(),
                         [(-2000,1,0)])
        with self.assertRaises(sqlite3.IntegrityError):
            d.execute("INSERT INTO sesiones_cuadre VALUES (2,'catalogo_nequi_bajo','COP',2,48000,50000,2000,1,0)")
        self.assertEqual(self.proyecciones,self.captura())

    def test_correccion_actual_no_reescribe_periodo_cerrado(self):
        d=self.db
        d.execute("INSERT INTO meses_cerrados VALUES ('2026-11',1)")
        d.execute("INSERT INTO correccion_periodo VALUES ('gasto','2026-11',2)")
        with self.assertRaises(sqlite3.IntegrityError):
            d.execute("INSERT INTO correccion_periodo VALUES ('cobro','2026-10',2)")
        with self.assertRaises(sqlite3.IntegrityError):
            d.execute("INSERT INTO correccion_periodo VALUES ('aviso','2026-11',2)")
        self.assertEqual(self.proyecciones,self.captura())
        self.assertEqual(d.execute("SELECT movimiento_id,mes_original FROM correccion_periodo").fetchall(),
                         [('gasto','2026-11')])

    def test_consumo_confirmado_separado_de_etiquetas_y_respaldo(self):
        d=self.db
        d.execute("INSERT INTO movimiento_consumo VALUES ('gasto','esencial')")
        with self.assertRaises(sqlite3.IntegrityError):
            d.execute("INSERT INTO movimiento_consumo VALUES ('traslado','opcional')")
        with self.assertRaises(sqlite3.IntegrityError):
            d.execute("INSERT INTO movimiento_consumo VALUES ('aviso','esencial')")
        d.execute("INSERT INTO meses_cerrados VALUES ('2026-11',1)")
        d.execute("INSERT INTO correccion_periodo VALUES ('gasto','2026-11',2)")
        d.execute("INSERT INTO sesiones_cuadre VALUES (1,'catalogo_nequi_bajo','COP',2,48000,50000,-2000,1,0)")
        source=(JAVA/"CalidadReview.java").read_text()
        raw=source.split("static final String SQL_CONSUMO = ",1)[1].split(";",1)[0]
        sql="".join(re.findall(r'"([^"]+)"',raw))
        self.assertEqual(d.execute(sql,("2026-12","COP")).fetchall(),[("esencial",10100)])
        self.assertEqual(self.proyecciones,self.captura())
        d.commit()
        with sqlite3.connect(":memory:") as copia:
            d.backup(copia)
            for tabla in ("movimiento_consumo","correccion_periodo","sesiones_cuadre"):
                self.assertEqual(copia.execute("SELECT * FROM "+tabla).fetchall(),d.execute("SELECT * FROM "+tabla).fetchall())
            self.assertEqual(copia.execute("PRAGMA foreign_key_check").fetchall(),[])
            self.assertEqual(copia.execute("PRAGMA integrity_check").fetchall(),[("ok",)])

    def test_avisos_no_ofrecen_datos_fuera_del_respaldo(self):
        ui=(JAVA/"Inicio.java").read_text()
        source=(JAVA/"CalidadReview.java").read_text()
        self.assertIn("CalidadReview.compatibilidad(vista.version, 25)",ui)
        self.assertIn("Sin sesiones de cuadre",source)
        self.assertIn("Los permisos, el modelo de voz",source)
        self.assertIn("getPackageName()",source)
        self.assertIn("Paquete disponible · ",ui)

if __name__ == "__main__":
    unittest.main()
