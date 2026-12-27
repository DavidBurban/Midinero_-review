package co.registro.movimientos;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Handler;
import android.os.Looper;
import co.registro.movimientos.fiscal.CalculadoraGmf;
import co.registro.movimientos.fiscal.NaturalezaCuenta;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArraySet;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

final class Registro {
    static final ZoneId BOGOTA = ZoneId.of("America/Bogota");
    private static BaseLocal base;
    private static final Set<Runnable> OBSERVADORES = new CopyOnWriteArraySet<>();

    static final class Opcion {
        final String id;
        final String nombre;
        final String moneda;
        final boolean efectivo;
        final String grupo;

        Opcion(String id, String nombre) {
            this(id, nombre, CatalogoLocal.COP, false);
        }

        Opcion(String id, String nombre, String moneda, boolean efectivo) {
            this(id, nombre, moneda, efectivo, "");
        }

        Opcion(String id, String nombre, String moneda, boolean efectivo, String grupo) {
            this.id = id;
            this.nombre = nombre;
            this.moneda = moneda;
            this.efectivo = efectivo;
            this.grupo = grupo;
        }

        @Override public String toString() {
            return nombre;
        }
    }

    static final class Simulacion {
        final ContentValues snapshot;
        final CalculadoraGmf.Resultado resultado;
        final int porcentajeAlerta;

        Simulacion(ContentValues snapshot, CalculadoraGmf.Resultado resultado, int porcentajeAlerta) {
            this.snapshot = snapshot;
            this.resultado = resultado;
            this.porcentajeAlerta = porcentajeAlerta;
        }
    }

    static final class ResumenMensual {
        final long ingresosCent;
        final long gastosCent;
        final long balanceCent;
        final int pendientes;

        ResumenMensual(long ingresosCent, long gastosCent, int pendientes) {
            this.ingresosCent = ingresosCent;
            this.gastosCent = gastosCent;
            this.balanceCent = ingresosCent - gastosCent;
            this.pendientes = pendientes;
        }
    }

    static final class GastoCategoria {
        final String categoria;
        final long totalCent;
        final int movimientos;

        GastoCategoria(String categoria, long totalCent, int movimientos) {
            this.categoria = categoria;
            this.totalCent = totalCent;
            this.movimientos = movimientos;
        }
    }

    static void observar(Runnable observador) {
        OBSERVADORES.add(observador);
    }

    static void dejarDeObservar(Runnable observador) {
        OBSERVADORES.remove(observador);
    }

    static void notificarCambios(Context contexto) {
        avisar(contexto);
    }

    private static void avisar(Context contexto) {
        WidgetsFinanzas.actualizar(contexto);
        new Handler(Looper.getMainLooper()).post(() -> {
            for (Runnable observador : OBSERVADORES) observador.run();
        });
    }

    static synchronized SQLiteDatabase db(Context contexto) {
        if (base == null) {
            BaseLocal candidata = new BaseLocal(contexto.getApplicationContext());
            try {
                SQLiteDatabase writable = candidata.getWritableDatabase();
                importarAnterior(contexto, writable);
                asegurarCatalogoEfectivo(writable, false);
            } catch (RuntimeException error) {
                candidata.close();
                throw error;
            }
            base = candidata;
        }
        return base.getWritableDatabase();
    }

    static synchronized String etapaInicio(Context contexto) {
        try (Cursor c = db(contexto).rawQuery("SELECT valor FROM preferencias WHERE clave='configuracion_inicial_review'", null)) {
            return c.moveToFirst() ? c.getString(0) : "";
        }
    }

    static synchronized void etapaInicio(Context contexto, String etapa) {
        ContentValues datos = new ContentValues();
        datos.put("valor", etapa);
        db(contexto).update("preferencias", datos, "clave='configuracion_inicial_review'", null);
    }

    static synchronized void prepararCheckpoint(Context contexto) {
        SQLiteDatabase writable = db(contexto);
        try (Cursor c = writable.rawQuery("PRAGMA wal_checkpoint(TRUNCATE)", null)) {
            if (c.moveToFirst() && c.getInt(0) != 0) {
                throw new IllegalStateException("La base está ocupada; vuelve a intentar");
            }
        }
    }

    static synchronized void cerrarBase() {
        if (base != null) {
            base.close();
            base = null;
        }
    }

    static void asegurarCatalogoEfectivo(SQLiteDatabase db, boolean activa) {
        db.execSQL("INSERT OR IGNORE INTO bancos (id, nombre, activo) VALUES ('efectivo', 'Efectivo', 1)");
        db.execSQL("INSERT OR IGNORE INTO tipos_cuenta (id, banco_id, nombre, activo) "
            + "VALUES ('efectivo_general', 'efectivo', 'Billetera física', 1)");
        db.execSQL("INSERT OR IGNORE INTO cuentas (id, tipo_id, nombre, activa) "
            + "VALUES ('catalogo_efectivo_general', 'efectivo_general', 'Principal', ?)", new Object[]{activa ? 1 : 0});
    }

    private static void importarAnterior(Context contexto, SQLiteDatabase db) {
        db.beginTransaction();
        try {
            if (!existe(db, "preferencias", "clave", "historial_07_importado")) {
                JSONArray lista = new JSONArray(contexto
                    .getSharedPreferences("movimientos", Context.MODE_PRIVATE)
                    .getString("lista", "[]"));
                for (int i = 0; i < lista.length(); i++) {
                    JSONObject item = lista.getJSONObject(i);
                    long fecha = item.getLong("fecha");
                    String id = item.getString("id");
                    if (!existe(db, "movimientos", "id", id)) {
                        ContentValues valores = new ContentValues();
                        valores.put("id", id);
                        valores.put("tipo", item.getBoolean("ingreso") ? "ingreso" : "gasto");
                        valores.put("fecha", fechaCivil(fecha).toString());
                        valores.put("registrado_ms", fecha);
                        valores.put("monto_cent", centavos(new BigDecimal(item.getString("monto"))));
                        valores.put("motivo", item.optString("motivo"));
                        valores.put("estado", "parcial");
                        valores.put("banco_legacy", item.optString("banco"));
                        valores.put("emisor_legacy", item.optString("bancoReportante"));
                        valores.put("banco_origen_legacy", item.optString("bancoOrigen"));
                        valores.put("medio_legacy", item.optString("medio"));
                        valores.put("canal_legacy", item.optString("origen"));
                        db.insertOrThrow("movimientos", null, valores);
                    }
                    registrarClave(db, id, item.optString("clave"));
                }
                ContentValues marca = new ContentValues();
                marca.put("clave", "historial_07_importado");
                marca.put("valor", "true");
                db.insertOrThrow("preferencias", null, marca);
            }
            db.setTransactionSuccessful();
        } catch (JSONException error) {
            throw new IllegalStateException("No se pudo importar el historial 0.7", error);
        } finally {
            db.endTransaction();
        }
    }

    private static void registrarClave(SQLiteDatabase db, String id, String clave) {
        if (clave.isEmpty() || existe(db, "claves_aviso_android", "clave", clave)) return;
        ContentValues valores = new ContentValues();
        valores.put("clave", clave);
        valores.put("movimiento_id", id);
        db.insertOrThrow("claves_aviso_android", null, valores);
    }

    private static boolean existe(SQLiteDatabase db, String tabla, String columna, String valor) {
        try (Cursor cursor = db.query(tabla, new String[]{columna}, columna + "=?",
                new String[]{valor}, null, null, null)) {
            return cursor.moveToFirst();
        }
    }

    static LocalDate fechaCivil(long ms) {
        return Instant.ofEpochMilli(ms).atZone(BOGOTA).toLocalDate();
    }

    private static long centavos(BigDecimal monto) {
        return monto.movePointRight(2).longValueExact();
    }

    static synchronized ArrayList<Opcion> cuentas(Context contexto) {
        return CuentasLocales.opciones(contexto);
    }

    static synchronized ArrayList<Opcion> categorias(Context contexto) {
        return categorias(contexto, "", "");
    }

    static synchronized ArrayList<Opcion> categorias(Context contexto, String tipo, String elegida) {
        String direccion = "ingreso".equals(tipo) || "gasto".equals(tipo) ? tipo : "";
        String sql = "SELECT c.id,c.nombre,COALESCE(cc.grupo,'Personalizadas') FROM categorias c "
            + "LEFT JOIN categorias_clasificacion cc ON cc.categoria_id=c.id "
            + "WHERE ?='' OR cc.tipo IS NULL OR cc.tipo=? OR c.id=? ORDER BY c.nombre COLLATE NOCASE,c.id";
        ArrayList<Opcion> resultado = new ArrayList<>();
        try (Cursor c = db(contexto).rawQuery(sql, new String[]{direccion, direccion, elegida == null ? "" : elegida})) {
            while (c.moveToNext()) resultado.add(new Opcion(c.getString(0), c.getString(1), CatalogoLocal.COP, false, c.getString(2)));
        }
        return resultado;
    }

    private static String categoriaCatalogo(SQLiteDatabase db, String codigo) {
        if (codigo == null) return null;
        try (Cursor c = db.rawQuery("SELECT categoria_id FROM categorias_clasificacion WHERE codigo=?", new String[]{codigo})) {
            return c.moveToFirst() ? c.getString(0) : null;
        }
    }

    static synchronized void crearCategoria(Context contexto, String nombre) {
        String limpio = nombre.trim();
        if (limpio.isEmpty()) return;
        ContentValues valores = new ContentValues();
        valores.put("id", "cat_" + UUID.randomUUID().toString().substring(0, 8));
        valores.put("nombre", limpio);
        db(contexto).insertWithOnConflict("categorias", null, valores, SQLiteDatabase.CONFLICT_IGNORE);
        avisar(contexto);
    }

    static synchronized void renombrarCategoria(Context contexto, String id, String nuevoNombre) {
        String limpio = nuevoNombre.trim();
        if (id == null || limpio.isEmpty()) return;
        ContentValues valores = new ContentValues();
        valores.put("nombre", limpio);
        db(contexto).update("categorias", valores, "id=?", new String[]{id});
        avisar(contexto);
    }

    static synchronized ArrayList<Opcion> opciones(Context contexto, String sql, String... argumentos) {
        ArrayList<Opcion> opciones = new ArrayList<>();
        try (Cursor cursor = db(contexto).rawQuery(sql, argumentos)) {
            while (cursor.moveToNext()) {
                String moneda = cursor.getColumnCount() > 2 ? cursor.getString(2) : CatalogoLocal.COP;
                boolean efectivo = cursor.getColumnCount() > 3 && cursor.getInt(3) == 1;
                opciones.add(new Opcion(cursor.getString(0), cursor.getString(1), moneda, efectivo));
            }
        }
        return opciones;
    }

    static synchronized ArrayList<Compromiso> compromisos(Context contexto) {
        ArrayList<Compromiso> lista = leerCompromisosManuales(contexto);
        CiclosTarjetaLocal.agregar(contexto,lista);
        return lista;
    }

    static synchronized ArrayList<Compromiso> compromisosEnMoneda(Context contexto,String moneda) {
        ArrayList<Compromiso> lista=compromisos(contexto);
        lista.removeIf(c->!moneda.equals(c.moneda));
        return lista;
    }

    private static ArrayList<Compromiso> leerCompromisosManuales(Context contexto) {
        ArrayList<Compromiso> lista = new ArrayList<>();
        try (Cursor cursor = db(contexto).rawQuery(
                "SELECT valor FROM preferencias WHERE clave='compromisos_locales'", null)) {
            if (!cursor.moveToFirst()) return lista;
            JSONArray contenido = new JSONArray(cursor.getString(0));
            for (int i = 0; i < contenido.length(); i++) {
                JSONObject c = contenido.getJSONObject(i);
                lista.add(new Compromiso(c.getString("id"), c.getString("nombre"), c.getLong("cuotaCent"),
                    LocalDate.parse(c.getString("primera")), c.getInt("cuotas"), c.getInt("pagadas"),
                    c.isNull("limite") ? null : LocalDate.parse(c.getString("limite"))));
            }
        } catch (JSONException error) {
            throw new IllegalStateException("No se pudieron leer los compromisos", error);
        }
        return lista;
    }

    static synchronized void guardarCompromiso(Context contexto, Compromiso compromiso) {
        if(CiclosTarjetaLocal.gestionado(contexto,compromiso.id)) {
            Compromiso antes=null;
            for(Compromiso c:compromisos(contexto)) if(c.id.equals(compromiso.id)){antes=c;break;}
            CiclosTarjetaLocal.validarMarcacion(antes,compromiso);
            if(compromiso.id.startsWith(CiclosTarjetaLocal.PREFIJO)) {
                CiclosTarjetaLocal.marcarPropio(contexto,compromiso.id);
                return;
            }
        }
        ArrayList<Compromiso> lista = leerCompromisosManuales(contexto);
        lista.removeIf(c -> c.id.equals(compromiso.id));
        lista.add(0, compromiso);
        escribirCompromisos(contexto, lista);
    }

    static synchronized void eliminarCompromiso(Context contexto, String id) {
        if(CiclosTarjetaLocal.gestionado(contexto,id)) return;
        ArrayList<Compromiso> lista = leerCompromisosManuales(contexto);
        if (lista.removeIf(c -> c.id.equals(id))) escribirCompromisos(contexto, lista);
    }

    private static void escribirCompromisos(Context contexto, ArrayList<Compromiso> lista) {
        try {
            JSONArray contenido = new JSONArray();
            for (Compromiso c : lista) {
                contenido.put(new JSONObject().put("id", c.id).put("nombre", c.nombre)
                    .put("cuotaCent", c.cuotaCent).put("primera", c.primera.toString())
                    .put("cuotas", c.cuotas).put("pagadas", c.pagadas)
                    .put("limite", c.limite == null ? JSONObject.NULL : c.limite.toString()));
            }
            ContentValues valores = new ContentValues();
            valores.put("clave", "compromisos_locales");
            valores.put("valor", contenido.toString());
            db(contexto).replaceOrThrow("preferencias", null, valores);
        } catch (JSONException error) {
            throw new IllegalStateException("No se pudieron guardar los compromisos", error);
        }
        avisar(contexto);
    }

    static synchronized Patrimonio patrimonio(Context contexto) {
        try (Cursor c = db(contexto).rawQuery(
                "SELECT valor FROM preferencias WHERE clave='patrimonio_local'", null)) {
            if (!c.moveToFirst()) return new Patrimonio(0, 0, 0, false);
            JSONObject valores = new JSONObject(c.getString(0));
            return new Patrimonio(valores.getLong("personal"), valores.getLong("ahorros"),
                valores.getLong("negocio"), valores.getBoolean("negocioActivo"));
        } catch (JSONException error) {
            throw new IllegalStateException("No se pudieron leer los saldos anotados", error);
        }
    }

    static synchronized void guardarPatrimonio(Context contexto, Patrimonio patrimonio) {
        try {
            JSONObject saldos = new JSONObject()
                .put("personal", patrimonio.personal).put("ahorros", patrimonio.ahorros)
                .put("negocio", patrimonio.negocio).put("negocioActivo", patrimonio.negocioActivo);
            ContentValues valores = new ContentValues();
            valores.put("clave", "patrimonio_local");
            valores.put("valor", saldos.toString());
            db(contexto).replaceOrThrow("preferencias", null, valores);
        } catch (JSONException error) {
            throw new IllegalStateException("No se pudieron guardar los saldos", error);
        }
        avisar(contexto);
    }

    static final class Presupuesto {
        final String categoriaId;
        final String categoria;
        final long limite;
        final long gastado;
        final long base;
        final boolean periodico;
        final boolean arrastra;
        final long arrastre;
        final Long topeArrastre;

        Presupuesto(String categoriaId, String categoria, long limite, long gastado) {
            this(categoriaId, categoria, limite, gastado, false, false, 0L);
        }

        Presupuesto(String categoriaId, String categoria, long base, long gastado,
                    boolean periodico, boolean arrastra, long arrastre) {
            this(categoriaId, categoria, base, gastado, periodico, arrastra, arrastre, null);
        }

        Presupuesto(String categoriaId, String categoria, long base, long gastado,
                    boolean periodico, boolean arrastra, long arrastre, Long topeArrastre) {
            this.categoriaId = categoriaId;
            this.categoria = categoria;
            this.base = base;
            this.limite = PeriodoPresupuesto.suma(base, arrastre);
            this.gastado = gastado;
            this.periodico = periodico;
            this.arrastra = arrastra;
            this.arrastre = arrastre;
            this.topeArrastre = topeArrastre;
        }
    }

    static synchronized ArrayList<Presupuesto> presupuestos(Context contexto, YearMonth mes) {
        return presupuestos(contexto, PeriodoPresupuesto.MENSUAL, mes.atDay(1));
    }

