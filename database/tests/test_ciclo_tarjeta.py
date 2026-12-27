import sqlite3
import unittest
from test_integracion import aplicar, MIGRACIONES
from test_migracion_review import crear_fixture_20, CONSULTAS, JAVA

class CiclosTarjeta(unittest.TestCase):
    def setUp(self):
        self.db=sqlite3.connect(":memory:")
        crear_fixture_20(self.db)
        for p in MIGRACIONES[20:]:
            if p.name<"035_ciclos_tarjeta.sql":
                aplicar(self.db,p)
        self.db.execute("PRAGMA user_version=31")
        for id_,clase,moneda in (("uno","credito","COP"),("dos","credito","USD"),("d","debito","COP")):
            self.db.execute("INSERT INTO ficha_tarjeta(id,nombre,clase,moneda,fecha_observada) VALUES(?, 'Ficticia',?,?,'2027-01-25')",
                            (id_,clase,moneda))
        self.base=[self.db.execute(q).fetchall() for q in CONSULTAS]
        self.db.commit()
        aplicar(self.db,MIGRACIONES[0].parent/"035_ciclos_tarjeta.sql")
        self.db.execute("PRAGMA user_version=32")

    def tearDown(self):
        self.db.close()

    def agregar(self,id,tarjeta="uno",corte="2027-01-31",limite="2027-02-17",monto=12500,estado="borrador",manual=None):
        self.db.execute("INSERT INTO tarjeta_ciclo VALUES(?,?,?,?,?,?,?)",(id,tarjeta,corte,limite,monto,estado,manual))

    def test_corte_cruza_mes_y_fecha_o_cantidad_opcionales_no_son_compromiso(self):
        self.agregar("p",limite=None,monto=None)
        with self.assertRaises(sqlite3.IntegrityError):
            self.db.execute("UPDATE tarjeta_ciclo SET estado='pendiente' WHERE id='p'")
        self.db.execute("UPDATE tarjeta_ciclo SET fecha_limite='2027-02-17',pago_cent=0 WHERE id='p'")
        with self.assertRaises(sqlite3.IntegrityError):
            self.db.execute("UPDATE tarjeta_ciclo SET estado='pendiente' WHERE id='p'")
        self.db.execute("UPDATE tarjeta_ciclo SET pago_cent=12500,estado='pendiente' WHERE id='p'")
        with self.assertRaises(sqlite3.IntegrityError):
            self.db.execute("UPDATE tarjeta_ciclo SET fecha_limite='2027-01-30' WHERE id='p'")

    def test_un_ciclo_multiples_tarjetas_y_apuntes_separados(self):
        self.agregar("p")
        self.agregar("t",tarjeta="dos")
        self.agregar("s",corte="2027-02-28",limite="2027-03-10")
        with self.assertRaises(sqlite3.IntegrityError): self.agregar("duplicado")
        with self.assertRaises(sqlite3.IntegrityError): self.agregar("debito",tarjeta="d")
        self.agregar("b",corte=None,limite=None,monto=None)
        with self.assertRaises(sqlite3.IntegrityError): self.agregar("bb",corte=None)
        self.db.execute("UPDATE tarjeta_ciclo SET estado='pendiente' WHERE id='p' AND estado='borrador'")
        self.assertEqual(0,self.db.execute(
            "UPDATE tarjeta_ciclo SET estado='pendiente' WHERE id='p' AND estado='borrador'").rowcount)

    def test_pago_real_informado_y_vinculo_se_preservan(self):
        self.agregar("p",estado="pendiente")
        self.db.execute("UPDATE tarjeta_ciclo SET pago_cent=14000,fecha_limite='2027-02-18' WHERE id='p'")
        self.db.execute("UPDATE tarjeta_ciclo SET estado='pagado' WHERE id='p'")
        for sql in ("UPDATE tarjeta_ciclo SET pago_cent=1 WHERE id='p'",
                    "UPDATE tarjeta_ciclo SET estado='pendiente' WHERE id='p'",
                    "DELETE FROM tarjeta_ciclo WHERE id='p'",
                    "DELETE FROM ficha_tarjeta WHERE id='uno'"):
            with self.assertRaises(sqlite3.IntegrityError):self.db.execute(sql)
        self.agregar("m",tarjeta="dos",estado="vinculado",manual="ficticio")
        with self.assertRaises(sqlite3.IntegrityError):
            self.agregar("otro",tarjeta="dos",corte="2027-02-15",limite="2027-02-20",estado="vinculado",manual="ficticio")
        with self.assertRaises(sqlite3.IntegrityError):
            self.db.execute("UPDATE tarjeta_ciclo SET pago_cent=1 WHERE id='m'")

    def test_copia_schema_32_preserva_notas_y_no_escribe_en_ledger(self):
        self.agregar("p",estado="pagado")
        self.agregar("m",tarjeta="dos",estado="vinculado",manual="ficticio")
        self.db.commit()
        with sqlite3.connect(":memory:") as copia:
            self.db.backup(copia)
            self.assertEqual((32,),copia.execute("PRAGMA user_version").fetchone())
            self.assertEqual([("m","vinculado","ficticio"),("p","pagado",None)],copia.execute(
                "SELECT id,estado,manual_id FROM tarjeta_ciclo ORDER BY id").fetchall())
            self.assertEqual(self.base,[copia.execute(q).fetchall() for q in CONSULTAS])
            self.assertEqual([],copia.execute("PRAGMA foreign_key_check").fetchall())

    def test_ui_y_pronostico_usan_una_sola_fuente_y_no_materializan_el_pago(self):
        s=(JAVA/"CiclosTarjetaLocal.java").read_text()
        self.assertIn("if(p.manualId!=null)vinculados.put",s)
        self.assertIn("else {\n                    Compromiso convertido=p.comoCompromiso()",s)
        self.assertIn("db.beginTransaction()",s)
        self.assertNotIn('db.update("movimientos"',s)
        self.assertNotIn("AlarmManager",s)
        self.assertIn("Registro.compromisosEnMoneda(contexto,moneda)",(JAVA/"ProyeccionCajaLocal.java").read_text())
        ui=(JAVA/"Inicio.java").read_text()
        self.assertIn('"Cortes y pagos de tarjetas"',ui)
        self.assertIn('"Fecha límite de pago · "+c.primera',ui)
        self.assertIn("Solo anota el pago en Compromisos",ui)
