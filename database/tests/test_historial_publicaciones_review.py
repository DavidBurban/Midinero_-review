from pathlib import Path
import unittest

J=Path(__file__).resolve().parents[2]/"src/main/java/co/registro/movimientos"

class HistorialPublicacionesReviewTest(unittest.TestCase):
    def test_fechas_confirmadas_y_sin_red(self):
        s=(J/"HistorialPublicacionesReview.java").read_text()
        for codigo in (83,86,87,89):
            self.assertIn(f',{codigo},"27/12/2026"',s)
        self.assertNotIn(',90,"27/12/2026"',s)
        self.assertNotIn(',91,"27/12/2026"',s)
        self.assertIn("No consulta internet",s)
    def test_ruta_detalles(self):
        s=(J/"Inicio.java").read_text()
        self.assertIn("HistorialPublicacionesReview.PUBLICADAS",s)
        self.assertIn("Publicación confirmada:",s)
