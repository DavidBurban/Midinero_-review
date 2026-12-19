import sqlite3
import unittest
from pathlib import Path
from test_integracion import aplicar, MIGRACIONES

JAVA = Path(__file__).resolve().parents[2] / "src/main/java/co/registro/movimientos"

def crear_fixture_20(con):
    con.execute("PRAGMA foreign_keys=ON")
    for migracion in MIGRACIONES[:20]:
        aplicar(con, migracion)
    con.execute("PRAGMA application_id=1296904248")
    con.execute("PRAGMA user_version=20")
    con.execute("UPDATE cuentas SET nombre_titular='Titular de Prueba' WHERE id='catalogo_nequi_bajo'")
    con.execute("UPDATE cuentas SET activa=0 WHERE id='catalogo_plata_especial'")
    con.execute("INSERT INTO titularidad_cuenta VALUES ('catalogo_nequi_bajo','2026-01-01','titular ficticio')")
    con.execute("INSERT INTO preferencias VALUES ('prueba_preferencia','conservar')")
    con.execute("INSERT INTO alias_avisos VALUES ('regla-sintetica','un aviso','mercado','catalogo_nequi_bajo')")
    con.execute("INSERT INTO presupuestos VALUES ('mercado','2026-12',85000000)")
    con.execute("INSERT INTO reglas_presupuesto_periodico VALUES ('MENSUAL','mercado','2026-12-01',85000000,0)")
    con.execute("""INSERT INTO movimientos(id,tipo,fecha,registrado_ms,monto_cent,cuenta_origen_id,
                cuenta_destino_id,estado,eliminado_ms) VALUES
            ('cobro','ingreso','2026-12-01',1,50000000,NULL,'catalogo_nequi_bajo','completo',NULL),
            ('gasto','gasto','2026-12-01',2,10100,'catalogo_nequi_bajo',NULL,'completo',NULL),
            ('traslado','transferencia','2026-12-02',3,3500010,'catalogo_nequi_bajo','catalogo_bold_ordinario','completo',NULL),
            ('aviso','gasto','2026-12-03',4,1000,NULL,NULL,'por_confirmar',NULL),
            ('borrador','ingreso','2026-12-04',5,10000,NULL,NULL,'parcial',NULL),
            ('borrado','gasto','2026-12-04',6,10000,NULL,NULL,'parcial',7)""")
    con.commit()

CONSULTAS = [
    "SELECT id,tipo,estado,monto_cent,cuenta_origen_id,cuenta_destino_id,eliminado_ms FROM movimientos ORDER BY id",
    "SELECT id,activa,nombre_titular FROM cuentas ORDER BY id",
    "SELECT * FROM titularidad_cuenta",
    "SELECT * FROM titularidad_movimiento_gmf ORDER BY movimiento_id",
    "SELECT * FROM alias_avisos",
    "SELECT * FROM presupuestos",
    "SELECT * FROM reglas_presupuesto_periodico",
    "SELECT valor FROM preferencias WHERE clave='prueba_preferencia'",
    """SELECT SUM(CASE WHEN cuenta_destino_id='catalogo_nequi_bajo' THEN monto_cent
                    WHEN cuenta_origen_id='catalogo_nequi_bajo' THEN -monto_cent END)
       FROM movimientos WHERE estado='completo' AND eliminado_ms IS NULL""",
]

class MigracionReview(unittest.TestCase):
    def test_respaldo_20_a_21_respeta_estados_y_titularidad_y_preferencias(self):
        with sqlite3.connect(":memory:") as original, sqlite3.connect(":memory:") as restaurado:
            crear_fixture_20(original)
            original.backup(restaurado)
            aplicar(restaurado, MIGRACIONES[20])
            restaurado.execute("PRAGMA user_version=21")
            for sql in CONSULTAS:
                self.assertEqual(original.execute(sql).fetchall(), restaurado.execute(sql).fetchall(), sql)
            self.assertEqual(restaurado.execute("PRAGMA integrity_check").fetchall(), [("ok",)])
            self.assertEqual(restaurado.execute("PRAGMA foreign_key_check").fetchall(), [])
            self.assertEqual(restaurado.execute("SELECT COUNT(*) FROM movimientos WHERE estado='completo'").fetchone(), (3,))
            self.assertEqual(restaurado.execute("SELECT count(*) FROM movimientos WHERE eliminado_ms IS NULL AND estado<>'completo'").fetchone(), (2,))
            self.assertEqual(restaurado.execute("SELECT count(*) FROM movimientos WHERE contexto_personal<>''").fetchone(), (0,))

    def test_copia_de_retorno_debe_verificarse_antes_del_reemplazo(self):
        source = (JAVA / "Respaldo.java").read_text()
        metodo = source.split("static void restaurarSqlite(Context contexto, Vista vista, Uri resguardo",1)[1].split("private static List",1)[0]
        self.assertLess(metodo.index("exportarSqlite(contexto, resguardo"), metodo.index("previsualizar(contexto, resguardo"))
        self.assertLess(metodo.index("previsualizar(contexto, resguardo"), metodo.index("StandardCopyOption.ATOMIC_MOVE"))
        self.assertIn("CanalApp.esPruebas(contexto) && resguardo == null", metodo)
        self.assertNotIn("guardarCsv", metodo)

    def test_tomar_csv_es_explicito_y_separado(self):
        source = (JAVA / "Inicio.java").read_text()
        self.assertIn('!exportar && esCsvSeleccionado(archivo)', source)
        self.assertIn('No mezcla movimientos ni afecta otra aplicación instalada.', source)
        self.assertIn('CSV: solo movimientos', source)
        self.assertIn('Restaurar o migrar respaldo completo (.mdc)', source)
