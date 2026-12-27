import sqlite3, unittest, re
from pathlib import Path
from test_integracion import aplicar,MIGRACIONES
R=Path(__file__).resolve().parents[2]; J=R/'src/main/java/co/registro/movimientos'
F='2026-12-27'
T='11111111-1111-4111-8111-111111111111'
A='22222222-2222-4222-8222-222222222222'
B='33333333-3333-4333-8333-333333333333'
H='a'*64
class PedidosAgrupados(unittest.TestCase):
    def setUp(self):
        self.db=sqlite3.connect(':memory:');self.db.execute('PRAGMA foreign_keys=ON')
        for m in MIGRACIONES: aplicar(self.db,m)
        self.db.executemany("INSERT INTO negocio_productos VALUES(?,?)",[(901,'Equipo ficticio'),(902,'Otro equipo ficticio')])
        self.db.executemany("INSERT INTO negocio_lotes VALUES(?,?,?, ?,?,1000)",[(901,901,'Lote prueba',F,5),(902,902,'Lote prueba 2',F,1)])
        self.db.commit()
    def tearDown(self):self.db.close()
    def reserva(self,token,tipo,importe,huella=H):
        previo=self.db.execute('SELECT tipo,huella,venta_id FROM negocio_operaciones_pedido WHERE token=?',(token,)).fetchone()
        if previo:
            if previo[:2]!=(tipo,huella) or previo[2] is None:raise ValueError("operación distinta o incompleta")
            return False
        self.db.execute("INSERT INTO negocio_operaciones_pedido(token,tipo,huella,importe_cent,fecha,cuenta_id) VALUES(?,?,?,?,?,?)",(token,tipo,huella,importe,F,'catalogo_bold_bajo' if importe else None))
        return True
    def ingreso(self,id,cent):
        self.db.execute("INSERT INTO movimientos(id,tipo,fecha,registrado_ms,monto_cent,cuenta_destino_id,estado) VALUES(?,'ingreso',?,1,?,'catalogo_bold_bajo','completo')",(id,F,cent))
    def pedido(self,importe=1000,huella=H,segundo_lote=False,stock_insuf=False,existente=None):
        with self.db:
            if not self.reserva(T,'pedido',importe,huella):return
            self.db.execute("INSERT INTO negocio_ventas VALUES(901,'Pedido ficticio',?,3500)",(F,))
            self.db.execute("INSERT INTO negocio_salidas VALUES(901,901,?,2)",(F,))
            self.db.execute("INSERT INTO negocio_pedido_lineas VALUES(901,1,'lote:901','producto','Equipo ficticio',2,1000,901,901)")
            if segundo_lote:
                u=2 if stock_insuf else 1
                self.db.execute("INSERT INTO negocio_salidas VALUES(902,902,?,?)",(F,u))
                self.db.execute("INSERT INTO negocio_pedido_lineas VALUES(901,2,'lote:902','producto','Otro ficticio',?,1500,902,902)",(u,))
            else:self.db.execute("INSERT INTO negocio_pedido_lineas VALUES(901,2,'servicio:abc','servicio','Servicio ficticio',1,1500,NULL,NULL)")
            mov=existente or ('pago-inicial' if importe else None)
            if importe and not existente:self.ingreso(mov,importe)
            if importe:self.db.execute("INSERT INTO negocio_cobros VALUES(901,?,?)",(mov,importe))
            self.db.execute("INSERT INTO negocio_pedidos VALUES(901,?,'Cliente ficticio',2,?)",(T,mov))
            self.db.execute("UPDATE negocio_operaciones_pedido SET venta_id=901,movimiento_id=? WHERE token=?",(mov,T))
    def abono(self,token,importe,huella=H,existente=None):
        with self.db:
            if not self.reserva(token,'abono',importe,huella):return
            mov=existente or 'pago-'+token
            if not existente:self.ingreso(mov,importe)
            self.db.execute("INSERT INTO negocio_cobros VALUES(901,?,?)",(mov,importe))
            self.db.execute("UPDATE negocio_operaciones_pedido SET venta_id=901,movimiento_id=? WHERE token=?",(mov,token))
    def estado(self):
        return tuple(self.db.execute('SELECT COUNT(*) FROM '+x).fetchone()[0] for x in ('negocio_ventas','negocio_salidas','movimientos','negocio_cobros','negocio_pedidos','negocio_pedido_lineas','negocio_operaciones_pedido'))
    def test_pedido_mixto_un_ingreso_un_total_y_stock(self):
        self.pedido(3500)
        self.assertEqual(self.estado(),(1,1,1,1,1,2,1))
        self.assertEqual(self.db.execute('SELECT SUM(cent) FROM negocio_cobros_vigentes WHERE venta_id=901').fetchone(),(3500,))
        self.assertEqual(self.db.execute("SELECT SUM(unidades) FROM negocio_salidas WHERE lote_id=901").fetchone(),(2,))
        self.pedido(3500);self.assertEqual(self.estado(),(1,1,1,1,1,2,1))
        with self.assertRaises(ValueError):self.pedido(3500,'b'*64)
        self.assertEqual(self.estado(),(1,1,1,1,1,2,1))
    def test_pendiente_abonos_sin_nueva_salida_y_sin_duplicar(self):
        self.pedido(0);self.assertEqual(self.estado(),(1,1,0,0,1,2,1))
        with self.db:self.ingreso('ya-existe',1500)
        self.abono(A,1500,existente='ya-existe');self.assertEqual(self.estado(),(1,1,1,1,1,2,2))
        self.abono(B,2000);self.assertEqual(self.estado(),(1,1,2,2,1,2,3))
        self.abono(B,2000);self.assertEqual(self.estado(),(1,1,2,2,1,2,3))
        self.assertEqual(self.db.execute("SELECT SUM(cent) FROM negocio_cobros_vigentes").fetchone(),(3500,))
    def test_stock_insuficiente_revierte_todas_las_lineas_y_operacion(self):
        antes=self.estado()
        with self.assertRaises(sqlite3.IntegrityError):self.pedido(1000,segundo_lote=True,stock_insuf=True)
        self.assertEqual(antes,self.estado())
        self.pedido(3500,segundo_lote=True);self.assertEqual(self.estado(),(1,2,1,1,1,2,1))
    def test_sobrepago_y_cobro_fraccionado_revierte(self):
        self.pedido(1000);antes=self.estado()
        with self.assertRaises(sqlite3.IntegrityError):self.abono(A,2501)
        self.assertEqual(antes,self.estado())
        with self.db:self.ingreso('mayor',5000)
        antes=self.estado()
        with self.assertRaises(sqlite3.IntegrityError):self.abono(A,2000,existente='mayor')
        self.assertEqual(antes,self.estado())
    def test_cabecera_lineas_y_cobros_no_se_reescriben(self):
        self.pedido(1000)
        for sql in [
            "UPDATE negocio_pedidos SET cliente='Otro' WHERE venta_id=901",
            "UPDATE negocio_pedido_lineas SET cantidad=3 WHERE venta_id=901",
            "DELETE FROM negocio_pedido_lineas WHERE venta_id=901",
            "UPDATE negocio_ventas SET total_cent=1 WHERE id=901",
            "DELETE FROM negocio_cobros WHERE venta_id=901",
            "INSERT OR REPLACE INTO negocio_cobros VALUES(901,'pago-inicial',1000)",
            "DELETE FROM negocio_salidas WHERE id=901",
            "UPDATE negocio_operaciones_pedido SET huella='bbbb' WHERE venta_id=901"]:
            with self.assertRaises(sqlite3.IntegrityError):self.db.execute(sql)
        self.db.execute("UPDATE movimientos SET eliminado_ms=5 WHERE id='pago-inicial'")
        self.assertEqual(self.db.execute("SELECT COUNT(*) FROM negocio_cobros_vigentes").fetchone(),(0,))
        self.assertEqual(self.db.execute("SELECT COUNT(*) FROM negocio_pedidos").fetchone(),(1,))
        self.assertEqual([],self.db.execute("PRAGMA foreign_key_check").fetchall())
    def test_cabecera_mal_total_o_sin_reserva_rechaza(self):
        with self.db:
            self.db.execute("INSERT INTO negocio_ventas VALUES(901,'Pedido ficticio',?,3501)",(F,))
            self.db.execute("INSERT INTO negocio_pedido_lineas VALUES(901,1,'servicio:a','servicio','A',1,1000,NULL,NULL)")
            self.db.execute("INSERT INTO negocio_pedido_lineas VALUES(901,2,'servicio:b','servicio','B',1,2500,NULL,NULL)")
            self.reserva(T,'pedido',0)
            with self.assertRaises(sqlite3.IntegrityError):self.db.execute("INSERT INTO negocio_pedidos VALUES(901,?,'Cliente ficticio',2,NULL)",(T,))
            with self.assertRaises(sqlite3.IntegrityError):self.db.execute("INSERT INTO negocio_pedido_lineas VALUES(901,3,'servicio:a','servicio','A repetido',1,5,NULL,NULL)")
    def test_consulta_real_detecta_edicion_de_importe_fecha_y_cuenta(self):
        self.pedido(1000)
        source=(J/'NegocioLocal.java').read_text().split('static CobroPedido cobroPedido',1)[1].split('static ArrayList<MovimientoNegocio>',1)[0]
        literal=source.split('db.rawQuery(',1)[1].split(',id(p.ventaId))',1)[0]
        sql="".join(re.findall(r'"([^"]*)"',literal))
        def row():return self.db.execute(sql,('901',)).fetchone()
        r=row();self.assertEqual((r[4],r[5],r[6],r[7],r[8],r[9]),(1000,'catalogo_bold_bajo',1000,F,1000,'catalogo_bold_bajo'))
        self.db.execute("UPDATE movimientos SET monto_cent=1200 WHERE id='pago-inicial'")
        r=row();self.assertNotEqual(r[4],r[6])
        self.db.execute("UPDATE movimientos SET monto_cent=1000,cuenta_destino_id='catalogo_nequi_bajo' WHERE id='pago-inicial'")
        r=row();self.assertNotEqual(r[5],r[9])
        self.db.execute("UPDATE movimientos SET cuenta_destino_id='catalogo_bold_bajo',fecha='2026-12-28' WHERE id='pago-inicial'")
        r=row();self.assertNotEqual(r[2],r[7])
    def test_upgrade_no_cambia_registros_anteriores(self):
        with sqlite3.connect(':memory:') as db:
            for m in MIGRACIONES[:-1]:aplicar(db,m)
            db.execute("INSERT INTO negocio_ventas VALUES(111,'Anterior',?,1000)",(F,))
            db.execute("INSERT INTO negocio_comprobantes VALUES(111,?,'Cliente ficticio','Servicio previo','servicio',1,1000,NULL,NULL)",(A,))
            tablas=['negocio_ventas','negocio_comprobantes','negocio_productos','negocio_lotes','negocio_salidas','movimientos','negocio_cobros']
            antes={x:db.execute('SELECT * FROM '+x).fetchall() for x in tablas}
            aplicar(db,MIGRACIONES[-1])
            self.assertEqual(antes,{x:db.execute('SELECT * FROM '+x).fetchall() for x in tablas})
            self.assertEqual(db.execute("PRAGMA integrity_check").fetchone(),('ok',))
    def test_ruta_real_reserva_antes_mutar_y_un_ingreso_por_pago(self):
        r=(J/'Registro.java').read_text()
        m=r.split('static synchronized NegocioLocal.Pedido guardarPedidoAgrupado',1)[1].split('static synchronized NegocioLocal.Pedido guardarAbonoPedido',1)[0]
        self.assertLess(m.index('db.beginTransaction()'),m.index('reservarOperacionPedido'))
        self.assertLess(m.index('reservarOperacionPedido'),m.index('insertOrThrow("negocio_ventas"'))
        self.assertEqual(m.count('ingresoComprobante('),1)
        self.assertEqual(m.count('vincularIngresoComprobante('),1)
        self.assertLess(m.index('insertOrThrow("negocio_pedidos"'),m.index('finalizarOperacionPedido'))
        self.assertIn('finally{db.endTransaction();}',m)
        abono=r.split('static synchronized NegocioLocal.Pedido guardarAbonoPedido',1)[1].split('private static void validarModuloPedido',1)[0]
        self.assertNotIn('negocio_salidas',abono);self.assertIn('cobros.invalidados>0',abono)
        self.assertEqual(abono.count('ingresoComprobante('),1)
        n=(J/'NegocioLocal.java').read_text()
        self.assertIn('q.getLong(4)==q.getLong(6)&&q.getLong(4)==q.getLong(8)',n)
        self.assertIn('q.getString(2).equals(q.getString(7))&&cuenta.equals(q.getString(9))',n)
        ui=(J/'PedidoReviewUi.java').read_text()
        self.assertIn('Registro.guardarPedidoAgrupado',ui);self.assertIn('Historial de cobros vinculados (solo lectura)',ui)
        self.assertIn('No realiza transferencias ni emite una factura fiscal',ui)
        self.assertIn('new PedidoReviewUi(host,dialogo,mostrarMonto).detalle(pedido)',(J/'NegocioReviewUi.java').read_text())
