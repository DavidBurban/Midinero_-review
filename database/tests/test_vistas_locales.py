from pathlib import Path
import sqlite3
import unittest

R = Path(__file__).resolve().parents[2]
PKG = R / "src/main/java/co/registro/movimientos"


class VistasLocalesTest(unittest.TestCase):
    def test_fuente_actividad_distingue_sin_movimientos_confirmados(self):
        db = sqlite3.connect(":memory:")
        for archivo in sorted((R / "database/migrations").glob("00[1-7]*.sql")):
            db.executescript(archivo.read_text())
        cuentas = [row[0] for row in db.execute("SELECT id FROM cuentas LIMIT 2")]
        self.assertEqual(2, len(cuentas))
        casos = [("valido", "2026-05-05", cuentas[0], "completo", None),
                 ("pendiente", "2026-05-26", cuentas[0], "parcial", None),
                 ("eliminado", "2026-05-30", cuentas[0], "completo", 1),
                 ("futuro", "2026-06-05", cuentas[1], "completo", None)]
        for ident, fecha, cuenta, estado, eliminado in casos:
            db.execute("INSERT INTO movimientos(id,tipo,fecha,registrado_ms,monto_cent,cuenta_origen_id,estado,eliminado_ms) "
                       "VALUES(?, 'gasto', ?, 1, 100, ?, ?, ?)", (ident, fecha, cuenta, estado, eliminado))
        consulta = "SELECT cuenta_id,MAX(fecha) FROM apuntes_de_cuenta WHERE fecha<=? GROUP BY cuenta_id"
        self.assertEqual([(cuentas[0], "2026-05-05")], db.execute(consulta, ("2026-05-31",)).fetchall())
        self.assertIn(consulta, (PKG / "VistasLocales.java").read_text())
        db.close()

    def test_control_red_aparece_en_las_rutas_efectivas(self):
        actual = (PKG / "Actualizaciones.java").read_text()
        inicio = (PKG / "Inicio.java").read_text()
        modelo = (PKG / "ModeloVozLocal.java").read_text()
        descarga = (PKG / "DescargaVozReview.java").read_text()
        voz = (PKG / "DictadoLocal.java").read_text()
        self.assertIn("permitirConsultaReview(CanalApp.esReview(app), independiente, conectada(app), manual)", actual)
        self.assertIn("if (!activar && consultaEnCurso != null)", actual)
        self.assertIn("permitirCanalVersion(independiente, conectada(app))", actual)
        self.assertIn('sistema && Actualizaciones.conectada(app)', voz)
        self.assertIn("conexion.setInstanceFollowRedirects(false)", modelo)
        self.assertIn('setPositiveButton("Autorizar esta descarga", (d, w) -> iniciarDescarga.run())', descarga)
        self.assertIn('if (CanalApp.esPruebas(this)) enlaceAjustes(acerca, "Transparencia de red"', inicio)
        self.assertNotIn('item.optLong("fecha")', (PKG / "VistasLocales.java").read_text())
