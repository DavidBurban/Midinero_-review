from pathlib import Path
import re
import sqlite3
import unittest

ROOT = Path(__file__).resolve().parents[2]
PKG = ROOT / "src/main/java/co/registro/movimientos"


class NavegacionLocalTest(unittest.TestCase):
    def test_historial_con_empates_paginas_y_mismo_total_mensual(self):
        db = sqlite3.connect(":memory:")
        db.executescript((ROOT / "database/migrations/001_inicial.sql").read_text())
        rows = [(f"x{i:03}", "gasto", f"2026-05-{i % 3 + 1:02}", i % 4, 10, "comisiones_banco", "efectivo", "parcial")
                for i in range(127)]
        rows += [("xlimite", "gasto", "2026-06-01", 9, 10, "", "efectivo", "parcial"),
                 ("xotra", "gasto", "2026-05-01", 11, 10, "", "otra", "parcial")]
        db.executemany("INSERT INTO movimientos(id,tipo,fecha,registrado_ms,monto_cent,categoria_id,cuenta_origen_id,estado)"
                       "VALUES(?,?,?,?,?,?,?,?)", rows)
        # Completar usando el mismo conjunto mensual; sin claves foráneas de catálogo ficticio.
        db.execute("UPDATE movimientos SET estado='completo' WHERE id LIKE 'x%'")
        filtros = " WHERE m.eliminado_ms IS NULL AND m.cuenta_origen_id=? AND m.fecha>=? AND m.fecha<?"
        base = ("efectivo", "2026-05-01", "2026-06-01")
        orden = " ORDER BY m.fecha DESC,m.registrado_ms DESC,m.id"
        cursor = (PKG / "NavegacionLocal.java").read_text().split("LIMITE_HISTORIAL =",1)[1].split(";",1)[0]
        cursor = "".join(re.findall(r'"([^"]+)"', cursor))
        select = "SELECT m.id,m.fecha,m.registrado_ms FROM movimientos m"
        esperado = db.execute(select + filtros + orden, base).fetchall()
        pagina = db.execute(select + filtros + orden + " LIMIT 51", base).fetchall()
        recibido = []
        while pagina:
            recibido += pagina[:50]
            if len(pagina) <= 50:
                break
            ident, fecha, marca = pagina[49]
            pagina = db.execute(select + filtros + cursor + orden + " LIMIT 51",
                                base + (fecha, fecha, marca, fecha, marca, ident)).fetchall()
        self.assertEqual(127, len(recibido))
        self.assertEqual(esperado, recibido)
        self.assertEqual(len(recibido), len({x[0] for x in recibido}))
        self.assertEqual(1270, db.execute("SELECT SUM(monto_cent) FROM movimientos m" + filtros, base).fetchone()[0])
        registro = (PKG / "Registro.java").read_text()
        self.assertIn("HISTORIAL_PAGINA + 1", registro)
        self.assertIn("SUM(monto_cent),0) FROM movimientos", registro)
        db.close()

    def test_compuertas_usan_solo_datos_y_trabajo_autorizados(self):
        inicio = (PKG / "Inicio.java").read_text()
        respaldo = (PKG / "Respaldo.java").read_text()
        refresh = (PKG / "WidgetsFinanzas.java").read_text()
        self.assertIn("NavegacionLocal.fechaEscrita", inicio)
        historial = inicio.split("private void historialCuenta", 1)[1].split("private Button botonMesHistorial", 1)[0]
        self.assertIn("Registro.paginaHistorialCuenta", historial)
        self.assertNotIn("Registro.listaCuenta", historial)
        self.assertIn("EspacioMiDinero.estimarCsv(vista)", inicio)
        self.assertLess(respaldo.index("EspacioMiDinero.tamanoRestaurar"), respaldo.index('File.createTempFile("mi-dinero-restaurar-'))
        self.assertIn("EspacioMiDinero.limitarRestauracion", respaldo)
        self.assertIn("EspacioMiDinero.exigir(copia.getParentFile()", respaldo)
        self.assertIn("postDelayed(iniciar, 250L)", refresh)
        self.assertIn("finalizado.finish()", refresh)
        self.assertNotIn("RespaldoSemanal", refresh)
