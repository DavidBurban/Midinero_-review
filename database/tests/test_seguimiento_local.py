import sqlite3
import unittest
from test_integracion import aplicar, MIGRACIONES


class SeguimientoLocalTest(unittest.TestCase):
    def setUp(self):
        self.db=sqlite3.connect(":memory:")
        self.addCleanup(self.db.close)
        self.db.execute("PRAGMA foreign_keys=ON")
        # La migración 027 solo depende del esquema previo 022, sin exigir features intermedias.
        for f in MIGRACIONES:
            if int(f.name[:3])<=22 or f.name.startswith("027_"): aplicar(self.db,f)
        self.movimiento("prestado","gasto",50_000_00)
        self.movimiento("abono","ingreso",30_000_00)
        self.movimiento("deposito","ingreso",47_000_00)
        self.movimiento("cargo","gasto",12_000_00)
        self.movimiento("otro","gasto",20_000_00)
        self.movimiento("despues","gasto",5_000_00,"2027-01-30")
        self.base=self.apuntes()

    def movimiento(self,id_,tipo,cent,fecha="2027-01-15"):
        de,a=("catalogo_nequi_bajo",None) if tipo=="gasto" else (None,"catalogo_nequi_bajo")
        self.db.execute("""INSERT INTO movimientos(id,tipo,fecha,registrado_ms,monto_cent,
            cuenta_origen_id,cuenta_destino_id,estado) VALUES (?,?,?,1,?,?,?,'completo')""",(id_,tipo,fecha,cent,de,a))

    def apuntes(self):
        return self.db.execute("SELECT * FROM apuntes_de_cuenta ORDER BY cuenta_id,fecha,monto_cent").fetchall()

    def test_seguimiento_no_mueve_ledger(self):
        self.db.execute("INSERT INTO seguimiento_extractos VALUES('catalogo_nequi_bajo','2027-01-29',12000,'corte de prueba')")
        posterior=self.db.execute("SELECT SUM(monto_cent) FROM apuntes_de_cuenta WHERE fecha>'2027-01-29'").fetchone()[0]
        self.assertEqual(posterior,-5_000_00)
        self.db.execute("INSERT INTO seguimiento_prestamos VALUES('prestado','Préstamo de ejemplo')")
        self.db.execute("INSERT INTO seguimiento_abonos VALUES('abono','prestado',2000000)")
        self.assertEqual(self.db.execute("SELECT 5000000-SUM(monto_cent) FROM seguimiento_abonos").fetchone(),(3_000_000,))
        self.assertRaises(sqlite3.IntegrityError,self.db.execute,"INSERT INTO seguimiento_abonos VALUES('deposito','prestado',3100000)")
        self.assertRaises(sqlite3.IntegrityError,self.db.execute,"INSERT INTO reembolsos_movimiento VALUES('abono','otro',1000)")
        self.db.execute("INSERT INTO seguimiento_disputas VALUES('cargo','CASO-DEMO','2027-01-30','en_revision')")
        self.assertRaises(sqlite3.IntegrityError,self.db.execute,"INSERT INTO seguimiento_disputas VALUES('deposito','NO','2027-01-30','abierta')")
        self.db.execute("INSERT INTO seguimiento_ventas VALUES('deposito',5000000,200000)")
        self.assertEqual(self.db.execute("SELECT 4700000-(bruto-comisiones) FROM seguimiento_ventas").fetchone(),(-100000,))
        self.assertEqual(self.apuntes(),self.base)
