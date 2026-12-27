import sqlite3
import unittest
from test_integracion import aplicar, MIGRACIONES
from test_migracion_review import crear_fixture_20, JAVA

class SoporteSeguro(unittest.TestCase):
    def test_clave_recurrencia_unica_preserva_historial(self):
        with sqlite3.connect(":memory:") as db:
            crear_fixture_20(db)
            db.execute("""INSERT INTO recurrencias(id,nombre,tipo,monto_cent,moneda,frecuencia,inicio)
                 VALUES ('regla','ficticia','gasto',10100,'COP','MENSUAL','2026-12-01')""")
            db.execute("INSERT INTO ocurrencias_recurrentes VALUES('regla','2026-12-01','gasto')")
            with self.assertRaises(sqlite3.IntegrityError):
                db.execute("INSERT INTO ocurrencias_recurrentes VALUES('regla','2026-12-01','cobro')")
            self.assertEqual(('gasto','2026-12-01'),db.execute(
                "SELECT id,fecha FROM movimientos WHERE id='gasto'").fetchone())
            self.assertEqual(('gasto',),db.execute("SELECT movimiento_id FROM ocurrencias_recurrentes").fetchone())

    def test_comprobacion_de_fecha_antes_de_generar_o_actualizar_serie(self):
        codigo=(JAVA/"Registro.java").read_text()
        procesar=codigo.split("static synchronized int procesarRecurrencias",1)[1].split("private static void generarOcurrencia",1)[0]
        for accion in ("for (Recurrencia regla", "db.update(", "generarOcurrencia("):
            self.assertLess(procesar.index("RelojRecurrencias.permite"),procesar.index(accion))
        self.assertLess(procesar.index("WHERE recurrencia_id=? AND fecha=?"),procesar.index("generarOcurrencia("))
        self.assertNotIn('db.update("movimientos"',procesar)

    def test_diagnostico_y_muestra_no_acceden_a_registros(self):
        codigo=(JAVA/"HerramientasSoporte.java").read_text()
        vista=codigo.split("private void diagnostico",1)[1].split("private void mensaje",1)[0]
        self.assertNotIn("rawQuery",vista)
        self.assertNotIn("getAbsolutePath",vista)
        self.assertNotIn("getExternal",vista)
        self.assertLess(vista.index("Revisa el contenido exacto"),vista.index("Intent.ACTION_SEND"))
        self.assertIn("SoporteSeguroDatos.muestra",vista)

    def test_prueba_interpreta_sin_persistir(self):
        texto=(JAVA/"HerramientasSoporte.java").read_text().split("private void pruebaFrase",1)[1].split("private void reglas",1)[0]
        self.assertIn("AsistenteMonai.interpretar",texto)
        self.assertNotIn("Registro.",texto.replace("Registro.BOGOTA",""))
        self.assertNotIn("guardar(",texto)
