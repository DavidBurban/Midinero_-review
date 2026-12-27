"""Real SQLite coverage of #31/#33/#35's queries; no phone or personal records."""
import json
import re
import sqlite3
import unittest

from test_integracion import MIGRACIONES, ROOT, aplicar

JAVA = (ROOT / "src/main/java/co/registro/movimientos/PlanificacionReviewLocal.java").read_text()
INICIO = (ROOT / "src/main/java/co/registro/movimientos/Inicio.java").read_text()


def literales(txt):
    return "".join(json.loads(i) for i in re.findall(r'"(?:[^"\\]|\\.)*"', txt))


def constante(nombre):
    expresion = JAVA.split("String " + nombre + " = ", 1)[1].split(";", 1)[0]
    return literales(expresion)


class PlanificacionReviewSql(unittest.TestCase):
    def setUp(self):
        self.db = sqlite3.connect(":memory:")
        self.addCleanup(self.db.close)
        self.db.execute("PRAGMA foreign_keys=ON")
        for f in MIGRACIONES:
            aplicar(self.db, f)
        self.db.execute("INSERT INTO bancos(id,nombre) VALUES ('bt','Banco prueba')")
        self.db.execute("INSERT INTO tipos_cuenta(id,banco_id,nombre) VALUES ('ct','bt','Crédito ficticio')")
        self.db.execute("INSERT INTO cuentas(id,tipo_id,nombre) VALUES ('tarjeta','ct','Tarjeta ficticia')")

    def gasto(self, id_, monto, *, fecha="2027-02-06", estado="completo",
              categoria="mercado", origen="tarjeta", canal="", moneda="COP", eliminado=None):
        self.db.execute(
            """INSERT INTO movimientos(id,tipo,fecha,registrado_ms,monto_cent,cuenta_origen_id,
                   categoria_id,estado,canal_legacy,eliminado_ms)
                VALUES (?,'gasto',?,1,?,?,?,?,?,?)""",
            (id_, fecha, monto, origen, categoria, estado, canal, eliminado))
        if moneda != "COP":
            self.db.execute("INSERT INTO monedas_movimientos(movimiento_id,moneda) VALUES (?,?)", (id_, moneda))

    def test_31_un_gasto_repartido_una_vez_y_no_cuenta_pendientes(self):
        self.gasto("normal", 2700)
        self.gasto("repartido", 8000)
        self.db.executemany(
            "INSERT INTO division_movimiento VALUES('repartido',?,?)",
            [("mercado", 5000), ("transporte", 3000)])
        self.gasto("fuera", 4000, fecha="2027-03-01")
        self.gasto("no_publicado", 4000, estado="parcial")
        self.gasto("borrado", 4000, eliminado=1)
        self.gasto("ajuste", 4000, canal="Conciliación")
        self.gasto("usd", 4000, moneda="USD")
        antes = "\n".join(self.db.iterdump())
        sql = constante("SQL_GRUPO")
        a = ("2027-02-01", "2027-03-01")
        self.assertEqual(self.db.execute(sql + "?,?)", a + ("mercado", "transporte")).fetchone(), (10_700,))
        self.assertEqual(self.db.execute(sql + "?)", a + ("mercado",)).fetchone(), (7_700,))
        self.assertEqual(self.db.execute(sql + "?,?)", a + ("transporte", "transporte")).fetchone(), (3_000,))
        self.assertEqual("\n".join(self.db.iterdump()), antes)

    def test_33_proyecto_por_ids_confirmados_no_reescribe_historial(self):
        self.gasto("elegido", 1200)
        self.gasto("pendiente", 1200, estado="parcial")
        self.gasto("ajuste", 1200, canal="Conciliación")
        self.gasto("usd", 1200, moneda="USD")
        self.gasto("no_elegido", 1200)
        antes = self.db.execute("SELECT * FROM movimientos ORDER BY id").fetchall()
        exp = JAVA.split("String sql = SQL_MOV + ", 1)[1].split("+ String.join", 1)[0]
        sql = constante("SQL_MOV") + constante("FILTRO_GASTO") + literales(exp) + "?,?,?,?)"
        args = ("elegido", "pendiente", "ajuste", "usd")
        self.assertEqual([r[0] for r in self.db.execute(sql, args)], ["elegido"])
        self.db.execute("INSERT INTO preferencias(clave,valor) VALUES (?,?)", (
            "plan_review_proyecto_sintetico", json.dumps({"limite": 2800, "vinculados": ["elegido"]})))
        copia = sqlite3.connect(":memory:")
        self.addCleanup(copia.close)
        self.db.commit()
        self.db.backup(copia)
        self.assertIn("elegido", copia.execute("SELECT valor FROM preferencias WHERE clave GLOB 'plan_review_proyecto_*'").fetchone()[0])
        self.assertEqual(self.db.execute("SELECT * FROM movimientos ORDER BY id").fetchall(), antes)

    def test_35_contabilizacion_desplaza_al_cierre_siguiente_con_fallback(self):
        self.gasto("dia_limite", 1200, fecha="2027-02-15")
        self.gasto("fecha_explicita", 1700, fecha="2027-02-14")
        self.gasto("mes_pasado_confirmado_tarde", 1300, fecha="2027-01-02")
        self.gasto("pendiente", 3400, estado="parcial")
        self.gasto("cuenta_distinta", 1200, origen="catalogo_nequi_bajo")
        self.gasto("usd", 4000, moneda="USD")
        self.db.execute("CREATE TABLE IF NOT EXISTS fechas_comerciales(movimiento_id TEXT PRIMARY KEY,"
                        " fecha_compra TEXT, fecha_contabilizacion TEXT)")
        self.db.executemany("INSERT INTO fechas_comerciales VALUES(?,?,?)",
            [("fecha_explicita", "2027-02-14", "2027-02-16"),
             ("mes_pasado_confirmado_tarde", "2027-01-02", "2027-02-05")])
        fecha = "COALESCE(NULLIF(fc.fecha_contabilizacion,''),m.fecha)"
        self.assertIn(fecha, JAVA)
        self.assertIn("LEFT JOIN fechas_comerciales fc ON fc.movimiento_id=m.id", JAVA)
        filtro = constante("FILTRO_GASTO")
        consulta = f"""SELECT m.id,{fecha},m.monto_cent,COALESCE(mm.moneda,'COP'),
                      NULLIF(fc.fecha_contabilizacion,'') IS NOT NULL
            FROM movimientos m LEFT JOIN monedas_movimientos mm ON mm.movimiento_id=m.id
            LEFT JOIN fechas_comerciales fc ON fc.movimiento_id=m.id
            WHERE {filtro} AND m.cuenta_origen_id=? AND {fecha}>=? AND {fecha}<=? ORDER BY 2 DESC,m.id"""
        feb = self.db.execute(consulta, ("tarjeta", "2027-01-16", "2027-02-15")).fetchall()
        self.assertEqual({r[0]: (r[1], r[3], r[4]) for r in feb}, {
            "dia_limite": ("2027-02-15", "COP", 0),
            "usd": ("2027-02-06", "USD", 0),
            "mes_pasado_confirmado_tarde": ("2027-02-05", "COP", 1)})
        mar = self.db.execute(consulta, ("tarjeta", "2027-02-16", "2027-03-15")).fetchall()
        self.assertEqual([r[0] for r in mar], ["fecha_explicita"])

    def test_rutas_y_mutaciones_limitadas_a_preferencias(self):
        self.assertIn('if (CanalApp.esPruebas(this)) accionPagina(ficha, "Planificación de gastos"', INICIO)
        self.assertIn("PlanificacionReviewUi.resumenRitmo(p.gastado, p.limite", INICIO)
        self.assertIn('replaceOrThrow("preferencias"', JAVA)
        self.assertNotRegex(JAVA, r"(INSERT INTO|UPDATE|DELETE FROM)\s+movimientos")
        self.assertIn("db.setTransactionSuccessful()", JAVA)


if __name__ == "__main__":
    unittest.main()
