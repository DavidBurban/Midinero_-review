package co.registro.movimientos;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import java.time.LocalDate;
import java.util.HashMap;

final class PlanesPresupuestoLocales {
    static final String PREFIJO_TOPE = "review_tope_arrastre_mensual/";
    private static final String GASTO_REAL = "m.tipo='gasto' AND m.estado='completo' AND m.eliminado_ms IS NULL "
        + "AND COALESCE(m.canal_legacy,'')<>'Conciliación' ";
    private PlanesPresupuestoLocales() {}

    static long gastoMovil(Context c, LocalDate hoy, int dias) {
        // Usa movimientos originales, no asignaciones por categoría, para evitar duplicar un gasto dividido.
        try (Cursor fila = Registro.db(c).rawQuery("SELECT COALESCE(SUM(m.monto_cent),0) FROM movimientos m "
                + "WHERE " + GASTO_REAL + "AND m.fecha>=? AND m.fecha<=? AND NOT EXISTS "
                + "(SELECT 1 FROM monedas_movimientos mm WHERE mm.movimiento_id=m.id AND mm.moneda<>'COP')",
                new String[]{PlanPresupuesto.inicioMovil(hoy, dias).toString(), hoy.toString()})) {
            return fila.moveToFirst() ? fila.getLong(0) : 0L;
        }
    }

    /** Emplea solo la clasificación independiente, nunca etiquetas ni inferencias del nombre de la categoría. */
    static int racha(Context c, LocalDate hoy) {
        SQLiteDatabase db = Registro.db(c);
        try (Cursor fila = db.rawQuery("SELECT 1 FROM sqlite_master WHERE name='movimiento_consumo' AND type='table'", null)) {
            if (!fila.moveToFirst()) return -1;
        }
        HashMap<LocalDate, Integer> estados = new HashMap<>();
        LocalDate inicio = null;
        try (Cursor fila = db.rawQuery("SELECT m.fecha, MAX(CASE mc.tipo WHEN 'esencial' THEN 0 "
                + "WHEN 'opcional' THEN 1 ELSE 2 END) FROM movimientos m LEFT JOIN movimiento_consumo mc "
                + "ON mc.movimiento_id=m.id WHERE " + GASTO_REAL
                + "AND m.fecha>=? AND m.fecha<? GROUP BY m.fecha ORDER BY m.fecha", new String[]{
                    hoy.minusDays(365).toString(), hoy.toString()})) {
            while (fila.moveToNext()) {
                LocalDate dia = LocalDate.parse(fila.getString(0));
                if (inicio == null) inicio = dia;
                estados.put(dia, fila.getInt(1));
            }
        }
        // Sin al menos un día de historial clasificado, no inferimos una racha.
        if (inicio == null || !estados.containsValue(0) && !estados.containsValue(1)) return -1;
        return PlanPresupuesto.racha(hoy, inicio, estados);
    }

    static Long leerTopeMovil(Context c, int dias) {
        return leer(Registro.db(c), claveMovil(dias));
    }

    static void guardarTopeMovil(Context c, int dias, Long tope) {
        escribir(Registro.db(c), claveMovil(dias), tope);
    }

    private static String claveMovil(int dias) {
        if (dias != 30 && dias != 90) throw new IllegalArgumentException("Periodo inválido");
        return "review_tope_gasto_cop/" + dias;
    }

    static void escribirTopeArrastre(SQLiteDatabase db, String categoria, String fecha, Long tope) {
        escribir(db, claveArrastre(categoria, fecha), tope);
    }

    private static String claveArrastre(String categoria, String fecha) {
        return PREFIJO_TOPE + categoria + "/" + fecha;
    }

    private static Long leer(SQLiteDatabase db, String clave) {
        try (Cursor fila = db.rawQuery("SELECT valor FROM preferencias WHERE clave=?", new String[]{clave})) {
            return fila.moveToFirst() ? interpretarTope(fila.getString(0)) : null;
        }
    }

    static Long interpretarTope(String valor) {
        if (valor == null) return null;
        try {
            long tope = Long.parseLong(valor);
            return tope >= 0 && tope <= 99_999_999_999_999L ? tope : null;
        } catch (NumberFormatException error) {
            return null;
        }
    }

    private static void escribir(SQLiteDatabase db, String clave, Long valor) {
        if (valor == null) {
            db.delete("preferencias", "clave=?", new String[]{clave});
            return;
        }
        if (valor < 0 || valor > 99_999_999_999_999L) throw new IllegalArgumentException("Tope inválido");
        ContentValues datos = new ContentValues();
        datos.put("clave", clave);
        datos.put("valor", Long.toString(valor));
        db.replaceOrThrow("preferencias", null, datos);
    }
}
