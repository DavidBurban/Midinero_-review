import sqlite3
import unittest
from test_integracion import aplicar, MIGRACIONES

class NegocioRevision(unittest.TestCase):
    def setUp(self):
        self.db = sqlite3.connect(':memory:')
        self.addCleanup(self.db.close)
        self.db.execute('PRAGMA foreign_keys=ON')
        for f in MIGRACIONES:
            if f.name.startswith(('023_','024_','025_','026_','027_')):
                continue  # slice unit tests target schema code56 plus migration 028 only.
            aplicar(self.db, f)
        self.db.executescript("""
            INSERT INTO negocio_productos VALUES(1,'Alfa'),(2,'Beta');
            INSERT INTO negocio_ventas VALUES(1,'Primera venta','2026-12-10',6000),(2,'Segunda venta','2026-12-10',7000);
        """)
        self.mov('abono','ingreso',9500)
        self.mov('costo','gasto',1250)
        self.mov('no_cobrado','ingreso',2800,estado='parcial')
        self.mov('viejo','ingreso',3800,fecha='2026-12-09')

    def mov(self, id_, tipo, valor, fecha='2026-12-11', estado='completo'):
        self.db.execute("""INSERT INTO movimientos
            (id,tipo,fecha,registrado_ms,monto_cent,cuenta_origen_id,cuenta_destino_id,estado)
            VALUES(?,?,?,1,?,?,?,?)""", (id_,tipo,fecha,valor,
                'catalogo_nequi_bajo' if tipo=='gasto' else None,
                'catalogo_bold_bajo' if tipo=='ingreso' else None,estado))

    def ledger(self):
        return self.db.execute('SELECT id,tipo,monto_cent FROM movimientos ORDER BY id').fetchall()

    def test_margen_separa_producto_sin_apuntes_duplicados(self):
        antes=self.ledger()
        self.db.execute("INSERT INTO negocio_margen VALUES(1,'abono',6000),(1,'costo',1250),(2,'abono',3500)")
        with self.assertRaises(sqlite3.IntegrityError):
            self.db.execute("INSERT OR REPLACE INTO negocio_margen VALUES(2,'abono',3501)")
        with self.assertRaises(sqlite3.IntegrityError):
            self.db.execute("INSERT INTO negocio_margen VALUES(1,'no_cobrado',1)")
        self.assertEqual(4750,self.db.execute("SELECT SUM(CASE WHEN tipo='ingreso' THEN cent ELSE -cent END) "
            "FROM negocio_margen_vigente WHERE producto_id=1").fetchone()[0])
        self.assertEqual(antes,self.ledger())
        self.db.execute("UPDATE movimientos SET eliminado_ms=7 WHERE id='abono'")
        self.assertEqual([('costo',)],self.db.execute("SELECT movimiento_id FROM negocio_margen_vigente").fetchall())

    def test_cobros_parciales_no_comparten_por_encima_del_recibido(self):
        antes=self.ledger()
        self.db.execute("INSERT INTO negocio_cobros VALUES(1,'abono',4500),(2,'abono',5000)")
        for sql in ("INSERT OR REPLACE INTO negocio_cobros VALUES(2,'abono',5001)",
                    "INSERT OR REPLACE INTO negocio_cobros VALUES(1,'abono',7000)",
                    "INSERT INTO negocio_cobros VALUES(1,'no_cobrado',10)",
                    "INSERT INTO negocio_cobros VALUES(1,'viejo',10)",
                    "INSERT INTO negocio_cobros VALUES(1,'costo',10)"):
            with self.assertRaises(sqlite3.IntegrityError): self.db.execute(sql)
        self.assertEqual(4500,self.db.execute('SELECT SUM(cent) FROM negocio_cobros_vigentes WHERE venta_id=1').fetchone()[0])
        self.assertEqual(antes,self.ledger())
        self.db.execute("UPDATE movimientos SET monto_cent=9000 WHERE id='abono'")
        self.assertEqual(0,self.db.execute('SELECT COUNT(*) FROM negocio_cobros_vigentes').fetchone()[0])
        self.db.execute("DELETE FROM negocio_cobros WHERE venta_id=2")
        self.assertEqual(4500,self.db.execute('SELECT SUM(cent) FROM negocio_cobros_vigentes').fetchone()[0])

    def test_inventario_no_permite_negativo_o_coste_fuera_de_rango(self):
        antes=self.ledger()
        self.db.execute("INSERT INTO negocio_lotes VALUES(1,1,'Caja','2026-12-10',6,1100)")
        self.db.execute("INSERT INTO negocio_salidas VALUES(1,1,'2026-12-10',4)")
        with self.assertRaises(sqlite3.IntegrityError):
            self.db.execute("INSERT INTO negocio_salidas VALUES(2,1,'2026-12-10',3)")
        with self.assertRaises(sqlite3.IntegrityError):
            self.db.execute("INSERT INTO negocio_salidas VALUES(2,1,'2026-12-09',1)")
        with self.assertRaises(sqlite3.IntegrityError):
            self.db.execute("INSERT INTO negocio_lotes VALUES(2,1,'Caja','2026-12-10',1,100000000000)")
        self.assertEqual(2200,self.db.execute('SELECT (unidades-(SELECT SUM(unidades) FROM negocio_salidas))'
            '*costo_unitario_cent FROM negocio_lotes WHERE id=1').fetchone()[0])
        self.assertEqual(antes,self.ledger())
        self.assertEqual([],self.db.execute('PRAGMA foreign_key_check').fetchall())

    def test_anotar_recorridos_no_genera_gastos_y_distancia_valida(self):
        antes=self.ledger()
        self.db.execute("INSERT INTO negocio_recorridos VALUES(1,'2026-12-10','Visita de muestra',250,40000)")
        with self.assertRaises(sqlite3.IntegrityError):
            self.db.execute("INSERT INTO negocio_recorridos VALUES(2,'2026-12-10','Distancia inválida',0,40000)")
        self.assertEqual(antes,self.ledger())
