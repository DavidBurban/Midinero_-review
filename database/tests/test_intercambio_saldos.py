import sqlite3, unittest
from pathlib import Path
from test_integracion import aplicar, MIGRACIONES
R=Path(__file__).resolve().parents[2]; J=R/'src/main/java/co/registro/movimientos'
class VistaSaldoIntercambio(unittest.TestCase):
    def test_usa_mismo_corte_y_consulta_real_de_saldo_local(self):
        src=(J/'IntercambioLocal.java').read_text()
        m=src.split('static IntercambioSeleccion.Plan prepararExportacion',1)[1].split('static Vista previsualizar',1)[0]
        self.assertIn('LocalDate.now(Registro.BOGOTA)',m)
        self.assertIn('CuentasLocales.saldos(db,corte)',m)
        self.assertIn('seleccion.contains(saldo.id)&&"COP".equals(saldo.moneda)&&!saldo.credito',m)
        self.assertIn('p.conSaldos(locales,corte)',m)
        for no in ('db.update','db.delete','insertOrThrow','execSQL','beginTransaction'):
            self.assertNotIn(no,m)
        sel=(J/'IntercambioSeleccion.java').read_text()
        self.assertIn('Objects.equals(saldos,p.saldos)',sel)
        self.assertIn('limiteApple(cuentas.size(),movs.size())',sel)
        self.assertIn('cuentas>5000||movimientos>50000',sel)
        self.assertIn('no saldos bancarios verificados',sel)
        self.assertIn('no crea cobro, ajuste ni transferencia',sel)
    def test_vista_sqlite_confirmados_corte_excluye_pendientes_futuros(self):
        with sqlite3.connect(':memory:') as db:
            for m in MIGRACIONES: aplicar(db,m)
            cuenta='catalogo_nequi_bajo'
            db.execute("INSERT INTO cuentas_saldo_inicial VALUES (?,?,?)",(cuenta,'2026-12-01',100000))
            db.executemany("""INSERT INTO movimientos(id,tipo,fecha,registrado_ms,monto_cent,cuenta_origen_id,cuenta_destino_id,estado)
                VALUES (?, ?, ?, 1, ?, ?, ?, ?)""",[
                ('gasto','gasto','2026-12-16',5000,cuenta,None,'completo'),
                ('pend','gasto','2026-12-18',1250,cuenta,None,'por_confirmar'),
                ('fut','ingreso','2027-01-05',3000,None,cuenta,'completo'),
                ('mov_anterior','ingreso','2026-11-09',7500,None,cuenta,'completo'),
            ])
            # Misma fórmula de CuentasLocales.saldos, sobre su vista SQL real.
            sql="""SELECT i.monto_cent+COALESCE((SELECT SUM(a.monto_cent) FROM apuntes_de_cuenta a
                WHERE a.cuenta_id=i.cuenta_id AND a.fecha<=? AND a.fecha>=i.fecha),0)
                FROM cuentas_saldo_inicial i WHERE cuenta_id=?"""
            self.assertEqual(db.execute(sql,('2026-12-27',cuenta)).fetchone(),(95000,))
            self.assertEqual(db.execute(sql,('2027-01-10',cuenta)).fetchone(),(98000,))
            self.assertEqual(db.execute('SELECT COUNT(*) FROM movimientos').fetchone(),(4,))