    static synchronized ArrayList<Presupuesto> presupuestos(Context contexto, PeriodoPresupuesto periodo, LocalDate fecha) {
        if (!CanalApp.esReview(contexto)) {
            return presupuestosMensuales(contexto, YearMonth.from(fecha));
        }
        ArrayList<Presupuesto> periodicos = PresupuestosPeriodicos.leer(db(contexto), periodo, periodo.inicio(fecha), CanalApp.esPruebas(contexto));
        if (periodo != PeriodoPresupuesto.MENSUAL) return periodicos;
        ArrayList<Presupuesto> mensual = presupuestosMensuales(contexto, YearMonth.from(fecha));
        java.util.HashSet<String> categoriasConLimite = new java.util.HashSet<>();
        for (Presupuesto p : mensual) categoriasConLimite.add(p.categoriaId);
        for (Presupuesto p : periodicos) if (!categoriasConLimite.contains(p.categoriaId)) mensual.add(p);
        mensual.sort((a, b) -> a.categoria.compareToIgnoreCase(b.categoria));
        return mensual;
    }

    static synchronized void guardarPresupuestoPeriodico(Context contexto, PeriodoPresupuesto periodo, LocalDate desde,
            String categoria, long limite, boolean arrastra, boolean convertirMes) {
        guardarPresupuestoPeriodico(contexto, periodo, desde, categoria, limite, arrastra, convertirMes, null);
    }

    static synchronized void guardarPresupuestoPeriodico(Context contexto, PeriodoPresupuesto periodo, LocalDate desde,
            String categoria, long limite, boolean arrastra, boolean convertirMes, Long topeArrastre) {
        PresupuestosPeriodicos.guardar(db(contexto), periodo, desde, categoria, limite, arrastra, convertirMes,
            CanalApp.esPruebas(contexto), topeArrastre);
        avisar(contexto);
    }

    private static ArrayList<Presupuesto> presupuestosMensuales(Context contexto, YearMonth mes) {
        String sql = "SELECT c.id,c.nombre,p.limite_cent,COALESCE(SUM(m.monto_cent),0) "
            + "FROM presupuestos p JOIN categorias c ON c.id=p.categoria_id "
            + "LEFT JOIN movimientos m ON m.categoria_id=p.categoria_id "
            + "AND m.fecha>=? AND m.fecha<? AND m.tipo='gasto' AND m.estado='completo' "
            + "AND NOT EXISTS (SELECT 1 FROM monedas_movimientos mm WHERE mm.movimiento_id=m.id AND mm.moneda<>'COP') "
            + "AND m.eliminado_ms IS NULL AND COALESCE(m.canal_legacy,'')<>'Conciliación' WHERE p.mes=? "
            + "GROUP BY c.id,c.nombre,p.limite_cent ORDER BY c.nombre";
        if (CanalApp.esPruebas(contexto)) sql = sql.replace("LEFT JOIN movimientos m", "LEFT JOIN gastos_repartidos m");
        ArrayList<Presupuesto> lista = new ArrayList<>();
        try (Cursor c = db(contexto).rawQuery(sql,
                new String[]{mes.atDay(1).toString(), mes.plusMonths(1).atDay(1).toString(), mes.toString()})) {
            while (c.moveToNext()) lista.add(new Presupuesto(c.getString(0), c.getString(1), c.getLong(2), c.getLong(3)));
        }
        return lista;
    }

    static synchronized void guardarPresupuesto(Context contexto, String categoria, YearMonth mes, long limite) {
        ContentValues datos = new ContentValues();
        datos.put("categoria_id", categoria);
        datos.put("mes", mes.toString());
        datos.put("limite_cent", limite);
        db(contexto).replaceOrThrow("presupuestos", null, datos);
        avisar(contexto);
    }

    static synchronized void quitarPresupuesto(Context contexto, String categoria, YearMonth mes) {
        db(contexto).delete("presupuestos", "categoria_id=? AND mes=?", new String[]{categoria, mes.toString()});
        avisar(contexto);
    }

    static final class Alias {
        final String id;
        final String palabra;
        final String categoria;
        final String cuenta;

        Alias(String id, String palabra, String categoria, String cuenta) {
            this.id = id;
            this.palabra = palabra;
            this.categoria = categoria;
            this.cuenta = cuenta;
        }
    }

    static synchronized ArrayList<Alias> alias(Context contexto) {
        ArrayList<Alias> lista = new ArrayList<>();
        try (Cursor c = db(contexto).rawQuery(
                "SELECT id,palabra,categoria_id,cuenta_id FROM alias_avisos ORDER BY palabra", null)) {
            while (c.moveToNext()) lista.add(new Alias(c.getString(0), c.getString(1), c.getString(2), c.getString(3)));
        }
        return lista;
    }

    static synchronized void guardarAlias(Context contexto, Alias alias) {
        String palabra = Movimiento.normalizarAlias(alias.palabra);
        if (palabra.length() < 2 || palabra.length() > 80 || (alias.categoria == null && alias.cuenta == null)) {
            throw new IllegalArgumentException("Escribe entre 2 y 80 caracteres y elige una sugerencia.");
        }
        ContentValues datos = new ContentValues();
        datos.put("id", alias.id == null ? UUID.randomUUID().toString() : alias.id);
        datos.put("palabra", palabra);
        datos.put("categoria_id", alias.categoria);
        datos.put("cuenta_id", alias.cuenta);
        SQLiteDatabase db = db(contexto);
        if (alias.id == null) db.insertOrThrow("alias_avisos", null, datos);
        else db.update("alias_avisos", datos, "id=?", new String[]{alias.id});
        avisar(contexto);
    }

    static final class ResultadoSimulacionAlias {
        final String estado;
        final Alias regla;
        ResultadoSimulacionAlias(String estado, Alias regla) { this.estado = estado; this.regla = regla; }
    }

    static synchronized ResultadoSimulacionAlias simularAlias(Context app, Alias borrador, String ejemplo) {
        String palabra = Movimiento.normalizarAlias(borrador.palabra);
        if (palabra.length() < 2 || palabra.length() > 80 || (borrador.categoria == null && borrador.cuenta == null))
            throw new IllegalArgumentException("Escribe entre 2 y 80 caracteres y elige una sugerencia.");
        if (ejemplo.trim().isEmpty() || ejemplo.length() > 300)
            throw new IllegalArgumentException("Escribe un aviso ficticio de hasta 300 caracteres.");
        if (Movimiento.leer(ejemplo,"") == null)
            throw new IllegalArgumentException("Escribe un aviso ficticio con entidad, tipo y monto.");
        SQLiteDatabase db = db(app);
        ArrayList<Alias> reglas = alias(app);
        reglas.removeIf(a -> a.id.equals(borrador.id));
        if (reglas.stream().anyMatch(a -> a.palabra.equals(palabra)))
            throw new IllegalArgumentException("Ya hay otra regla con esa palabra.");
        Alias prueba = new Alias(null,palabra,borrador.categoria,borrador.cuenta);
        reglas.add(prueba);
        reglas.sort(java.util.Comparator.<Alias>comparingInt(a -> a.palabra.length()).reversed()
            .thenComparing(a -> a.palabra));
        String normal = Movimiento.normalizarAlias(ejemplo), menciones = mencionarCuenta(ejemplo);
        for (Alias a : reglas) {
            if (!coincideReglaAviso(normal,menciones,a.palabra)) continue;
            String cuenta = null;
            if (a.cuenta != null) {
                try (Cursor c = db.rawQuery("SELECT id FROM cuentas WHERE id=? AND activa=1 AND NOT EXISTS "
                        + "(SELECT 1 FROM monedas_cuentas mc WHERE mc.cuenta_id=cuentas.id AND mc.moneda<>'COP')",
                        new String[]{a.cuenta})) {
                    if (c.moveToFirst()) cuenta = c.getString(0);
                }
            }
            if (a.categoria == null && cuenta == null) continue;
            return new ResultadoSimulacionAlias(a == prueba ? "borrador" : "otra",
                new Alias(a.id,a.palabra,a.categoria,cuenta));
        }
        return new ResultadoSimulacionAlias("sin_coincidencia",null);
    }

    static synchronized void quitarAlias(Context contexto, String id) {
        db(contexto).delete("alias_avisos", "id=?", new String[]{id});
    }

    private static void aplicarAlias(SQLiteDatabase db, String texto, boolean ingreso, ContentValues valores) {
        if (texto == null || texto.isEmpty()) return;
        String normal = Movimiento.normalizarAlias(texto);
        String menciones = mencionarCuenta(texto);
        String sql = "SELECT a.palabra,a.categoria_id,c.id FROM alias_avisos a "
            + "LEFT JOIN cuentas c ON c.id=a.cuenta_id AND c.activa=1 "
            + "AND NOT EXISTS (SELECT 1 FROM monedas_cuentas mc WHERE mc.cuenta_id=c.id AND mc.moneda<>'COP') "
            + "ORDER BY length(a.palabra) DESC,a.palabra";
        try (Cursor c = db.rawQuery(sql, null)) {
            while (c.moveToNext()) {
                if (!coincideReglaAviso(normal, menciones, c.getString(0))) continue;
                String cuenta = c.getString(2);
                String categoria = c.getString(1);
                if (categoria == null && cuenta == null) continue;
                if (categoria != null) valores.put("categoria_id", categoria);
                if (cuenta != null) valores.put(ingreso ? "cuenta_destino_id" : "cuenta_origen_id", cuenta);
                return;
            }
        }
    }

    static synchronized ArrayList<JSONObject> duplicados(Context contexto, String id) {
        ArrayList<JSONObject> lista = new ArrayList<>();
        String sql = "SELECT b.id FROM movimientos a JOIN movimientos b ON b.fecha=a.fecha AND b.tipo=a.tipo "
            + "WHERE a.id=? AND b.id<>a.id AND a.eliminado_ms IS NULL AND b.eliminado_ms IS NULL "
            + "AND a.tipo IN ('ingreso','gasto') AND a.transferencia_id IS NULL AND b.transferencia_id IS NULL "
            + "AND a.banco_legacy<>'' AND a.banco_legacy=b.banco_legacy "
            + "AND a.canal_legacy<>b.canal_legacy "
            + "AND NOT EXISTS (SELECT 1 FROM monedas_movimientos mm WHERE mm.movimiento_id IN (a.id,b.id) AND mm.moneda<>'COP') "
            + "AND ABS(a.registrado_ms-b.registrado_ms)<=1200000 "
            + "AND ABS(a.monto_cent-b.monto_cent)<=MIN(50000,MIN(a.monto_cent,b.monto_cent)/100) "
            + "AND EXISTS (SELECT 1 FROM claves_aviso_android k WHERE k.movimiento_id=a.id) "
            + "AND EXISTS (SELECT 1 FROM claves_aviso_android k WHERE k.movimiento_id=b.id) "
            + "AND NOT EXISTS (SELECT 1 FROM duplicados_descartados d "
            + "WHERE d.primero_id=MIN(a.id,b.id) AND d.segundo_id=MAX(a.id,b.id)) "
            + "ORDER BY ABS(a.monto_cent-b.monto_cent),ABS(a.registrado_ms-b.registrado_ms),b.id LIMIT 8";
        ArrayList<String> ids = new ArrayList<>();
        try (Cursor c = db(contexto).rawQuery(sql, new String[]{id})) {
            while (c.moveToNext()) ids.add(c.getString(0));
        }
        for (String candidato : ids) {
            JSONObject item = detalle(contexto, candidato);
            if (item != null) lista.add(item);
        }
        return lista;
    }

    static synchronized void descartarDuplicado(Context contexto, String uno, String otro) {
        ContentValues datos = new ContentValues();
        boolean orden = uno.compareTo(otro) < 0;
        datos.put("primero_id", orden ? uno : otro);
        datos.put("segundo_id", orden ? otro : uno);
        db(contexto).insertWithOnConflict("duplicados_descartados", null, datos, SQLiteDatabase.CONFLICT_IGNORE);
        avisar(contexto);
    }

