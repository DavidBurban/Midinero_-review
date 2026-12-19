import sqlite3
import unittest
from pathlib import Path
from test_integracion import aplicar, MIGRACIONES
SRC = Path(__file__).resolve().parents[2] / 'src/main/java/co/registro/movimientos'

class Organizacion(unittest.TestCase):
    def setUp(self):
        self.db = sqlite3.connect(':memory:')
        self.addCleanup(self.db.close)
        self.db.execute("PRAGMA foreign_keys=ON")
        for x in MIGRACIONES[:20]:
            aplicar(self.db, x)
        self.db.execute("INSERT INTO movimientos(id,tipo,fecha,registrado_ms,monto_cent,cuenta_destino_id,estado) "
                        "VALUES ('viejo','ingreso','2026-12-18',1,100000000,'catalogo_nequi_bajo','completo')")
        aplicar(self.db, MIGRACIONES[20])

    def test_backup_anterior_no_etiqueta_ni_cambia_ledger(self):
        self.assertEqual(self.db.execute("SELECT monto_cent,contexto_personal FROM movimientos WHERE id='viejo'").fetchone(),
                         (100000000, ''))
        self.assertEqual(self.db.execute("SELECT COUNT(*) FROM apartados_ingreso").fetchone(), (0,))
        self.assertEqual(self.db.execute("PRAGMA foreign_key_check").fetchall(), [])

    def test_reserva_edita_sin_movimientos(self):
        self.db.execute("INSERT INTO apartados_ingreso VALUES ('viejo','catalogo_nequi_bajo','Cuota',30000000)")
        with self.assertRaises(sqlite3.IntegrityError):
            self.db.execute("UPDATE apartados_ingreso SET monto_cent=100000001")
        with self.assertRaises(sqlite3.IntegrityError):
            self.db.execute("UPDATE movimientos SET monto_cent=20000000 WHERE id='viejo'")
        self.db.execute("UPDATE apartados_ingreso SET monto_cent=20000000")
        self.assertEqual(self.db.execute("SELECT SUM(monto_cent),COUNT(*) FROM movimientos").fetchone(), (100000000,1))
        self.db.execute("UPDATE movimientos SET eliminado_ms=2 WHERE id='viejo'")
        self.assertEqual(self.db.execute("SELECT a.monto_cent FROM movimientos m JOIN apartados_ingreso a "
                                         "ON a.movimiento_id=m.id WHERE m.eliminado_ms IS NULL").fetchall(), [])
        self.db.execute("UPDATE movimientos SET eliminado_ms=NULL WHERE id='viejo'")
        self.assertEqual(self.db.execute("SELECT monto_cent FROM apartados_ingreso").fetchone(), (20000000,))
        self.db.execute("DELETE FROM apartados_ingreso WHERE movimiento_id='viejo'")
        self.assertEqual(self.db.execute("SELECT monto_cent FROM movimientos").fetchone(), (100000000,))

    def test_transferencia_no_es_ingreso_apartable(self):
        self.db.execute("INSERT INTO movimientos(id,tipo,fecha,registrado_ms,monto_cent,cuenta_origen_id,cuenta_destino_id,estado)"
                        " VALUES ('t','transferencia','2026-12-18',2,10000000,'catalogo_nequi_bajo','catalogo_plata_especial','completo')")
        with self.assertRaises(sqlite3.IntegrityError):
            self.db.execute("INSERT INTO apartados_ingreso VALUES ('t','catalogo_plata_especial','No',100000)")
        self.db.execute("UPDATE movimientos SET contexto_personal='trabajo' WHERE id='t'")
        self.assertEqual(self.db.execute("SELECT monto_cent,cuenta_origen_id,cuenta_destino_id,contexto_personal "
                                         "FROM movimientos WHERE id='t'").fetchone(),
                         (10000000,'catalogo_nequi_bajo','catalogo_plata_especial','trabajo'))

    def test_ui_conciliacion_sin_escritura_y_escopado(self):
        inicio = (SRC / 'Inicio.java').read_text()
        metodo = inicio.split('    private void cuadrarSaldo(String id)',1)[1].split('    private void conciliarCuenta',1)[0]
        self.assertIn('Registro.recientesParaCuadrar',metodo)
        for e in ('Registro.conciliar','Registro.guardar','Registro.editar'):
            self.assertNotIn(e,metodo)
        self.assertIn('if (esReview()) enlaceAjustes(actividad, "Cuadrar saldo"',inicio)
