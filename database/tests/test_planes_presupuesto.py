import re
import sqlite3
import unittest
from pathlib import Path

JAVA = Path(__file__).resolve().parents[2] / 'src/main/java/co/registro/movimientos'
PLAN = (JAVA / 'PlanesPresupuestoLocales.java').read_text()

def strings(codigo):
    return ''.join(re.findall(r'"([^"]*)"', codigo))

GASTO = strings(PLAN.split('String GASTO_REAL = ', 1)[1].split(';', 1)[0])
QUERIES = re.findall(r'db(?:\(c\))?\.rawQuery\((.*?)\,\s*(?:new String\[\]|null)', PLAN, re.S)
GASTO_MOVIL = strings(QUERIES[0].replace('+ GASTO_REAL', f'+ "{GASTO}"'))
RACHA = strings(QUERIES[2].replace('+ GASTO_REAL', f'+ "{GASTO}"'))

class PlanesPresupuesto(unittest.TestCase):
    def setUp(self):
        self.db = sqlite3.connect(':memory:')
        self.db.executescript("""
            CREATE TABLE movimientos(id TEXT, fecha TEXT, tipo TEXT, estado TEXT, eliminado_ms INTEGER,
                                      canal_legacy TEXT, monto_cent INTEGER);
            CREATE TABLE monedas_movimientos(movimiento_id TEXT, moneda TEXT);
            CREATE TABLE movimiento_consumo(movimiento_id TEXT, tipo TEXT);
            INSERT INTO movimientos VALUES
                ('a','2028-02-01','gasto','completo',NULL,NULL,1200),
                ('b','2028-01-31','gasto','completo',NULL,NULL,3333),
                ('c','2028-03-01','gasto','completo',NULL,NULL,2400),
                ('d','2028-03-02','gasto','completo',NULL,NULL,5555),
                ('e','2028-02-29','gasto','pendiente',NULL,NULL,5566),
                ('f','2028-02-28','gasto','completo',1,NULL,5577),
                ('g','2028-02-29','gasto','completo',NULL,'Conciliación',5588),
                ('h','2028-02-29','gasto','completo',NULL,NULL,6789),
                ('i','2028-02-29','ingreso','completo',NULL,NULL,5599),
                ('j','2028-02-29','gasto','completo',NULL,NULL,1800);
            INSERT INTO monedas_movimientos VALUES ('h','USD');
            INSERT INTO movimiento_consumo VALUES ('a','opcional'),('c','esencial'),('j','esencial');
        """)

    def tearDown(self):
        self.db.close()

    def test_real_query_period_edges_and_no_writes(self):
        original = tuple(self.db.iterdump())
        self.assertEqual(5400, self.db.execute(GASTO_MOVIL, ('2028-02-01','2028-03-01')).fetchone()[0])
        dias = dict(self.db.execute(RACHA, ('2028-02-01','2028-03-01')).fetchall())
        self.assertEqual({'2028-02-01':1, '2028-02-29':2}, dias)
        self.assertEqual(original, tuple(self.db.iterdump()))
