package co.registro.movimientos;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;

/** Anotaciones locales, separadas de los asientos y saldos. */
final class CalidadReview {
    private CalidadReview() {}

    static boolean disponible(Context c) {
        if (!CanalApp.esPruebas(c)) return false;
        synchronized (Registro.class) {
            try (Cursor r = Registro.db(c).rawQuery(
                "SELECT 1 FROM sqlite_master WHERE type='table' AND name='movimiento_consumo'", null)) {
                return r.moveToFirst();
            }
        }
    }

    static String edicion(Context c) {
        String nombre = c.getApplicationInfo().loadLabel(c.getPackageManager()).toString();
        return nombre + " · " + c.getPackageName();
    }

    static String compatibilidad(int version, int esquemaCalidad) {
        return "Esquema " + version + " · Campos de base incluidos\n"
            + "• Cuentas, categorías, movimientos y estado original.\n"
            + (version >= 6 ? "• Monedas asignadas.\n" : "")
            + (version >= 7 ? "• Saldos iniciales de cuenta.\n" : "")
            + (version >= 8 ? "• Cierres de mes y detalles de operación.\n" : "")
            + (version >= 13 ? "• Datos de titularidad disponibles en el archivo.\n" : "")
            + (version >= 14 ? "• Etiquetas.\n" : "")
            + (version >= 15 ? "• Recurrencias.\n" : "")
            + (version >= 21 ? "• Trabajo/Personal y apartados.\n" : "")
            + (version >= 22 ? "• Repartos por categoría y vínculos de reembolso.\n" : "")
            + (version >= esquemaCalidad ? "• Sesiones de cuadre, correcciones vinculadas y clasificación de consumo.\n" :
                "• Sin sesiones de cuadre, correcciones vinculadas ni clasificación esencial/opcional.\n")
            + (version >= 37 ? "• Clasificación explícita de cuentas para separar perfiles.\n" : "")
            + (version >= 36 ? "• Pedidos agrupados, líneas, salidas y operaciones de cobro histórico.\n" : "")
            + "Un campo disponible puede estar vacío. Los permisos, el modelo de voz y los datos externos "
            + "a la base no se recuperan con este archivo.";
    }

    static final class Cuadre {
        final long momento, declarado, registrado, diferencia;
        final String moneda;
        final boolean extracto, movimientos;
        Cuadre(Cursor r) {
            momento=r.getLong(0); moneda=r.getString(1); declarado=r.getLong(2); registrado=r.getLong(3);
            diferencia=r.getLong(4); extracto=r.getInt(5)!=0; movimientos=r.getInt(6)!=0;
        }
    }

    static void guardarCuadre(Context c, String cuenta, long declarado, boolean extracto, boolean movimientos) {
        synchronized (Registro.class) {
            LocalDate hoy = LocalDate.now(Registro.BOGOTA);
            CuentasLocales.Saldo actual = CuentasLocales.buscarSaldo(CuentasLocales.saldos(c, hoy), cuenta);
            if (actual == null || actual.credito && declarado < 0)
                throw new IllegalArgumentException("Cuenta o monto no disponible.");
            long saldo = actual.credito ? actual.creditoUsado() : actual.total;
            ContentValues v = new ContentValues();
            v.put("cuenta_id", cuenta);
            v.put("moneda", actual.moneda);
            v.put("registrado_ms", System.currentTimeMillis());
            v.put("declarado_cent", declarado);
            v.put("registrado_cent", saldo);
            v.put("diferencia_cent", Math.subtractExact(declarado, saldo));
            v.put("revisar_extracto", extracto ? 1 : 0);
            v.put("revisar_movimientos", movimientos ? 1 : 0);
            Registro.db(c).insertOrThrow("sesiones_cuadre", null, v);
        }
    }

    static ArrayList<Cuadre> sesiones(Context c, String cuenta) {
        ArrayList<Cuadre> resultado = new ArrayList<>();
        synchronized (Registro.class) {
            try (Cursor r = Registro.db(c).rawQuery(
                "SELECT registrado_ms,moneda,declarado_cent,registrado_cent,diferencia_cent,"
                + "revisar_extracto,revisar_movimientos FROM sesiones_cuadre "
                + "WHERE cuenta_id=? ORDER BY registrado_ms DESC,id DESC LIMIT 30", new String[]{cuenta})) {
                while (r.moveToNext()) resultado.add(new Cuadre(r));
            }
        }
        return resultado;
    }

