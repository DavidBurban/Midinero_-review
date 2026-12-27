import sqlite3, unittest
from test_integracion import aplicar, MIGRACIONES
from test_migracion_review import crear_fixture_20, CONSULTAS

class TandaAnalitica(unittest.TestCase):
    def setUp(self):
        self.db=sqlite3.connect(":memory:")
        crear_fixture_20(self.db)
        for p in MIGRACIONES[20:22]:
            aplicar(self.db,p)
        self.base=[self.db.execute(q).fetchall() for q in CONSULTAS]
        aplicar(self.db,MIGRACIONES[0].parent/"032_tanda_analitica.sql")

    def tearDown(self):
        self.db.close()

    def test_migracion_y_medida_preservan_datos(self):
        self.db.execute("INSERT INTO movimiento_medida VALUES('gasto','arroz','kg',2500)")
        self.assertEqual(self.base,[self.db.execute(q).fetchall() for q in CONSULTAS])
        self.assertEqual([],self.db.execute('PRAGMA foreign_key_check').fetchall())
        self.assertEqual(('ok',),self.db.execute('PRAGMA integrity_check').fetchone())

    def test_solo_gastos_confirmados_y_unidades_explicitas(self):
        for movimiento in ('cobro','traslado','aviso','borrador','borrado','inexistente'):
            with self.assertRaises(sqlite3.IntegrityError):
                self.db.execute("INSERT INTO movimiento_medida VALUES(?,'arroz','kg',750)",(movimiento,))
        for unidad, cantidad in [('kilos',750),('kg',0),('kg',-2),('kg',0.75)]:
            with self.assertRaises(sqlite3.IntegrityError):
                self.db.execute("INSERT INTO movimiento_medida VALUES('gasto','arroz',?,?)",(unidad,cantidad))

    def test_no_duplica_movimiento_repartido_y_no_suma_unidades_distintas(self):
        self.db.execute("INSERT INTO division_movimiento VALUES('gasto','mercado',3000)")
        self.db.execute("INSERT INTO movimiento_medida VALUES('gasto','arroz','kg',2500)")
        self.db.execute("""INSERT INTO movimientos(id,tipo,fecha,registrado_ms,monto_cent,cuenta_origen_id,estado)
           VALUES('otro','gasto','2026-12-01',2,3333,'catalogo_nequi_bajo','completo')""")
        self.db.execute("INSERT INTO movimiento_medida VALUES('otro','arroz','g',500000)")
        self.assertEqual((10100,2500,1),self.db.execute("""
          SELECT sum(m.monto_cent),sum(q.miles),count(*) FROM movimientos m
          JOIN movimiento_medida q ON q.movimiento_id=m.id
          WHERE m.tipo='gasto' AND m.estado='completo' AND m.eliminado_ms IS NULL
            AND q.articulo='arroz' AND q.unidad='kg'""").fetchone())

    def test_respaldo_sqlite_restaura_medida(self):
        self.db.execute("INSERT INTO movimiento_medida VALUES('gasto','arroz','kg',2500)")
        self.db.commit()
        with sqlite3.connect(":memory:") as copia:
            self.db.backup(copia)
            self.assertEqual(('arroz','kg',2500),copia.execute(
                "SELECT articulo,unidad,miles FROM movimiento_medida").fetchone())
