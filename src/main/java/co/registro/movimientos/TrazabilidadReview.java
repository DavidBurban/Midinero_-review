package co.registro.movimientos;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import java.time.LocalDate;
import java.util.ArrayList;

/** Datos auxiliares de Review independiente; nunca reemplaza el importe ni la fecha contable. */
final class TrazabilidadReview {
    private TrazabilidadReview() {}

    static final class EntradaImportacion {
        final long tiempo;
        final int aceptados, rechazados, omitidos;
        EntradaImportacion(Cursor c) {
            tiempo = c.getLong(0); aceptados = c.getInt(1); rechazados = c.getInt(2); omitidos = c.getInt(3);
        }
    }

    static void anotarImportacion(SQLiteDatabase db, int aceptados, int rechazados, int omitidos) {
        db.execSQL("INSERT INTO importaciones_resumen(fecha_ms,aceptados,rechazados,omitidos) VALUES (?,?,?,?)",
            new Object[]{System.currentTimeMillis(),aceptados,rechazados,omitidos});
    }

    static ArrayList<EntradaImportacion> importaciones(Context app) {
        ArrayList<EntradaImportacion> lista = new ArrayList<>();
        try (Cursor c = Registro.db(app).rawQuery("SELECT fecha_ms,aceptados,rechazados,omitidos "
                + "FROM importaciones_resumen ORDER BY fecha_ms DESC,id DESC LIMIT 100", null)) {
            while (c.moveToNext()) lista.add(new EntradaImportacion(c));
        }
        return lista;
    }

    static final class Fechas {
        final LocalDate compra, contabilizacion;
        Fechas(LocalDate compra, LocalDate contabilizacion) { this.compra = compra; this.contabilizacion = contabilizacion; }
    }

    static Fechas fechas(Context app, String id) {
        try (Cursor c = Registro.db(app).rawQuery("SELECT fecha_compra,fecha_contabilizacion "
                + "FROM fechas_comerciales WHERE movimiento_id=?", new String[]{id})) {
            if (c.moveToFirst()) return new Fechas(c.isNull(0)?null:LocalDate.parse(c.getString(0)),
                c.isNull(1)?null:LocalDate.parse(c.getString(1)));
            return new Fechas(null,null);
        }
    }

    static void guardarFechas(Context app, String id, LocalDate compra, LocalDate contabilizacion) {
        if (compra != null && contabilizacion != null && compra.isAfter(contabilizacion))
            throw new IllegalArgumentException("La contabilización no puede estar antes de la compra.");
        synchronized (Registro.class) {
            SQLiteDatabase db = Registro.db(app);
            if (compra == null && contabilizacion == null) {
                db.delete("fechas_comerciales","movimiento_id=?",new String[]{id});
            } else {
                ContentValues datos = new ContentValues();
                datos.put("movimiento_id",id);
                datos.put("fecha_compra",compra == null ? null : compra.toString());
                datos.put("fecha_contabilizacion",contabilizacion == null ? null : contabilizacion.toString());
                db.replaceOrThrow("fechas_comerciales",null,datos);
            }
        }
    }

    static boolean esAutorizacion(Context app, String id) {
        if (id == null) return false;
        try (Cursor c = Registro.db(app).rawQuery("SELECT 1 FROM autorizaciones_tarjeta WHERE movimiento_id=?",new String[]{id})) {
            return c.moveToFirst();
        }
    }

    static void marcarAutorizacion(Context app, String id) {
        synchronized (Registro.class) {
            Registro.db(app).execSQL("INSERT INTO autorizaciones_tarjeta VALUES (?,?)",
                new Object[]{id,System.currentTimeMillis()});
        }
    }

    static boolean desmarcarAutorizacion(Context app, String id) {
        synchronized (Registro.class) {
            return Registro.db(app).delete("autorizaciones_tarjeta", "movimiento_id=? AND NOT EXISTS "
                + "(SELECT 1 FROM cargos_autorizados c WHERE c.autorizacion_id=movimiento_id)", new String[]{id}) == 1;
        }
    }

    static String contrapartida(Context app, String id, boolean autorizacion) {
        String consulta = autorizacion ? "SELECT cargo_id FROM cargos_autorizados WHERE autorizacion_id=?"
            : "SELECT autorizacion_id FROM cargos_autorizados WHERE cargo_id=?";
        try (Cursor c = Registro.db(app).rawQuery(consulta,new String[]{id})) {
            return c.moveToFirst()?c.getString(0):null;
        }
    }

    static ArrayList<String> cargos(Context app, String autorizacion) {
        ArrayList<String> ids = new ArrayList<>();
        String sql = "SELECT c.id FROM movimientos a JOIN movimientos c ON c.cuenta_origen_id=a.cuenta_origen_id "
            + "WHERE a.id=? AND c.id<>a.id AND c.tipo='gasto' AND c.estado='completo' AND c.eliminado_ms IS NULL "
            + "AND c.transferencia_id IS NULL AND COALESCE(c.canal_legacy,'')<>'Conciliación' "
            + "AND COALESCE((SELECT moneda FROM monedas_movimientos WHERE movimiento_id=a.id),'COP') = "
            + "COALESCE((SELECT moneda FROM monedas_movimientos WHERE movimiento_id=c.id),'COP') "
            + "AND NOT EXISTS(SELECT 1 FROM cargos_autorizados x WHERE x.cargo_id=c.id) "
            + "ORDER BY c.fecha DESC,c.registrado_ms DESC,c.id LIMIT 100";
        try (Cursor c = Registro.db(app).rawQuery(sql,new String[]{autorizacion})) {
            while (c.moveToNext()) ids.add(c.getString(0));
        }
        return ids;
    }

    static void vincular(Context app, String autorizacion, String cargo) {
        synchronized (Registro.class) {
            Registro.db(app).execSQL("INSERT INTO cargos_autorizados VALUES (?,?,?)",
                new Object[]{autorizacion,cargo,System.currentTimeMillis()});
        }
    }
}
