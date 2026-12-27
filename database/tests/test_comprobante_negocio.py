from pathlib import Path
import sqlite3
import unittest
from test_integracion import MIGRACIONES, aplicar

R=Path(__file__).resolve().parents[2]
P=R/'src/main/java/co/registro/movimientos'
FECHA='2026-12-27'
T1='11111111-1111-4111-8111-111111111111'
T2='22222222-2222-4222-8222-222222222222'

class Comprobantes(unittest.TestCase):
    def setUp(self):
        self.db=sqlite3.connect(':memory:')
        self.db.execute('PRAGMA foreign_keys=ON')
        for f in MIGRACIONES: aplicar(self.db,f)
        self.db.execute("INSERT INTO negocio_productos VALUES(900,'Equipo ficticio')")
        self.db.execute("INSERT INTO negocio_lotes VALUES(900,900,'Prueba',?,5,1000)",(FECHA,))
        self.db.commit()

    def tearDown(self): self.db.close()

    def registrar(self,id,token,kind,qty=2,price=1500,paid=True):
        total=qty*price
        with self.db:
            if self.db.execute('SELECT 1 FROM negocio_comprobantes WHERE token=?',(token,)).fetchone(): return
            movimiento=None
            if paid:
                movimiento='venta-ficticia-'+str(id)
                self.db.execute("INSERT INTO movimientos(id,tipo,fecha,registrado_ms,monto_cent,cuenta_destino_id,estado) VALUES(?,'ingreso',?,1,?,'catalogo_bold_bajo','completo')",(movimiento,FECHA,total))
            self.db.execute("INSERT INTO negocio_ventas VALUES(?,'Venta de prueba',?,?)",(id,FECHA,total))
            salida=None
            if kind=='producto':
                salida=id
                self.db.execute('INSERT INTO negocio_salidas VALUES(?,900,?,?)',(salida,FECHA,qty))
            if paid:
                self.db.execute('INSERT INTO negocio_cobros VALUES(?,?,?)',(id,movimiento,total))
            self.db.execute('INSERT INTO negocio_comprobantes VALUES(?,?,?,?,?,?,?,?,?)',
                (id,token,'Cliente ficticio','Venta de prueba',kind,qty,price,salida,movimiento))

    def estado(self):
        return tuple(self.db.execute('SELECT COUNT(*) FROM '+t).fetchone()[0] for t in
                     ('negocio_ventas','negocio_salidas','movimientos','negocio_cobros','negocio_comprobantes'))

    def test_producto_y_reintento_solo_crean_un_ingreso(self):
        antes=self.estado()
        self.registrar(900,T1,'producto')
        self.assertEqual(tuple(a+1 for a in antes),self.estado())
        self.registrar(901,T1,'producto')
        self.assertEqual(tuple(a+1 for a in antes),self.estado())
        self.assertEqual(3,self.db.execute('SELECT unidades-(SELECT SUM(unidades) FROM negocio_salidas WHERE lote_id=900) FROM negocio_lotes WHERE id=900').fetchone()[0])
        self.assertEqual(3000,self.db.execute('SELECT monto_cent FROM movimientos WHERE id=?',('venta-ficticia-900',)).fetchone()[0])

    def test_servicio_pendiente_no_toca_stock_ni_saldo(self):
        antes=self.estado()
        self.registrar(900,T1,'servicio',paid=False)
        self.assertEqual((antes[0]+1,antes[1],antes[2],antes[3],antes[4]+1),self.estado())
        self.assertEqual((None,None),self.db.execute('SELECT salida_id,movimiento_original_id FROM negocio_comprobantes').fetchone())
        self.registrar(901,T2,'servicio')
        self.assertEqual((antes[0]+2,antes[1],antes[2]+1,antes[3]+1,antes[4]+2),self.estado())

    def test_inventario_insuficiente_revierte_toda_operacion(self):
        antes=self.estado()
        with self.assertRaises(sqlite3.IntegrityError): self.registrar(900,T1,'producto',qty=6)
        self.assertEqual(antes,self.estado())

    def test_incoherencia_precio_o_pago_rechaza_comprobante(self):
        self.registrar(900,T1,'servicio')
        self.db.execute("INSERT INTO negocio_ventas VALUES(901,'Segunda',?,1000)",(FECHA,))
        with self.assertRaises(sqlite3.IntegrityError):
            self.db.execute('INSERT INTO negocio_comprobantes VALUES(?,?,?,?,?,?,?,?,?)',
                (901,T2,'Cliente ficticio','Servicio','servicio',1,1200,None,None))
        with self.assertRaises(sqlite3.IntegrityError):
            self.db.execute('INSERT INTO negocio_comprobantes VALUES(?,?,?,?,?,?,?,?,?)',
                (901,T2,'Cliente ficticio','Servicio','servicio',1,1000,None,'venta-ficticia-900'))
        with self.assertRaises(sqlite3.IntegrityError):
            self.db.execute("UPDATE negocio_comprobantes SET cliente='Otro' WHERE venta_id=900")

    def test_cobro_eliminado_no_se_considera_vigente_y_queda_historial(self):
        self.registrar(900,T1,'producto')
        self.db.execute("UPDATE movimientos SET eliminado_ms=5 WHERE id='venta-ficticia-900'")
        self.assertEqual(0,self.db.execute('SELECT COUNT(*) FROM negocio_cobros_vigentes WHERE venta_id=900').fetchone()[0])
        self.assertEqual(1,self.db.execute('SELECT COUNT(*) FROM negocio_comprobantes WHERE venta_id=900').fetchone()[0])
        self.assertEqual([],self.db.execute('PRAGMA foreign_key_check').fetchall())

    def test_codigo_usa_una_transaccion_y_pide_confirmacion(self):
        codigo=(P/'Registro.java').read_text().split('static synchronized NegocioLocal.Comprobante guardarComprobanteVenta',1)[1].split('private static String insertarManual',1)[0]
        self.assertLess(codigo.index('db.beginTransaction()'),codigo.index('insertarManual'))
        self.assertLess(codigo.index('db.insertOrThrow("negocio_salidas"'),codigo.index('db.setTransactionSuccessful()'))
        self.assertIn('NegocioLocal.comprobante(db,token)',codigo)
        self.assertIn('ingresosCoincidentes',codigo)
        self.assertIn('CatalogoLocal.esCredito(db,cuenta)',codigo)
        self.assertIn('finally {db.endTransaction();}',codigo)
        ui=(P/'NegocioReviewUi.java').read_text()
        self.assertIn('¿Confirmar comprobante interno?',ui)
        self.assertIn('No es una factura fiscal',ui)
        self.assertIn('Vincular ingreso que ya existe',ui)
        self.assertIn('No hay ingresos confirmados',ui)
        self.assertIn('if(modoDiscreto()) return;',ui)
        self.assertIn('Intent.createChooser',ui)

if __name__=='__main__': unittest.main()
