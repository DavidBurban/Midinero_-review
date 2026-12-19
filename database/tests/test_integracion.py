import json
import re
import sqlite3
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
JAVA = (ROOT / "src/main/java/co/registro/movimientos/Registro.java").read_text()
MIGRACIONES = sorted((ROOT / "database/migrations").glob("*.sql"))


def consulta(nombre):
    metodo = JAVA.split(nombre + "(Context contexto, YearMonth mes", 1)[1]
    expresion = metodo.split("String sql =", 1)[1].split(";", 1)[0]
    return "".join(json.loads(x) for x in re.findall(r'"(?:[^"\\]|\\.)*"', expresion))


def aplicar(db, archivo):
    if archivo.name.startswith("013_") and not any(
            columna[1] == "nombre_titular" for columna in db.execute("PRAGMA table_info(cuentas)")):
        db.execute("ALTER TABLE cuentas ADD COLUMN nombre_titular TEXT NOT NULL DEFAULT ''")
    if archivo.name.startswith("021_") and not any(
            col[1] == "contexto_personal" for col in db.execute("PRAGMA table_info(movimientos)")):
        db.execute("ALTER TABLE movimientos ADD COLUMN contexto_personal TEXT NOT NULL DEFAULT '' "
                   "CHECK (contexto_personal IN ('','trabajo','personal'))")
    db.executescript(archivo.read_text())


