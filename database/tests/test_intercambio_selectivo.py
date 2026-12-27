import unittest, sqlite3, re
from test_integracion import aplicar, MIGRACIONES
from pathlib import Path
R=Path(__file__).resolve().parents[2]
J=R/'src/main/java/co/registro/movimientos'
class IntercambioSelectivo(unittest.TestCase):
    def test_seleccion_es_solo_lectura_y_vincula_comisiones(self):
        src=(J/'IntercambioLocal.java').read_text()
        self.assertIn('m.eliminado_ms,m.transferencia_id',src)
        self.assertIn('a.filas.add(new IntercambioSeleccion.Fila(movimiento,moneda,q.getString(13)))',src)
        plan=src.split('static IntercambioSeleccion.Plan prepararExportacion',1)[1].split('static Vista previsualizar',1)[0]
        for no in ('db.update','db.delete','insertOrThrow','execSQL','beginTransaction'):
            self.assertNotIn(no,plan)
        sel=(J/'IntercambioSeleccion.java').read_text()
        self.assertIn('for(String id:miembros)rechazo.put(id,GRUPO)',sel)
        self.assertIn('validarMovimiento(f.dato,cuentas)',sel)
        self.assertIn('escribir(doc)',sel)
        self.assertIn('no se ajustarán',sel.lower())
    def test_ui_preview_antes_de_escribir_y_vigencia(self):
        src=(J/'Inicio.java').read_text()
        self.assertIn('setMultiChoiceItems(nombres,marcas',src)
        self.assertIn('Vista previa · exportar ',src)
        self.assertIn('"Guardar JSON parcial"',src)
        self.assertIn('MiDinero-intercambio-"+(perfil==null?"":perfil+"-")+(plan.parcial()?"parcial-',src)
        proc=src.split('private void procesarIntercambio(',1)[1].split('private void confirmarIntercambio',1)[0]
        self.assertLess(proc.index('if(!preparada.mismo(actual))'),proc.index('openOutputStream'))
        self.assertIn('if(exportar && preparada==null)',proc)
        self.assertIn('intercambioExportacionPendiente=null',proc)
    def test_consulta_sql_real_expone_padre_comision_moneda_y_borrados_sin_mutar(self):
        src=(J/'IntercambioLocal.java').read_text()
        literal=src.split('db.rawQuery("SELECT m.id,m.tipo,m.estado,m.fecha,m.monto_cent,m.cuenta_origen_id,m.cuenta_destino_id,"',1)[1].split(',null))',1)[0]
        sql="SELECT m.id,m.tipo,m.estado,m.fecha,m.monto_cent,m.cuenta_origen_id,m.cuenta_destino_id,"+"".join(re.findall(r'"([^"]*)"',literal))
        with sqlite3.connect(':memory:') as db:
            db.execute('PRAGMA foreign_keys=ON')
            for m in MIGRACIONES: aplicar(db,m)
            db.execute("""INSERT INTO movimientos(id,tipo,fecha,registrado_ms,monto_cent,cuenta_origen_id,cuenta_destino_id,estado)
                VALUES('tr','transferencia','2026-12-10',1,1000,'catalogo_nequi_bajo','catalogo_bold_ordinario','completo')""")
            db.execute("""INSERT INTO movimientos(id,tipo,fecha,registrado_ms,monto_cent,cuenta_origen_id,estado,transferencia_id)
                VALUES('fee','gasto','2026-12-10',2,30,'catalogo_nequi_bajo','completo','tr')""")
            db.execute("""INSERT INTO movimientos(id,tipo,fecha,registrado_ms,monto_cent,estado,eliminado_ms)
                VALUES('deleted','gasto','2026-12-11',3,50,'parcial',4)""")
            db.execute("INSERT INTO monedas_movimientos VALUES ('fee','USD')")
            db.commit()
            antes=db.execute('SELECT * FROM movimientos ORDER BY id').fetchall()
            result={r[0]:r for r in db.execute(sql)}
            self.assertEqual(result['tr'][5:7],('catalogo_nequi_bajo','catalogo_bold_ordinario'))
            self.assertEqual(result['fee'][11:14],('USD',None,'tr'))
            self.assertEqual(result['deleted'][12],4)
            self.assertEqual(antes,db.execute('SELECT * FROM movimientos ORDER BY id').fetchall())
            self.assertEqual(db.execute('PRAGMA integrity_check').fetchone(),('ok',))
