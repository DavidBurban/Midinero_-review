import sqlite3
import unittest
from pathlib import Path
from test_migracion_review import crear_fixture_20
from test_integracion import aplicar, MIGRACIONES

ROOT = Path(__file__).resolve().parents[2]
JAVA = ROOT / "src/main/java/co/registro/movimientos"

class SaludDatos(unittest.TestCase):
    def setUp(self):
        self.db = sqlite3.connect(":memory:")
        self.addCleanup(self.db.close)
        crear_fixture_20(self.db)
        for m in MIGRACIONES[20:22]:
            aplicar(self.db, m)
        if len(MIGRACIONES) > 22:
            for m in MIGRACIONES[22:23]:
                if m.name.startswith("023_"):
                    aplicar(self.db, m)
        self.db.executescript((ROOT / "database/migrations/024_auditoria.sql").read_text())

    def eventos(self):
        return self.db.execute(
            "SELECT antes_monto_cent,despues_monto_cent,antes_estado,despues_estado,"
            "cambiado_ms FROM auditoria_movimientos ORDER BY secuencia"
        ).fetchall()

    def test_edicion_transaccional_no_genera_rastro_sin_cambios(self):
        db = self.db
        db.execute("UPDATE movimientos SET monto_cent=monto_cent WHERE id='gasto'")
        self.assertEqual(self.eventos(), [])
        db.commit()
        db.execute("UPDATE movimientos SET monto_cent=16500 WHERE id='gasto'")
        evento, = self.eventos()
        self.assertEqual(evento[:4], (10100, 16500, "completo", "completo"))
        self.assertGreater(evento[4], 0)
        db.rollback()
        self.assertEqual(self.eventos(), [])
        self.assertEqual(db.execute("SELECT monto_cent FROM movimientos WHERE id='gasto'").fetchone(), (10100,))

    def test_eliminar_y_deshacer_rastro_sin_cambiar_saldos(self):
        db=self.db
        db.execute("UPDATE movimientos SET eliminado_ms=10 WHERE id='gasto'")
        db.execute("UPDATE movimientos SET eliminado_ms=NULL WHERE id='gasto'")
        self.assertEqual(db.execute("SELECT antes_eliminado_ms,despues_eliminado_ms FROM "
                                    "auditoria_movimientos ORDER BY secuencia").fetchall(), [(None,10),(10,None)])
        self.assertEqual(db.execute("PRAGMA integrity_check").fetchall(), [("ok",)])
        self.assertEqual(db.execute("PRAGMA foreign_key_check").fetchall(), [])

    def test_diagnostico_reporta_reparto_incompleto_sin_escribir(self):
        db = self.db
        db.execute("INSERT INTO division_movimiento VALUES ('gasto','mercado',100)")
        db.commit()
        db.execute("PRAGMA query_only=ON")
        antes = list(db.iterdump())
        self.assertEqual(db.execute(
            "SELECT count(*) FROM (SELECT m.id FROM movimientos m JOIN division_movimiento r ON r.movimiento_id=m.id "
            "WHERE m.eliminado_ms IS NULL GROUP BY m.id HAVING sum(r.monto_cent)<>m.monto_cent)"
        ).fetchone(), (1,))
        self.assertEqual(list(db.iterdump()), antes)

    def test_guardia_antes_de_escritura_y_ensayo_sin_reemplazo(self):
        registro = (JAVA/"Registro.java").read_text()
        actualizar = registro.split("JSONObject esperado)", 1)[1].split("static synchronized void confirmarPendiente", 1)[0]
        self.assertLess(actualizar.index("mismaEdicion"), actualizar.index('db.update("movimientos"'))
        fuente = (JAVA/"Respaldo.java").read_text()
        ensayo = fuente.split("static Vista ensayar", 1)[1].split("private static void migrarCopia", 1)[0]
        self.assertIn("previsualizar", ensayo)
        self.assertIn("migrarCopia", ensayo)
        self.assertNotIn("Files.move", ensayo)
        self.assertNotIn("restaurarSqlite", ensayo)
