import unittest,sqlite3
from pathlib import Path
from test_integracion import aplicar,MIGRACIONES
J=Path(__file__).resolve().parents[2]/"src/main/java/co/registro/movimientos"
class PerfilIntercambioTest(unittest.TestCase):
    def test_migracion_no_cambia_registros_y_asignacion_manual(self):
        with sqlite3.connect(":memory:") as db:
            db.execute("PRAGMA foreign_keys=ON")
            for m in MIGRACIONES:
                if "040_perfil" not in str(m):aplicar(db,m)
            antes=db.execute("SELECT * FROM cuentas ORDER BY id").fetchall()
            movs=db.execute("SELECT * FROM movimientos ORDER BY id").fetchall()
            aplicar(db,Path(__file__).resolve().parents[1]/"migrations/040_perfil_cuentas.sql")
            self.assertEqual(db.execute("SELECT * FROM perfil_cuentas").fetchall(),[])
            db.execute("INSERT INTO perfil_cuentas VALUES (?,?)",("catalogo_nequi_bajo","negocio"))
            self.assertEqual(db.execute("SELECT uso FROM perfil_cuentas").fetchone(),("negocio",))
            with self.assertRaises(sqlite3.IntegrityError):db.execute("UPDATE perfil_cuentas SET uso='ambos'")
            self.assertEqual(db.execute("SELECT * FROM cuentas ORDER BY id").fetchall(),antes)
            self.assertEqual(db.execute("SELECT * FROM movimientos ORDER BY id").fetchall(),movs)
    def test_ruta_explicitamente_confirmada_y_revalida_perfil(self):
        src=(J/"Inicio.java").read_text()
        self.assertIn("Solo Negocio (cuentas clasificadas)",src)
        self.assertIn("Confirmar clasificación",src)
        self.assertIn("preparada.seleccion,perfil",src)
        self.assertIn("No es una clasificación individual de movimientos",src)
        sql=(J/"IntercambioLocal.java").read_text()
        self.assertIn("COALESCE(pc.uso,x.uso)",sql)
        self.assertIn("IntercambioPerfil.seleccionar",sql)
