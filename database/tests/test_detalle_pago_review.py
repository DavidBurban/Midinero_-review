import json
import re
import sqlite3
import unittest

from test_integracion import MIGRACIONES, ROOT, aplicar

JAVA = (ROOT / "src/main/java/co/registro/movimientos/DetallePagoReviewLocal.java").read_text()
UI = (ROOT / "src/main/java/co/registro/movimientos/Inicio.java").read_text()


def consulta(nombre):
    frase = JAVA.split("String " + nombre + " = ", 1)[1].split(";", 1)[0]
    return "".join(json.loads(i) for i in re.findall(r'"(?:[^"\\]|\\.)*"', frase))


class DetallePagoReviewSql(unittest.TestCase):
    def setUp(self):
        self.db = sqlite3.connect(":memory:")
        self.addCleanup(self.db.close)
        self.db.execute("PRAGMA foreign_keys=ON")
        for archivo in MIGRACIONES:
            aplicar(self.db, archivo)

    def movimiento(self, nombre, tipo, estado="completo", canal="", moneda="COP", borrado=None):
        self.db.execute("""INSERT INTO movimientos(id,tipo,fecha,registrado_ms,monto_cent,estado,cuenta_origen_id,
                       cuenta_destino_id,canal_legacy,eliminado_ms)
                      VALUES(?,?,'2027-01-20',1,30000,?,?,?,?,?)""",
                        (nombre,tipo,estado,"catalogo_nequi_bajo" if tipo == "gasto" else None,
                         "catalogo_nequi_bajo" if tipo == "ingreso" else None,canal,borrado))
        if moneda != "COP":
            self.db.execute("INSERT INTO monedas_movimientos VALUES (?,?)",(nombre,moneda))

    def test_56_solo_snapshot_historico_no_recalcula_y_fuente_desconocida(self):
        self.movimiento("gasto_demo","gasto")
        self.db.execute("""INSERT INTO snapshots_gmf(movimiento_id, anio, tarifa_por_mil,estado,es_estimacion,
                        base,base_gravable_cent,impuesto_cent,tope_cent)
                     VALUES('gasto_demo',2027,4,'gravado',1,'debito',30000,120,0)""")
        antes = "\n".join(self.db.iterdump())
        marca = self.db.execute(consulta("LEE_GMF"),("gasto_demo",)).fetchone()
        self.assertEqual(marca[:5], ("2027-01-20",2027,"gravado","debito",4))
        self.assertEqual(marca[5:11], (None,0,None,30000,120,1))
        self.assertEqual(marca[11:15], (None,None,None,None))
        self.assertEqual("\n".join(self.db.iterdump()), antes)
        self.assertIsNone(self.db.execute(consulta("LEE_GMF"),("otro",)).fetchone())

    def test_59_60_recibos_confirmados_sin_tratar_prevision_como_ingreso(self):
        self.movimiento("ok","ingreso")
        self.movimiento("pendiente","ingreso","parcial")
        self.movimiento("gasto","gasto")
        self.movimiento("conciliacion","ingreso",canal="Conciliación")
        self.movimiento("usd","ingreso",moneda="USD")
        self.movimiento("borrado","ingreso",borrado=1)
        self.assertEqual([r[0] for r in self.db.execute(consulta("SQL_RECIBOS"))],["ok"])

    def test_contrato_append_metadata_sin_escrituras_movimientos(self):
        self.assertIn('if (historial.length() != revisionesVistas)',JAVA)
        self.assertIn('historial.put(json("guardada"',JAVA)
        self.assertIn('Ese ingreso ya está vinculado a otra ficha',JAVA)
        self.assertNotRegex(JAVA,r"(INSERT INTO|UPDATE|DELETE FROM)\s+movimientos")
        for etiqueta in ["Ver cálculo del 4×1000 guardado","Tasa de cambio y costos","Nómina y prestaciones"]:
            self.assertIn(etiqueta,UI)


if __name__ == "__main__":
    unittest.main()
