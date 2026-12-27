import sqlite3
import unittest

from test_integracion import MIGRACIONES, aplicar


class TrazabilidadReviewTest(unittest.TestCase):
    def setUp(self):
        self.db = sqlite3.connect(":memory:")
        self.addCleanup(self.db.close)
        self.db.execute("PRAGMA foreign_keys=ON")
        for sql in MIGRACIONES:
            if int(sql.name[:3]) < 23:
                aplicar(self.db, sql)
        self.movimiento("aut", "parcial", 5_000_000)
        self.movimiento("cargo", "completo", 4_950_000, fecha="2027-02-13")
        self.movimiento("otra", "completo", 4_800_000, cuenta="catalogo_bold_bajo")
        self.movimiento("moneda-distinta", "completo", 4_950_000)
        self.db.execute("INSERT INTO monedas_movimientos VALUES('moneda-distinta','USD')")
        self.movimiento("segundo", "por_confirmar", 4_950_000)
        antes = self.apuntes()
        trazabilidad = next(sql for sql in MIGRACIONES if sql.name.startswith("023_"))
        aplicar(self.db, trazabilidad)
        aplicar(self.db, trazabilidad)
        self.assertEqual(self.apuntes(), antes)

    def movimiento(self, id_, estado, monto, cuenta="catalogo_nequi_bajo", fecha="2027-02-10"):
        self.db.execute("""INSERT INTO movimientos(id,tipo,fecha,registrado_ms,monto_cent,
            cuenta_origen_id,estado) VALUES (?,'gasto',?,1,?,?,?)""", (id_,fecha,monto,cuenta,estado))

    def apuntes(self):
        return self.db.execute("SELECT cuenta_id,fecha,monto_cent FROM apuntes_de_cuenta ORDER BY 1,2,3").fetchall()

    def test_autorizacion_y_cargo_confirmado_no_duplican_ni_fusionan(self):
        antes = self.apuntes()
        self.db.execute("INSERT INTO autorizaciones_tarjeta VALUES('aut',1)")
        self.assertRaises(sqlite3.IntegrityError, self.db.execute,
                          "INSERT INTO autorizaciones_tarjeta VALUES('cargo',1)")
        self.assertRaises(sqlite3.IntegrityError, self.db.execute,
                          "UPDATE movimientos SET estado='completo' WHERE id='aut'")
        for id_ in ("otra","moneda-distinta","segundo"):
            self.assertRaises(sqlite3.IntegrityError, self.db.execute,
                "INSERT INTO cargos_autorizados VALUES('aut',?,2)", (id_,))
        self.db.execute("INSERT INTO cargos_autorizados VALUES('aut','cargo',2)")
        self.db.execute("INSERT INTO autorizaciones_tarjeta VALUES('segundo',3)")
        self.assertRaises(sqlite3.IntegrityError, self.db.execute,
                          "INSERT INTO cargos_autorizados VALUES('segundo','cargo',4)")
        self.assertRaises(sqlite3.IntegrityError, self.db.execute,
                          "DELETE FROM autorizaciones_tarjeta WHERE movimiento_id='aut'")
        self.assertEqual(self.apuntes(), antes)
        self.assertEqual(self.db.execute("SELECT id,estado FROM movimientos WHERE id IN ('aut','cargo') ORDER BY 1").fetchall(),
                         [("aut","parcial"),("cargo","completo")])
        self.assertEqual(self.db.execute("SELECT autorizacion_id,cargo_id FROM cargos_autorizados").fetchall(),
                         [("aut","cargo")])

    def test_fechas_opcionales_no_reemplazan_fecha_contable(self):
        antes = self.apuntes()
        self.db.execute("INSERT INTO fechas_comerciales VALUES('cargo','2027-02-09','2027-02-12')")
        self.assertEqual(self.db.execute("SELECT fecha FROM movimientos WHERE id='cargo'").fetchone(), ("2027-02-13",))
        self.assertRaises(sqlite3.IntegrityError, self.db.execute,
                          "INSERT INTO fechas_comerciales VALUES('aut','2027-03-01','2027-02-25')")
        self.assertEqual(self.apuntes(), antes)

    def test_historial_guarda_conteos_no_datos_del_extracto(self):
        antes = self.apuntes()
        self.db.execute("INSERT INTO importaciones_resumen(fecha_ms,aceptados,rechazados,omitidos) VALUES(1,8,2,1)")
        self.assertEqual(self.db.execute("SELECT aceptados,rechazados,omitidos FROM importaciones_resumen").fetchone(), (8,2,1))
        self.assertEqual([x[1] for x in self.db.execute("PRAGMA table_info(importaciones_resumen)")],
                         ['id','fecha_ms','aceptados','rechazados','omitidos'])
        self.assertEqual(self.apuntes(), antes)
