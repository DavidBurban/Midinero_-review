import json
import sqlite3
import unittest
from pathlib import Path
from test_integracion import MIGRACIONES, aplicar
R=Path(__file__).resolve().parents[2]
P=R/'src/main/java/co/registro/movimientos'
F=json.loads((R/'database/tests/fixtures/intercambio-v1.json').read_text())

class IntercambioPortable(unittest.TestCase):
    def setUp(self):
        self.db=sqlite3.connect(':memory:')
        self.db.execute('PRAGMA foreign_keys=ON')
        for m in MIGRACIONES: aplicar(self.db,m)
        self.db.commit()
    def tearDown(self): self.db.close()
    def importar(self,documento):
        # Ejercicio sintético de las mismas tablas, claves y transacción del adaptador Android.
        with self.db:
            for c in documento['cuentas']:
                id=c['id']; previo=self.db.execute('SELECT id FROM cuentas WHERE id=?',(id,)).fetchone()
                if previo:
                    actual=self.db.execute('SELECT nombre,titular FROM (SELECT x.nombre,c.nombre_titular AS titular FROM intercambio_cuentas_meta x JOIN cuentas c ON c.id=x.cuenta_id WHERE c.id=?)',(id,)).fetchone()
                    if actual!=(c['nombre'],c['titular']):raise ValueError('Cuenta distinta')
                    continue
                b='fx-banco-'+id; t='fx-tipo-'+id
                self.db.execute('INSERT INTO bancos(id,nombre) VALUES(?,?)',(b,c['entidad']+' ficticia'))
                self.db.execute('INSERT INTO tipos_cuenta(id,banco_id,nombre) VALUES(?,?,?)',(t,b,c['tipo']))
                self.db.execute('INSERT INTO cuentas(id,tipo_id,nombre,activa,nombre_titular) VALUES(?,?,?,?,?)',(id,t,c['nombre'],int(c['activa']),c['titular']))
                fecha=c['fechaSaldoInicial'] or ('0001-01-01' if c['saldoInicialCent'] else None)
                if fecha:self.db.execute('INSERT INTO cuentas_saldo_inicial VALUES(?,?,?)',(id,fecha,c['saldoInicialCent']))
                self.db.execute('INSERT INTO intercambio_cuentas_meta VALUES(?,?,?,?,?,?,?,?,?,?,?)',(id,c['nombre'],c['entidad'],c['tipo'],c['uso'],c['nombre'],c['entidad']+' ficticia',c['tipo'],c['saldoInicialCent'],fecha,c['fechaSaldoInicial']))
            for m in documento['movimientos']:
                estado={'confirmado':'completo','pendiente':'parcial','por_confirmar':'por_confirmar'}[m['estado']]
                payload=(m['fecha'],m['tipo'],m['importeCent'],m['origenId'],m['destinoId'],estado)
                previa=self.db.execute('SELECT fecha,tipo,monto_cent,cuenta_origen_id,cuenta_destino_id,estado FROM movimientos WHERE id=?',(m['id'],)).fetchone()
                if previa:
                    if previa!=payload:raise ValueError('Movimiento distinto')
                    continue
                self.db.execute('INSERT INTO movimientos(id,fecha,tipo,monto_cent,cuenta_origen_id,cuenta_destino_id,estado,registrado_ms,motivo,medio_legacy,contexto_personal,canal_legacy) VALUES(?,?,?,?,?,?,?,1,?,?,?,?)',(m['id'],*payload,m['concepto'],m['medio'],m['contexto'],'Intercambio'))
    def saldos(self):
        return dict(self.db.execute("SELECT si.cuenta_id,si.monto_cent+COALESCE((SELECT SUM(a.monto_cent) FROM apuntes_de_cuenta a WHERE a.cuenta_id=si.cuenta_id AND a.fecha>=si.fecha),0) FROM cuentas_saldo_inicial si WHERE si.cuenta_id LIKE 'fixture-%'"))
    def test_roundtrip_filas_y_saldos(self):
        self.importar(F);self.importar(F)
        self.assertEqual({'fixture-efectivo':115000,'fixture-ahorro':330000},self.saldos())
        self.assertEqual(4,self.db.execute("SELECT COUNT(*) FROM movimientos WHERE id LIKE 'fixture-%'").fetchone()[0])
        self.assertEqual('por_confirmar',self.db.execute("SELECT estado FROM movimientos WHERE id='fixture-pendiente'").fetchone()[0])
        self.assertEqual(('Titular ficticio','personal',None),self.db.execute("SELECT c.nombre_titular,x.uso,x.fecha_portable FROM cuentas c JOIN intercambio_cuentas_meta x ON x.cuenta_id=c.id WHERE c.id='fixture-efectivo'").fetchone())
        self.assertEqual([],self.db.execute('PRAGMA foreign_key_check').fetchall())
    def test_conflicto_no_reemplaza(self):
        self.importar(F)
        distinto=json.loads(json.dumps(F));distinto['movimientos'][0]['importeCent']+=1
        with self.assertRaises(ValueError):self.importar(distinto)
        self.assertEqual({'fixture-efectivo':115000,'fixture-ahorro':330000},self.saldos())
    def test_contrato_real_es_aditivo_y_previsualizado(self):
        s=(P/'IntercambioLocal.java').read_text()
        self.assertIn('db.beginTransaction()',s)
        self.assertIn('if(!actual.mismaCantidad(previa))',s)
        self.assertIn('!v.equals(c)',s)
        self.assertIn('!v.equals(m)',s)
        self.assertIn('if(!a.cuentas.containsKey',s)
        self.assertNotIn('db.delete(',s)
        self.assertNotIn('db.update(',s)
        self.assertIn('No se importará nada',s)
        self.assertIn('Vista previa · importar sin borrar',(P/'Inicio.java').read_text())
if __name__=='__main__':unittest.main()
