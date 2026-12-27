import json
import pathlib
import re
import sqlite3
import unittest
from test_integracion import aplicar, MIGRACIONES


class OperacionLocalTest(unittest.TestCase):
    def setUp(self):
        self.db=sqlite3.connect(":memory:")
        self.addCleanup(self.db.close)
        self.db.execute("PRAGMA foreign_keys=ON")
        for f in MIGRACIONES:
            if int(f.name[:3])<=22 or f.name.startswith("029_"): aplicar(self.db,f)
        for id_,tipo,estado,cent,merchant in [
            ('recibido','ingreso','completo',80_000_00,''),('pendiente','ingreso','parcial',80_000_00,''),
            ('gasto A','gasto','completo',25_000_00,'Mercado'),('otro A','gasto','completo',10_000_00,'Mercado'),
            ('sin comercio','gasto','completo',15_000_00,''),('borrador','gasto','por_confirmar',90_000_00,'Mercado')]:
            de,a=("catalogo_nequi_bajo",None) if tipo=="gasto" else (None,"catalogo_nequi_bajo")
            self.db.execute("""INSERT INTO movimientos(id,tipo,fecha,registrado_ms,monto_cent,
                cuenta_origen_id,cuenta_destino_id,estado) VALUES (?,?,'2027-01-20',1,?,?,?,?)""",
                (id_,tipo,cent,de,a,estado))
            self.db.execute("INSERT INTO datos_operacion(movimiento_id,comercio) VALUES(?,?)",(id_,merchant))
        self.apuntes=self.db.execute("SELECT * FROM apuntes_de_cuenta ORDER BY 1,2,3").fetchall()

    def test_pedido_no_crea_cobro_y_vinculo_solo_confirmado(self):
        self.db.execute("INSERT INTO pedidos_contraentrega VALUES(1,'Pedido ficticio',8000000,'COP','2027-01-20','pedido',NULL)")
        self.assertRaises(sqlite3.IntegrityError,self.db.execute,"UPDATE pedidos_contraentrega SET estado='cobrado' WHERE id=1")
        self.db.execute("UPDATE pedidos_contraentrega SET estado='entregado' WHERE id=1")
        self.db.execute("UPDATE pedidos_contraentrega SET estado='cobrado' WHERE id=1")
        self.assertRaises(sqlite3.IntegrityError,self.db.execute,"UPDATE pedidos_contraentrega SET ingreso_id='pendiente' WHERE id=1")
        self.db.execute("UPDATE pedidos_contraentrega SET ingreso_id='recibido' WHERE id=1")
        self.assertEqual(self.db.execute("SELECT estado,ingreso_id FROM pedidos_contraentrega").fetchone(),("cobrado","recibido"))
        self.assertEqual(self.db.execute("SELECT * FROM apuntes_de_cuenta ORDER BY 1,2,3").fetchall(),self.apuntes)

    def test_retencion_consistente_y_no_duplica_ingreso(self):
        self.assertRaises(sqlite3.IntegrityError,self.db.execute,"INSERT INTO retenciones_ingreso_local VALUES('recibido',9000000,900000,8000000)")
        self.assertRaises(sqlite3.IntegrityError,self.db.execute,"INSERT INTO retenciones_ingreso_local VALUES('recibido',9000000,900000,8100000)")
        self.db.execute("INSERT INTO retenciones_ingreso_local VALUES('recibido',9000000,1000000,8000000)")
        self.assertEqual(self.db.execute("SELECT SUM(monto_cent) FROM movimientos WHERE id='recibido'").fetchone(),(8000000,))
        self.assertEqual(self.db.execute("SELECT * FROM apuntes_de_cuenta ORDER BY 1,2,3").fetchall(),self.apuntes)

    def test_concentracion_usa_consulta_real_y_excluye_borradores(self):
        src=(pathlib.Path(__file__).resolve().parents[2] / "src/main/java/co/registro/movimientos/OperacionLocal.java").read_text()
        expr=src.split("String sql=",2)[2].split(";",1)[0]
        sql="".join(json.loads(x) for x in re.findall(r'"(?:[^"\\]|\\.)*"',expr))
        filas=self.db.execute(sql,('COP','2027-01-01','2027-02-01')).fetchall()
        self.assertEqual(filas,[('',1_500_000,1),('Mercado',3_500_000,2)])
        self.assertEqual(self.db.execute("SELECT * FROM apuntes_de_cuenta ORDER BY 1,2,3").fetchall(),self.apuntes)