    static ArrayList<String> cierresAnteriores(Context c, YearMonth mes) {
        ArrayList<String> resultado = new ArrayList<>();
        synchronized (Registro.class) {
            try (Cursor r = Registro.db(c).rawQuery(
                "SELECT mes FROM meses_cerrados WHERE mes<? ORDER BY mes DESC", new String[]{mes.toString()})) {
                while (r.moveToNext()) resultado.add(r.getString(0));
            }
        }
        return resultado;
    }

    static int cantidadCorrecciones(Context c, YearMonth mes) {
        synchronized (Registro.class) {
            try (Cursor r = Registro.db(c).rawQuery("SELECT COUNT(*) FROM correccion_periodo x "
                    + "JOIN movimientos m ON m.id=x.movimiento_id WHERE x.mes_original=? "
                    + "AND m.eliminado_ms IS NULL AND m.estado='completo' AND substr(m.fecha,1,7)>x.mes_original",
                    new String[]{mes.toString()})) {
                return r.moveToFirst() ? r.getInt(0) : 0;
            }
        }
    }

    private static String anotacion(Context c, String sql, String id) {
        synchronized (Registro.class) {
            try (Cursor r = Registro.db(c).rawQuery(sql, new String[]{id})) {
                return r.moveToFirst() ? r.getString(0) : "";
            }
        }
    }
    static String correccion(Context c, String id) {
        return anotacion(c, "SELECT mes_original FROM correccion_periodo WHERE movimiento_id=?", id);
    }
    static String consumo(Context c, String id) {
        return anotacion(c, "SELECT tipo FROM movimiento_consumo WHERE movimiento_id=?", id);
    }

    static void vincularCorreccion(Context c, String id, String mes) {
        YearMonth objetivo = YearMonth.parse(mes);
        YearMonth actual = YearMonth.now(Registro.BOGOTA);
        if (!objetivo.isBefore(actual)) throw new IllegalArgumentException("Elige un periodo cerrado anterior.");
        synchronized (Registro.class) {
            SQLiteDatabase db = Registro.db(c);
            try (Cursor r = db.rawQuery("SELECT 1 FROM movimientos WHERE id=? AND substr(fecha,1,7)=?",
                    new String[]{id,actual.toString()})) {
                if (!r.moveToFirst()) throw new IllegalArgumentException("La corrección debe estar registrada en este mes.");
            }
            ContentValues v = new ContentValues();
            v.put("movimiento_id", id);
            v.put("mes_original", objetivo.toString());
            v.put("registrado_ms", System.currentTimeMillis());
            db.replaceOrThrow("correccion_periodo", null, v);
        }
    }

    static void clasificar(Context c, String id, String tipo) {
        synchronized (Registro.class) {
            SQLiteDatabase db = Registro.db(c);
            if (tipo.isEmpty()) {
                db.delete("movimiento_consumo", "movimiento_id=? AND EXISTS("
                    + "SELECT 1 FROM movimientos m WHERE m.id=movimiento_consumo.movimiento_id "
                    + "AND NOT EXISTS(SELECT 1 FROM meses_cerrados z WHERE z.mes=substr(m.fecha,1,7)))",
                    new String[]{id});
                return;
            }
            ContentValues v = new ContentValues();
            v.put("movimiento_id", id);
            v.put("tipo", tipo);
            db.replaceOrThrow("movimiento_consumo", null, v);
        }
    }

    static final String SQL_CONSUMO = "SELECT COALESCE(c.tipo,''),COALESCE(SUM(m.monto_cent),0) "
        + "FROM movimientos m LEFT JOIN movimiento_consumo c ON m.id=c.movimiento_id "
        + "LEFT JOIN monedas_movimientos mm ON mm.movimiento_id=m.id "
        + "WHERE m.tipo='gasto' AND m.estado='completo' AND m.eliminado_ms IS NULL "
        + "AND substr(m.fecha,1,7)=? AND COALESCE(mm.moneda,'COP')=? "
        + "AND COALESCE(m.canal_legacy,'')<>'Conciliación' GROUP BY c.tipo";

    static long[] totalConsumo(Context c, YearMonth mes, String moneda) {
        long[] totales = new long[3];
        synchronized (Registro.class) {
            try (Cursor r = Registro.db(c).rawQuery(SQL_CONSUMO, new String[]{mes.toString(), moneda})) {
                while (r.moveToNext()) {
                    String tipo = r.getString(0);
                    totales["esencial".equals(tipo) ? 0 : "opcional".equals(tipo) ? 1 : 2] = r.getLong(1);
                }
            }
        }
        return totales;
    }
}
