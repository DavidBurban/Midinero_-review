"""Contrato de transacción CSV; usa esquema real SQLite y movimientos ficticios."""
from pathlib import Path
import re
import sqlite3
import unittest

ROOT = Path(__file__).resolve().parents[2]


class CsvTransactionalTest(unittest.TestCase):
    def setUp(self):
        self.db = sqlite3.connect(":memory:")
        self.db.executescript((ROOT / "database/migrations/001_inicial.sql").read_text())
        self.fingerprint = "csv_archivo_aplicado_v1:" + "1" * 64
        self.save = (ROOT / "src/main/java/co/registro/movimientos/Registro.java").read_text().split(
            "static synchronized ResultadoCsv guardarCsv", 1
        )[1].split("static synchronized String guardarManual", 1)[0]
        self.mark = re.search(r'db.execSQL\("(INSERT INTO preferencias[^"]+)"', self.save).group(1)

    def tearDown(self):
        self.db.close()

    def apply(self, row_id, amount=100, fail_after_mark=False):
        # Same statement/schema and write ordering as Registro.guardarCsv.
        with self.db:
            self.db.execute("BEGIN IMMEDIATE")
            if self.db.execute("SELECT 1 FROM preferencias WHERE clave=?", (self.fingerprint,)).fetchone():
                return False
            self.db.execute(
                "INSERT INTO movimientos(id,tipo,fecha,registrado_ms,monto_cent,estado) VALUES (?, 'gasto', '2026-01-31', 1, ?, 'parcial')",
                (row_id, amount),
            )
            self.db.execute(self.mark, (self.fingerprint,))
            if fail_after_mark:
                raise RuntimeError("Prueba: fallo antes de confirmar SQLite")
        return True

    def test_retry_after_failed_write_and_failed_commit(self):
        with self.assertRaises(sqlite3.IntegrityError):
            self.apply("ficticio", amount=0)
        with self.assertRaises(RuntimeError):
            self.apply("ficticio", fail_after_mark=True)
        self.assertEqual(0, self.db.execute("SELECT COUNT(*) FROM movimientos").fetchone()[0])
        self.assertTrue(self.apply("ficticio"))

    def test_lost_response_then_retry_with_remapped_row(self):
        # La primera respuesta puede no llegar a la UI, pero la base ya confirmó.
        self.assertTrue(self.apply("ficticio"))
        self.assertFalse(self.apply("mismo-archivo-otro-mapeo"))
        self.assertEqual([("ficticio", "parcial")],
                         self.db.execute("SELECT id,estado FROM movimientos").fetchall())

    def test_android_transaction_contract(self):
        self.assertLess(self.save.index("db.beginTransaction()"), self.save.index("claveArchivo"))
        self.assertLess(self.save.index("resultado.archivoRepetido = true"), self.save.index("db.insertOrThrow"))
        self.assertLess(self.save.index('db.insertOrThrow("movimientos"'), self.save.index(self.mark))
        self.assertLess(self.save.index(self.mark), self.save.index("db.setTransactionSuccessful()"))
        self.assertLess(self.save.index("db.setTransactionSuccessful()"), self.save.index("db.endTransaction()"))
        self.assertIn('fila.montoCent, "parcial"', self.save)
        self.assertNotIn('"completo"', self.save)
