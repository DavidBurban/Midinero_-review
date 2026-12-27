import sqlite3, json, unittest
from pathlib import Path
from test_integracion import aplicar,MIGRACIONES
R=Path(__file__).resolve().parents[2]; J=R/'src/main/java/co/registro/movimientos'
class VistaImportacionSaldos(unittest.TestCase):
    def test_ruta_real_comprueba_saldo_y_campos_antes_commit(self):
        s=(J/'IntercambioLocal.java').read_text()
        metodo=s.split('static Vista aplicar(Context c,Vista previa)',1)[1].split('private static String buscarBanco',1)[0]
        self.assertLess(metodo.index('db.beginTransaction()'),metodo.index('plan(db,a,previa.doc'))
        self.assertLess(metodo.index('!actual.mismaVista(previa)'),metodo.index('insertarCuenta'))
        self.assertLess(metodo.index('insertarMovimiento'),metodo.index('actual.saldos.comprobarResultado'))
        self.assertLess(metodo.index('actual.saldos.comprobarResultado'),metodo.index('db.setTransactionSuccessful()'))
        self.assertLess(metodo.index('!cuenta.equals(despues.cuentas.get'),metodo.index('db.setTransactionSuccessful()'))
        self.assertLess(metodo.index('!movimiento.equals(despues.movs.get'),metodo.index('db.setTransactionSuccessful()'))
        self.assertIn('finally{db.endTransaction();}',metodo)
        self.assertIn('huella.equals(v.huella)&&saldos.equals(v.saldos)',s)
        self.assertIn('cerrados.contains(s(m,"fecha").substring(0,7))',s)
        self.assertIn('saldo inicial de una cuenta nueva afecta un mes cerrado',s)
        self.assertIn('IntercambioImportacionSaldos.resumen(previa.doc,previa.saldos)',(J/'Inicio.java').read_text())
    def test_sqlite_rollback_si_el_saldo_final_no_es_el_preview(self):
        with sqlite3.connect(':memory:') as db:
            db.execute('PRAGMA foreign_keys=ON')
            for m in MIGRACIONES:aplicar(db,m)
            cuenta='catalogo_nequi_bajo'
            db.execute("INSERT INTO cuentas_saldo_inicial VALUES (?,?,?)",(cuenta,'2026-12-01',100000))
            db.execute("INSERT INTO movimientos(id,tipo,fecha,registrado_ms,monto_cent,cuenta_origen_id,estado) VALUES('previo','gasto','2026-12-16',1,5000,?,'completo')",(cuenta,));db.commit()
            saldo=lambda:db.execute("SELECT i.monto_cent+COALESCE((SELECT SUM(a.monto_cent) FROM apuntes_de_cuenta a WHERE a.cuenta_id=i.cuenta_id AND a.fecha<='2026-12-27' AND a.fecha>=i.fecha),0) FROM cuentas_saldo_inicial i WHERE cuenta_id=?",(cuenta,)).fetchone()[0]
            self.assertEqual(saldo(),95000)
            antes=db.execute('SELECT * FROM movimientos').fetchall()
            with self.assertRaises(ValueError):
                with db:
                    db.execute("INSERT INTO movimientos(id,tipo,fecha,registrado_ms,monto_cent,cuenta_destino_id,estado) VALUES('nuevo','ingreso','2026-12-18',1,50000,?,'completo')",(cuenta,))
                    if saldo()!=144999:raise ValueError("cancelar por discrepancia")
            self.assertEqual(saldo(),95000)
            self.assertEqual(antes,db.execute('SELECT * FROM movimientos').fetchall())
            with db:
                db.execute("INSERT INTO movimientos(id,tipo,fecha,registrado_ms,monto_cent,cuenta_destino_id,estado) VALUES('nuevo','ingreso','2026-12-18',1,50000,?,'completo')",(cuenta,))
                self.assertEqual(saldo(),145000)
            self.assertEqual(saldo(),145000)
