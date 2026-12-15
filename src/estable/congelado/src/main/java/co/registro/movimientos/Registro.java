package co.registro.movimientos;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Handler;
import android.os.Looper;
import co.registro.movimientos.fiscal.CalculadoraGmf;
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

        Opcion(String id, String nombre) {
            this.id = id;
            this.nombre = nombre;
        }

        @Override public String toString() {
            return nombre;
        }
    }

    static final class Simulacion {
        final ContentValues snapshot;
        final CalculadoraGmf.Resultado resultado;

        Simulacion(ContentValues snapshot, CalculadoraGmf.Resultado resultado) {
            this.snapshot = snapshot;
            this.resultado = resultado;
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

    static void notificarCambios() {
        avisar();
    }

    private static void avisar() {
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
                asegurarCatalogoEfectivo(writable);
            } catch (RuntimeException error) {
                candidata.close();
                throw error;
            }
            base = candidata;
        }
        return base.getWritableDatabase();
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

    private static void asegurarCatalogoEfectivo(SQLiteDatabase db) {
        db.execSQL("INSERT OR IGNORE INTO bancos (id, nombre, activo) VALUES ('efectivo', 'Efectivo', 1)");
        db.execSQL("INSERT OR IGNORE INTO tipos_cuenta (id, banco_id, nombre, activo) "
            + "VALUES ('efectivo_general', 'efectivo', 'Billetera física', 1)");
        db.execSQL("INSERT OR IGNORE INTO cuentas (id, tipo_id, nombre, activa) "
            + "VALUES ('catalogo_efectivo_general', 'efectivo_general', 'Principal', 1)");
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
        return opciones(contexto, "SELECT c.id,b.nombre || ' · ' || t.nombre || "
            + "CASE WHEN c.nombre='Principal' THEN '' ELSE ' · ' || c.nombre END "
            + "FROM cuentas c JOIN tipos_cuenta t ON c.tipo_id=t.id JOIN bancos b ON t.banco_id=b.id "
            + "WHERE c.activa=1 AND t.activo=1 AND b.activo=1 ORDER BY b.nombre,t.nombre,c.nombre");
    }

    static synchronized ArrayList<Opcion> tiposCuenta(Context contexto) {
        return opciones(contexto, "SELECT t.id, b.nombre || ' · ' || t.nombre "
            + "FROM tipos_cuenta t JOIN bancos b ON t.banco_id=b.id "
            + "WHERE t.activo=1 AND b.activo=1 ORDER BY b.nombre, t.nombre");
    }

    static synchronized ArrayList<Opcion> categorias(Context contexto) {
        return opciones(contexto, "SELECT id,nombre FROM categorias ORDER BY nombre");
    }

    static synchronized void crearCategoria(Context contexto, String nombre) {
        String limpio = nombre.trim();
        if (limpio.isEmpty()) return;
        ContentValues valores = new ContentValues();
        valores.put("id", "cat_" + UUID.randomUUID().toString().substring(0, 8));
        valores.put("nombre", limpio);
        db(contexto).insertWithOnConflict("categorias", null, valores, SQLiteDatabase.CONFLICT_IGNORE);
        avisar();
    }

    static synchronized void renombrarCategoria(Context contexto, String id, String nuevoNombre) {
        String limpio = nuevoNombre.trim();
        if (id == null || limpio.isEmpty()) return;
        ContentValues valores = new ContentValues();
        valores.put("nombre", limpio);
        db(contexto).update("categorias", valores, "id=?", new String[]{id});
        avisar();
    }

    static synchronized void crearCuenta(Context contexto, String tipoId, String nombre) {
        String limpio = nombre.trim();
        if (tipoId == null || limpio.isEmpty()) return;
        ContentValues valores = new ContentValues();
        valores.put("id", "cta_" + UUID.randomUUID().toString().substring(0, 8));
        valores.put("tipo_id", tipoId);
        valores.put("nombre", limpio);
        valores.put("activa", 1);
        db(contexto).insertOrThrow("cuentas", null, valores);
        avisar();
    }

    private static ArrayList<Opcion> opciones(Context contexto, String sql) {
        ArrayList<Opcion> opciones = new ArrayList<>();
        try (Cursor cursor = db(contexto).rawQuery(sql, null)) {
            while (cursor.moveToNext()) opciones.add(new Opcion(cursor.getString(0), cursor.getString(1)));
        }
        return opciones;
    }

    static synchronized ArrayList<Compromiso> compromisos(Context contexto) {
        ArrayList<Compromiso> lista = new ArrayList<>();
        try (Cursor cursor = db(contexto).rawQuery(
                "SELECT valor FROM preferencias WHERE clave='compromisos_locales'", null)) {
            if (!cursor.moveToFirst()) return lista;
            JSONArray contenido = new JSONArray(cursor.getString(0));
            for (int i = 0; i < contenido.length(); i++) {
                JSONObject c = contenido.getJSONObject(i);
                lista.add(new Compromiso(c.getString("id"), c.getString("nombre"), c.getLong("cuotaCent"),
                    LocalDate.parse(c.getString("primera")), c.getInt("cuotas"), c.getInt("pagadas")));
            }
        } catch (JSONException error) {
            throw new IllegalStateException("No se pudieron leer los compromisos", error);
        }
        return lista;
    }

    static synchronized void guardarCompromiso(Context contexto, Compromiso compromiso) {
        ArrayList<Compromiso> lista = compromisos(contexto);
        lista.removeIf(c -> c.id.equals(compromiso.id));
        lista.add(0, compromiso);
        escribirCompromisos(contexto, lista);
    }

    static synchronized void eliminarCompromiso(Context contexto, String id) {
        ArrayList<Compromiso> lista = compromisos(contexto);
        if (lista.removeIf(c -> c.id.equals(id))) escribirCompromisos(contexto, lista);
    }

    private static void escribirCompromisos(Context contexto, ArrayList<Compromiso> lista) {
        try {
            JSONArray contenido = new JSONArray();
            for (Compromiso c : lista) {
                contenido.put(new JSONObject().put("id", c.id).put("nombre", c.nombre)
                    .put("cuotaCent", c.cuotaCent).put("primera", c.primera.toString())
                    .put("cuotas", c.cuotas).put("pagadas", c.pagadas));
            }
            ContentValues valores = new ContentValues();
            valores.put("clave", "compromisos_locales");
            valores.put("valor", contenido.toString());
            db(contexto).replaceOrThrow("preferencias", null, valores);
        } catch (JSONException error) {
            throw new IllegalStateException("No se pudieron guardar los compromisos", error);
        }
        avisar();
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
        avisar();
    }

    static synchronized ResumenMensual resumenMensual(Context contexto, YearMonth mes) {
        String desde = mes.atDay(1).toString();
        String hasta = mes.plusMonths(1).atDay(1).toString();
        String sql = "SELECT "
            + "COALESCE(SUM(CASE WHEN tipo='ingreso' AND estado='completo' THEN monto_cent ELSE 0 END), 0), "
            + "COALESCE(SUM(CASE WHEN tipo='gasto' AND estado='completo' THEN monto_cent ELSE 0 END), 0), "
            + "COUNT(CASE WHEN estado<>'completo' THEN 1 END) "
            + "FROM movimientos "
            + "WHERE eliminado_ms IS NULL AND fecha>=? AND fecha<?";
        try (Cursor c = db(contexto).rawQuery(sql, new String[]{desde, hasta})) {
            if (c.moveToFirst()) {
                return new ResumenMensual(c.getLong(0), c.getLong(1), c.getInt(2));
            }
        }
        return new ResumenMensual(0L, 0L, 0);
    }

    static synchronized ArrayList<GastoCategoria> gastosPorCategoria(Context contexto, YearMonth mes) {
        String desde = mes.atDay(1).toString();
        String hasta = mes.plusMonths(1).atDay(1).toString();
        String sql = "SELECT COALESCE(cat.nombre, 'Sin categoría') AS nombre, "
            + "COALESCE(SUM(m.monto_cent), 0) AS total_cent, "
            + "COUNT(*) AS cantidad "
            + "FROM movimientos m "
            + "LEFT JOIN categorias cat ON cat.id = m.categoria_id "
            + "WHERE m.eliminado_ms IS NULL AND m.tipo = 'gasto' AND m.estado = 'completo' "
            + "AND m.fecha >= ? AND m.fecha < ? "
            + "GROUP BY COALESCE(cat.id, ''), COALESCE(cat.nombre, 'Sin categoría') "
            + "ORDER BY total_cent DESC, nombre ASC";
        ArrayList<GastoCategoria> lista = new ArrayList<>();
        try (Cursor c = db(contexto).rawQuery(sql, new String[]{desde, hasta})) {
            while (c.moveToNext()) {
                lista.add(new GastoCategoria(c.getString(0), c.getLong(1), c.getInt(2)));
            }
        }
        return lista;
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

    private static JSONArray consultar(Context contexto, String filtro, String[] argumentos) {
        JSONArray registros = new JSONArray();
        String sql = "SELECT m.id,m.tipo,m.fecha,m.registrado_ms,m.monto_cent,m.motivo,m.estado,"
            + "m.banco_legacy,m.emisor_legacy,m.banco_origen_legacy,m.medio_legacy,m.canal_legacy,"
            + "bo.nombre,bd.nombre,bo.nombre || ' · ' || tor.nombre,bd.nombre || ' · ' || tde.nombre,"
            + "cat.nombre,s.estado,s.impuesto_cent,s.tope_cent,s.uvt_cent,"
            + "m.cuenta_origen_id,m.cuenta_destino_id,m.categoria_id,(SELECT SUM(com.monto_cent) FROM movimientos com WHERE com.transferencia_id=m.id AND com.eliminado_ms IS NULL),m.transferencia_id "
            + "FROM movimientos m LEFT JOIN cuentas co ON co.id=m.cuenta_origen_id "
            + "LEFT JOIN tipos_cuenta tor ON tor.id=co.tipo_id LEFT JOIN bancos bo ON bo.id=tor.banco_id "
            + "LEFT JOIN cuentas cd ON cd.id=m.cuenta_destino_id "
            + "LEFT JOIN tipos_cuenta tde ON tde.id=cd.tipo_id LEFT JOIN bancos bd ON bd.id=tde.banco_id "
            + "LEFT JOIN categorias cat ON cat.id=m.categoria_id "
            + "LEFT JOIN snapshots_gmf s ON s.movimiento_id=m.id "
            + "WHERE m.eliminado_ms IS NULL "
            + filtro + " ORDER BY m.fecha DESC,m.registrado_ms DESC,m.id";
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
                    .put("transferenciaId", cadena(c, 25)));
            }
        } catch (JSONException error) {
            throw new IllegalStateException(error);
        }
        return registros;
    }

    private static String cadena(Cursor c, int columna) {
        return c.isNull(columna) ? "" : c.getString(columna);
    }

    static synchronized String guardar(Context contexto, Movimiento movimiento, String canal, String clave, long fecha) {
        SQLiteDatabase db = db(contexto);
        String id = UUID.randomUUID().toString();
        db.beginTransaction();
        try {
            if (!clave.isEmpty() && existe(db, "claves_aviso_android", "clave", clave)) return null;
            ContentValues valores = movimiento(id, movimiento.ingreso ? "ingreso" : "gasto",
                fechaCivil(fecha), fecha, centavos(movimiento.monto), "parcial");
            valores.put("banco_legacy", movimiento.banco);
            valores.put("emisor_legacy", movimiento.bancoReportante);
            valores.put("banco_origen_legacy", movimiento.bancoOrigen);
            valores.put("medio_legacy", movimiento.medio);
            valores.put("canal_legacy", canal);
            db.insertOrThrow("movimientos", null, valores);
            registrarClave(db, id, clave);
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
        avisar();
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

    static synchronized String guardarManual(Context contexto, String tipo, LocalDate fecha, long montoCent,
                                String origen, String destino, String categoria, String motivo,
                                String estado, Long acumuladoCent, long comisionCent) {
        SQLiteDatabase db = db(contexto);
        String id = UUID.randomUUID().toString();
        long ahora = System.currentTimeMillis();
        db.beginTransaction();
        try {
            ContentValues valores = movimiento(id, tipo, fecha, ahora, montoCent, estado);
            valores.put("cuenta_origen_id", origen);
            valores.put("cuenta_destino_id", destino);
            valores.put("categoria_id", categoria);
            valores.put("motivo", motivo);
            valores.put("canal_legacy", "Manual");
            db.insertOrThrow("movimientos", null, valores);

            if ("transferencia".equals(tipo) && comisionCent > 0) {
                insertarComision(db, id, fecha, ahora, comisionCent, origen, categoria, motivo, estado);
            }
            if ("completo".equals(estado)) {
                registrarSnapshotSiAplica(db, id, tipo, fecha, montoCent, origen, acumuladoCent);
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
        avisar();
        return id;
    }

    static synchronized void actualizarManual(Context contexto, String id, String tipo, LocalDate fecha,
                                 long montoCent, String origen, String destino, String categoria,
                                 String motivo, String estado, Long acumuladoCent, long comisionCent) {
        SQLiteDatabase db = db(contexto);
        long ahora = System.currentTimeMillis();
        db.beginTransaction();
        try {
            ContentValues valores = new ContentValues();
            valores.put("tipo", tipo);
            valores.put("fecha", fecha.toString());
            valores.put("monto_cent", montoCent);
            valores.put("cuenta_origen_id", origen);
            valores.put("cuenta_destino_id", destino);
            valores.put("categoria_id", categoria);
            valores.put("motivo", motivo);
            valores.put("estado", estado);
            if (db.update("movimientos", valores, "id=? AND eliminado_ms IS NULL",
                    new String[]{id}) != 1) {
                throw new IllegalStateException("El movimiento ya no está disponible");
            }

            ContentValues anularComision = new ContentValues();
            anularComision.put("eliminado_ms", ahora);
            db.update("movimientos", anularComision,
                "transferencia_id=? AND eliminado_ms IS NULL", new String[]{id});

            if ("transferencia".equals(tipo) && comisionCent > 0) {
                insertarComision(db, id, fecha, ahora, comisionCent, origen, categoria, motivo, estado);
            }
            if ("completo".equals(estado) && !existe(db, "snapshots_gmf", "movimiento_id", id)) {
                registrarSnapshotSiAplica(db, id, tipo, fecha, montoCent, origen, acumuladoCent);
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
        avisar();
    }

    private static void insertarComision(SQLiteDatabase db, String transferenciaId, LocalDate fecha,
                                         long registradoMs, long comisionCent, String origen,
                                         String categoria, String motivo, String estado) {
        String idComision = UUID.randomUUID().toString();
        ContentValues gastoComision = movimiento(idComision, "gasto", fecha, registradoMs, comisionCent, estado);
        gastoComision.put("cuenta_origen_id", origen);
        gastoComision.put("categoria_id", categoria);
        gastoComision.put("motivo", motivo.isEmpty()
            ? "Comisión por transferencia" : "Comisión · " + motivo);
        gastoComision.put("transferencia_id", transferenciaId);
        gastoComision.put("canal_legacy", "Manual");
        db.insertOrThrow("movimientos", null, gastoComision);
    }

    private static void registrarSnapshotSiAplica(SQLiteDatabase db, String id, String tipo,
                                                  LocalDate fecha, long montoCent, String origen,
                                                  Long acumuladoCent) {
        if (!"ingreso".equals(tipo)
                && !existe(db, "cierres_anuales", "anio", String.valueOf(fecha.getYear()))) {
            Simulacion simulacion = simular(db, fecha, montoCent, origen, acumuladoCent, false);
            simulacion.snapshot.put("movimiento_id", id);
            db.insertOrThrow("snapshots_gmf", null, simulacion.snapshot);
        }
    }

    static synchronized Simulacion simular(Context contexto, LocalDate fecha, long montoCent, String cuenta,
                              Long acumuladoCent, boolean demo) {
        return simular(db(contexto), fecha, montoCent, cuenta, acumuladoCent, demo);
    }

    private static Simulacion simular(SQLiteDatabase db, LocalDate fecha, long montoCent, String cuenta,
                                     Long acumuladoCent, boolean demo) {
        String dia = fecha.toString();
        ContentValues snapshot = new ContentValues();
        snapshot.put("anio", fecha.getYear());
        snapshot.put("acumulado_previo_cent", acumuladoCent);
        snapshot.put("es_estimacion", 1);
        Long uvt = null;
        boolean uvtVerificada = false;
        try (Cursor c = db.rawQuery("SELECT id,valor_cent,verificada FROM uvt WHERE desde<=? AND hasta>?",
                new String[]{dia, dia})) {
            if (c.moveToFirst()) {
                uvt = c.getLong(1);
                uvtVerificada = c.getInt(2) == 1;
                snapshot.put("uvt_id", c.getString(0));
                snapshot.put("uvt_cent", uvt);
            }
        }
        CalculadoraGmf.Base base = null;
        Long tope = null;
        int tarifa = 0;
        boolean confirmada = false;
        if (cuenta != null) {
            String sql = "SELECT r.id,r.tope_cent,r.tope_uvt,r.base,r.tarifa_por_mil,r.verificada "
                + "FROM reglas_gmf r JOIN cuentas c ON r.tipo_id=c.tipo_id WHERE c.id=? AND r.desde<=? AND r.hasta>?";
            try (Cursor c = db.rawQuery(sql, new String[]{cuenta, dia, dia})) {
                if (c.moveToFirst()) {
                    boolean necesitaUvt = !c.isNull(2);
                    if (!c.isNull(1)) tope = c.getLong(1);
                    if (necesitaUvt && uvt != null) tope = Math.multiplyExact(c.getLong(2), uvt);
                    base = CalculadoraGmf.Base.valueOf(c.getString(3).toUpperCase(Locale.ROOT));
                    tarifa = c.getInt(4);
                    confirmada = (c.getInt(5) == 1 || demo)
                        && (!necesitaUvt || (uvt != null && (uvtVerificada || demo)));
                    snapshot.put("regla_id", c.getString(0));
                    snapshot.put("tope_cent", tope);
                    snapshot.put("base", c.getString(3));
                    snapshot.put("tarifa_por_mil", tarifa);
                }
            }
        }
        CalculadoraGmf.Resultado resultado = CalculadoraGmf.calcular(
            montoCent, acumuladoCent, tope, base, tarifa, confirmada);
        snapshot.put("estado", resultado.estado.name().toLowerCase(Locale.ROOT));
        snapshot.put("base_gravable_cent", resultado.baseGravableCent);
        snapshot.put("impuesto_cent", resultado.impuestoCent);
        return new Simulacion(snapshot, resultado);
    }

    static synchronized void editar(Context contexto, String id, String motivo, boolean eliminar) {
        ContentValues valores = new ContentValues();
        if (eliminar) valores.put("eliminado_ms", System.currentTimeMillis());
        else valores.put("motivo", motivo);
        String criterio = eliminar ? "(id=? OR transferencia_id=?)" : "id=?";
        String[] argumentos = eliminar ? new String[]{id, id} : new String[]{id};
        if (db(contexto).update("movimientos", valores, criterio + " AND eliminado_ms IS NULL", argumentos) > 0) avisar();
    }
}

