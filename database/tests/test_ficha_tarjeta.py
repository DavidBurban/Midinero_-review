import sqlite3
import unittest
from test_integracion import aplicar, MIGRACIONES
from test_migracion_review import crear_fixture_20, CONSULTAS, JAVA

class FichasPrivadas(unittest.TestCase):
    def setUp(self):
        self.db=sqlite3.connect(":memory:")
        crear_fixture_20(self.db)
        for p in MIGRACIONES[20:]:
            if p.name<"034_fichas_tarjeta.sql":
                aplicar(self.db,p)
        self.db.execute("PRAGMA user_version=30")
        self.base=[self.db.execute(q).fetchall() for q in CONSULTAS]
        self.historico=self.db.execute("SELECT * FROM credito_corte").fetchall()
        aplicar(self.db,MIGRACIONES[0].parent/"034_fichas_tarjeta.sql")
        self.db.execute("PRAGMA user_version=31")

    def tearDown(self):
        self.db.close()

    def poner(self,id,clase="credito",moneda="COP",dia="2026-12-01",limite=None,importe=None,
              origen=None,fondos=None,tasa=None,base=None,manejo=None,periodo=None,retiro=None):
        self.db.execute("INSERT INTO ficha_tarjeta VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                        (id,"Ejemplo",clase,moneda,dia,limite,importe,origen,fondos,tasa,base,manejo,periodo,retiro))

    def test_registro_no_altera_el_historial_y_preserva_monedas(self):
        self.poner("cop",limite=100000000,importe=40000000,origen="usado",tasa=0,base="mensual",
                   manejo=0,periodo="mes",retiro=0)
        self.poner("usd",moneda="USD",dia="2026-11-05",limite=1000,importe=400,origen="extracto")
        self.poner("deb",clase="debito",fondos=25000)
        self.assertEqual(self.base,[self.db.execute(q).fetchall() for q in CONSULTAS])
        self.assertEqual(self.historico,self.db.execute("SELECT * FROM credito_corte").fetchall())
        self.assertEqual([("COP","2026-12-01"),("USD","2026-11-05")],
            self.db.execute("SELECT moneda,fecha_observada FROM ficha_tarjeta WHERE clase='credito' ORDER BY moneda").fetchall())

    def test_cero_explicito_no_es_nulo_y_los_tipos_no_se_mezclan(self):
        self.poner("ausente")
        self.poner("cero",limite=0,importe=0,origen="usado",manejo=0,periodo="anio",retiro=0)
        self.assertEqual([("ausente",None,None,None,None),("cero",0,0,0,0)],self.db.execute(
            "SELECT id,limite_cent,observacion_cent,manejo_cent,retiro_cent FROM ficha_tarjeta ORDER BY id").fetchall())
        for datos in [
            {"limite":-1},{"clase":"debito","limite":0},{"clase":"debito","tasa":0,"base":"ea"},
            {"fondos":0},{"tasa":300},{"importe":1},{"manejo":0},{"retiro":-5},{"moneda":"PUNTOS"}
        ]:
            with self.assertRaises(sqlite3.IntegrityError):
                self.poner("invalida",**datos)

    def test_copia_sqlite_conserva_ficha_sin_crear_cuentas_ni_movimientos(self):
        self.poner("uno",clase="debito",moneda="EUR",fondos=100005,manejo=100,periodo="trimestre",retiro=0)
        self.db.commit()
        with sqlite3.connect(":memory:") as restaurado:
            self.db.backup(restaurado)
            self.assertEqual((100005,100,"trimestre",0),restaurado.execute(
                "SELECT fondos_cent,manejo_cent,periodo_manejo,retiro_cent FROM ficha_tarjeta WHERE id='uno'").fetchone())
            self.assertEqual(self.base,[restaurado.execute(q).fetchall() for q in CONSULTAS])
            self.assertEqual(("ok",),restaurado.execute("PRAGMA integrity_check").fetchone())

    def test_extracto_no_infiere_cupo_ingreso_o_deuda_y_simulacion_sin_escritura(self):
        ui=(JAVA/"FichasTarjeta.java").read_text()
        self.assertIn('extracto?null:TarjetaFichaCalculos.cupo(f.limite,f.uso)',ui)
        self.assertIn('getSharedPreferences("privacidad_visual"',ui)
        self.assertIn('if (!CanalApp.esPruebas(app)) return false;',ui)
        sim=ui.split('private void simular',1)[1]
        for prohibido in ("db().","https://","Intent","insertOrThrow","Registro.","credito_corte"):
            self.assertNotIn(prohibido,sim)
        self.assertIn("No se suma a tu extracto",sim)
        self.assertIn("TarjetaFichaCalculos.retiro",sim)
