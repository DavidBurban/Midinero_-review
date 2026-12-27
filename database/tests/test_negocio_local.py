"""Pruebas de contrato y aislamiento del libro para las notas privadas."""
import sqlite3
import unittest
from pathlib import Path

R = Path(__file__).resolve().parents[2]


class NegocioLocalTest(unittest.TestCase):
    def test_notas_de_negocio_no_crean_movimientos(self):
        with sqlite3.connect(":memory:") as db:
            db.executescript((R / "database/migrations/001_inicial.sql").read_text())
            db.execute("INSERT INTO movimientos(id,tipo,fecha,registrado_ms,monto_cent,estado) VALUES ('mov-test','gasto','2026-05-01',1,1234,'parcial')")
            antes = db.execute("SELECT * FROM movimientos").fetchall()
            db.execute("REPLACE INTO preferencias VALUES('negocio_comision_v1:ficticia',?)",
                       ('{"etapa":0,"monto":10000,"moneda":"COP","nombre":"ejemplo","mes":"2026-05"}',))
            db.execute("REPLACE INTO preferencias VALUES('negocio_comision_v1:ficticia',?)",
                       ('{"etapa":2,"monto":10000,"moneda":"COP","nombre":"ejemplo","mes":"2026-05"}',))
            db.execute("REPLACE INTO preferencias VALUES('negocio_propietario_v1:mov-test','2')")
            self.assertEqual(antes, db.execute("SELECT * FROM movimientos").fetchall())
            self.assertEqual(2, db.execute("SELECT COUNT(*) FROM preferencias WHERE clave LIKE 'negocio_%'").fetchone()[0])

    def test_la_interfaz_solo_aparece_en_edicion_privada(self):
        pkg = R / "src/main/java/co/registro/movimientos"
        inicio = (pkg / "Inicio.java").read_text()
        negocio = (pkg / "NegocioExtrasLocal.java").read_text()
        self.assertIn('if (CanalApp.esPruebas(this)) accionPagina(ficha, "Herramientas de negocio (privado)"', inicio)
        self.assertIn('if (!CanalApp.esPruebas(this)) return;', inicio.split("private void herramientasNegocioPrivado", 1)[1])
        self.assertIn('replaceOrThrow("preferencias"', negocio)
        self.assertIn('delete("preferencias"', negocio)
        self.assertNotIn('insertOrThrow("movimientos"', negocio)
        self.assertNotIn("android.location", negocio)


    def test_simulador_venta_sin_mutaciones_ni_red(self):
        pkg = R / "src/main/java/co/registro/movimientos"
        ui = (pkg / "NegocioReviewUi.java").read_text()
        simulador = ui.split("private void simuladorVenta()", 1)[1].split("private void recorrido()", 1)[0]
        self.assertIn("CalculosNegocio.estimarVenta", simulador)
        self.assertIn("CalculosNegocio.precioMinimo", simulador)
        self.assertIn("No crea movimientos", simulador)
        self.assertNotIn("NegocioLocal.", simulador)
        self.assertNotIn("Registro.", simulador)
        self.assertNotIn("http", simulador)