    static synchronized void fusionar(Context contexto, String mantener, String unir) {
        SQLiteDatabase db = db(contexto);
        db.beginTransaction();
        try {
            boolean candidato = duplicados(contexto, mantener).stream().anyMatch(d -> unir.equals(d.optString("id")))
                || duplicados(contexto, unir).stream().anyMatch(d -> mantener.equals(d.optString("id")));
            if (!candidato) throw new IllegalStateException("La sugerencia ya no está disponible.");
            ContentValues registro = new ContentValues();
            try (Cursor anotaciones = db.rawQuery("SELECT 1 FROM apartados_ingreso WHERE movimiento_id IN (?,?)",
                    new String[]{mantener, unir})) {
                if (anotaciones.moveToFirst())
                    throw new IllegalArgumentException("Libera primero los apartados virtuales antes de unir los registros.");
            }
            db.execSQL("UPDATE movimientos SET contexto_personal=(SELECT contexto_personal FROM movimientos WHERE id=?) "
                + "WHERE id=? AND contexto_personal=''", new String[]{unir, mantener});
            try (Cursor marcas = db.rawQuery("SELECT 1 FROM movimientos a,movimientos b WHERE a.id=? AND b.id=? "
                    + "AND a.contexto_personal<>'' AND b.contexto_personal<>'' AND a.contexto_personal<>b.contexto_personal",
                    new String[]{mantener, unir})) {
                if (marcas.moveToFirst())
                    throw new IllegalArgumentException("Revisa las etiquetas Trabajo y Personal antes de unir los registros.");
            }
            if (CanalApp.esPruebas(contexto)) {
                try (Cursor c = db.rawQuery("SELECT 1 FROM division_movimiento WHERE movimiento_id IN (?,?) "
                        + "UNION ALL SELECT 1 FROM reembolsos_movimiento WHERE gasto_id IN (?,?) OR ingreso_id IN (?,?)",
                        new String[]{mantener,unir,mantener,unir,mantener,unir})) {
                    if (c.moveToFirst()) throw new IllegalArgumentException(
                        "Quita primero el reparto o vínculo de reembolso antes de fusionar.");
                }
            }
            registro.put("eliminado_ms", System.currentTimeMillis());
            registro.put("fusionado_en_id", mantener);
            if (db.update("movimientos", registro, "id=? AND eliminado_ms IS NULL", new String[]{unir}) != 1) {
                throw new IllegalStateException("El aviso ya no está activo.");
            }
            ContentValues clave = new ContentValues();
            clave.put("movimiento_id", mantener);
            db.update("claves_aviso_android", clave, "movimiento_id=?", new String[]{unir});
            db.execSQL("INSERT OR IGNORE INTO etiquetas_movimiento(movimiento_id,etiqueta_id) "
                + "SELECT ?,etiqueta_id FROM etiquetas_movimiento WHERE movimiento_id=?", new String[]{mantener, unir});
            db.execSQL("INSERT OR IGNORE INTO movimientos_en_lista(lista_id,movimiento_id) "
                + "SELECT lista_id,? FROM movimientos_en_lista WHERE movimiento_id=?", new String[]{mantener, unir});
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
        avisar(contexto);
    }

    static synchronized ResumenMensual resumenMensual(Context contexto, YearMonth mes, String moneda) {
        String desde = mes.atDay(1).toString();
        String hasta = mes.plusMonths(1).atDay(1).toString();
        String sql = "SELECT "
            + "COALESCE(SUM(CASE WHEN tipo='ingreso' AND estado='completo' THEN monto_cent ELSE 0 END), 0), "
            + "COALESCE(SUM(CASE WHEN tipo='gasto' AND estado='completo' THEN monto_cent ELSE 0 END), 0), "
            + "COUNT(CASE WHEN estado<>'completo' THEN 1 END) "
            + "FROM movimientos m LEFT JOIN monedas_movimientos mm ON mm.movimiento_id=m.id "
            + "WHERE eliminado_ms IS NULL AND fecha>=? AND fecha<? AND COALESCE(mm.moneda,'COP')=? AND COALESCE(m.canal_legacy,'')<>'Conciliación'";
        try (Cursor c = db(contexto).rawQuery(sql, new String[]{desde, hasta, moneda})) {
            if (c.moveToFirst()) {
                return new ResumenMensual(c.getLong(0), c.getLong(1), c.getInt(2));
            }
        }
        return new ResumenMensual(0L, 0L, 0);
    }

    static synchronized ArrayList<GastoCategoria> gastosPorCategoria(Context contexto, YearMonth mes, String moneda) {
        String desde = mes.atDay(1).toString();
        String hasta = mes.plusMonths(1).atDay(1).toString();
        String sql = "SELECT COALESCE(cat.nombre, 'Sin categoría') AS nombre, "
            + "COALESCE(SUM(m.monto_cent), 0) AS total_cent, "
            + "COUNT(*) AS cantidad "
            + "FROM movimientos m "
            + "LEFT JOIN categorias cat ON cat.id = m.categoria_id "
            + "LEFT JOIN monedas_movimientos mm ON mm.movimiento_id=m.id "
            + "WHERE m.eliminado_ms IS NULL AND m.tipo = 'gasto' AND m.estado = 'completo' "
            + "AND m.fecha >= ? AND m.fecha < ? AND COALESCE(m.canal_legacy,'')<>'Conciliación' "
            + "AND COALESCE(mm.moneda,'COP')=? "
            + "GROUP BY COALESCE(cat.id, ''), COALESCE(cat.nombre, 'Sin categoría') "
            + "ORDER BY total_cent DESC, nombre ASC";
        if (CanalApp.esPruebas(contexto)) sql = sql.replace("FROM movimientos m", "FROM gastos_repartidos m");
        ArrayList<GastoCategoria> lista = new ArrayList<>();
        try (Cursor c = db(contexto).rawQuery(sql, new String[]{desde, hasta, moneda})) {
            while (c.moveToNext()) {
                lista.add(new GastoCategoria(c.getString(0), c.getLong(1), c.getInt(2)));
            }
        }
        return lista;
    }

    static synchronized java.util.Map<String, long[]> gastosComercios(Context contexto, YearMonth mes, String moneda) {
        String inicio = mes.atDay(1).toString();
        String sql = "SELECT d.comercio,"
            + "SUM(CASE WHEN m.fecha>=? THEN m.monto_cent ELSE 0 END),"
            + "SUM(CASE WHEN m.fecha<? THEN m.monto_cent ELSE 0 END) FROM movimientos m "
            + "JOIN datos_operacion d ON d.movimiento_id=m.id "
            + "LEFT JOIN monedas_movimientos mm ON mm.movimiento_id=m.id "
            + "WHERE m.fecha>=? AND m.fecha<? AND m.eliminado_ms IS NULL AND m.estado='completo' "
            + "AND m.tipo='gasto' AND d.comercio<>'' AND m.transferencia_id IS NULL "
            + "AND COALESCE(mm.moneda,'COP')=? GROUP BY d.comercio ORDER BY 2 DESC,3 DESC,d.comercio";
        java.util.Map<String, long[]> totales = new java.util.LinkedHashMap<>();
        try (Cursor c = db(contexto).rawQuery(sql, new String[]{inicio, inicio, mes.minusMonths(1).atDay(1).toString(),
                mes.plusMonths(1).atDay(1).toString(), moneda})) {
            while (c.moveToNext()) totales.put(c.getString(0), new long[]{c.getLong(1), c.getLong(2)});
        }
        return totales;
    }

    static synchronized JSONArray lista(Context contexto) {
        return consultar(contexto, "", null);
    }

    static synchronized JSONObject detalle(Context contexto, String id) {
        return consultar(contexto, " AND m.id=?", new String[]{id}).optJSONObject(0);
    }

    static synchronized JSONArray listaMes(Context contexto, YearMonth mes) {
        return consultar(contexto, " AND m.fecha>=? AND m.fecha<?",
            new String[]{mes.atDay(1).toString(), mes.plusMonths(1).atDay(1).toString()});
    }

    static synchronized JSONArray listaMes(Context contexto, YearMonth mes, String moneda) {
        return consultar(contexto, " AND m.fecha>=? AND m.fecha<? AND COALESCE(mm.moneda,'COP')=?",
            new String[]{mes.atDay(1).toString(), mes.plusMonths(1).atDay(1).toString(), moneda});
    }

    static synchronized JSONArray listaActividad(Context contexto, LocalDate desde, LocalDate hasta, String moneda) {
        if (desde != null && hasta != null) {
            return consultar(contexto, " AND m.fecha>=? AND m.fecha<=? AND COALESCE(mm.moneda,'COP')=?",
                new String[]{desde.toString(), hasta.toString(), moneda});
        }
        return consultar(contexto, " AND COALESCE(mm.moneda,'COP')=?", new String[]{moneda});
    }

    static synchronized JSONArray listaCuenta(Context contexto, String cuenta, YearMonth mes) {
        return consultar(contexto, " AND ((m.cuenta_origen_id=? AND m.tipo<>'ingreso') OR (m.cuenta_destino_id=? AND m.tipo<>'gasto')) AND m.fecha>=? AND m.fecha<?",
            new String[]{cuenta, cuenta, mes.atDay(1).toString(), mes.plusMonths(1).atDay(1).toString()});
    }

    static synchronized JSONArray paginaHistorialCuenta(Context contexto, String cuenta, YearMonth mes,
            String fechaCursor, long registroCursor, String idCursor) {
        String filtro = " AND ((m.cuenta_origen_id=? AND m.tipo<>'ingreso') OR (m.cuenta_destino_id=? AND m.tipo<>'gasto'))"
            + " AND m.fecha>=? AND m.fecha<?";
        String desde = mes.atDay(1).toString(), hasta = mes.plusMonths(1).atDay(1).toString();
        if (fechaCursor == null) return consultar(contexto, filtro, new String[]{cuenta, cuenta, desde, hasta},
            NavegacionLocal.HISTORIAL_PAGINA + 1);
        String marca = Long.toString(registroCursor);
        return consultar(contexto, filtro + NavegacionLocal.LIMITE_HISTORIAL,
            new String[]{cuenta, cuenta, desde, hasta, fechaCursor, fechaCursor, marca,
                fechaCursor, marca, idCursor}, NavegacionLocal.HISTORIAL_PAGINA + 1);
    }

    static synchronized long comisionesHistorialCuenta(Context contexto, String cuenta, YearMonth mes) {
        try (Cursor c = db(contexto).rawQuery("SELECT COALESCE(SUM(monto_cent),0) FROM movimientos"
                + " WHERE cuenta_origen_id=? AND fecha>=? AND fecha<? AND eliminado_ms IS NULL"
                + " AND categoria_id='comisiones_banco' AND estado='completo' AND tipo='gasto'",
                new String[]{cuenta, mes.atDay(1).toString(), mes.plusMonths(1).atDay(1).toString()})) {
            return c.moveToFirst() ? c.getLong(0) : 0;
        }
    }

    static synchronized JSONArray recientesParaCuadrar(Context contexto, String cuenta, String moneda, LocalDate hoy) {
        return consultar(contexto, " AND (m.cuenta_origen_id=? OR m.cuenta_destino_id=?) "
            + "AND m.estado='completo' AND m.fecha<=? AND COALESCE(mm.moneda,'COP')=?",
            new String[]{cuenta, cuenta, hoy.toString(), moneda}, 5);
    }

    static synchronized void guardarContextoPersonal(Context contexto, String id, String categoria) {
        if (!"".equals(categoria) && !"trabajo".equals(categoria) && !"personal".equals(categoria))
            throw new IllegalArgumentException("Elige Trabajo, Personal o Sin etiqueta.");
        SQLiteDatabase b = db(contexto);
        ContentValues datos = new ContentValues();
        datos.put("contexto_personal", categoria);
        if (b.update("movimientos", datos, "id=? AND eliminado_ms IS NULL AND NOT EXISTS "
                + "(SELECT 1 FROM meses_cerrados WHERE mes=substr(movimientos.fecha,1,7))",
                new String[]{id}) != 1)
            throw new IllegalArgumentException("El movimiento no está disponible o su mes está cerrado.");
    }

    static final class ApartadoIngreso {
        final String nombre;
        final long monto;
        ApartadoIngreso(String nombre, long monto) { this.nombre = nombre; this.monto = monto; }
    }

    static synchronized ApartadoIngreso apartadoIngreso(Context contexto, String id) {
        try (Cursor c = db(contexto).rawQuery("SELECT a.nombre,a.monto_cent FROM apartados_ingreso a "
                + "JOIN movimientos m ON m.id=a.movimiento_id WHERE m.id=? AND m.eliminado_ms IS NULL",
                new String[]{id})) {
            return c.moveToFirst() ? new ApartadoIngreso(c.getString(0), c.getLong(1)) : null;
        }
    }

    static synchronized void guardarApartadoIngreso(Context contexto, String id, String cuenta,
                                                      String nombre, long monto) {
        nombre = nombre.trim();
        if (nombre.isEmpty() || nombre.length() > 60 || monto <= 0)
            throw new IllegalArgumentException("Escribe un nombre de hasta 60 caracteres y un monto positivo.");
        SQLiteDatabase b = db(contexto);
        b.beginTransaction();
        try {
            try (Cursor c = b.rawQuery("SELECT m.monto_cent FROM movimientos m WHERE m.id=? AND m.tipo='ingreso' "
                    + "AND m.estado='completo' AND m.eliminado_ms IS NULL AND m.transferencia_id IS NULL "
                    + "AND COALESCE(m.canal_legacy,'')<>'Conciliación' AND m.cuenta_destino_id=?",
                    new String[]{id, cuenta})) {
                if (!c.moveToFirst() || monto > c.getLong(0))
                    throw new IllegalArgumentException("El apartado no puede superar el ingreso confirmado.");
            }
            ContentValues datos = new ContentValues();
            datos.put("movimiento_id", id);
            datos.put("cuenta_id", cuenta);
            datos.put("nombre", nombre);
            datos.put("monto_cent", monto);
            b.insertWithOnConflict("apartados_ingreso", null, datos, SQLiteDatabase.CONFLICT_REPLACE);
            b.setTransactionSuccessful();
        } finally {
            b.endTransaction();
        }
    }

    static synchronized Cursor apartadosDeCuenta(Context contexto, String id) {
        return db(contexto).rawQuery("SELECT a.movimiento_id,a.nombre,a.monto_cent FROM apartados_ingreso a "
            + "JOIN movimientos m ON m.id=a.movimiento_id WHERE a.cuenta_id=? AND m.eliminado_ms IS NULL "
            + "ORDER BY m.fecha DESC,m.registrado_ms DESC,m.id", new String[]{id});
    }

    static synchronized void liberarApartadoIngreso(Context contexto, String id) {
        db(contexto).delete("apartados_ingreso", "movimiento_id=?", new String[]{id});
    }

    static synchronized boolean mesCerrado(Context contexto, YearMonth mes) {
        return existe(db(contexto), "meses_cerrados", "mes", mes.toString());
    }

    static synchronized void cambiarCierre(Context contexto, YearMonth mes, boolean cerrar) {
        SQLiteDatabase db = db(contexto);
        String clave = mes.toString();
        db.beginTransaction();
        try {
            if (!cerrar) {
                db.delete("meses_cerrados", "mes=?", new String[]{clave});
            } else {
                if (!mes.isBefore(YearMonth.now(BOGOTA)))
                    throw new IllegalArgumentException("Puedes cerrar un mes cuando haya terminado.");
                try (Cursor c = db.rawQuery("SELECT 1 FROM movimientos WHERE fecha>=? AND fecha<? "
                        + "AND estado<>'completo' AND eliminado_ms IS NULL LIMIT 1",
                        new String[]{mes.atDay(1).toString(), mes.plusMonths(1).atDay(1).toString()})) {
                    if (c.moveToFirst()) throw new IllegalArgumentException("Confirma o descarta los pendientes de ese mes antes de cerrarlo.");
                }
                ContentValues valores = new ContentValues();
                valores.put("mes", clave);
                valores.put("cerrado_ms", System.currentTimeMillis());
                db.insertWithOnConflict("meses_cerrados", null, valores, SQLiteDatabase.CONFLICT_IGNORE);
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
        avisar(contexto);
    }

    static synchronized String conciliar(Context contexto, String cuenta, LocalDate fecha,
                                          long saldoVisto, long real, String motivo) {
        SQLiteDatabase db = db(contexto);
        String id = UUID.randomUUID().toString();
        db.beginTransaction();
        try {
            if (!CuentasLocales.esActiva(db, cuenta)) throw new IllegalArgumentException("Activa la cuenta para conciliar.");
            CuentasLocales.Saldo saldo = CuentasLocales.buscarSaldo(CuentasLocales.saldos(contexto, fecha), cuenta);
            if (saldo == null || saldo.total != saldoVisto) {
                throw new IllegalArgumentException("El saldo registrado cambió. Vuelve a abrir la conciliación.");
            }
            long diferencia = Math.subtractExact(real, saldo.total);
            if (diferencia == 0) return null;
            long monto = Math.abs(diferencia);
            if (monto > 99_999_999_999_999L) throw new IllegalArgumentException("La diferencia supera el tamaño de un ajuste.");
            ContentValues valores = movimiento(id, diferencia > 0 ? "ingreso" : "gasto", fecha,
                System.currentTimeMillis(), monto, "completo");
            valores.put(diferencia > 0 ? "cuenta_destino_id" : "cuenta_origen_id", cuenta);
            valores.put("canal_legacy", "Conciliación");
            valores.put("motivo", motivo.isEmpty() ? "Ajuste de saldo" : motivo);
            db.insertOrThrow("movimientos", null, valores);
            CatalogoLocal.guardarMonedaMovimiento(db, id, saldo.moneda);
            ContentValues datos = new ContentValues();
            datos.put("movimiento_id", id);
            datos.put("saldo_real_cent", real);
            db.insertOrThrow("datos_operacion", null, datos);
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
        avisar(contexto);
        return id;
    }

    private static void guardarReferencia(SQLiteDatabase db, String id, String referencia) {
        if (referencia == null) return;
        String limpia = referencia.trim();
        if (limpia.length() > 120) throw new IllegalArgumentException("La referencia admite hasta 120 caracteres.");
        if (limpia.isEmpty()) {
            ContentValues datos = new ContentValues();
            datos.put("referencia", "");
            db.update("datos_operacion", datos, "movimiento_id=?", new String[]{id});
        } else {
            ContentValues datos = new ContentValues();
            datos.put("referencia", limpia);
            if (db.update("datos_operacion", datos, "movimiento_id=?", new String[]{id}) == 0) {
                datos.put("movimiento_id", id);
                db.insertOrThrow("datos_operacion", null, datos);
            }
        }
    }

    private static void guardarComercio(SQLiteDatabase db, String id, String comercio) {
        if (comercio.isEmpty()) return;
        ContentValues datos = new ContentValues();
        datos.put("comercio", comercio);
        if (db.update("datos_operacion", datos, "movimiento_id=?", new String[]{id}) == 0) {
            datos.put("movimiento_id", id);
            db.insertOrThrow("datos_operacion", null, datos);
        }
    }

    private static JSONArray consultar(Context contexto, String filtro, String[] argumentos) {
        return consultar(contexto, filtro, argumentos, 0);
    }

    private static JSONArray consultar(Context contexto, String filtro, String[] argumentos, int limite) {
        String sql = "SELECT m.id,m.tipo,m.fecha,m.registrado_ms,m.monto_cent,m.motivo,m.estado,"
            + "m.banco_legacy,m.emisor_legacy,m.banco_origen_legacy,m.medio_legacy,m.canal_legacy,"
            + "bo.nombre,bd.nombre,bo.nombre || ' · ' || tor.nombre || CASE WHEN co.nombre='Principal' THEN '' ELSE ' · ' || co.nombre END,"
            + "bd.nombre || ' · ' || tde.nombre || CASE WHEN cd.nombre='Principal' THEN '' ELSE ' · ' || cd.nombre END,"
            + "cat.nombre,s.estado,s.impuesto_cent,s.tope_cent,s.uvt_cent,"
            + "m.cuenta_origen_id,m.cuenta_destino_id,m.categoria_id,(SELECT SUM(com.monto_cent) FROM movimientos com WHERE com.transferencia_id=m.id AND com.eliminado_ms IS NULL),m.transferencia_id "
            + ",COALESCE(mm.moneda,'COP'),"
            + "CASE WHEN m.tipo='transferencia' AND bo.id='efectivo' AND bd.id<>'efectivo' THEN 1 ELSE 0 END,d.referencia,d.saldo_real_cent,"
            + "CASE WHEN m.tipo='transferencia' AND bo.id<>'efectivo' AND bd.id='efectivo' THEN 1 ELSE 0 END,d.comercio,"
            + "(SELECT group_concat(nombre,', ') FROM (SELECT e.nombre FROM etiquetas e "
            + "JOIN etiquetas_movimiento em ON em.etiqueta_id=e.id WHERE em.movimiento_id=m.id ORDER BY e.clave)),"
            + "EXISTS(SELECT 1 FROM ocurrencias_recurrentes r WHERE r.movimiento_id=m.id),m.contexto_personal "
            + "FROM movimientos m LEFT JOIN cuentas co ON co.id=m.cuenta_origen_id "
            + "LEFT JOIN tipos_cuenta tor ON tor.id=co.tipo_id LEFT JOIN bancos bo ON bo.id=tor.banco_id "
            + "LEFT JOIN cuentas cd ON cd.id=m.cuenta_destino_id "
            + "LEFT JOIN tipos_cuenta tde ON tde.id=cd.tipo_id LEFT JOIN bancos bd ON bd.id=tde.banco_id "
            + "LEFT JOIN categorias cat ON cat.id=m.categoria_id "
            + "LEFT JOIN snapshots_gmf s ON s.movimiento_id=m.id "
            + "LEFT JOIN monedas_movimientos mm ON mm.movimiento_id=m.id "
            + "LEFT JOIN datos_operacion d ON d.movimiento_id=m.id "
            + "WHERE m.eliminado_ms IS NULL "
            + filtro + " ORDER BY m.fecha DESC,m.registrado_ms DESC,m.id";
        return consultarOrdenado(contexto, limite > 0 ? sql + " LIMIT " + limite : sql, argumentos);
    }

    private static JSONArray consultarOrdenado(Context contexto, String sql, String[] argumentos) {
        JSONArray registros = new JSONArray();
        try (Cursor c = db(contexto).rawQuery(sql, argumentos)) {
            while (c.moveToNext()) {
                String tipo = c.getString(1);
                String banco = "ingreso".equals(tipo) ? cadena(c, 13) : cadena(c, 12);
                registros.put(new JSONObject()
                    .put("id", c.getString(0)).put("tipo", tipo).put("ingreso", "ingreso".equals(tipo))
                    .put("fechaCivil", c.getString(2)).put("fecha", c.getLong(3))
                    .put("monto", BigDecimal.valueOf(c.getLong(4), 2).toPlainString())
                    .put("motivo", cadena(c, 5)).put("estado", c.getString(6))
                    .put("banco", banco.isEmpty() ? cadena(c, 7) : banco)
                    .put("bancoReportante", cadena(c, 8)).put("bancoOrigen", cadena(c, 9))
                    .put("medio", cadena(c, 10)).put("origen", cadena(c, 11))
                    .put("bancoDestino", cadena(c, 13))
                    .put("cuentaOrigen", cadena(c, 14)).put("cuentaDestino", cadena(c, 15))
                    .put("categoria", cadena(c, 16)).put("gmfEstado", cadena(c, 17))
                    .put("gmfCent", c.isNull(18) ? JSONObject.NULL : c.getLong(18))
                    .put("gmfTope", c.isNull(19) ? JSONObject.NULL : c.getLong(19))
                    .put("gmfUvt", c.isNull(20) ? JSONObject.NULL : c.getLong(20))
                    .put("cuentaOrigenId", cadena(c, 21))
                    .put("cuentaDestinoId", cadena(c, 22))
                    .put("categoriaId", cadena(c, 23))
                    .put("comisionCent", c.isNull(24) ? JSONObject.NULL : c.getLong(24))
                    .put("transferenciaId", cadena(c, 25)).put("moneda", c.getString(26))
                    .put("consignacion", c.getInt(27) == 1)
                    .put("referencia", cadena(c, 28))
                    .put("saldoConciliado", c.isNull(29) ? JSONObject.NULL : c.getLong(29))
                    .put("retiro", c.getInt(30) == 1).put("comercio", cadena(c, 31))
                    .put("etiquetas", cadena(c, 32)).put("recurrente", c.getInt(33) != 0)
                    .put("contextoPersonal", c.getString(34)));
            }
        } catch (JSONException error) {
            throw new IllegalStateException(error);
        }
        return registros;
    }

    private static String cadena(Cursor c, int columna) {
        return c.isNull(columna) ? "" : c.getString(columna);
    }

    static synchronized String guardar(Context contexto, Movimiento movimiento, String canal, String clave,
                                        long fecha, String textoAviso) {
        SQLiteDatabase db = db(contexto);
        String id = UUID.randomUUID().toString();
        db.beginTransaction();
        try {
            // Keep deduplication with copies made before identifier minimization, without rewriting them.
            String claveLocal = CanalApp.esPruebas(contexto) ? ClavePrivadaAviso.minimizada(clave) : clave;
            if (!clave.isEmpty() && (existe(db, "claves_aviso_android", "clave", claveLocal)
                    || (!claveLocal.equals(clave) && existe(db, "claves_aviso_android", "clave", clave))))
                return null;
            if (mesCerrado(contexto, YearMonth.from(fechaCivil(fecha)))) return null;
            ContentValues valores = movimiento(id, movimiento.ingreso ? "ingreso" : "gasto",
                fechaCivil(fecha), fecha, centavos(movimiento.monto), "parcial");
            valores.put("banco_legacy", movimiento.banco);
            valores.put("emisor_legacy", movimiento.bancoReportante);
            valores.put("banco_origen_legacy", movimiento.bancoOrigen);
            valores.put("medio_legacy", movimiento.medio);
            valores.put("canal_legacy", canal);
            String comercio = textoAviso == null ? "" : Movimiento.comercio(textoAviso);
            String normal = textoAviso == null ? "" : Movimiento.normalizarAlias(textoAviso);
            String categoriaFinanciera = categoriaCatalogo(db, CategoriasFinancieras.sugerida(normal,
                movimiento.ingreso ? AsistenteMonai.Tipo.INGRESO : AsistenteMonai.Tipo.GASTO));
            if (categoriaFinanciera != null) valores.put("categoria_id", categoriaFinanciera);
            else if (!movimiento.ingreso) {
                if (Movimiento.coincideAlias(normal, "cuota de manejo")
                        || Movimiento.coincideAlias(normal, "comision por retiro")
                        || Movimiento.coincideAlias(normal, "comision bancaria")) {
                    valores.put("categoria_id", "comisiones_banco");
                } else if (!comercio.isEmpty() && !Movimiento.plataforma(comercio)) {
                    valores.put("categoria_id", "mercado");
                }
            }
            aplicarAlias(db, textoAviso, movimiento.ingreso, valores);
            db.insertOrThrow("movimientos", null, valores);
            guardarComercio(db, id, comercio);
            registrarClave(db, id, claveLocal);
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
        avisar(contexto);
        return id;
    }

    private static ContentValues movimiento(String id, String tipo, LocalDate fecha, long registrado,
                                             long centavos, String estado) {
        ContentValues valores = new ContentValues();
        valores.put("id", id);
        valores.put("tipo", tipo);
        valores.put("fecha", fecha.toString());
        valores.put("registrado_ms", registrado);
        valores.put("monto_cent", centavos);
        valores.put("estado", estado);
        return valores;
    }

    static synchronized ArrayList<Opcion> colecciones(Context contexto) {
        return opciones(contexto, "SELECT id,nombre FROM listas_movimientos ORDER BY clave");
    }

    static synchronized String guardarColeccion(Context contexto, String id, String texto) {
        String nombre = texto.trim().replaceAll("\\s+", " ");
        String clave = Movimiento.normalizarAlias(nombre);
        if (nombre.length() > 80 || clave.isEmpty() || clave.length() > 80) {
            throw new IllegalArgumentException("Escribe un nombre de hasta 80 caracteres para la lista.");
        }
        SQLiteDatabase db = db(contexto);
        ContentValues valores = new ContentValues();
        valores.put("nombre", nombre);
        valores.put("clave", clave);
        try {
            if (id == null) {
                id = UUID.randomUUID().toString();
                valores.put("id", id);
                db.insertOrThrow("listas_movimientos", null, valores);
            } else if (db.update("listas_movimientos", valores, "id=?", new String[]{id}) == 0) {
                throw new IllegalStateException("La lista ya no está disponible.");
            }
        } catch (android.database.sqlite.SQLiteConstraintException error) {
            throw new IllegalArgumentException("Ya existe una lista con ese nombre.");
        }
        avisar(contexto);
        return id;
    }

    static synchronized void eliminarColeccion(Context contexto, String id) {
        db(contexto).delete("listas_movimientos", "id=?", new String[]{id});
        avisar(contexto);
    }

    static synchronized JSONArray movimientosColeccion(Context contexto, String id) {
        return consultar(contexto, " AND EXISTS(SELECT 1 FROM movimientos_en_lista ml "
            + "WHERE ml.lista_id=? AND ml.movimiento_id=m.id)", new String[]{id});
    }

    static java.util.Map<String, ResumenMensual> resumenColeccion(JSONArray movimientos) {
        java.util.Map<String, ResumenMensual> totales = new java.util.TreeMap<>();
        for (int i = 0; i < movimientos.length(); i++) {
            JSONObject item = movimientos.optJSONObject(i);
            String tipo = item.optString("tipo");
            if ("transferencia".equals(tipo) || "Conciliación".equals(item.optString("origen"))) continue;
            String moneda = item.optString("moneda", CatalogoLocal.COP);
            ResumenMensual previo = totales.getOrDefault(moneda, new ResumenMensual(0L, 0L, 0));
            boolean confirmado = "completo".equals(item.optString("estado"));
            long monto = new BigDecimal(item.optString("monto")).movePointRight(2).longValueExact();
            totales.put(moneda, new ResumenMensual(
                previo.ingresosCent + (confirmado && "ingreso".equals(tipo) ? monto : 0L),
                previo.gastosCent + (confirmado && "gasto".equals(tipo) ? monto : 0L),
                previo.pendientes + (confirmado ? 0 : 1)));
        }
        return totales;
    }

    static synchronized Set<String> coleccionesMovimiento(Context contexto, String movimiento) {
        Set<String> ids = new java.util.HashSet<>();
        try (Cursor cursor = db(contexto).rawQuery(
                "SELECT lista_id FROM movimientos_en_lista WHERE movimiento_id=?", new String[]{movimiento})) {
            while (cursor.moveToNext()) ids.add(cursor.getString(0));
        }
        return ids;
    }

    static synchronized void actualizarColecciones(Context contexto, String movimiento, Set<String> listas) {
        SQLiteDatabase db = db(contexto);
        db.beginTransaction();
        try {
            db.delete("movimientos_en_lista", "movimiento_id=?", new String[]{movimiento});
            for (String lista : listas) vincularMovimiento(db, lista, movimiento);
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
        avisar(contexto);
    }

    static synchronized void agregarAColeccion(Context contexto, String lista, Set<String> movimientos) {
        SQLiteDatabase db = db(contexto);
        db.beginTransaction();
        try {
            for (String movimiento : movimientos) vincularMovimiento(db, lista, movimiento);
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
        avisar(contexto);
    }

    private static void vincularMovimiento(SQLiteDatabase db, String lista, String movimiento) {
        db.execSQL("INSERT OR IGNORE INTO movimientos_en_lista(lista_id,movimiento_id) "
            + "SELECT l.id,m.id FROM listas_movimientos l,movimientos m WHERE l.id=? AND m.id=? AND m.eliminado_ms IS NULL",
            new String[]{lista, movimiento});
    }

    static synchronized ArrayList<Opcion> etiquetas(Context contexto) {
        return opciones(contexto, "SELECT id,nombre FROM etiquetas ORDER BY clave");
    }

    static synchronized void guardarEtiquetas(Context contexto, String id, String texto) {
        java.util.List<String> nombres = Etiquetas.leer(texto);
        SQLiteDatabase db = db(contexto);
        db.beginTransaction();
        try {
            try (Cursor movimiento = db.rawQuery("SELECT fecha FROM movimientos WHERE id=? AND eliminado_ms IS NULL",
                    new String[]{id})) {
                if (!movimiento.moveToFirst()) throw new IllegalStateException("El movimiento ya no está disponible.");
                if (existe(db, "meses_cerrados", "mes", movimiento.getString(0).substring(0, 7)))
                    throw new IllegalStateException("Reabre el mes en Reportes antes de editar.");
            }
            db.delete("etiquetas_movimiento", "movimiento_id=?", new String[]{id});
            asociarEtiquetas(db, id, nombres);
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
        avisar(contexto);
    }

    static synchronized void guardarEtiqueta(Context contexto, String id, String texto) {
        String nombre = Etiquetas.nombre(texto);
        String clave = Movimiento.normalizarAlias(nombre);
        SQLiteDatabase db = db(contexto);
        ContentValues valores = new ContentValues();
        valores.put("nombre", nombre);
        valores.put("clave", clave);
        try {
            if (id == null) {
                valores.put("id", UUID.randomUUID().toString());
                db.insertOrThrow("etiquetas", null, valores);
            } else db.update("etiquetas", valores, "id=?", new String[]{id});
        } catch (android.database.sqlite.SQLiteConstraintException error) {
            throw new IllegalArgumentException("Ya existe una etiqueta con ese nombre.");
        }
        avisar(contexto);
    }

    static synchronized void eliminarEtiqueta(Context contexto, String id) {
        db(contexto).delete("etiquetas", "id=?", new String[]{id});
        avisar(contexto);
    }

    private static void asociarEtiquetas(SQLiteDatabase db, String movimiento, java.util.List<String> nombres) {
        for (String nombre : nombres) {
            String clave = Movimiento.normalizarAlias(nombre);
            if (!existe(db, "etiquetas", "clave", clave)) {
                db.execSQL("INSERT INTO etiquetas(id,nombre,clave) VALUES(?,?,?)",
                    new String[]{UUID.randomUUID().toString(), nombre, clave});
            }
            db.execSQL("INSERT OR IGNORE INTO etiquetas_movimiento(movimiento_id,etiqueta_id) "
                + "SELECT ?,id FROM etiquetas WHERE clave=?", new String[]{movimiento, clave});
        }
    }

    static final class ResultadoCsv {
        int nuevos;
        boolean archivoRepetido;
        int repetidos;
        int cerrados;
        int rechazadosRestantes;
    }

    static boolean csvYaImportado(Context contexto, String huella) {
        String clave = ImportacionCsv.claveArchivo(huella);
        return !clave.isEmpty() && existe(db(contexto), "preferencias", "clave", clave);
    }

    static java.util.Set<Integer> csvRechazadas(Context contexto, String huella) {
        return csvRechazadas(db(contexto), ImportacionCsv.claveArchivo(huella));
    }

    private static java.util.Set<Integer> csvRechazadas(SQLiteDatabase db, String clave) {
        java.util.Set<Integer> resultado = new java.util.TreeSet<>();
        if (clave.isEmpty()) return resultado;
        try (Cursor c = db.rawQuery("SELECT valor FROM preferencias WHERE clave=?", new String[]{clave + ":rechazadas"})) {
            if (c.moveToFirst()) for (String fila : c.getString(0).split(",")) {
                try {
                    int n = Integer.parseInt(fila);
                    if (n >= 2 && n < 20002) resultado.add(n);
                } catch (NumberFormatException ignorar) { }
            }
        }
        return resultado;
    }

    static synchronized ResultadoCsv guardarCsv(Context contexto, ImportacionCsv.Vista vista, String cuenta) {
        SQLiteDatabase db = db(contexto);
        ResultadoCsv resultado = new ResultadoCsv();
        java.util.HashMap<String, String> categorias = new java.util.HashMap<>();
        db.beginTransaction();
        try {
            String claveArchivo = ImportacionCsv.claveArchivo(vista.huella);
            boolean aplicado = !claveArchivo.isEmpty() && existe(db, "preferencias", "clave", claveArchivo);
            java.util.Set<Integer> rechazadas = csvRechazadas(db, claveArchivo);
            if (aplicado != vista.correccion) {
                resultado.archivoRepetido = true;
                return resultado;
            }
            if (!vista.correccion) rechazadas.addAll(vista.rechazadas);
            String monedaCuenta = cuenta != null && CuentasLocales.esActiva(db, cuenta)
                ? CatalogoLocal.monedaCuenta(db, cuenta) : null;
            for (Opcion categoria : categorias(contexto))
                categorias.putIfAbsent(Movimiento.normalizarAlias(categoria.nombre), categoria.id);
            for (ImportacionCsv.Fila fila : vista.movimientos) {
                if (vista.correccion && !rechazadas.contains(fila.renglon)) {
                    resultado.repetidos++;
                    continue;
                }
                if (existe(db, "movimientos", "id", fila.id)) {
                    resultado.repetidos++;
                    rechazadas.remove(fila.renglon);
                    continue;
                }
                if (existe(db, "meses_cerrados", "mes", YearMonth.from(fila.fecha).toString())) {
                    resultado.cerrados++;
                    continue;
                }
                boolean asociar = fila.moneda.equals(monedaCuenta) && !"transferencia".equals(fila.tipo);
                ContentValues valores = movimiento(fila.id, fila.tipo, fila.fecha,
                    System.currentTimeMillis(), fila.montoCent, "parcial");
                if (asociar) {
                    valores.put("ingreso".equals(fila.tipo) ? "cuenta_destino_id" : "cuenta_origen_id", cuenta);
                }
                valores.put("motivo", fila.motivo);
                valores.put("canal_legacy", "Importación CSV");
                if (!fila.categoria.isEmpty()) {
                    String clave = Movimiento.normalizarAlias(fila.categoria);
                    String id = categorias.get(clave);
                    if (id == null) {
                        id = "cat_" + UUID.randomUUID().toString();
                        ContentValues categoria = new ContentValues();
                        categoria.put("id", id);
                        categoria.put("nombre", fila.categoria);
                        db.insertOrThrow("categorias", null, categoria);
                        categorias.put(clave, id);
                    }
                    valores.put("categoria_id", id);
                }
                db.insertOrThrow("movimientos", null, valores);
                CatalogoLocal.guardarMonedaMovimiento(db, fila.id, fila.moneda);
                guardarComercio(db, fila.id, Movimiento.comercio(fila.motivo));
                asociarEtiquetas(db, fila.id, fila.etiquetas);
                resultado.nuevos++;
                rechazadas.remove(fila.renglon);
            }
            // Se registra en la misma transacción; una escritura fallida no bloquea un nuevo intento.
            if (!aplicado && !claveArchivo.isEmpty()
                    && (resultado.nuevos > 0 || resultado.repetidos > 0 || !rechazadas.isEmpty()))
                db.execSQL("INSERT INTO preferencias(clave,valor) VALUES(?, '1')", new String[]{claveArchivo});
            if (!claveArchivo.isEmpty()) {
                String claveFilas = claveArchivo + ":rechazadas";
                if (rechazadas.isEmpty()) db.delete("preferencias", "clave=?", new String[]{claveFilas});
                else {
                    java.util.StringJoiner indices = new java.util.StringJoiner(",");
                    for (int fila : rechazadas) indices.add(Integer.toString(fila));
                    ContentValues valores = new ContentValues();
                    valores.put("clave", claveFilas);
                    valores.put("valor", indices.toString());
                    db.replaceOrThrow("preferencias", null, valores);
                }
            }
            resultado.rechazadosRestantes = rechazadas.size();
            if (CanalApp.esPruebas(contexto))
                TrazabilidadReview.anotarImportacion(db, resultado.nuevos, vista.omitidas, resultado.repetidos + resultado.cerrados);
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
        if (resultado.nuevos > 0) avisar(contexto);
        return resultado;
    }

    static synchronized String guardarManual(Context contexto, String tipo, LocalDate fecha, long montoCent,
                                String origen, String destino, String categoria, String motivo,
                                String estado, Long acumuladoCent, long comisionCent, String medio, String referencia) {
        SQLiteDatabase db = db(contexto);
        String id;
        db.beginTransaction();
        try {
            id = insertarManual(db, tipo, fecha, montoCent, origen, destino, categoria, motivo,
                estado, acumuladoCent, comisionCent, medio, referencia);
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
        avisar(contexto);
        return id;
    }

    /** La operación se reserva antes de las mutaciones y se finaliza junto a ellas. */
    static synchronized NegocioLocal.Comprobante guardarComprobanteVenta(Context contexto,String token,
            String cliente,String concepto,Long loteId,long cantidad,long precioCent,long importe,
            String modo,String cuenta,String movimientoExistente) {
        validarModuloComprobante(contexto,token);
        cliente=ComprobanteVenta.texto(cliente,80,"el nombre del cliente");
        concepto=ComprobanteVenta.texto(concepto,90,"el producto o servicio");
        long total=ComprobanteVenta.total(cantidad,precioCent);
        ComprobanteVenta.pago(importe,total,modo);
        if("pendiente".equals(modo)) cuenta=null;
        if(!"existente".equals(modo)) movimientoExistente=null;
        String huella=ComprobanteVenta.huella("venta",cliente,concepto,loteId==null?null:loteId.toString(),
            Long.toString(cantidad),Long.toString(precioCent),Long.toString(importe),modo,cuenta,movimientoExistente);
        LocalDate fecha=LocalDate.now(BOGOTA);
        SQLiteDatabase db=db(contexto);
        NegocioLocal.Comprobante resultado;
        boolean creado=false;
        db.beginTransaction();
        try {
            resultado=resultadoOperacionComprobante(db,token,"venta",huella);
            if(resultado==null) {
                if(NegocioLocal.comprobante(db,token)!=null)
                    throw new IllegalStateException("Este comprobante ya existía. Revisa su historial antes de registrar otro.");
                if(mesCerrado(contexto,YearMonth.from(fecha))) throw new IllegalStateException("El mes está cerrado.");
                NegocioLocal.reservarOperacionComprobante(db,token,"venta",huella,importe,fecha.toString());
                String movimientoId="pendiente".equals(modo)?null:ingresoComprobante(db,fecha,importe,
                    modo,cuenta,movimientoExistente,concepto,loteId==null,token);
                ContentValues sale=new ContentValues();
                sale.put("referencia",concepto); sale.put("fecha",fecha.toString()); sale.put("total_cent",total);
                long ventaId=db.insertOrThrow("negocio_ventas",null,sale);
                Long salidaId=null;
                if(loteId!=null) {
                    ContentValues salida=new ContentValues(); salida.put("lote_id",loteId);
                    salida.put("fecha",fecha.toString()); salida.put("unidades",cantidad);
                    salidaId=db.insertOrThrow("negocio_salidas",null,salida);
                }
                if(movimientoId!=null) vincularIngresoComprobante(db,ventaId,movimientoId,importe);
                ContentValues comprobante=new ContentValues(); comprobante.put("venta_id",ventaId);
                comprobante.put("token",token); comprobante.put("cliente",cliente);
                comprobante.put("concepto",concepto); comprobante.put("clase",loteId==null?"servicio":"producto");
                comprobante.put("cantidad",cantidad); comprobante.put("precio_cent",precioCent);
                comprobante.put("salida_id",salidaId); comprobante.put("movimiento_original_id",movimientoId);
                db.insertOrThrow("negocio_comprobantes",null,comprobante);
                NegocioLocal.finalizarOperacionComprobante(db,token,ventaId,movimientoId);
                resultado=NegocioLocal.comprobante(db,token);
                if(resultado==null) throw new IllegalStateException("No se pudo verificar el comprobante.");
                creado=true;
            }
            db.setTransactionSuccessful();
        } finally {db.endTransaction();}
        if(creado) avisar(contexto);
        return resultado;
    }

    static synchronized NegocioLocal.Comprobante guardarAbonoComprobante(Context contexto,String token,
            long ventaId,long importe,String modo,String cuenta,String existente) {
        validarModuloComprobante(contexto,token);
        if("pendiente".equals(modo)) throw new IllegalArgumentException("Un abono requiere dinero realmente recibido.");
        ComprobanteVenta.pago(importe,ComprobanteVenta.LIMITE_CENT,modo);
        if(!"existente".equals(modo)) existente=null;
        String huella=ComprobanteVenta.huella("abono",Long.toString(ventaId),Long.toString(importe),modo,cuenta,existente);
        LocalDate fecha=LocalDate.now(BOGOTA);
        SQLiteDatabase db=db(contexto);
        NegocioLocal.Comprobante resultado;
        boolean creado=false;
        db.beginTransaction();
        try {
            resultado=resultadoOperacionComprobante(db,token,"abono",huella);
            if(resultado==null) {
                resultado=NegocioLocal.comprobanteVenta(db,ventaId);
                if(resultado==null) throw new IllegalArgumentException("No existe el comprobante.");
                if(mesCerrado(contexto,YearMonth.from(fecha))) throw new IllegalStateException("El mes está cerrado.");
                NegocioLocal.reservarOperacionComprobante(db,token,"abono",huella,importe,fecha.toString());
                String mov=ingresoComprobante(db,fecha,importe,modo,cuenta,existente,
                    resultado.concepto,"servicio".equals(resultado.clase),token);
                // La capacidad de cobros se vuelve a validar dentro de esta transacción; un exceso revierte también el ingreso.
                vincularIngresoComprobante(db,ventaId,mov,importe);
                NegocioLocal.finalizarOperacionComprobante(db,token,ventaId,mov);
                creado=true;
            }
            db.setTransactionSuccessful();
        } finally {db.endTransaction();}
        if(creado) avisar(contexto);
        return resultado;
    }

    /** Pedido de varias líneas: una venta y como máximo un ingreso por pago confirmado. */
    static synchronized NegocioLocal.Pedido guardarPedidoAgrupado(Context contexto,String token,String cliente,
            java.util.List<PedidoAgrupado.Linea> lineas,long importe,String modo,String cuenta,String existente){
        validarModuloPedido(contexto,token);
        cliente=ComprobanteVenta.texto(cliente,80,"el nombre del cliente");
        lineas=java.util.Collections.unmodifiableList(new ArrayList<>(lineas));
        long total=PedidoAgrupado.total(lineas,true);
        ComprobanteVenta.pago(importe,total,modo);
        if("pendiente".equals(modo))cuenta=null;
        if(!"existente".equals(modo))existente=null;
        String huella=PedidoAgrupado.huella(cliente,lineas,importe,modo,cuenta,existente);
        LocalDate fecha=LocalDate.now(BOGOTA);
        SQLiteDatabase db=db(contexto);NegocioLocal.Pedido resultado;boolean creado=false;
        db.beginTransaction();
        try{
            resultado=resultadoOperacionPedido(db,token,"pedido",huella);
            if(resultado==null){
                if(NegocioLocal.pedido(db,token)!=null)throw new IllegalStateException("El pedido ya existe. Revisa su historial.");
                if(mesCerrado(contexto,YearMonth.from(fecha)))throw new IllegalStateException("El mes está cerrado.");
                NegocioLocal.reservarOperacionPedido(db,token,"pedido",huella,importe,fecha.toString(),cuenta);
                ContentValues venta=new ContentValues();venta.put("referencia","Pedido interno "+token.substring(0,8));
                venta.put("fecha",fecha.toString());venta.put("total_cent",total);
                long ventaId=db.insertOrThrow("negocio_ventas",null,venta);
                int pos=0;
                for(PedidoAgrupado.Linea l:lineas){
                    Long salidaId=null;
                    if(!l.servicio()){
                        ContentValues salida=new ContentValues();salida.put("lote_id",l.loteId);
                        salida.put("fecha",fecha.toString());salida.put("unidades",l.cantidad);
                        salidaId=db.insertOrThrow("negocio_salidas",null,salida);
                    }
                    ContentValues fila=new ContentValues();fila.put("venta_id",ventaId);fila.put("posicion",++pos);
                    fila.put("clave_linea",l.clave);fila.put("clase",l.servicio()?"servicio":"producto");
                    fila.put("concepto",l.concepto);fila.put("cantidad",l.cantidad);fila.put("precio_cent",l.precioCent);
                    fila.put("lote_id",l.loteId);fila.put("salida_id",salidaId);
                    db.insertOrThrow("negocio_pedido_lineas",null,fila);
                }
                // No se registra un ingreso por línea. Se conserva un único cobro real para toda la venta.
                String mov="pendiente".equals(modo)?null:ingresoComprobante(db,fecha,importe,modo,cuenta,existente,
                    "Pedido interno "+token.substring(0,8),PedidoAgrupado.soloServicios(lineas),token);
                if(mov!=null)vincularIngresoComprobante(db,ventaId,mov,importe);
                ContentValues cabecera=new ContentValues();cabecera.put("venta_id",ventaId);cabecera.put("token",token);
                cabecera.put("cliente",cliente);cabecera.put("cantidad_lineas",lineas.size());cabecera.put("movimiento_original_id",mov);
                db.insertOrThrow("negocio_pedidos",null,cabecera);
                NegocioLocal.finalizarOperacionPedido(db,token,ventaId,mov);
                resultado=NegocioLocal.pedido(db,token);
                if(resultado==null)throw new IllegalStateException("No se pudo verificar el pedido.");
                creado=true;
            }
            db.setTransactionSuccessful();
        }finally{db.endTransaction();}
        if(creado)avisar(contexto);
        return resultado;
    }
    static synchronized NegocioLocal.Pedido guardarAbonoPedido(Context contexto,String token,long ventaId,long importe,
            String modo,String cuenta,String existente){
        validarModuloPedido(contexto,token);
        if("pendiente".equals(modo))throw new IllegalArgumentException("El abono requiere dinero realmente recibido.");
        ComprobanteVenta.pago(importe,ComprobanteVenta.LIMITE_CENT,modo);
        if(!"existente".equals(modo))existente=null;
        String huella=ComprobanteVenta.huella("abono-pedido",Long.toString(ventaId),Long.toString(importe),modo,cuenta,existente);
        LocalDate fecha=LocalDate.now(BOGOTA);
        SQLiteDatabase db=db(contexto);NegocioLocal.Pedido resultado;boolean creado=false;
        db.beginTransaction();
        try{
            resultado=resultadoOperacionPedido(db,token,"abono",huella);
            if(resultado==null){
                resultado=NegocioLocal.pedidoVenta(db,ventaId);
                if(resultado==null)throw new IllegalArgumentException("No existe el pedido.");
                if(mesCerrado(contexto,YearMonth.from(fecha)))throw new IllegalStateException("El mes está cerrado.");
                NegocioLocal.CobroPedido cobros=NegocioLocal.cobroPedido(contexto,resultado);
                if(cobros.invalidados>0)throw new IllegalStateException("Hay cobros vinculados no vigentes. Revisa los movimientos originales; no se creará otro ingreso.");
                java.math.BigInteger restante=java.math.BigInteger.valueOf(resultado.total).subtract(cobros.recibido);
                if(restante.signum()<=0||restante.compareTo(java.math.BigInteger.valueOf(ComprobanteVenta.LIMITE_CENT))>0)
                    throw new IllegalArgumentException("No hay un saldo pendiente válido en el pedido.");
                long pendiente=restante.longValue();
                ComprobanteVenta.pago(importe,pendiente,modo);
                NegocioLocal.reservarOperacionPedido(db,token,"abono",huella,importe,fecha.toString(),cuenta);
                String mov=ingresoComprobante(db,fecha,importe,modo,cuenta,existente,
                    "Abono pedido "+resultado.codigo(),PedidoAgrupado.soloServicios(NegocioLocal.lineasPedido(contexto,resultado)),token);
                vincularIngresoComprobante(db,ventaId,mov,importe);
                NegocioLocal.finalizarOperacionPedido(db,token,ventaId,mov);
                creado=true;
            }
            db.setTransactionSuccessful();
        }finally{db.endTransaction();}
        if(creado)avisar(contexto);
        return resultado;
    }
    private static void validarModuloPedido(Context contexto,String token){
        validarModuloComprobante(contexto,token);
        if(!NegocioLocal.hayPedidos(contexto))throw new IllegalStateException("Los pedidos agrupados no están disponibles.");
    }
    private static NegocioLocal.Pedido resultadoOperacionPedido(SQLiteDatabase db,String token,String tipo,String huella){
        NegocioLocal.OperacionComprobante op=NegocioLocal.operacionPedido(db,token);
        if(op==null)return null;
        if(!op.tipo.equals(tipo)||!op.huella.equals(huella))throw new IllegalArgumentException("Esta operación se usó con datos distintos. No se repetirá.");
        if(op.ventaId==null)throw new IllegalStateException("Revisa la operación anterior; no se duplicará.");
        NegocioLocal.Pedido p=NegocioLocal.pedidoVenta(db,op.ventaId);
        if(p==null)throw new IllegalStateException("No se pudo recuperar el pedido anterior.");
        return p;
    }

    private static void validarModuloComprobante(Context contexto,String token) {
        if(!CanalApp.esPruebas(contexto) || !NegocioLocal.hayComprobantes(contexto))
            throw new IllegalStateException("Los comprobantes todavía no están disponibles.");
        if(token==null || !UUID.fromString(token).toString().equals(token))
            throw new IllegalArgumentException("No se pudo identificar la operación.");
    }
    private static NegocioLocal.Comprobante resultadoOperacionComprobante(SQLiteDatabase db,String token,String tipo,String huella) {
        NegocioLocal.OperacionComprobante op=NegocioLocal.operacionComprobante(db,token);
        if(op==null) return null;
        if(!op.tipo.equals(tipo) || !op.huella.equals(huella))
            throw new IllegalArgumentException("Esta operación ya se usó con datos distintos. No se repetirá.");
        if(op.ventaId==null) throw new IllegalStateException("Revisa la operación anterior; no se duplicará.");
        NegocioLocal.Comprobante comprobante=NegocioLocal.comprobanteVenta(db,op.ventaId);
        if(comprobante==null) throw new IllegalStateException("No se pudo recuperar la operación anterior.");
        return comprobante;
    }
    private static String ingresoComprobante(SQLiteDatabase db,LocalDate fecha,long importe,String modo,
            String cuenta,String movimientoExistente,String concepto,boolean servicio,String token) {
        if(cuenta==null || !CuentasLocales.esActiva(db,cuenta) || CatalogoLocal.esCredito(db,cuenta)
                || !CatalogoLocal.COP.equals(CatalogoLocal.monedaCuenta(db,cuenta)))
            throw new IllegalArgumentException("Elige una cuenta activa en COP que no sea de crédito.");
        ArrayList<NegocioLocal.MovimientoNegocio> coincidencias=
            NegocioLocal.ingresosCoincidentes(db,cuenta,importe,fecha.toString());
        if("existente".equals(modo)) {
            for(NegocioLocal.MovimientoNegocio m:coincidencias)
                if(m.id.equals(movimientoExistente)) return m.id;
            throw new IllegalArgumentException("El pago existente ya no coincide o fue usado en otra venta.");
        }
        if(!coincidencias.isEmpty())
            throw new IllegalArgumentException("Hay un ingreso sin vincular con ese valor y cuenta de hoy. Revisa y vincula el existente para evitar duplicados.");
        String categoria=categoriaCatalogo(db,servicio?"servicios_cobrados":"ventas");
        String id=insertarManual(db,"ingreso",fecha,importe,null,cuenta,categoria,
            (servicio?"Servicio: ":"Venta: ")+concepto,"completo",null,0,"","Operación "+token);
        ContentValues contextoTrabajo=new ContentValues(); contextoTrabajo.put("contexto_personal","trabajo");
        db.update("movimientos",contextoTrabajo,"id=?",new String[]{id});
        return id;
    }
    private static void vincularIngresoComprobante(SQLiteDatabase db,long ventaId,String movimientoId,long importe) {
        ContentValues pago=new ContentValues(); pago.put("venta_id",ventaId);
        pago.put("movimiento_id",movimientoId); pago.put("cent",importe);
        db.insertOrThrow("negocio_cobros",null,pago);
    }

    private static String insertarManual(SQLiteDatabase db, String tipo, LocalDate fecha, long montoCent,
                                String origen, String destino, String categoria, String motivo,
                                String estado, Long acumuladoCent, long comisionCent, String medio, String referencia) {
        String id = UUID.randomUUID().toString();
        long ahora = System.currentTimeMillis();
        String moneda = monedaManual(db, origen, destino);
        ContentValues valores = movimiento(id, tipo, fecha, ahora, montoCent, estado);
        valores.put("cuenta_origen_id", origen);
        valores.put("cuenta_destino_id", destino);
        valores.put("categoria_id", categoria);
        valores.put("motivo", motivo);
        valores.put("canal_legacy", "Manual");
        valores.put("medio_legacy", medio);
        db.insertOrThrow("movimientos", null, valores);
        CatalogoLocal.guardarMonedaMovimiento(db, id, moneda);
        guardarReferencia(db, id, referencia);
        guardarComercio(db, id, Movimiento.comercio(motivo));

        if ("transferencia".equals(tipo) && comisionCent > 0) {
            insertarComision(db, id, fecha, ahora, comisionCent, origen, motivo, estado, moneda);
        }
        if ("completo".equals(estado) && CatalogoLocal.COP.equals(moneda)) {
            registrarSnapshotSiAplica(db, id, tipo, fecha, montoCent, origen, acumuladoCent);
        }
        return id;
    }

    static synchronized ArrayList<Recurrencia> recurrencias(Context contexto) {
        return consultarRecurrencias(db(contexto), false);
    }

    private static ArrayList<Recurrencia> consultarRecurrencias(SQLiteDatabase db, boolean soloActivas) {
        ArrayList<Recurrencia> reglas = new ArrayList<>();
        String sql = "SELECT id,origen_id,nombre,tipo,cuenta_id,categoria_id,monto_cent,moneda,frecuencia,"
            + "inicio,hasta,siguiente,activa,confirmar,omitidos FROM recurrencias "
            + (soloActivas ? "WHERE activa=1 " : "") + "ORDER BY activa DESC,nombre COLLATE NOCASE,id";
        try (Cursor c = db.rawQuery(sql, null)) {
            while (c.moveToNext()) {
                reglas.add(new Recurrencia(c.getString(0), c.getString(1), c.getString(2), c.getString(3),
                    c.getString(4), c.getString(5), c.getLong(6), c.getString(7),
                    Recurrencia.Frecuencia.valueOf(c.getString(8)), LocalDate.parse(c.getString(9)),
                    c.isNull(10) ? null : LocalDate.parse(c.getString(10)), c.getLong(11),
                    c.getInt(12) == 1, c.getInt(13) == 1, c.getInt(14)));
            }
        }
        return reglas;
    }

    static synchronized void guardarRecurrencia(Context contexto, Recurrencia regla) {
        if (regla.nombre.isEmpty() || regla.nombre.length() > 200 || regla.montoCent <= 0
                || regla.montoCent > 99_999_999_999_999L
                || (regla.hasta != null && regla.hasta.isBefore(regla.inicio))) {
            throw new IllegalArgumentException("Revisa el nombre, el monto y las fechas.");
        }
        SQLiteDatabase db = db(contexto);
        if (CanalApp.esPruebas(contexto) && !RelojRecurrencias.revisarFecha(contexto, LocalDate.now(BOGOTA)))
            throw new IllegalStateException("Revisa y confirma la fecha antes de cambiar tus recurrencias.");

        if (regla.cuenta != null && (!CuentasLocales.esActiva(db, regla.cuenta)
                || !regla.moneda.equals(CatalogoLocal.monedaCuenta(db, regla.cuenta)))) {
            throw new IllegalArgumentException("Elige una cuenta activa en la moneda de la regla.");
        }
        if (regla.confirmar && regla.cuenta == null)
            throw new IllegalArgumentException("Elige una cuenta para confirmar automáticamente.");
        ContentValues datos = new ContentValues();
        datos.put("nombre", regla.nombre);
        datos.put("tipo", regla.tipo);
        datos.put("cuenta_id", regla.cuenta);
        datos.put("categoria_id", regla.categoria);
        datos.put("monto_cent", regla.montoCent);
        datos.put("moneda", regla.moneda);
        datos.put("frecuencia", regla.frecuencia.name());
        datos.put("inicio", regla.inicio.toString());
        datos.put("hasta", regla.hasta == null ? null : regla.hasta.toString());
        datos.put("confirmar", regla.confirmar ? 1 : 0);
        if (regla.id == null) {
            datos.put("id", UUID.randomUUID().toString());
            datos.put("origen_id", regla.origen);
            db.insertOrThrow("recurrencias", null, datos);
        } else {
            // Los cambios de intervalo se aplican a las fechas futuras. No se rebobina una regla que avanzó.
            try (Cursor previa = db.rawQuery("SELECT inicio,frecuencia FROM recurrencias WHERE id=?",
                    new String[]{regla.id})) {
                if (!previa.moveToFirst()) throw new IllegalStateException("La recurrencia ya no está disponible.");
                if (!regla.inicio.toString().equals(previa.getString(0)) || !regla.frecuencia.name().equals(previa.getString(1)))
                    datos.put("siguiente", 0);
            }
            db.update("recurrencias", datos, "id=?", new String[]{regla.id});
        }
        avisar(contexto);
    }

    static synchronized void activarRecurrencia(Context contexto, String id, boolean activa, LocalDate hoy) {
        SQLiteDatabase db = db(contexto);
        if (activa && CanalApp.esPruebas(contexto) && !RelojRecurrencias.revisarFecha(contexto, hoy))
            throw new IllegalStateException("Revisa y confirma la fecha antes de reanudar.");

        for (Recurrencia regla : consultarRecurrencias(db, false)) {
            if (!id.equals(regla.id)) continue;
            ContentValues datos = new ContentValues();
            datos.put("activa", activa ? 1 : 0);
            if (activa) {
                long indice = regla.frecuencia.primerIndiceDesde(regla.inicio, hoy);
                datos.put("siguiente", Math.max(indice, regla.siguiente));
            }
            db.update("recurrencias", datos, "id=?", new String[]{id});
            avisar(contexto);
            return;
        }
    }

    static synchronized int procesarRecurrencias(Context contexto, LocalDate hoy) {
        SQLiteDatabase db = db(contexto);
        int generadas = 0;
        int procesadas = 0;
        db.beginTransaction();
        try {
            if (CanalApp.esPruebas(contexto) && !RelojRecurrencias.permite(contexto, db, hoy)) {
                db.setTransactionSuccessful();
                return 0;
            }
            for (Recurrencia regla : consultarRecurrencias(db, true)) {
                long anterior = regla.siguiente;
                long siguiente = anterior;
                int omitidos = regla.omitidos;
                while (procesadas < 200 && !Thread.currentThread().isInterrupted()) {
                    LocalDate fecha = regla.frecuencia.fecha(regla.inicio, siguiente);
                    if (fecha.isAfter(hoy) || (regla.hasta != null && fecha.isAfter(regla.hasta))) break;
                    siguiente++;
                    procesadas++;
                    if (existe(db, "meses_cerrados", "mes", YearMonth.from(fecha).toString())) {
                        omitidos++;
                        continue;
                    }
                    try (Cursor anteriorGenerado = db.rawQuery(
                            "SELECT 1 FROM ocurrencias_recurrentes WHERE recurrencia_id=? AND fecha=?",
                            new String[]{regla.id, fecha.toString()})) {
                        if (anteriorGenerado.moveToFirst()) continue;
                    }
                    generarOcurrencia(db, regla, fecha, hoy);
                    generadas++;
                }
                if (siguiente != anterior) {
                    ContentValues valores = new ContentValues();
                    valores.put("siguiente", siguiente);
                    valores.put("omitidos", omitidos);
                    db.update("recurrencias", valores, "id=?", new String[]{regla.id});
                }
                if (procesadas >= 200 || Thread.currentThread().isInterrupted()) break;
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
        if (procesadas > 0) avisar(contexto);
        return generadas;
    }

    private static void generarOcurrencia(SQLiteDatabase db, Recurrencia regla, LocalDate fecha, LocalDate hoy) {
        String cuenta = regla.cuenta;
        if (cuenta != null && (!CuentasLocales.esActiva(db, cuenta)
                || !regla.moneda.equals(CatalogoLocal.monedaCuenta(db, cuenta)))) cuenta = null;
        boolean ingreso = "ingreso".equals(regla.tipo);
        boolean puedeConfirmar = regla.confirmar && cuenta != null && fecha.equals(hoy);
        if (puedeConfirmar && CatalogoLocal.COP.equals(regla.moneda) && !ingreso
                && existe(db, "cierres_anuales", "anio", String.valueOf(fecha.getYear()))) puedeConfirmar = false;
        String estado = puedeConfirmar ? "completo" : cuenta == null ? "parcial" : "por_confirmar";
        String id = insertarManual(db, regla.tipo, fecha, regla.montoCent, ingreso ? null : cuenta,
            ingreso ? cuenta : null, regla.categoria, regla.nombre, estado, null, 0L, "", "");
        CatalogoLocal.guardarMonedaMovimiento(db, id, regla.moneda);
        db.execSQL("INSERT INTO ocurrencias_recurrentes(recurrencia_id,fecha,movimiento_id) VALUES(?,?,?)",
            new String[]{regla.id, fecha.toString(), id});
        if (regla.origen != null) {
            db.execSQL("INSERT OR IGNORE INTO etiquetas_movimiento(movimiento_id,etiqueta_id) "
                + "SELECT ?,etiqueta_id FROM etiquetas_movimiento WHERE movimiento_id=?", new String[]{id, regla.origen});
        }
    }

    static final class EntradaLote {
        final AsistenteMonai.Interpretacion lectura;
        final String origen;
        final String destino;
        final String categoria;
        final String motivo;

        EntradaLote(AsistenteMonai.Interpretacion lectura, String origen, String destino, String categoria, String motivo) {
            this.lectura = lectura;
            this.origen = origen;
            this.destino = destino;
            this.categoria = categoria;
            this.motivo = motivo;
        }
    }

    static synchronized void guardarLote(Context contexto, java.util.List<EntradaLote> entradas) {
        SQLiteDatabase db = db(contexto);
        db.beginTransaction();
        try {
            for (EntradaLote entrada : entradas) {
                AsistenteMonai.Interpretacion lectura = entrada.lectura;
                if ((lectura.tipo != AsistenteMonai.Tipo.INGRESO && entrada.origen == null)
                        || (lectura.tipo != AsistenteMonai.Tipo.GASTO && entrada.destino == null)
                        || (entrada.origen != null && entrada.origen.equals(entrada.destino))) {
                    throw new IllegalArgumentException("Cuenta faltante o traslado inválido");
                }
                insertarManual(db, lectura.tipo.id, lectura.fecha, lectura.montoCent, entrada.origen,
                    entrada.destino, entrada.categoria, entrada.motivo, "completo", null, 0, "", "");
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
        avisar(contexto);
    }

    static synchronized void actualizarManual(Context contexto, String id, String tipo, LocalDate fecha,
                                 long montoCent, String origen, String destino, String categoria,
                                 String motivo, String estado, Long acumuladoCent, long comisionCent) {
        actualizarManual(contexto, id, tipo, fecha, montoCent, origen, destino, categoria,
            motivo, estado, acumuladoCent, comisionCent, null, null);
    }

    static synchronized void actualizarManual(Context contexto, String id, String tipo, LocalDate fecha,
                                 long montoCent, String origen, String destino, String categoria,
                                 String motivo, String estado, Long acumuladoCent, long comisionCent,
                                 String medio, String referencia) {
        actualizarManual(contexto, id, tipo, fecha, montoCent, origen, destino, categoria,
            motivo, estado, acumuladoCent, comisionCent, medio, referencia, null);
    }

    static synchronized void actualizarManual(Context contexto, String id, String tipo, LocalDate fecha,
                                 long montoCent, String origen, String destino, String categoria,
                                 String motivo, String estado, Long acumuladoCent, long comisionCent,
                                 String medio, String referencia, JSONObject esperado) {
        SQLiteDatabase db = db(contexto);
        long ahora = System.currentTimeMillis();
        db.beginTransaction();
        try {
            if (esperado != null && CanalApp.esPruebas(contexto)
                    && !SaludDatos.mismaEdicion(esperado, detalle(contexto, id))) {
                throw new SaludDatos.EdicionDesactualizada();
            }
            String moneda = monedaManual(db, origen, destino);
            ContentValues valores = new ContentValues();
            valores.put("tipo", tipo);
            valores.put("fecha", fecha.toString());
            valores.put("monto_cent", montoCent);
            valores.put("cuenta_origen_id", origen);
            valores.put("cuenta_destino_id", destino);
            valores.put("categoria_id", categoria);
            valores.put("motivo", motivo);
            valores.put("estado", estado);
            if (medio != null) valores.put("medio_legacy", medio);
            if (db.update("movimientos", valores, "id=? AND eliminado_ms IS NULL",
                    new String[]{id}) != 1) {
                throw new IllegalStateException("El movimiento ya no está disponible");
            }
            CatalogoLocal.guardarMonedaMovimiento(db, id, moneda);
            guardarReferencia(db, id, referencia);
            guardarComercio(db, id, Movimiento.comercio(motivo));

            ContentValues anularComision = new ContentValues();
            anularComision.put("eliminado_ms", ahora);
            db.update("movimientos", anularComision,
                "transferencia_id=? AND eliminado_ms IS NULL", new String[]{id});

            if ("transferencia".equals(tipo) && comisionCent > 0) {
                insertarComision(db, id, fecha, ahora, comisionCent, origen, motivo, estado, moneda);
            }
            if ("completo".equals(estado) && CatalogoLocal.COP.equals(moneda)
                    && !existe(db, "snapshots_gmf", "movimiento_id", id)) {
                registrarSnapshotSiAplica(db, id, tipo, fecha, montoCent, origen, acumuladoCent);
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
        avisar(contexto);
    }

    static synchronized void confirmarPendiente(Context contexto, String id) {
        SQLiteDatabase db = db(contexto);
        db.beginTransaction();
        try {
            JSONObject item = detalle(contexto, id);
            if (item == null || !"por_confirmar".equals(item.optString("estado"))
                    || !"Manual".equals(item.optString("origen")) || !item.optString("transferenciaId").isEmpty()) {
                throw new IllegalArgumentException("El movimiento ya no está pendiente.");
            }
            String tipo = item.optString("tipo");
            String origen = item.optString("cuentaOrigenId");
            String destino = item.optString("cuentaDestinoId");
            if ((!"ingreso".equals(tipo) && origen.isEmpty()) || (!"gasto".equals(tipo) && destino.isEmpty()))
                throw new IllegalArgumentException("Revisa las cuentas antes de confirmar.");
            ContentValues confirmado = new ContentValues();
            confirmado.put("estado", "completo");
            db.update("movimientos", confirmado, "(id=? OR transferencia_id=?) AND eliminado_ms IS NULL",
                new String[]{id, id});
            if (CatalogoLocal.COP.equals(item.optString("moneda"))
                    && !existe(db, "snapshots_gmf", "movimiento_id", id)) {
                LocalDate fecha = LocalDate.parse(item.optString("fechaCivil"));
                registrarSnapshotSiAplica(db, id, tipo, fecha, centavos(new BigDecimal(item.optString("monto"))),
                    origen.isEmpty() ? null : origen, null);
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
        avisar(contexto);
    }

    private static String monedaManual(SQLiteDatabase db, String origen, String destino) {
        return CatalogoLocal.monedaMovimiento(origen, CatalogoLocal.monedaCuenta(db, origen),
            destino, CatalogoLocal.monedaCuenta(db, destino));
    }

    private static void insertarComision(SQLiteDatabase db, String transferenciaId, LocalDate fecha,
                                         long registradoMs, long comisionCent, String origen,
                                         String motivo, String estado, String moneda) {
        String idComision = UUID.randomUUID().toString();
        ContentValues gastoComision = movimiento(idComision, "gasto", fecha, registradoMs, comisionCent, estado);
        gastoComision.put("cuenta_origen_id", origen);
        gastoComision.put("categoria_id", "comisiones_banco");
        gastoComision.put("motivo", motivo.isEmpty()
            ? "Comisión por transferencia" : "Comisión · " + motivo);
        gastoComision.put("transferencia_id", transferenciaId);
        gastoComision.put("canal_legacy", "Manual");
        db.insertOrThrow("movimientos", null, gastoComision);
        CatalogoLocal.guardarMonedaMovimiento(db, idComision, moneda);
    }

    private static void registrarSnapshotSiAplica(SQLiteDatabase db, String id, String tipo,
                                                  LocalDate fecha, long montoCent, String origen,
                                                  Long acumuladoCent) {
        if (origen != null && (esCuentaDeEfectivo(db, origen)
                || ("gasto".equals(tipo) && CatalogoLocal.esCredito(db, origen)))) return;
        if (!"ingreso".equals(tipo)
                && !existe(db, "cierres_anuales", "anio", String.valueOf(fecha.getYear()))) {
            Simulacion simulacion = simular(db, fecha, montoCent, origen, acumuladoCent, false, id);
            simulacion.snapshot.put("movimiento_id", id);
            db.insertOrThrow("snapshots_gmf", null, simulacion.snapshot);
        }
    }

    private static boolean esCuentaDeEfectivo(SQLiteDatabase db, String id) {
        try (Cursor c = db.rawQuery("SELECT 1 FROM cuentas c JOIN tipos_cuenta t ON c.tipo_id=t.id "
                + "WHERE c.id=? AND t.banco_id='efectivo'", new String[]{id})) {
            return c.moveToFirst();
        }
    }

    static synchronized long acumuladoGmfLocal(Context contexto, LocalDate fecha) {
        return acumuladoGmfLocal(db(contexto), fecha, null, "");
    }

    static synchronized long acumuladoGmfTitular(Context contexto, LocalDate fecha, String cuenta) {
        SQLiteDatabase db = db(contexto);
        return acumuladoGmfLocal(db, fecha, null, PoliticaCuentas.titularEnFecha(db, cuenta, fecha.toString()));
    }

    private static long acumuladoGmfLocal(SQLiteDatabase db, LocalDate fecha, String excluir, String titular) {
        // Los débitos ordinarios ya exentos del mes conservan su consumo si se cambia la cuenta marcada.
        String sql = "SELECT COALESCE(SUM(m.monto_cent),0) FROM movimientos m "
            + "WHERE m.fecha>=? AND m.fecha<=? AND m.id<>? AND m.tipo IN ('gasto','transferencia') "
            + "AND m.estado='completo' AND m.eliminado_ms IS NULL AND m.transferencia_id IS NULL "
            + "AND COALESCE(m.canal_legacy,'')<>'Conciliación' "
            + "AND NOT EXISTS (SELECT 1 FROM monedas_movimientos mm WHERE mm.movimiento_id=m.id AND mm.moneda<>'COP') "
            + "AND " + PoliticaCuentas.TITULAR_DEBITO + "=? "
            + "AND (EXISTS (SELECT 1 FROM snapshots_gmf s WHERE s.movimiento_id=m.id "
            + "AND s.base='exceso' AND s.tope_cent=s.uvt_cent*350) "
            + "OR (EXISTS (SELECT 1 FROM gmf_cuentas_350 g WHERE g.cuenta_id=m.cuenta_origen_id "
            + "AND g.desde<=m.fecha AND (g.hasta IS NULL OR g.hasta>m.fecha)) "
            + "AND " + PoliticaCuentas.NATURALEZA_EN_FECHA + " IN ('DEPOSITO_ORDINARIO','CUENTA_AHORROS','CUENTA_CORRIENTE')))";
        try (Cursor c = db.rawQuery(sql, new String[]{
                fecha.withDayOfMonth(1).toString(), fecha.toString(), excluir == null ? "" : excluir, titular})) {
            return c.moveToFirst() ? c.getLong(0) : 0;
        }
    }

    private static long debitosBajoMonto(SQLiteDatabase db, String ambito, LocalDate fecha, String excluir,
                                         boolean porTitular) {
        String sql = "SELECT COALESCE(SUM(m.monto_cent),0) FROM movimientos m WHERE "
            + (porTitular ? PoliticaCuentas.TITULAR_DEBITO : "m.cuenta_origen_id") + "=? AND m.fecha>=? AND m.fecha<=? AND m.id<>? "
            + "AND (m.transferencia_id IS NULL OR m.transferencia_id<>?) AND m.tipo IN ('gasto','transferencia') "
            + "AND m.estado='completo' AND m.eliminado_ms IS NULL AND COALESCE(m.canal_legacy,'')<>'Conciliación' "
            + "AND NOT EXISTS (SELECT 1 FROM monedas_movimientos mm WHERE mm.movimiento_id=m.id AND mm.moneda<>'COP') "
            + "AND " + PoliticaCuentas.NATURALEZA_EN_FECHA + "='DEPOSITO_BAJO_MONTO'";
        String omitir = excluir == null ? "" : excluir;
        try (Cursor c = db.rawQuery(sql, new String[]{
                ambito, fecha.withDayOfMonth(1).toString(), fecha.toString(), omitir, omitir})) {
            return c.moveToFirst() ? c.getLong(0) : 0;
        }
    }

    static final class CupoBajoMonto {
        final long tope;
        final long saldo;
        final long debitos;

        CupoBajoMonto(long tope, long saldo, long debitos) {
            this.tope = tope;
            this.saldo = saldo;
            this.debitos = debitos;
        }

        CupoBajoMonto proyectar(long entradas, long salidas) {
            return new CupoBajoMonto(tope, saldo + entradas - salidas, debitos + salidas);
        }

        boolean alerta() {
            return NaturalezaCuenta.alertaCupo(saldo, tope) || NaturalezaCuenta.alertaCupo(debitos, tope);
        }

        long disponibleSaldo() { return Math.max(0L, tope - Math.max(0L, saldo)); }
        long disponibleDebitos() { return Math.max(0L, tope - debitos); }
    }

    static synchronized CupoBajoMonto cupoBajoMonto(Context contexto, String cuenta, LocalDate fecha, long saldo) {
        SQLiteDatabase db = db(contexto);
        if (PoliticaCuentas.naturaleza(db, cuenta, fecha.toString()) != NaturalezaCuenta.DEPOSITO_BAJO_MONTO) return null;
        long tope = NaturalezaCuenta.topeOperativoCent(PoliticaCuentas.uvt(db, fecha).pesos);
        return new CupoBajoMonto(tope, saldo, debitosBajoMonto(db, cuenta, fecha, null, false));
    }

    static synchronized Simulacion simular(Context contexto, LocalDate fecha, long montoCent, String cuenta,
                                            Long acumuladoCent, boolean demo, String excluir) {
        return simular(db(contexto), fecha, montoCent, cuenta, acumuladoCent, demo, excluir);
    }

    private static Simulacion simular(SQLiteDatabase db, LocalDate fecha, long montoCent, String cuenta,
                                     Long acumuladoCent, boolean demo, String excluir) {
        ContentValues snapshot = new ContentValues();
        snapshot.put("anio", fecha.getYear());
        snapshot.put("es_estimacion", 1);
        PoliticaCuentas.Uvt uvt = PoliticaCuentas.uvt(db, fecha);
        snapshot.put("uvt_id", uvt.id);
        snapshot.put("uvt_cent", Math.multiplyExact(uvt.pesos, 100L));

        CalculadoraGmf.Base base = null;
        Long tope = null;
        int tarifa = 4;
        boolean confirmada = false;
        String dia = fecha.toString();
        NaturalezaCuenta naturaleza = PoliticaCuentas.naturaleza(db, cuenta, dia);
        String titular = PoliticaCuentas.titularEnFecha(db, cuenta, dia);
        if (demo && cuenta != null) {
            String sql = "SELECT r.id,r.tope_cent,r.tope_uvt,r.base,r.tarifa_por_mil "
                + "FROM reglas_gmf r JOIN cuentas c ON r.tipo_id=c.tipo_id WHERE c.id=? AND r.desde<=? AND r.hasta>?";
            try (Cursor c = db.rawQuery(sql, new String[]{cuenta, dia, dia})) {
                if (c.moveToFirst()) {
                    if (!c.isNull(1)) tope = c.getLong(1);
                    if (!c.isNull(2)) tope = Math.multiplyExact(c.getLong(2), uvt.pesos * 100);
                    base = CalculadoraGmf.Base.valueOf(c.getString(3).toUpperCase(Locale.ROOT));
                    tarifa = c.getInt(4);
                    snapshot.put("regla_id", c.getString(0));
                    confirmada = true;
                }
            }
        } else if (naturaleza == NaturalezaCuenta.DEPOSITO_BAJO_MONTO) {
            // La app estima el cupo de 65 UVT por titular. El límite operativo se mide por depósito.
            if (acumuladoCent == null) acumuladoCent = debitosBajoMonto(db, titular, fecha, excluir, true);
            base = CalculadoraGmf.Base.EXCESO;
            tope = naturaleza.topeGmfCent(uvt.pesos);
            confirmada = true;
        } else if (PoliticaCuentas.admiteMarca350(naturaleza)) {
            Set<String> marcadas = PoliticaCuentas.marcasOrdinarias(db, dia, titular);
            if (marcadas.size() <= 1 || !marcadas.contains(cuenta)) {
                if (marcadas.contains(cuenta)) {
                    if (acumuladoCent == null) acumuladoCent = acumuladoGmfLocal(db, fecha, excluir, titular);
                    base = CalculadoraGmf.Base.EXCESO;
                    tope = naturaleza.topeGmfCent(uvt.pesos);
                } else {
                    base = CalculadoraGmf.Base.DEBITO;
                    tope = 0L;
                }
                confirmada = true;
            }
        }

        snapshot.put("base", base == null ? null : base.name().toLowerCase(Locale.ROOT));
        snapshot.put("tarifa_por_mil", base == null ? null : tarifa);
        snapshot.put("tope_cent", tope);
        snapshot.put("acumulado_previo_cent", acumuladoCent);
        int porcentajeAlerta = !demo && PoliticaCuentas.admiteMarca350(naturaleza)
            ? NaturalezaCuenta.PORCENTAJE_ALERTA_GMF_350 : 90;
        CalculadoraGmf.Resultado resultado = CalculadoraGmf.calcular(
            montoCent, acumuladoCent, tope, base, tarifa, confirmada, porcentajeAlerta);
        snapshot.put("estado", resultado.estado.name().toLowerCase(Locale.ROOT));
        snapshot.put("base_gravable_cent", resultado.baseGravableCent);
        snapshot.put("impuesto_cent", resultado.impuestoCent);
        return new Simulacion(snapshot, resultado, porcentajeAlerta);
    }

    static final class SugerenciaAsistente {
        String origen;
        String destino;
        String categoria;
        String motivo;
        String fuenteCategoria;

        SugerenciaAsistente(String motivo) {
            this.motivo = motivo;
        }
    }

    private static final class CuentaAsistente {
        final String id;
        final String nombre;
        final String banco;
        final NormalizadorEntidades.Producto producto;

        CuentaAsistente(String id, String nombre, String banco, NormalizadorEntidades.Producto producto) {
            this.id = id;
            this.nombre = nombre;
            this.banco = banco;
            this.producto = producto;
        }

        int coincidencia(String texto) {
            if (!"principal".equals(nombre) && !nombre.isEmpty() && Movimiento.coincideAlias(texto, nombre))
                return 100 + nombre.length();
            if (Movimiento.coincideAlias(texto, banco)) return banco.length();
            return 0;
        }
    }

    private static String mencionarCuenta(String texto) {
        return Movimiento.normalizarAlias(NormalizadorEntidades.menciones(Movimiento.normalizar(texto)));
    }

    private static boolean coincideReglaAviso(String original, String menciones, String regla) {
        return Movimiento.coincideAlias(original, regla)
            || Movimiento.coincideAlias(menciones, mencionarCuenta(regla));
    }

    static synchronized SugerenciaAsistente sugerirAsistente(Context contexto, AsistenteMonai.Interpretacion orden,
                                                            String texto, String moneda) {
        SugerenciaAsistente salida = new SugerenciaAsistente(orden.motivo);
        String normal = Movimiento.normalizarAlias(texto);
        String menciones = mencionarCuenta(texto);
        String comercio = Movimiento.comercio(texto);
        if (!comercio.isEmpty()) salida.motivo = comercio;
        ArrayList<CuentaAsistente> activas = cuentasAsistente(contexto, moneda, orden.fecha);

        for (Alias alias : alias(contexto)) {
            if (!coincideReglaAviso(normal, menciones, alias.palabra)) continue;
            if (salida.categoria == null && alias.categoria != null) {
                salida.categoria = alias.categoria;
                salida.fuenteCategoria = "Coincidió una regla local de avisos que configuraste.";
            }
        }
        if (salida.categoria == null) {
            salida.categoria = categoriaCatalogo(db(contexto), CategoriasFinancieras.sugerida(normal, orden.tipo));
            if (salida.categoria != null) salida.fuenteCategoria = "Reconoció términos del catálogo local.";
        }
        if (salida.categoria == null) {
            salida.categoria = categoriaEnFrase(contexto, normal, orden.tipo.id);
            if (salida.categoria != null) salida.fuenteCategoria = "Encontró el nombre de una categoría en la frase.";
        }
        if (salida.categoria == null) {
            salida.categoria = categoriaHistorica(contexto, orden.tipo.id,
                Movimiento.normalizarAlias(salida.motivo), comercio, moneda);
            if (salida.categoria != null) salida.fuenteCategoria = "Usó categorías de movimientos similares en tu historial local.";
        }
        if (salida.categoria == null) {
            salida.categoria = categoriaPorPalabras(normal, orden.tipo);
            if (salida.categoria != null) salida.fuenteCategoria = "Coincidió una palabra habitual para esta categoría.";
        }

        if (orden.tipo == AsistenteMonai.Tipo.TRANSFERENCIA) {
            salida.origen = elegirCuentaAsistente(activas, mencionarCuenta(orden.origen));
            salida.destino = elegirCuentaAsistente(activas, mencionarCuenta(orden.destino));
            return salida;
        }
        boolean ingreso = orden.tipo == AsistenteMonai.Tipo.INGRESO;
        String lado = ingreso ? orden.destino : orden.origen;
        String mencion = mencionarCuenta(lado.isEmpty() ? texto : lado);
        String cuenta = elegirCuentaAsistente(activas, mencion);
        if (ingreso) salida.destino = cuenta;
        else salida.origen = cuenta;
        return salida;
    }

    private static ArrayList<CuentaAsistente> cuentasAsistente(Context contexto, String moneda, LocalDate fecha) {
        ArrayList<CuentaAsistente> opciones = new ArrayList<>();
        String sql = "SELECT c.id,c.nombre,b.nombre,COALESCE(e.nombre,b.nombre),t.nombre,"
            + "(SELECT n.naturaleza FROM naturalezas_cuenta n WHERE n.cuenta_id=c.id AND n.desde<=? "
            + "ORDER BY n.desde DESC LIMIT 1) FROM cuentas c JOIN tipos_cuenta t ON t.id=c.tipo_id "
            + "JOIN bancos b ON b.id=t.banco_id LEFT JOIN entidades_financieras e ON e.banco_id=b.id "
            + "LEFT JOIN monedas_cuentas mc ON mc.cuenta_id=c.id "
            + "WHERE c.activa=1 AND t.activo=1 AND b.activo=1 AND COALESCE(mc.moneda,'COP')=?";
        try (Cursor c = db(contexto).rawQuery(sql, new String[]{fecha.toString(), moneda})) {
            while (c.moveToNext()) {
                String banco = NormalizadorEntidades.clave(c.getString(3));
                NormalizadorEntidades.Producto producto = NormalizadorEntidades.Producto.detectar(Movimiento.normalizarAlias(c.getString(4)));
                if (!c.isNull(5) && producto != NormalizadorEntidades.Producto.CREDITO
                        && producto != NormalizadorEntidades.Producto.PREPAGO) {
                    NaturalezaCuenta naturaleza = NaturalezaCuenta.valueOf(c.getString(5));
                    producto = NormalizadorEntidades.Producto.detectar(Movimiento.normalizarAlias(naturaleza.toString()));
                }
                opciones.add(new CuentaAsistente(c.getString(0), mencionarCuenta(c.getString(1)), banco, producto));
                String registrado = NormalizadorEntidades.clave(c.getString(2));
                if (!registrado.equals(banco)) opciones.add(new CuentaAsistente(c.getString(0), "", registrado, producto));
            }
        }
        return opciones;
    }

    static synchronized boolean cuentaElegibleBreB(Context contexto, String id, String banco, LocalDate fecha) {
        if (id == null || fecha == null
                || !PoliticaCuentas.titularEnFecha(db(contexto), id, fecha.toString()).isEmpty()
                || PoliticaCuentas.titular(contexto, id).externa()) return false;
        for (CuentaAsistente cuenta : cuentasAsistente(contexto, CatalogoLocal.COP, fecha)) {
            if (id.equals(cuenta.id) && !"efectivo".equals(cuenta.banco)
                    && cuenta.producto != NormalizadorEntidades.Producto.CREDITO
                    && cuenta.producto != NormalizadorEntidades.Producto.PREPAGO
                    && (banco.isEmpty() || banco.equals(cuenta.banco))) return true;
        }
        return false;
    }

    private static String elegirCuentaAsistente(ArrayList<CuentaAsistente> activas, String texto) {
        int maxima = 0;
        java.util.Set<String> candidatas = new java.util.LinkedHashSet<>();
        NormalizadorEntidades.Producto solicitado = NormalizadorEntidades.Producto.detectar(texto);
        for (CuentaAsistente cuenta : activas) {
            if (solicitado != null && solicitado != cuenta.producto) continue;
            int peso = cuenta.coincidencia(texto);
            if (peso <= 0 || peso < maxima) continue;
            if (peso > maxima) candidatas.clear();
            candidatas.add(cuenta.id);
            maxima = peso;
        }
        return candidatas.size() == 1 ? candidatas.iterator().next() : null;
    }

    static synchronized String categoriaEnFrase(Context contexto, String texto) {
        return categoriaEnFrase(contexto, texto, "");
    }

    private static String categoriaEnFrase(Context contexto, String texto, String tipo) {
        String encontrada = null;
        int longitud = 0;
        for (Opcion opcion : categorias(contexto, tipo, "")) {
            String nombre = Movimiento.normalizarAlias(opcion.nombre);
            if (nombre.length() > longitud && Movimiento.coincideAlias(texto, nombre)) {
                encontrada = opcion.id;
                longitud = nombre.length();
            }
        }
        return encontrada;
    }

    private static String categoriaPorPalabras(String texto, AsistenteMonai.Tipo tipo) {
        if (tipo == AsistenteMonai.Tipo.INGRESO) {
            if (algunaPalabra(texto, "quincena", "nomina", "sueldo")) return "salario";
            if (algunaPalabra(texto, "vendi", "venta", "pedido pagado")) return "ventas";
        }
        if (tipo == AsistenteMonai.Tipo.GASTO) {
            if (algunaPalabra(texto, "almuerzo", "desayuno", "cena", "domicilio", "comida")) return "domicilios_app";
            if (algunaPalabra(texto, "uber", "didi", "pasaje", "bus", "gasolina", "taxi")) return "transporte";
            if (algunaPalabra(texto, "luz", "agua", "internet", "gas", "celular")) return "servicios";
            if (algunaPalabra(texto, "mercado", "supermercado", "d1", "tiendas ara", "verduras")) return "mercado";
        }
        return null;
    }

    private static boolean algunaPalabra(String texto, String... palabras) {
        for (String palabra : palabras) if (Movimiento.coincideAlias(texto, palabra)) return true;
        return false;
    }

    private static String categoriaHistorica(Context contexto, String tipo, String motivo, String comercio, String moneda) {
        java.util.Map<String, Integer> categorias = new java.util.LinkedHashMap<>();
        String sql = "SELECT m.motivo,d.comercio,m.categoria_id FROM movimientos m "
            + "LEFT JOIN datos_operacion d ON d.movimiento_id=m.id "
            + "LEFT JOIN monedas_movimientos mm ON mm.movimiento_id=m.id "
            + "WHERE m.tipo=? AND COALESCE(mm.moneda,'COP')=? AND m.estado='completo' AND m.eliminado_ms IS NULL "
            + "AND m.transferencia_id IS NULL AND COALESCE(m.canal_legacy,'')<>'Conciliación' "
            + "ORDER BY m.fecha DESC,m.registrado_ms DESC,m.id LIMIT 500";
        try (Cursor c = db(contexto).rawQuery(sql, new String[]{tipo, moneda})) {
            while (c.moveToNext()) {
                String anterior = Movimiento.normalizarAlias(cadena(c, 0));
                boolean mismoComercio = !comercio.isEmpty() && comercio.equals(cadena(c, 1));
                boolean mismoMotivo = motivo.length() >= 4 && anterior.length() >= 4
                    && (Movimiento.coincideAlias(motivo, anterior) || Movimiento.coincideAlias(anterior, motivo));
                if (!mismoComercio && !mismoMotivo) continue;
                String categoria = c.getString(2);
                if (categoria != null) categorias.merge(categoria, 1, Integer::sum);
            }
        }
        return masFrecuente(categorias);
    }

    private static String masFrecuente(java.util.Map<String, Integer> frecuencias) {
        String mejor = null;
        int max = 0;
        for (java.util.Map.Entry<String, Integer> entrada : frecuencias.entrySet()) {
            if (entrada.getValue() > max) {
                mejor = entrada.getKey();
                max = entrada.getValue();
            }
        }
        return mejor;
    }

    static synchronized long gastoAsistente(Context contexto, LocalDate desde, LocalDate hasta, String moneda,
                                            String categoria, Long maximo) {
        String sql = "SELECT COALESCE(SUM(m.monto_cent),0) FROM movimientos m "
            + "LEFT JOIN monedas_movimientos mm ON mm.movimiento_id=m.id WHERE m.fecha>=? AND m.fecha<=? "
            + "AND m.tipo='gasto' AND m.estado='completo' AND m.eliminado_ms IS NULL "
            + "AND COALESCE(m.canal_legacy,'')<>'Conciliación' AND COALESCE(mm.moneda,'COP')=? "
            + "AND (?='' OR m.categoria_id=?) AND (?='' OR m.monto_cent<=CAST(? AS INTEGER))";
        if (CanalApp.esPruebas(contexto) && categoria != null && !categoria.isEmpty())
            sql = sql.replace("FROM movimientos m", "FROM gastos_repartidos m")
                .replace("m.monto_cent<=", "m.monto_original_cent<=");
        String cat = categoria == null ? "" : categoria, max = maximo == null ? "" : maximo.toString();
        try (Cursor c = db(contexto).rawQuery(sql, new String[]{desde.toString(), hasta.toString(), moneda, cat, cat, max, max})) {
            return c.moveToFirst() ? c.getLong(0) : 0;
        }
    }

    static final class DisponibleAsistente {
        final long saldoLibre;
        final long compromisos;
        final Long presupuesto;
        final long dias;
        final long diario;

        DisponibleAsistente(long saldoLibre, long compromisos, Long presupuesto, long dias) {
            this.saldoLibre = saldoLibre;
            this.compromisos = compromisos;
            this.presupuesto = presupuesto;
            this.dias = dias;
            long libre = Math.max(0, saldoLibre - compromisos);
            diario = (presupuesto == null ? libre : Math.min(libre, presupuesto)) / dias;
        }
    }

    static synchronized DisponibleAsistente disponibleAsistente(Context contexto, LocalDate hoy, String moneda) {
        YearMonth mes = YearMonth.from(hoy);
        long saldo = 0;
        for (CuentasLocales.Saldo cuenta : CuentasLocales.saldos(contexto, hoy)) {
            if (cuenta.activa && moneda.equals(cuenta.moneda)) saldo += cuenta.total - cuenta.reservado;
        }
        long pendientes = (CanalApp.esPruebas(contexto)||CatalogoLocal.COP.equals(moneda))
            ? compromisosHasta(contexto, mes, moneda) : 0;
        Long limite = null;
        if (CatalogoLocal.COP.equals(moneda)) {
            for (Presupuesto p : presupuestos(contexto, mes)) {
                limite = (limite == null ? 0 : limite) + Math.max(0L, p.limite - p.gastado);
            }
        }
        return new DisponibleAsistente(saldo, pendientes, limite, mes.lengthOfMonth() - hoy.getDayOfMonth() + 1L);
    }

    private static long compromisosHasta(Context contexto, YearMonth mes,String moneda) {
        long suma = 0;
        for (Compromiso compromiso : compromisosEnMoneda(contexto,moneda)) {
            suma += compromiso.pendientesHasta(mes.atEndOfMonth()) * compromiso.cuotaCent;
        }
        return suma;
    }

    static final String FILAS_BORRADO = "(id=? OR transferencia_id=?) AND eliminado_ms IS NULL";
    static final String FILA_DESHACER = "id=? AND eliminado_ms=? AND fusionado_en_id IS NULL";
    private static final String[][] VINCULOS_BORRADO = {
        {"apartados_ingreso", "movimiento_id"}, {"division_movimiento", "movimiento_id"},
        {"reembolsos_movimiento", "ingreso_id"}, {"reembolsos_movimiento", "gasto_id"},
        {"credito_compra", "compra_id"}, {"credito_abono", "pago_id"},
        {"autorizaciones_tarjeta", "movimiento_id"}, {"cargos_autorizados", "cargo_id"},
        {"seguimiento_prestamos", "principal_id"}, {"seguimiento_abonos", "ingreso_id"},
        {"seguimiento_disputas", "cargo_id"}, {"seguimiento_ventas", "ingreso_id"},
        {"recurrencias", "origen_id"}, {"ocurrencias_recurrentes", "movimiento_id"},
        {"pedidos_contraentrega", "ingreso_id"}, {"retenciones_ingreso_local", "ingreso_id"},
        {"movimientos_en_lista", "movimiento_id"}, {"movimientos", "fusionado_en_id"}
    };

    static final class PlanBorrado {
        final String raiz;
        final ArrayList<String> filas;
        final ArrayList<String> fechas;
        final boolean vinculado;
        PlanBorrado(String raiz, ArrayList<String> filas, ArrayList<String> fechas, boolean vinculado) {
            this.raiz = raiz;
            this.filas = filas;
            this.fechas = fechas;
            this.vinculado = vinculado;
        }

        boolean coincide(PlanBorrado otro) {
            return otro != null && raiz.equals(otro.raiz) && filas.equals(otro.filas)
                && fechas.equals(otro.fechas) && vinculado == otro.vinculado;
        }
    }

    static final class BorradoReversible {
        final SQLiteDatabase base;
        final PlanBorrado plan;
        final long marca;

        BorradoReversible(SQLiteDatabase base, PlanBorrado plan, long marca) {
            this.base = base;
            this.plan = plan;
            this.marca = marca;
        }
    }

    private static void verificarPeriodoBorrado(SQLiteDatabase db, String fecha) {
        if (existe(db, "meses_cerrados", "mes", YearMonth.from(LocalDate.parse(fecha)).toString()))
            throw new IllegalArgumentException("Reabre el mes en Reportes antes de modificar este movimiento.");
    }

    private static PlanBorrado planBorrado(SQLiteDatabase base, JSONObject actual) {
        ArrayList<String> filas = new ArrayList<>(), fechas = new ArrayList<>();
        String padre = actual.optString("transferenciaId");
        String raiz = padre.isEmpty() ? actual.optString("id") : padre;
        boolean vinculado = !padre.isEmpty() || "transferencia".equals(actual.optString("tipo"))
            || !actual.isNull("saldoConciliado");
        try (Cursor c = base.query("movimientos", new String[]{"id", "fecha"}, FILAS_BORRADO,
                new String[]{raiz, raiz}, null, null, "id")) {
            while (c.moveToNext()) {
                filas.add(c.getString(0));
                fechas.add(c.getString(1));
                verificarPeriodoBorrado(base, c.getString(1));
            }
        }
        if (!filas.contains(raiz) || !filas.contains(actual.optString("id")))
            throw new SaludDatos.EdicionDesactualizada();
        if (!vinculado && filas.size() == 1) {
            for (String[] enlace : VINCULOS_BORRADO) {
                if (existe(base, enlace[0], enlace[1], raiz)) { vinculado = true; break; }
            }
        }
        return new PlanBorrado(raiz, filas, fechas, vinculado || filas.size() > 1);
    }

    static synchronized PlanBorrado prepararBorrado(Context contexto, JSONObject esperado) {
        if (!CanalApp.esPruebas(contexto)) throw new IllegalStateException("Solo disponible en Review.");
        JSONObject actual = detalle(contexto, esperado.optString("id"));
        if (!SaludDatos.mismaEdicion(esperado, actual)) throw new SaludDatos.EdicionDesactualizada();
        return planBorrado(db(contexto), actual);
    }

    static synchronized BorradoReversible borrarReversible(Context contexto, JSONObject esperado, PlanBorrado previsto) {
        SQLiteDatabase base = db(contexto);
        BorradoReversible token;
        base.beginTransaction();
        try {
            PlanBorrado plan = prepararBorrado(contexto, esperado);
            if (!plan.coincide(previsto)) throw new SaludDatos.EdicionDesactualizada();
            long marca = System.currentTimeMillis();
            ContentValues marcaBorrado = new ContentValues();
            marcaBorrado.put("eliminado_ms", marca);
            int filas = base.update("movimientos", marcaBorrado, FILAS_BORRADO, new String[]{plan.raiz, plan.raiz});
            if (filas != plan.filas.size()) throw new SaludDatos.EdicionDesactualizada();
            token = new BorradoReversible(base, plan, marca);
            base.setTransactionSuccessful();
        } finally {
            base.endTransaction();
        }
        avisar(contexto);
        return token;
    }

    static synchronized void deshacerBorrado(Context contexto, BorradoReversible token) {
        SQLiteDatabase base = db(contexto);
        if (token.base != base) throw new SaludDatos.EdicionDesactualizada();
        base.beginTransaction();
        try {
            ContentValues recuperar = new ContentValues();
            recuperar.putNull("eliminado_ms");
            for (int i = 0; i < token.plan.filas.size(); i++) {
                verificarPeriodoBorrado(base, token.plan.fechas.get(i));
                int n = base.update("movimientos", recuperar, FILA_DESHACER + " AND fecha=?",
                    new String[]{token.plan.filas.get(i), String.valueOf(token.marca), token.plan.fechas.get(i)});
                if (n != 1) throw new SaludDatos.EdicionDesactualizada();
            }
            base.setTransactionSuccessful();
        } finally {
            base.endTransaction();
        }
        avisar(contexto);
    }

    static synchronized void editar(Context contexto, String id, String motivo, boolean eliminar) {
        editar(contexto, id, motivo, eliminar, null);
    }

    static synchronized void editar(Context contexto, String id, String motivo, boolean eliminar, JSONObject esperado) {
        SQLiteDatabase db = db(contexto);
        int cambios;
        db.beginTransaction();
        try {
            if (esperado != null && CanalApp.esPruebas(contexto)
                    && !SaludDatos.mismaEdicion(esperado, detalle(contexto, id))) {
                throw new SaludDatos.EdicionDesactualizada();
            }
            ContentValues valores = new ContentValues();
            if (eliminar) valores.put("eliminado_ms", System.currentTimeMillis());
            else valores.put("motivo", motivo);
            String criterio = eliminar ? "(id=? OR transferencia_id=?)" : "id=?";
            String[] argumentos = eliminar ? new String[]{id, id} : new String[]{id};
            cambios = db.update("movimientos", valores, criterio + " AND eliminado_ms IS NULL", argumentos);
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
        if (cambios > 0) avisar(contexto);
    }
}
