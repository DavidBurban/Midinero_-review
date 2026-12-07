import json
import re
import sqlite3
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
JAVA = (ROOT / "src/main/java/co/registro/movimientos/Registro.java").read_text()
MIGRACIONES = sorted((ROOT / "database/migrations").glob("*.sql"))


def consulta(nombre):
    metodo = JAVA.split(nombre + "(Context contexto, YearMonth mes)", 1)[1]
    expresion = metodo.split("String sql =", 1)[1].split(";", 1)[0]
    return "".join(json.loads(x) for x in re.findall(r'"(?:[^"\\]|\\.)*"', expresion))


class IntegracionEscritorio(unittest.TestCase):
    def setUp(self):
        self.db = sqlite3.connect(":memory:")
        self.addCleanup(self.db.close)
        self.db.execute("PRAGMA foreign_keys=ON")
        for _ in range(2):
            for sql in MIGRACIONES:
                self.db.executescript(sql.read_text())
        self.db.execute("PRAGMA application_id=1296904248")
        self.db.execute("PRAGMA user_version=4")

    def movimiento(self, id_, tipo, monto, *, estado="completo", fecha="2026-11-15",
                   transferencia=None, eliminado=None):
        origen = None if tipo == "ingreso" else "catalogo_nequi_bajo"
        destino = None if tipo == "gasto" else "catalogo_bold_bajo"
        self.db.execute(
            """INSERT INTO movimientos (id,tipo,fecha,registrado_ms,monto_cent,
               cuenta_origen_id,cuenta_destino_id,categoria_id,estado,transferencia_id,eliminado_ms)
               VALUES (?,?,?,1,?,?,?,?,?,?,?)""",
            (id_, tipo, fecha, monto, origen, destino, "mercado", estado, transferencia, eliminado),
        )

    def test_balance_reportes_y_comision(self):
        self.movimiento("ingreso", "ingreso", 15_000_000)
        self.movimiento("gasto", "gasto", 1_000_000)
        self.movimiento("transferencia", "transferencia", 10_000_000)
        self.movimiento("comision", "gasto", 40_000, transferencia="transferencia")
        self.movimiento("borrador", "gasto", 9_000_000, estado="parcial")
        self.movimiento("borrado", "gasto", 8_000_000, eliminado=1)
        self.movimiento("otro-mes", "gasto", 7_000_000, fecha="2026-12-01")
        fechas = ("2026-11-01", "2026-12-01")
        self.assertEqual(self.db.execute(consulta("resumenMensual"), fechas).fetchone(),
                         (15_000_000, 1_040_000, 1))
        self.assertEqual(self.db.execute(consulta("gastosPorCategoria"), fechas).fetchall(),
                         [("Mercado", 1_040_000, 2)])
        self.db.execute("UPDATE movimientos SET estado='completo' WHERE id='borrador'")
        self.assertEqual(self.db.execute(consulta("resumenMensual"), fechas).fetchone(),
                         (15_000_000, 10_040_000, 0))

    def test_respaldo_sqlite_preserva_identidad_y_relaciones(self):
        self.movimiento("mov", "gasto", 250_000)
        self.db.commit()
        with sqlite3.connect(":memory:") as destino:
            self.db.backup(destino)
            self.assertEqual(destino.execute("PRAGMA user_version").fetchone(), (4,))
            self.assertEqual(destino.execute("PRAGMA application_id").fetchone(), (0x4D4D3038,))
            self.assertEqual(destino.execute("PRAGMA integrity_check").fetchone(), ("ok",))
            self.assertEqual(destino.execute("PRAGMA foreign_key_check").fetchall(), [])
            self.assertEqual(destino.execute("SELECT id,monto_cent FROM movimientos").fetchone(),
                             ("mov", 250_000))

    def test_respaldo_conserva_los_fondos_sin_inventar_movimientos(self):
        fondos = {"personal": 200000, "ahorros": 300000, "negocio": 400000, "negocioActivo": False}
        self.db.execute("INSERT INTO preferencias(clave,valor) VALUES (?,?)",
                        ("patrimonio_local", json.dumps(fondos)))
        self.db.commit()
        with sqlite3.connect(":memory:") as copia:
            self.db.backup(copia)
            registro = copia.execute("SELECT valor FROM preferencias WHERE clave='patrimonio_local'").fetchone()
            self.assertEqual(json.loads(registro[0]), fondos)
            self.assertEqual(copia.execute("SELECT COUNT(*) FROM movimientos").fetchone(), (0,))
            self.assertEqual(copia.execute("PRAGMA user_version").fetchone(), (4,))

    def test_snapshot_historico(self):
        self.movimiento("mov", "gasto", 250_000)
        self.db.execute("""INSERT INTO snapshots_gmf
            (movimiento_id,anio,uvt_cent,tope_cent,impuesto_cent,estado,es_estimacion)
            VALUES ('mov',2026,5000000,1750000000,0,'exento',1)""")
        self.db.execute("""INSERT INTO uvt VALUES
            ('demo27',2027,'2027-01-01','2028-01-01',5400000,'Prueba',0)""")
        self.assertEqual(self.db.execute("SELECT uvt_cent,tope_cent FROM snapshots_gmf").fetchone(),
                         (5_000_000, 1_750_000_000))
        with self.assertRaises(sqlite3.IntegrityError):
            self.db.execute("UPDATE snapshots_gmf SET uvt_cent=5400000")