class IntegracionEscritorio(unittest.TestCase):
    def setUp(self):
        self.db = sqlite3.connect(":memory:")
        self.addCleanup(self.db.close)
        self.db.execute("PRAGMA foreign_keys=ON")
        for _ in range(2):
            for sql in MIGRACIONES:
                aplicar(self.db, sql)
        self.db.execute("PRAGMA application_id=1296904248")
        self.db.execute(f"PRAGMA user_version={len(MIGRACIONES)}")

    def movimiento(self, id_, tipo, monto, *, estado="completo", fecha="2026-11-15",
                   transferencia=None, eliminado=None):
        origen = None if tipo == "ingreso" else "catalogo_nequi_bajo"
        destino = None if tipo == "gasto" else "catalogo_bold_bajo"
        self.db.execute(
            """INSERT INTO movimientos (id,tipo,fecha,registrado_ms,monto_cent,
               cuenta_origen_id,cuenta_destino_id,categoria_id,estado,transferencia_id,eliminado_ms)
               VALUES (?,?,?,1,?,?,?,?,?,?,?)""",
            (id_, tipo, fecha, monto, origen, destino, "mercado", estado, transferencia, eliminado),
        )

    def test_018_catalogo_amplia_sin_renombrar_ni_duplicar_categorias(self):
        with sqlite3.connect(":memory:") as db:
            db.execute("PRAGMA foreign_keys=ON")
            for archivo in MIGRACIONES[:17]:
                aplicar(db, archivo)
            db.execute("UPDATE categorias SET nombre='Mi sueldo' WHERE id='salario'")
            db.execute("INSERT INTO categorias VALUES ('cat_usuario','adelanto de sueldo')")
            db.execute("""INSERT INTO movimientos(id,tipo,fecha,registrado_ms,monto_cent,estado,categoria_id)
                         VALUES ('anterior','ingreso','2027-01-07',1,900000,'parcial','cat_usuario')""")
            db.execute("INSERT INTO presupuestos VALUES ('mercado','2027-01',300000)")
            antes = db.execute("SELECT * FROM movimientos").fetchall()
            for _ in range(2):
                aplicar(db, MIGRACIONES[17])
            self.assertEqual(db.execute("SELECT * FROM movimientos").fetchall(), antes)
            self.assertEqual(db.execute("SELECT nombre FROM categorias WHERE id='salario'").fetchone(), ("Mi sueldo",))
            self.assertEqual(db.execute("SELECT COUNT(*) FROM categorias WHERE nombre='Adelanto de sueldo' COLLATE NOCASE").fetchone(), (1,))
            self.assertEqual(db.execute("SELECT categoria_id,tipo FROM categorias_clasificacion WHERE codigo='adelanto_salario'").fetchone(),
                             ("cat_usuario", "ingreso"))
            self.assertEqual(db.execute("SELECT * FROM presupuestos").fetchall(), [('mercado', '2027-01', 300000)])
            self.assertGreaterEqual(db.execute("SELECT COUNT(*) FROM categorias WHERE id IS NOT NULL").fetchone()[0], 80)
            self.assertEqual(db.execute("PRAGMA foreign_key_check").fetchall(), [])

    def test_017_listas_no_duplican_ni_borran_movimientos(self):
        with sqlite3.connect(":memory:") as db:
            db.execute("PRAGMA foreign_keys=ON")
            for archivo in MIGRACIONES[:16]:
                aplicar(db, archivo)
            db.execute("""INSERT INTO movimientos(id,tipo,fecha,registrado_ms,monto_cent,estado)
                         VALUES ('gasto','gasto','2027-01-07',1,60000,'parcial')""")
            antes = db.execute("SELECT * FROM movimientos").fetchall()
            for _ in range(2):
                aplicar(db, MIGRACIONES[16])
            db.executemany("INSERT INTO listas_movimientos VALUES(?,?,?)",
                           [('viaje', 'Viaje', 'viaje'), ('familia', 'Familia', 'familia')])
            db.executemany("INSERT INTO movimientos_en_lista VALUES(?,'gasto')", [('viaje',), ('familia',)])
            with self.assertRaises(sqlite3.IntegrityError):
                db.execute("INSERT INTO movimientos_en_lista VALUES('viaje','gasto')")
            db.execute("DELETE FROM listas_movimientos WHERE id='viaje'")
            self.assertEqual(db.execute("SELECT * FROM movimientos").fetchall(), antes)
            self.assertEqual(db.execute("SELECT * FROM movimientos_en_lista").fetchall(), [('familia', 'gasto')])
            self.assertEqual(db.execute("PRAGMA foreign_key_check").fetchall(), [])

    def test_016_periodos_conservan_movimientos_y_presupuestos_mensuales(self):
        with sqlite3.connect(":memory:") as db:
            db.execute("PRAGMA foreign_keys=ON")
            for archivo in MIGRACIONES[:15]:
                aplicar(db, archivo)
            db.execute("INSERT INTO presupuestos VALUES ('mercado','2027-01',100000)")
            db.execute("""INSERT INTO movimientos(id,tipo,fecha,registrado_ms,monto_cent,estado)
                         VALUES('previo','gasto','2027-01-05',1,25000,'parcial')""")
            anteriores = db.execute("SELECT * FROM movimientos").fetchall()
            for _ in range(2):
                aplicar(db, MIGRACIONES[15])
            self.assertEqual(db.execute("SELECT * FROM movimientos").fetchall(), anteriores)
            self.assertEqual(db.execute("SELECT * FROM presupuestos").fetchall(), [('mercado', '2027-01', 100000)])
            db.execute("INSERT INTO reglas_presupuesto_periodico VALUES('SEMANAL','mercado','2027-01-04',30000,1)")
            db.execute("INSERT INTO reglas_presupuesto_periodico VALUES('QUINCENAL','mercado','2027-01-01',60000,0)")
            with self.assertRaises(sqlite3.IntegrityError):
                db.execute("INSERT INTO reglas_presupuesto_periodico VALUES('SEMANAL','mercado','2027-01-04',0,1)")
            self.assertEqual(db.execute("PRAGMA foreign_key_check").fetchall(), [])

    def test_015_migracion_idempotente_y_un_movimiento_por_fecha(self):
        with sqlite3.connect(":memory:") as db:
            db.execute("PRAGMA foreign_keys=ON")
            for archivo in MIGRACIONES[:14]:
                aplicar(db, archivo)
            db.executemany("""INSERT INTO movimientos
                (id,tipo,fecha,registrado_ms,monto_cent,estado)
                VALUES (?, 'gasto', '2027-01-31', 1, 250000, 'parcial')""",
                [("original",), ("nuevo",)])
            previos = db.execute("SELECT * FROM movimientos ORDER BY id").fetchall()
            for _ in range(2):
                aplicar(db, MIGRACIONES[14])
            self.assertEqual(db.execute("SELECT * FROM movimientos ORDER BY id").fetchall(), previos)
            db.execute("""INSERT INTO recurrencias
                (id,origen_id,nombre,tipo,monto_cent,moneda,frecuencia,inicio)
                VALUES ('regla','original','Internet','gasto',250000,'COP','MENSUAL','2027-01-31')""")
            db.execute("INSERT INTO ocurrencias_recurrentes VALUES('regla','2027-02-28','nuevo')")
            with self.assertRaises(sqlite3.IntegrityError):
                db.execute("INSERT INTO ocurrencias_recurrentes VALUES('regla','2027-02-28','original')")
            self.assertEqual(db.execute("PRAGMA foreign_key_check").fetchall(), [])

    def test_013_reconoce_vigencia_y_fija_titular_del_debito(self):
        propia = "catalogo_bancolombia_ahorros"
        madre = "catalogo_bancolombia_corriente"
        pareja = "catalogo_bold_ordinario"
        dia = "2026-11-03"
        for cuenta, titular in ((propia, ""), (madre, "persona:mama"), (pareja, "persona:pareja")):
            self.db.execute("INSERT INTO titularidad_cuenta VALUES (?, ?, ?)", (cuenta, dia, titular))
            self.db.execute("INSERT INTO gmf_cuentas_350 VALUES (?, ?, NULL)", (cuenta, dia))
        for i, cuenta in enumerate((propia, madre, pareja), 1):
            self.db.execute("""INSERT INTO movimientos(id,tipo,fecha,registrado_ms,monto_cent,cuenta_origen_id,estado)
                             VALUES (?,'gasto',?,1,?,?,'completo')""", (str(i), dia, 1000 * i, cuenta))
        self.db.execute("UPDATE titularidad_cuenta SET titular_clave='' WHERE cuenta_id=?", (madre,))
        aplicar(self.db, MIGRACIONES[12])
        sql = self.sql_debitos("acumuladoGmfLocal")
        for i, titular in enumerate(("", "persona:mama", "persona:pareja"), 1):
            self.assertEqual(self.db.execute(sql, ("2026-11-01", dia, "", titular)).fetchone(), (1000 * i,))
        self.assertEqual(self.db.execute("PRAGMA foreign_key_check").fetchall(), [])

    def test_65_independiente_por_titular_y_tope_operativo_por_cuenta(self):
        propia = "catalogo_nequi_bajo"
        otra_propia = "catalogo_bold_bajo"
        madre = "cuenta_baja_madre"
        dia = "2026-11-03"
        self.db.execute("INSERT INTO cuentas(id,tipo_id,nombre) SELECT ?,tipo_id,'Cuenta de Mamá' FROM cuentas WHERE id=?",
                        (madre, propia))
        self.db.execute("INSERT INTO naturalezas_cuenta VALUES (?, ?, 'DEPOSITO_BAJO_MONTO')", (madre, dia))
        self.db.execute("INSERT INTO titularidad_cuenta VALUES (?, ?, 'persona:mama')", (madre, dia))
        for i, cuenta in enumerate((propia, otra_propia, madre), 1):
            self.db.execute("""INSERT INTO movimientos(id,tipo,fecha,registrado_ms,monto_cent,cuenta_origen_id,estado)
                             VALUES (?,'gasto',?,1,?,?,'parcial')""", (str(i), dia, 100 * i, cuenta))
            self.db.execute("UPDATE movimientos SET estado='completo' WHERE id=?", (str(i),))
        ultimos = ("2026-11-01", dia, "", "")
        consulta_titular = self.sql_debitos("debitosBajoMonto", por_titular=True)
        self.assertEqual(self.db.execute(consulta_titular, ("", *ultimos)).fetchone(), (300,))
        self.assertEqual(self.db.execute(consulta_titular, ("persona:mama", *ultimos)).fetchone(), (300,))
        self.assertEqual(self.db.execute(self.sql_debitos("debitosBajoMonto"),
                                         (propia, *ultimos)).fetchone(), (100,))

    def test_promocion_estable_4_a_13_conserva_datos(self):
        with sqlite3.connect(":memory:") as anterior:
            anterior.execute("PRAGMA foreign_keys=ON")
            congeladas = sorted((ROOT / "src/estable/congelado/database/migrations").glob("*.sql"))
            self.assertEqual(len(congeladas), 4)
            for archivo in congeladas:
                aplicar(anterior, archivo)
            anterior.execute("""INSERT INTO movimientos(id,tipo,fecha,registrado_ms,monto_cent,cuenta_origen_id,motivo,estado)
                              VALUES('legado','gasto','2026-11-03',1,240500,'catalogo_nequi_bajo','Taxi','completo')""")
            anterior.execute("INSERT INTO preferencias VALUES ('mia', 'valor histórico')")
            for archivo in MIGRACIONES[4:]:
                aplicar(anterior, archivo)
            self.assertEqual(anterior.execute("SELECT motivo,monto_cent FROM movimientos WHERE id='legado'").fetchone(),
                             ("Taxi", 240500))
            self.assertEqual(anterior.execute("SELECT titular_clave FROM titularidad_movimiento_gmf").fetchall(), [("",)])
            self.assertEqual(anterior.execute("SELECT valor FROM preferencias WHERE clave='mia'").fetchone(),
                             ("valor histórico",))
            self.assertEqual(anterior.execute("PRAGMA integrity_check").fetchall(), [("ok",)])
            self.assertEqual(anterior.execute("PRAGMA foreign_key_check").fetchall(), [])

    def test_etiquetas_migran_desde_13_y_no_alteran_movimientos(self):
        c = sqlite3.connect(":memory:")
        self.addCleanup(c.close)
        c.execute("PRAGMA foreign_keys=ON")
        for archivo in MIGRACIONES[:13]:
            aplicar(c, archivo)
        c.execute("""INSERT INTO movimientos(id,tipo,fecha,registrado_ms,monto_cent,cuenta_origen_id,estado)
            VALUES('gasto-viejo','gasto','2026-11-03',1,240500,'catalogo_nequi_bajo','completo')""")
        antes = c.execute("SELECT * FROM movimientos").fetchall()
        for _ in range(2):
            aplicar(c, MIGRACIONES[13])
        c.execute("INSERT INTO etiquetas VALUES ('t1','Viaje','viaje')")
        c.execute("INSERT INTO etiquetas_movimiento VALUES ('gasto-viejo','t1')")
        with self.assertRaises(sqlite3.IntegrityError):
            c.execute("INSERT INTO etiquetas VALUES ('t2','VIAJE','viaje')")
        with self.assertRaises(sqlite3.IntegrityError):
            c.execute("INSERT INTO etiquetas_movimiento VALUES ('inexistente','t1')")
        c.execute("DELETE FROM etiquetas WHERE id='t1'")
        self.assertEqual(c.execute("SELECT * FROM etiquetas_movimiento").fetchall(), [])
        self.assertEqual(c.execute("SELECT * FROM movimientos").fetchall(), antes)
        self.assertEqual(c.execute("PRAGMA foreign_key_check").fetchall(), [])

    def test_migracion_011_conserva_movimientos_y_alcancias(self):
        self.movimiento("historico", "gasto", 12000)
        self.db.execute("INSERT INTO alcancias VALUES ('viaje','Viaje',500000,12000,'2027-12-15','✈','COP')")
        self.db.executescript(MIGRACIONES[10].read_text())
        self.assertEqual(self.db.execute("SELECT monto_cent FROM movimientos WHERE id='historico'").fetchone(), (12000,))
        self.assertEqual(self.db.execute("SELECT guardado_cent FROM alcancias WHERE id='viaje'").fetchone(), (12000,))
        self.assertEqual(self.db.execute("PRAGMA foreign_key_check").fetchall(), [])
        with self.assertRaises(sqlite3.IntegrityError):
            self.db.execute("UPDATE alcancias SET objetivo_cent=0")

    def test_uvt_2027_migra_con_vigencia_y_respeta_valores_anteriores(self):
        base = sqlite3.connect(":memory:")
        self.addCleanup(base.close)
        base.execute("PRAGMA foreign_keys=ON")
        for sql in MIGRACIONES[:11]:
            base.executescript(sql.read_text())
        base.execute("INSERT INTO uvt_configurada VALUES (2027,56000)")
        base.execute("""INSERT INTO movimientos(id,tipo,fecha,registrado_ms,monto_cent,cuenta_origen_id,estado)
            VALUES('uvt-historico','gasto','2026-12-31',1,10000,'catalogo_nequi_bajo','completo')""")
        base.execute("""INSERT INTO snapshots_gmf(movimiento_id,anio,uvt_id,uvt_cent,tope_cent,impuesto_cent,estado,es_estimacion)
            VALUES('uvt-historico',2026,'dian_2026',5237400,1833090000,0,'exento',1)""")
        for _ in range(2):
            base.executescript(MIGRACIONES[11].read_text())
        consulta = "SELECT valor_cent,fuente FROM uvt WHERE desde<=? AND hasta>? AND verificada=1"
        self.assertEqual(base.execute(consulta, ("2026-12-31",) * 2).fetchone(),
                         (5237400, "Resolución DIAN 000238 de 2025"))
        vigente = (5567300, "DIAN 2027 (proyecto 25-nov-2026)")
        self.assertEqual(base.execute(consulta, ("2027-01-01",) * 2).fetchone(), vigente)
        self.assertEqual(self.db.execute(consulta, ("2027-12-31",) * 2).fetchone(), vigente)
        self.assertIsNone(base.execute(consulta, ("2028-01-01",) * 2).fetchone())
        self.assertEqual(base.execute("SELECT valor_pesos FROM uvt_configurada WHERE anio=2027").fetchone(), (56000,))
        self.assertEqual(base.execute("SELECT uvt_cent,tope_cent FROM snapshots_gmf").fetchone(), (5237400, 1833090000))
        self.assertEqual(base.execute("PRAGMA foreign_key_check").fetchall(), [])

    def test_balance_reportes_y_comision(self):
        self.movimiento("ingreso", "ingreso", 15_000_000)
        self.movimiento("gasto", "gasto", 1_000_000)
        self.movimiento("transferencia", "transferencia", 10_000_000)
        self.movimiento("comision", "gasto", 40_000, transferencia="transferencia")
        self.movimiento("borrador", "gasto", 9_000_000, estado="parcial")
        self.movimiento("borrado", "gasto", 8_000_000, eliminado=1)
        self.movimiento("otro-mes", "gasto", 7_000_000, fecha="2026-12-01")
        fechas = ("2026-11-01", "2026-12-01", "COP")
        self.assertEqual(self.db.execute(consulta("resumenMensual"), fechas).fetchone(),
                         (15_000_000, 1_040_000, 1))
        self.assertEqual(self.db.execute(consulta("gastosPorCategoria"), fechas).fetchall(),
                         [("Mercado", 1_040_000, 2)])
        self.db.execute("UPDATE movimientos SET estado='completo' WHERE id='borrador'")
        self.assertEqual(self.db.execute(consulta("resumenMensual"), fechas).fetchone(),
                         (15_000_000, 10_040_000, 0))

    def test_respaldo_sqlite_preserva_identidad_y_relaciones(self):
        self.movimiento("mov", "gasto", 250_000)
        self.db.commit()
        with sqlite3.connect(":memory:") as destino:
            self.db.backup(destino)
            self.assertEqual(destino.execute("PRAGMA user_version").fetchone(), (len(MIGRACIONES),))
            self.assertEqual(destino.execute("PRAGMA application_id").fetchone(), (0x4D4D3038,))
            self.assertEqual(destino.execute("PRAGMA integrity_check").fetchone(), ("ok",))
            self.assertEqual(destino.execute("PRAGMA foreign_key_check").fetchall(), [])
            self.assertEqual(destino.execute("SELECT id,monto_cent FROM movimientos").fetchone(),
                             ("mov", 250_000))

    def test_respaldo_conserva_los_fondos_sin_inventar_movimientos(self):
        fondos = {"personal": 200000, "ahorros": 300000, "negocio": 400000, "negocioActivo": False}
        self.db.execute("INSERT INTO preferencias(clave,valor) VALUES (?,?)",
                        ("patrimonio_local", json.dumps(fondos)))
        self.db.commit()
        with sqlite3.connect(":memory:") as copia:
            self.db.backup(copia)
            registro = copia.execute("SELECT valor FROM preferencias WHERE clave='patrimonio_local'").fetchone()
            self.assertEqual(json.loads(registro[0]), fondos)
            self.assertEqual(copia.execute("SELECT COUNT(*) FROM movimientos").fetchone(), (0,))
            self.assertEqual(copia.execute("PRAGMA user_version").fetchone(), (len(MIGRACIONES),))

    def test_saldos_traslado_consulta_historica_y_archivo(self):
        self.movimiento("traslado", "transferencia", 200_000)
        self.movimiento("cargo", "gasto", 2_000, transferencia="traslado")
        self.movimiento("borrador", "gasto", 8_000, estado="parcial")
        self.movimiento("borrado", "gasto", 15_000, eliminado=1)
        self.movimiento("futuro", "gasto", 9_000, fecha="2026-12-01")
        origen, destino = "catalogo_nequi_bajo", "catalogo_bold_bajo"
        self.db.execute("INSERT INTO cuentas_saldo_inicial VALUES (?,?,?)", (origen, "2026-11-01", 300_000))
        self.db.execute("UPDATE cuentas SET activa=0 WHERE id=?", (origen,))
        saldos = (ROOT / "src/main/java/co/registro/movimientos/CuentasLocales.java").read_text()
        sql = saldos.split("static ArrayList<Saldo> saldos", 1)[1].split("String sql =", 1)[1].split(";", 1)[0]
        catalogo = (ROOT / "src/main/java/co/registro/movimientos/CatalogoLocal.java").read_text()
        tipo_credito = catalogo.split("String TIPO_CREDITO_SQL =", 1)[1].split(";", 1)[0]
        sql = sql.replace("CatalogoLocal.TIPO_CREDITO_SQL", tipo_credito)
        for constante in ("NOMBRE", "MONEDA", "CATALOGO", "ORDEN"):
            valor = saldos.split("String " + constante + " =", 1)[1].split(";", 1)[0]
            sql = re.sub(r"\b" + constante + r"\b", "(" + valor + ")", sql)
        sql = "".join(json.loads(x) for x in re.findall(r'"(?:[^"\\]|\\.)*"', sql))
        def consultar(dia):
            return {fila[0]: fila for fila in self.db.execute(sql, (dia, dia))}
        self.assertEqual(consultar("2026-11-14")[origen][4], 300_000)
        corte = consultar("2026-11-15")
        self.assertEqual(corte[origen][3:5], (0, 98_000))
        self.assertEqual(corte[destino][4], 200_000)
        self.assertEqual(sum(fila[4] for fila in corte.values()), 298_000)
        self.assertEqual(consultar("2026-12-01")[origen][4], 89_000)
        self.assertEqual(self.db.execute(consulta("resumenMensual"), ("2026-11-01", "2026-12-01", "COP")).fetchone(),
                         (0, 2_000, 1))

    def test_migracion_007_conserva_traslados_y_respalda_bolsillos(self):
        with sqlite3.connect(":memory:") as anterior, sqlite3.connect(":memory:") as copia:
            anterior.execute("PRAGMA foreign_keys=ON")
            for sql in MIGRACIONES[:6]:
                anterior.executescript(sql.read_text())
            anterior.execute("""INSERT INTO movimientos
                (id,tipo,fecha,registrado_ms,monto_cent,cuenta_origen_id,cuenta_destino_id,estado)
                VALUES ('viejo','transferencia','2026-11-15',1,50000,'catalogo_nequi_bajo','catalogo_bold_bajo','completo')""")
            for _ in range(2):
                anterior.executescript(MIGRACIONES[6].read_text())
            cuenta = "catalogo_bold_bajo"
            anterior.execute("INSERT INTO cuentas_favoritas VALUES (1,?)", (cuenta,))
            with self.assertRaises(sqlite3.IntegrityError):
                anterior.execute("INSERT INTO cuentas_favoritas VALUES (6,'catalogo_nequi_bajo')")
            anterior.execute("INSERT INTO bolsillos_cuenta VALUES ('id',?,'Arriendo',30000)", (cuenta,))
            with self.assertRaises(sqlite3.IntegrityError):
                anterior.execute("INSERT INTO bolsillos_cuenta VALUES ('id2',?,'arriendo',3000)", (cuenta,))
            anterior.commit()
            anterior.backup(copia)
            self.assertEqual(copia.execute("PRAGMA foreign_key_check").fetchall(), [])
            self.assertEqual(copia.execute("SELECT monto_cent FROM apuntes_de_cuenta WHERE cuenta_id=?", (cuenta,)).fetchone(), (50000,))
            self.assertEqual(copia.execute("SELECT monto_cent FROM bolsillos_cuenta").fetchone(), (30000,))

    def sql_debitos(self, metodo, *, por_titular=False):
        expresion = JAVA.split("private static long " + metodo + "(", 1)[1].split("String sql =", 1)[1].split(";", 1)[0]
        politica = (ROOT / "src/main/java/co/registro/movimientos/PoliticaCuentas.java").read_text()
        expresion = expresion.replace('(porTitular ? PoliticaCuentas.TITULAR_DEBITO : "m.cuenta_origen_id")',
                                      "PoliticaCuentas.TITULAR_DEBITO" if por_titular else '"m.cuenta_origen_id"')
        for constante in ("NATURALEZA_EN_FECHA", "TITULAR_DEBITO"):
            valor = politica.split("String " + constante + " =", 1)[1].split(";", 1)[0]
            expresion = expresion.replace("PoliticaCuentas." + constante, valor)
        return "".join(json.loads(x) for x in re.findall(r'"(?:[^"\\]|\\.)*"', expresion))

    def test_gmf_local_suma_debitos_marcados_del_mes_hasta_la_fecha(self):
        self.db.execute("UPDATE naturalezas_cuenta SET naturaleza='DEPOSITO_ORDINARIO' WHERE cuenta_id='catalogo_nequi_bajo'")
        self.db.execute("INSERT INTO gmf_cuentas_350 VALUES ('catalogo_nequi_bajo','2026-11-03',NULL)")
        self.movimiento("previo_a_marca", "gasto", 30, fecha="2026-11-02")
        self.movimiento("gasto", "gasto", 10, fecha="2026-11-03")
        self.movimiento("traslado", "transferencia", 100, fecha="2026-11-05")
        self.movimiento("cargo", "gasto", 1, transferencia="traslado", fecha="2026-11-05")
        self.movimiento("pendiente", "gasto", 40, estado="parcial", fecha="2026-11-05")
        self.movimiento("futuro", "gasto", 50, fecha="2026-11-30")
        self.movimiento("moneda", "gasto", 60, fecha="2026-11-05")
        self.db.execute("INSERT INTO monedas_movimientos VALUES ('moneda','USD')")
        sql = self.sql_debitos("acumuladoGmfLocal")
        self.assertEqual(self.db.execute(sql, ("2026-11-01", "2026-11-05", "", "")).fetchone(), (110,))
        self.assertEqual(self.db.execute(sql, ("2026-11-01", "2026-11-05", "traslado", "")).fetchone(), (10,))

    def test_cambiar_exenta_en_el_mismo_dia_conserva_debitos_del_snapshot(self):
        cuenta = "catalogo_bancolombia_ahorros"
        self.movimiento("confirmado", "gasto", 10000, fecha="2026-11-03")
        self.db.execute("UPDATE movimientos SET cuenta_origen_id=? WHERE id='confirmado'", (cuenta,))
        self.db.execute("INSERT INTO gmf_cuentas_350 VALUES (?, '2026-11-03', '2026-11-03')", (cuenta,))
        self.db.execute("""INSERT INTO snapshots_gmf
            (movimiento_id,anio,uvt_cent,tope_cent,base,estado,impuesto_cent,es_estimacion)
            VALUES('confirmado',2026,5237400,1833090000,'exceso','exento',0,1)""")
        self.assertEqual(self.db.execute(self.sql_debitos("acumuladoGmfLocal"),
                                         ("2026-11-01", "2026-11-03", "", "")).fetchone(), (10000,))

    def test_cupo_bajo_monto_es_independiente_y_excluye_ingresos_ajustes_y_pendientes(self):
        cuenta = "catalogo_nequi_bajo"
        self.db.execute("INSERT INTO gmf_cuentas_350 VALUES (?, '2026-11-01', NULL)", (cuenta,))
        self.movimiento("traslado", "transferencia", 35000, fecha="2026-11-03")
        self.movimiento("cargo", "gasto", 500, fecha="2026-11-03", transferencia="traslado")
        self.movimiento("pendiente", "gasto", 100000, estado="por_confirmar")
        self.movimiento("ajuste", "gasto", 2000, fecha="2026-11-03")
        self.db.execute("UPDATE movimientos SET canal_legacy='Conciliación' WHERE id='ajuste'")
        self.movimiento("ingreso", "ingreso", 100000, fecha="2026-11-03")
        self.db.execute("UPDATE movimientos SET cuenta_destino_id=? WHERE id='ingreso'", (cuenta,))
        self.movimiento("otra", "gasto", 2000, fecha="2026-11-03")
        self.db.execute("UPDATE movimientos SET cuenta_origen_id='catalogo_bold_bajo' WHERE id='otra'")
        self.assertEqual(self.db.execute(self.sql_debitos("acumuladoGmfLocal"),
                                         ("2026-11-01", "2026-11-03", "", "")).fetchone(), (0,))
        sql = self.sql_debitos("debitosBajoMonto")
        self.assertEqual(self.db.execute(sql, (cuenta, "2026-11-01", "2026-11-03", "", "")).fetchone(), (35500,))
        self.assertEqual(self.db.execute(sql, (cuenta, "2026-11-01", "2026-11-03", "traslado", "traslado")).fetchone(), (0,))
        self.assertEqual(self.db.execute(sql, (cuenta, "2026-12-01", "2026-12-01", "", "")).fetchone(), (0,))

    def test_cambio_de_naturaleza_se_aplica_segun_fecha(self):
        cuenta = "catalogo_nequi_bajo"
        self.db.execute("INSERT INTO naturalezas_cuenta VALUES (?, '2026-11-04', 'DEPOSITO_ORDINARIO')", (cuenta,))
        self.db.execute("INSERT INTO gmf_cuentas_350 VALUES (?, '2026-11-04', NULL)", (cuenta,))
        self.movimiento("viejo", "gasto", 3000, fecha="2026-11-03")
        self.movimiento("nuevo", "gasto", 4500, fecha="2026-11-04")
        self.assertEqual(self.db.execute(self.sql_debitos("debitosBajoMonto"),
                                         (cuenta, "2026-11-01", "2026-11-04", "", "")).fetchone(), (3000,))
        self.assertEqual(self.db.execute(self.sql_debitos("acumuladoGmfLocal"),
                                         ("2026-11-01", "2026-11-04", "", "")).fetchone(), (4500,))

    def test_migracion_009_conserva_snapshot_y_ambas_marcas_anteriores(self):
        with sqlite3.connect(":memory:") as anterior:
            anterior.execute("PRAGMA foreign_keys=ON")
            for sql in MIGRACIONES[:8]:
                anterior.executescript(sql.read_text())
            anterior.execute("""INSERT INTO movimientos(id,tipo,fecha,registrado_ms,monto_cent,cuenta_origen_id,estado)
                VALUES('previo','gasto','2026-10-01',1,1200,'catalogo_nequi_bajo','completo')""")
            anterior.execute("""INSERT INTO snapshots_gmf(movimiento_id,anio,uvt_cent,tope_cent,estado,impuesto_cent,es_estimacion)
                VALUES('previo',2026,5237400,1833090000,'exento',0,1)""")
            anterior.execute("INSERT INTO gmf_cuentas_350 VALUES ('catalogo_nequi_bajo','2026-01-01',NULL)")
            anterior.execute("INSERT INTO gmf_cuentas_350 VALUES ('catalogo_bancolombia_ahorros','2026-01-01',NULL)")
            for _ in range(2):
                anterior.executescript(MIGRACIONES[8].read_text())
            self.assertEqual(anterior.execute("SELECT count(*) FROM gmf_cuentas_350").fetchone(), (2,))
            self.assertEqual(anterior.execute("SELECT uvt_cent,tope_cent,impuesto_cent FROM snapshots_gmf").fetchone(),
                             (5237400,1833090000,0))
            valores = dict(anterior.execute("SELECT cuenta_id,naturaleza FROM naturalezas_cuenta"))
            self.assertEqual(valores["catalogo_nequi_bajo"], "DEPOSITO_BAJO_MONTO")
            self.assertEqual(valores["catalogo_nequi_ahorros"], "DEPOSITO_ORDINARIO")
            self.assertEqual(valores["catalogo_bancolombia_ahorros"], "DEPOSITO_ORDINARIO")
            self.assertEqual(anterior.execute("PRAGMA foreign_key_check").fetchall(), [])

    def test_catalogo_sfc_completo_y_perfiles_configurados(self):
        self.assertEqual(self.db.execute("SELECT COUNT(*) FROM directorio_sfc").fetchone(), (456,))
        self.assertEqual(self.db.execute("SELECT valor FROM preferencias WHERE clave='esMayorDeEdad'").fetchone(),
                         ("true",))
        esperadas = {
            "AHORROS": {"Nequi", "DaviPlata", "Bancolombia A la Mano", "RappiPay"},
            "ORDINARIO": {"Bold", "Dale!", "Movii", "Global66"},
            "BAJO": {"Ualá", "Powwi", "Coink"},
        }
        for perfil, nombres in esperadas.items():
            self.assertEqual({f[0] for f in self.db.execute(
                "SELECT nombre FROM entidades_financieras WHERE perfil=?", (perfil,))}, nombres)
        self.assertEqual({f[0] for f in self.db.execute(
            "SELECT nombre FROM entidades_financieras WHERE restringir_menor=1")},
            {"Nequi", "DaviPlata", "Bancolombia A la Mano", "RappiPay", "Dale!", "Movii", "Powwi", "Coink"})

    def test_migracion_010_preserva_cuenta_saldo_regla_y_snapshot(self):
        with sqlite3.connect(":memory:") as db:
            db.execute("PRAGMA foreign_keys=ON")
            for sql in MIGRACIONES[:9]:
                db.executescript(sql.read_text())
            cuenta = "catalogo_nequi_ahorros"
            db.execute("INSERT INTO bancos(id,nombre) VALUES ('mi_pibank','Pibank')")
            db.execute("""INSERT INTO movimientos(id,tipo,fecha,registrado_ms,monto_cent,cuenta_destino_id,estado)
                VALUES('historia','ingreso','2026-10-01',1,124000,?,'completo')""", (cuenta,))
            db.execute("INSERT INTO alias_avisos(id,palabra,cuenta_id) VALUES ('alias','venta',?)", (cuenta,))
            db.execute("""INSERT INTO snapshots_gmf(movimiento_id,anio,uvt_cent,estado,es_estimacion)
                          VALUES ('historia',2026,5237400,'por_confirmar',1)""")
            for _ in range(2):
                db.executescript(MIGRACIONES[9].read_text())
            self.assertEqual(db.execute("SELECT perfil FROM entidades_financieras WHERE banco_id='mi_pibank'").fetchone(),
                             ("BANCARIO",))
            self.assertEqual(db.execute("SELECT cuenta_id FROM alias_avisos").fetchone(), (cuenta,))
            self.assertEqual(db.execute("SELECT SUM(monto_cent) FROM apuntes_de_cuenta WHERE cuenta_id=?", (cuenta,)).fetchone(),
                             (124000,))
            self.assertEqual(db.execute("SELECT uvt_cent FROM snapshots_gmf").fetchone(), (5237400,))
            self.assertEqual(db.execute("SELECT naturaleza FROM naturalezas_cuenta WHERE cuenta_id=?", (cuenta,)).fetchone(),
                             ("CUENTA_AHORROS",))
            self.assertEqual(db.execute("SELECT naturaleza FROM naturalezas_cuenta WHERE cuenta_id='catalogo_bancolombia_corriente'").fetchone(),
                             ("CUENTA_CORRIENTE",))
            self.assertEqual(db.execute("PRAGMA foreign_key_check").fetchall(), [])

    def test_350_suma_ahorros_y_corriente_marcadas_y_excluye_sus_versiones_bajas(self):
        for id_, cuenta, monto in (("ahorro", "catalogo_bancolombia_ahorros", 100),
                                    ("corriente", "catalogo_bancolombia_corriente", 200),
                                    ("bajo", "catalogo_nequi_bajo", 300)):
            self.movimiento(id_, "gasto", monto, fecha="2026-11-03")
            self.db.execute("UPDATE movimientos SET cuenta_origen_id=? WHERE id=?", (cuenta,id_))
            self.db.execute("INSERT INTO gmf_cuentas_350 VALUES (?, '2026-11-01', NULL)", (cuenta,))
        self.assertEqual(self.db.execute(self.sql_debitos("acumuladoGmfLocal"),
                                         ("2026-11-01","2026-11-03","","")).fetchone(), (300,))

    def test_conciliacion_cambia_el_saldo_y_no_el_presupuesto(self):
        self.movimiento("gasto", "gasto", 30000)
        self.movimiento("ajuste", "gasto", 150)
        self.db.execute("UPDATE movimientos SET canal_legacy='Conciliación' WHERE id='ajuste'")
        self.db.execute("INSERT INTO datos_operacion(movimiento_id,saldo_real_cent) VALUES ('ajuste',969850)")
        cuenta = "catalogo_nequi_bajo"
        self.assertEqual(self.db.execute("SELECT SUM(monto_cent) FROM apuntes_de_cuenta WHERE cuenta_id=?", (cuenta,)).fetchone(),
                         (-30150,))
        fechas = ("2026-11-01", "2026-12-01", "COP")
        self.assertEqual(self.db.execute(consulta("resumenMensual"), fechas).fetchone(), (0, 30000, 0))
        self.assertEqual(self.db.execute(consulta("gastosPorCategoria"), fechas).fetchall(), [("Mercado", 30000, 1)])
        self.assertEqual(self.db.execute("SELECT saldo_real_cent FROM datos_operacion WHERE movimiento_id='ajuste'").fetchone(),
                         (969850,))

    def test_pendiente_confirmado_anota_dos_lados_y_comision_una_vez(self):
        self.movimiento("ach", "transferencia", 140000, estado="por_confirmar")
        self.movimiento("comision", "gasto", 500, estado="por_confirmar", transferencia="ach")
        self.db.execute("UPDATE movimientos SET categoria_id='comisiones_banco' WHERE id='comision'")
        self.assertEqual(self.db.execute("SELECT COUNT(*) FROM apuntes_de_cuenta").fetchone(), (0,))
        self.db.execute("UPDATE movimientos SET estado='completo' WHERE id='ach' OR transferencia_id='ach'")
        self.assertEqual(self.db.execute("SELECT cuenta_id,SUM(monto_cent) FROM apuntes_de_cuenta GROUP BY cuenta_id").fetchall(),
                         [("catalogo_bold_bajo", 140000), ("catalogo_nequi_bajo", -140500)])
        self.assertEqual(self.db.execute(consulta("resumenMensual"), ("2026-11-01", "2026-12-01", "COP")).fetchone(),
                         (0, 500, 0))

    def test_cierre_impide_crear_editar_borrar_o_mover_fechas(self):
        self.movimiento("anterior", "gasto", 30000)
        self.movimiento("siguiente", "ingreso", 50000, fecha="2026-12-15")
        cuenta = "catalogo_nequi_bajo"
        self.db.execute("INSERT INTO cuentas_saldo_inicial VALUES (?,?,?)", (cuenta, "2026-10-01", 100000))
        self.db.execute("INSERT INTO meses_cerrados VALUES ('2026-11',1)")
        for accion in (
            "UPDATE movimientos SET eliminado_ms=1 WHERE id='anterior'",
            "UPDATE movimientos SET fecha='2026-12-01' WHERE id='anterior'",
            "UPDATE movimientos SET fecha='2026-11-21' WHERE id='siguiente'",
            "DELETE FROM movimientos WHERE id='anterior'",
            "UPDATE cuentas_saldo_inicial SET fecha='2026-12-02' WHERE cuenta_id='catalogo_nequi_bajo'",
            "DELETE FROM cuentas_saldo_inicial WHERE cuenta_id='catalogo_nequi_bajo'",
        ):
            with self.assertRaisesRegex(sqlite3.IntegrityError, "Mes contable cerrado"):
                self.db.execute(accion)
        with self.assertRaises(sqlite3.IntegrityError):
            self.movimiento("nuevo", "gasto", 12000)
        self.db.execute("DELETE FROM meses_cerrados WHERE mes='2026-11'")
        self.db.execute("UPDATE movimientos SET eliminado_ms=1 WHERE id='anterior'")
        self.assertEqual(self.db.execute("SELECT eliminado_ms FROM movimientos WHERE id='anterior'").fetchone(), (1,))

    def test_respaldo_008_conserva_referencia_prioridad_y_limite(self):
        self.movimiento("qr", "transferencia", 12000)
        self.db.execute("INSERT INTO datos_operacion(movimiento_id,referencia,comercio) VALUES ('qr','00014','D1')")
        self.db.execute("INSERT INTO preferencias_cuenta VALUES ('catalogo_bold_bajo',1,0,800000)")
        self.db.commit()
        with sqlite3.connect(":memory:") as copia:
            self.db.backup(copia)
            self.assertEqual(copia.execute("PRAGMA user_version").fetchone(), (len(MIGRACIONES),))
            self.assertEqual(copia.execute("PRAGMA foreign_key_check").fetchall(), [])
            self.assertEqual(copia.execute("SELECT referencia,comercio FROM datos_operacion").fetchone(), ("00014", "D1"))
            self.assertEqual(copia.execute("SELECT prioridad,limite_cent FROM preferencias_cuenta").fetchone(), (1, 800000))

    def test_migracion_005_conserva_datos_de_004(self):
        with sqlite3.connect(":memory:") as anterior:
            anterior.execute("PRAGMA foreign_keys=ON")
            for sql in MIGRACIONES[:4]:
                anterior.executescript(sql.read_text())
            anterior.execute("PRAGMA application_id=1296904248")
            anterior.execute("PRAGMA user_version=4")
            anterior.execute("""INSERT INTO movimientos(id,tipo,fecha,registrado_ms,monto_cent,estado)
                VALUES('anterior','gasto','2026-12-01',1,1500000,'parcial')""")
            anterior.commit()
            anterior.executescript(MIGRACIONES[4].read_text())
            anterior.execute("PRAGMA user_version=5")
            self.assertEqual(anterior.execute("SELECT id,monto_cent FROM movimientos").fetchall(),
                             [("anterior", 1500000)])
            self.assertEqual(anterior.execute("PRAGMA application_id").fetchone(), (0x4D4D3038,))
            self.assertEqual(anterior.execute("PRAGMA foreign_key_check").fetchall(), [])

    def test_presupuesto_solo_suma_gastos_confirmados_del_mes(self):
        self.db.execute("INSERT INTO presupuestos VALUES ('mercado','2026-11',1000000)")
        self.movimiento("confirmado", "gasto", 800000)
        self.movimiento("pendiente", "gasto", 200000, estado="parcial")
        self.movimiento("borrado", "gasto", 100000, eliminado=1)
        self.movimiento("traslado", "transferencia", 1500000)
        self.movimiento("otro-mes", "gasto", 500000, fecha="2026-12-01")
        consulta_sql = consulta("presupuestosMensuales")
        datos = ("2026-11-01", "2026-12-01", "2026-11")
        self.assertEqual(self.db.execute(consulta_sql, datos).fetchall(),
                         [("mercado", "Mercado", 1000000, 800000)])
        self.db.execute("UPDATE movimientos SET estado='completo' WHERE id='pendiente'")
        self.assertEqual(self.db.execute(consulta_sql, datos).fetchone()[3], 1000000)

    def test_duplicados_rechaza_otro_banco_hora_canal_y_manuales(self):
        ejemplos = (
            ("a", "Nequi", "Nequi", 1000000, 2000),
            ("b", "Nequi", "SMS", 1005000, 3000),
            ("otro-banco", "BBVA", "SMS", 1000000, 3000),
            ("otro-monto", "Nequi", "SMS", 1100000, 3000),
            ("otra-hora", "Nequi", "SMS", 1000000, 1300000),
            ("mismo-canal", "Nequi", "Nequi", 995000, 3000),
            ("manual", "Nequi", "Manual", 1000000, 3000),
        )
        for id_, banco, canal, monto, hora in ejemplos:
            self.movimiento(id_, "gasto", monto)
            self.db.execute("UPDATE movimientos SET banco_legacy=?,canal_legacy=?,registrado_ms=? WHERE id=?",
                            (banco, canal, hora, id_))
            if id_ != "manual":
                self.db.execute("INSERT INTO claves_aviso_android VALUES (?,?)", (id_, id_))
        texto = JAVA.split("duplicados(Context contexto, String id)", 1)[1]
        fragmento = texto.split("String sql =", 1)[1].split(";", 1)[0]
        sql = "".join(json.loads(x) for x in re.findall(r'"(?:[^"\\]|\\.)*"', fragmento))
        self.assertEqual(self.db.execute(sql, ("a",)).fetchall(), [("b",)])
        self.db.execute("INSERT INTO duplicados_descartados VALUES ('a','b')")
        self.assertEqual(self.db.execute(sql, ("a",)).fetchall(), [])
        self.assertEqual(self.db.execute(sql, ("b",)).fetchall(), [])
        self.db.execute("DELETE FROM duplicados_descartados")
        with self.db:
            self.db.execute("UPDATE movimientos SET eliminado_ms=4000,fusionado_en_id='a' WHERE id='b'")
            self.db.execute("UPDATE claves_aviso_android SET movimiento_id='a' WHERE movimiento_id='b'")
        self.assertEqual(self.db.execute(sql, ("a",)).fetchall(), [])
        self.assertEqual(self.db.execute("SELECT fusionado_en_id FROM movimientos WHERE id='b'").fetchone(), ("a",))
        self.assertEqual(self.db.execute("SELECT movimiento_id FROM claves_aviso_android WHERE clave='b'").fetchone(), ("a",))

    def test_integridad_presupuestos_alias_y_descartes(self):
        with self.assertRaises(sqlite3.IntegrityError):
            self.db.execute("INSERT INTO presupuestos VALUES ('mercado','2026-13',1000)")
        with self.assertRaises(sqlite3.IntegrityError):
            self.db.execute("INSERT INTO alias_avisos VALUES ('a','rappi',NULL,NULL)")
        self.db.execute("INSERT INTO alias_avisos VALUES ('a','rappi','mercado',NULL)")
        with self.assertRaises(sqlite3.IntegrityError):
            self.db.execute("INSERT INTO alias_avisos VALUES ('b','rappi','mercado',NULL)")

    def test_snapshot_historico(self):
        self.movimiento("mov", "gasto", 250_000)
        self.db.execute("""INSERT INTO snapshots_gmf
            (movimiento_id,anio,uvt_cent,tope_cent,impuesto_cent,estado,es_estimacion)
            VALUES ('mov',2026,5000000,1750000000,0,'exento',1)""")
        self.db.execute("INSERT INTO uvt_configurada VALUES (2027,54000)")
        self.assertEqual(self.db.execute("SELECT uvt_cent,tope_cent FROM snapshots_gmf").fetchone(),
                         (5_000_000, 1_750_000_000))
        with self.assertRaises(sqlite3.IntegrityError):
            self.db.execute("UPDATE snapshots_gmf SET uvt_cent=5400000")

    def test_catalogo_y_migracion_006_conservan_cuentas_existentes(self):
        self.assertEqual(self.db.execute(
            "SELECT COUNT(*) FROM bancos WHERE id GLOB 'sfc_1_*' OR id='bancolombia'").fetchone(), (31,))
        self.assertEqual(self.db.execute("SELECT nombre FROM bancos WHERE id='sfc_1_13'").fetchone(), ("BBVA Colombia",))
        self.assertEqual(self.db.execute("SELECT COUNT(*) FROM cuentas").fetchone(), (7,))
        with sqlite3.connect(":memory:") as anterior:
            anterior.execute("PRAGMA foreign_keys=ON")
            for sql in MIGRACIONES[:5]:
                anterior.executescript(sql.read_text())
            anterior.execute("""INSERT INTO movimientos(id,tipo,fecha,registrado_ms,monto_cent,estado)
                VALUES('historia','gasto','2026-12-02',1,1500000,'parcial')""")
            anterior.executescript(MIGRACIONES[5].read_text())
            self.assertEqual(anterior.execute("SELECT monto_cent FROM movimientos WHERE id='historia'").fetchone(),
                             (1_500_000,))
            self.assertEqual(anterior.execute("PRAGMA foreign_key_check").fetchall(), [])

    def test_monedas_separan_balance_gastos_y_presupuesto(self):
        self.movimiento("cop", "gasto", 400_000)
        self.movimiento("especial", "gasto", 12_500)
        self.db.execute("INSERT INTO monedas_movimientos VALUES ('especial','PUNTOS')")
        self.db.execute("INSERT INTO presupuestos VALUES ('mercado','2026-11',1000000)")
        fechas = ("2026-11-01", "2026-12-01")
        self.assertEqual(self.db.execute(consulta("resumenMensual"), fechas + ("COP",)).fetchone(), (0, 400_000, 0))
        self.assertEqual(self.db.execute(consulta("resumenMensual"), fechas + ("PUNTOS",)).fetchone(), (0, 12_500, 0))
        self.assertEqual(self.db.execute(consulta("gastosPorCategoria"), fechas + ("PUNTOS",)).fetchall(),
                         [("Mercado", 12_500, 1)])
        self.assertEqual(self.db.execute(consulta("presupuestosMensuales"), fechas + ("2026-11",)).fetchone()[3], 400_000)

    def test_consignacion_efectivo_muestra_origen_y_solo_cuenta_la_comision(self):
        self.db.executescript("""
            INSERT OR IGNORE INTO bancos (id,nombre) VALUES ('efectivo','Efectivo');
            INSERT OR IGNORE INTO tipos_cuenta(id,banco_id,nombre)
                VALUES ('efectivo_general','efectivo','Billetera física');
            INSERT INTO cuentas(id,tipo_id,nombre)
                VALUES ('catalogo_efectivo_general','efectivo_general','Principal');
        """)
        self.movimiento("recarga", "transferencia", 5_000_000)
        self.db.execute("UPDATE movimientos SET cuenta_origen_id=?,motivo='OXXO',categoria_id=NULL WHERE id='recarga'",
                        ("catalogo_efectivo_general",))
        self.movimiento("comision", "gasto", 180_000, transferencia="recarga")
        self.movimiento("entre_bancos", "transferencia", 2_500_000)
        self.movimiento("ingreso", "ingreso", 1_000_000)
        self.assertEqual(self.db.execute(consulta("resumenMensual"), ("2026-11-01", "2026-12-01", "COP")).fetchone(),
                         (1_000_000, 180_000, 0))
        metodo = JAVA.split("private static JSONArray consultar(", 1)[1]
        expresion = metodo.split("String sql =", 1)[1].split(";", 1)[0]
        sql = "".join(json.loads(x) for x in re.findall(r'"(?:[^"\\]|\\.)*"', expresion))
        filas = {fila[0]: fila for fila in self.db.execute(sql)}
        self.assertEqual(filas["recarga"][14:16], ("Efectivo · Billetera física", "Bold · Depósito de bajo monto"))
        self.assertEqual(filas["recarga"][5], "OXXO")
        self.assertEqual(filas["recarga"][27], 1)
        self.assertEqual(filas["entre_bancos"][27], 0)
        self.assertEqual(filas["ingreso"][27], 0)

    def test_uvt_oficial_y_vigencia_de_marca(self):
        dato = self.db.execute("SELECT valor_cent,verificada FROM uvt WHERE anio=2026").fetchone()
        self.assertEqual(dato, (5_237_400, 1))
        self.assertEqual(dato[0] * 350, 1_833_090_000)
        vigente = "SELECT id FROM uvt WHERE desde<=? AND hasta>?"
        self.assertEqual(self.db.execute(vigente, ("2027-01-01", "2027-01-01")).fetchone(), ("dian_2027",))
        self.assertIsNone(self.db.execute(vigente, ("2028-01-01", "2028-01-01")).fetchone())
        self.db.execute("INSERT INTO gmf_cuentas_350 VALUES ('catalogo_nequi_bajo','2026-12-13','2026-12-20')")
        marca = "SELECT 1 FROM gmf_cuentas_350 WHERE desde<=? AND (hasta IS NULL OR hasta>?)"
        self.assertIsNone(self.db.execute(marca, ("2026-12-12", "2026-12-12")).fetchone())
        self.assertEqual(self.db.execute(marca, ("2026-12-13", "2026-12-13")).fetchone(), (1,))
        self.assertIsNone(self.db.execute(marca, ("2026-12-20", "2026-12-20")).fetchone())
