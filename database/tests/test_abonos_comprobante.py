from pathlib import Path
import sqlite3
import unittest
from test_integracion import MIGRACIONES, aplicar

R=Path(__file__).resolve().parents[2]
P=R/'src/main/java/co/registro/movimientos'
FECHA='2026-12-27'
V='11111111-1111-4111-8111-111111111111'
A='22222222-2222-4222-8222-222222222222'
B='33333333-3333-4333-8333-333333333333'
HASH='a'*64
HASH2='b'*64

class AbonosComprobante(unittest.TestCase):
    def setUp(self):
        self.db=sqlite3.connect(':memory:')
        self.db.execute('PRAGMA foreign_keys=ON')
        for f in MIGRACIONES: aplicar(self.db,f)
        self.db.execute("INSERT INTO negocio_productos VALUES(901,'Producto ficticio')")
        self.db.execute("INSERT INTO negocio_lotes VALUES(901,901,'Lote de prueba',?,5,1000)",(FECHA,))
        self.db.commit()
    def tearDown(self): self.db.close()
    def reservar(self,token,tipo,importe,huella):
        fila=self.db.execute('SELECT tipo,huella,venta_id FROM negocio_operaciones_comprobante WHERE token=?',(token,)).fetchone()
        if fila:
            if tuple(fila[:2])!=(tipo,huella): raise ValueError('payload distinto')
            if fila[2] is None: raise ValueError('incompleta')
            return False
        self.db.execute("INSERT INTO negocio_operaciones_comprobante(token,tipo,huella,importe_cent,fecha) VALUES(?,?,?,?,?)",
                        (token,tipo,huella,importe,FECHA))
        return True
    def movimiento(self,id,importe):
        self.db.execute("INSERT INTO movimientos(id,tipo,fecha,registrado_ms,monto_cent,cuenta_destino_id,estado) VALUES(?,'ingreso',?,1,?,'catalogo_bold_bajo','completo')",(id,FECHA,importe))
    def venta(self,importe=500):
        with self.db:
            self.reservar(V,'venta',importe,HASH)
            if importe: self.movimiento('pago-inicial',importe)
            self.db.execute("INSERT INTO negocio_ventas VALUES(901,'Venta ficticia',?,1500)",(FECHA,))
            self.db.execute("INSERT INTO negocio_salidas VALUES(901,901,?,1)",(FECHA,))
            if importe: self.db.execute("INSERT INTO negocio_cobros VALUES(901,'pago-inicial',?)",(importe,))
            self.db.execute("INSERT INTO negocio_comprobantes VALUES(901,?,'Cliente ficticio','Producto de prueba','producto',1,1500,901,?)",(V,'pago-inicial' if importe else None))
            self.db.execute("UPDATE negocio_operaciones_comprobante SET venta_id=901,movimiento_id=? WHERE token=?",('pago-inicial' if importe else None,V))
    def abono(self,token,importe,huella=HASH,existente=None):
        with self.db:
            if not self.reservar(token,'abono',importe,huella):return
            id=existente or 'pago-'+token
            if not existente:self.movimiento(id,importe)
            self.db.execute("INSERT INTO negocio_cobros VALUES(901,?,?)",(id,importe))
            self.db.execute("UPDATE negocio_operaciones_comprobante SET venta_id=901,movimiento_id=? WHERE token=?",(id,token))
    def estado(self):
        return tuple(self.db.execute('SELECT COUNT(*) FROM '+t).fetchone()[0] for t in
                     ('negocio_ventas','negocio_salidas','movimientos','negocio_cobros','negocio_comprobantes','negocio_operaciones_comprobante'))
    def test_inicial_parcial_y_abonos_exactos_no_tocan_stock_extra(self):
        self.venta(500)
        self.abono(A,400)
        self.abono(B,600)
        self.assertEqual(1500,self.db.execute('SELECT SUM(cent) FROM negocio_cobros_vigentes WHERE venta_id=901').fetchone()[0])
        self.assertEqual(1,self.db.execute('SELECT COUNT(*) FROM negocio_salidas').fetchone()[0])
        self.assertEqual(3,self.db.execute("SELECT COUNT(*) FROM movimientos WHERE id LIKE 'pago-%'").fetchone()[0])
        estado=self.estado()
        self.abono(B,600)
        self.assertEqual(estado,self.estado())
        with self.assertRaises(ValueError):self.abono(B,601,HASH2)
        self.assertEqual(estado,self.estado())
    def test_pago_existente_no_crea_otro_ingreso(self):
        self.venta(0)
        with self.db:self.movimiento('previo',600)
        antes=self.estado()
        self.abono(A,600,existente='previo')
        self.assertEqual(antes[2],self.estado()[2])
        self.assertEqual(600,self.db.execute('SELECT SUM(cent) FROM negocio_cobros_vigentes WHERE venta_id=901').fetchone()[0])
    def test_exceso_revierte_reserva_y_nuevo_ingreso(self):
        self.venta(500)
        antes=self.estado()
        with self.assertRaises(sqlite3.IntegrityError):self.abono(A,1001)
        self.assertEqual(antes,self.estado())
        self.abono(A,1000)
        self.assertEqual(1500,self.db.execute('SELECT SUM(cent) FROM negocio_cobros_vigentes WHERE venta_id=901').fetchone()[0])
    def test_operacion_completada_inmutable(self):
        self.venta(500)
        with self.assertRaises(sqlite3.IntegrityError):
            self.db.execute("UPDATE negocio_operaciones_comprobante SET huella=? WHERE token=?",(HASH2,V))
        with self.assertRaises(sqlite3.IntegrityError):
            self.db.execute("INSERT INTO negocio_operaciones_comprobante VALUES(?,'venta',?,500,?,901,'pago-inicial')",(A,HASH,FECHA))
        self.assertEqual([],self.db.execute('PRAGMA foreign_key_check').fetchall())
    def test_codigo_reserva_y_conflicto_antes_del_ingreso(self):
        s=(P/'Registro.java').read_text()
        a=s.split('static synchronized NegocioLocal.Comprobante guardarAbonoComprobante',1)[1].split('private static void validarModuloComprobante',1)[0]
        self.assertLess(a.index('db.beginTransaction()'),a.index('reservarOperacionComprobante'))
        self.assertLess(a.index('reservarOperacionComprobante'),a.index('ingresoComprobante'))
        self.assertLess(a.index('vincularIngresoComprobante'),a.index('finalizarOperacionComprobante'))
        self.assertIn('!op.huella.equals(huella)',s)
        self.assertIn('Esta operación ya se usó con datos distintos',s)
        self.assertIn('if("pendiente".equals(modo)) cuenta=null',s)
        self.assertIn('Registrar abono recibido',(P/'NegocioReviewUi.java').read_text())

if __name__=='__main__':unittest.main()
