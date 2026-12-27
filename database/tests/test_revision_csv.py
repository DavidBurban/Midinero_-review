"""Transacción de filas CSV rechazadas sobre SQLite con datos ficticios."""
from pathlib import Path
import sqlite3
import unittest

ROOT = Path(__file__).resolve().parents[2]
KEY = "csv_archivo_aplicado_v1:" + "2" * 64


class RevisionCsvTest(unittest.TestCase):
    def setUp(self):
        self.db = sqlite3.connect(":memory:")
        self.db.executescript((ROOT / "database/migrations/001_inicial.sql").read_text())
        self.db.executemany("INSERT INTO preferencias VALUES(?,?)", [(KEY, "1"), (KEY+":rechazadas", "2,4")])
        self.insert("normal")
        self.db.commit()

    def tearDown(self):
        self.db.close()

    def insert(self, ident):
        self.db.execute("INSERT INTO movimientos(id,tipo,fecha,registrado_ms,monto_cent,estado) "
                        "VALUES(?, 'gasto', '2026-05-02', 1, 100, 'parcial')", (ident,))

    def corregir(self, fila, error=False):
        with self.db:
            self.db.execute("BEGIN IMMEDIATE")
            raw = self.db.execute("SELECT valor FROM preferencias WHERE clave=?", (KEY+":rechazadas",)).fetchone()
            restantes = set(raw[0].split(",")) if raw else set()
            if fila not in restantes:
                return False
            self.insert("fila-" + fila)
            restantes.remove(fila)
            if restantes:
                self.db.execute("REPLACE INTO preferencias VALUES(?,?)", (KEY+":rechazadas", ",".join(restantes)))
            else:
                self.db.execute("DELETE FROM preferencias WHERE clave=?", (KEY+":rechazadas",))
            if error:
                raise RuntimeError("fallo simulado antes del commit")
            return True

    def test_corrige_solo_la_seleccion_reintenta_y_no_duplica(self):
        self.assertFalse(self.corregir("3"))
        with self.assertRaises(RuntimeError):
            self.corregir("2", True)
        self.assertEqual([("normal",)], self.db.execute("SELECT id FROM movimientos").fetchall())
        self.assertTrue(self.corregir("2"))
        self.assertFalse(self.corregir("2"))
        self.assertTrue(self.corregir("4"))
        self.assertFalse(self.corregir("4"))
        self.assertEqual(3, self.db.execute("SELECT COUNT(*) FROM movimientos WHERE estado='parcial'").fetchone()[0])
        self.assertIsNone(self.db.execute("SELECT 1 FROM preferencias WHERE clave=?", (KEY+":rechazadas",)).fetchone())

    def test_contrato_fuentes_android(self):
        registro = (ROOT / "src/main/java/co/registro/movimientos/Registro.java").read_text()
        guardar = registro.split("static synchronized ResultadoCsv guardarCsv", 1)[1].split("static synchronized String guardarManual",1)[0]
        self.assertLess(guardar.index("db.beginTransaction()"), guardar.index("csvRechazadas(db, claveArchivo)"))
        self.assertLess(guardar.index("!rechazadas.contains(fila.renglon)"), guardar.index('db.insertOrThrow("movimientos"'))
        self.assertLess(guardar.index("db.replaceOrThrow"), guardar.index("db.setTransactionSuccessful()"))
        recibo = (ROOT / "src/main/java/co/registro/movimientos/ReciboLocal.java").read_text()
        self.assertIn("getNoBackupFilesDir()", recibo)
        self.assertIn("destino.failWrite(salida)", recibo)
        manifest = (ROOT / "src/main/AndroidManifest.xml").read_text()
        self.assertIn('android:exported="false" android:grantUriPermissions="true"', " ".join(manifest.split()))
