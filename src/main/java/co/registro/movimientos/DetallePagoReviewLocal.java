package co.registro.movimientos;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.UUID;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

final class DetallePagoReviewLocal {
    private static final String CAMBIO = "detalle_pago_review_cambio_";
    private static final String LABORAL = "detalle_pago_review_laboral_";
    static final int MAX_FICHAS = 60;
    static final int MAX_REVISIONES = 20;

    private DetallePagoReviewLocal() {}

    private static SQLiteDatabase base(Context app) {
        if (!CanalApp.esPruebas(app)) throw new IllegalStateException("Disponible solo en Review independiente.");
        return Registro.db(app);
    }

    private static JSONObject objeto(String v) {
        try { return new JSONObject(v); }
        catch (JSONException e) { throw new IllegalStateException("La ficha local no se puede leer.", e); }
    }

    private static JSONObject json(Object... v) {
        try {
            JSONObject o = new JSONObject();
            for (int i = 0; i < v.length; i += 2) o.put((String) v[i], v[i + 1] == null ? JSONObject.NULL : v[i + 1]);
            return o;
        } catch (JSONException e) { throw new IllegalArgumentException(e); }
    }

    private static JSONObject dato(SQLiteDatabase db, String k) {
        try (Cursor c = db.query("preferencias", new String[]{"valor"}, "clave=?", new String[]{k}, null, null, null)) {
            return c.moveToFirst() ? objeto(c.getString(0)) : new JSONObject();
        }
    }

    private static void guardar(SQLiteDatabase db, String k, JSONObject dato) {
        ContentValues fila = new ContentValues();
        fila.put("clave", k);
        fila.put("valor", dato.toString());
        db.replaceOrThrow("preferencias", null, fila);
    }

    static final class HuellaGmf {
        final LocalDate fechaMovimiento;
        final int anio;
        final String estado, base, fuenteRegla, fuenteUvt, desdeRegla, hastaRegla;
        final Long tarifa, uvt, tope, acumulado, gravable, impuesto;
        final boolean estimacion;

        HuellaGmf(Cursor c) {
            fechaMovimiento = LocalDate.parse(c.getString(0));
            anio = c.getInt(1);
            estado = c.getString(2);
            base = c.getString(3);
            tarifa = numero(c, 4);
            uvt = numero(c, 5);
            tope = numero(c, 6);
            acumulado = numero(c, 7);
            gravable = numero(c, 8);
            impuesto = numero(c, 9);
            estimacion = c.getInt(10) != 0;
            fuenteRegla = c.getString(11); desdeRegla = c.getString(12); hastaRegla = c.getString(13);
            fuenteUvt = c.getString(14);
        }

        private static Long numero(Cursor c, int i) { return c.isNull(i) ? null : c.getLong(i); }
    }

    private static final String LEE_GMF = "SELECT m.fecha,s.anio,s.estado,s.base,s.tarifa_por_mil,s.uvt_cent,"
        + "s.tope_cent,s.acumulado_previo_cent,s.base_gravable_cent,s.impuesto_cent,s.es_estimacion,r.fuente,r.desde,r.hasta,u.fuente "
        + "FROM snapshots_gmf s JOIN movimientos m ON m.id=s.movimiento_id "
        + "LEFT JOIN reglas_gmf r ON r.id=s.regla_id LEFT JOIN uvt u ON u.id=s.uvt_id "
        + "WHERE m.id=? AND m.eliminado_ms IS NULL";

    static HuellaGmf huellaGmf(Context app, String id) {
        synchronized (Registro.class) {
            try (Cursor c = base(app).rawQuery(LEE_GMF, new String[]{id})) {
                return c.moveToFirst() ? new HuellaGmf(c) : null;
            }
        }
    }

    static final class Operacion {
        final String id, tipo, moneda;
        final long cent;
        Operacion(String id, String tipo, String moneda, long cent) {
            this.id = id; this.tipo = tipo; this.moneda = moneda; this.cent = cent;
        }
    }

    private static Operacion operacion(SQLiteDatabase db, String id) {
        try (Cursor c = db.rawQuery("SELECT m.tipo,COALESCE(mm.moneda,'COP'),m.monto_cent "
                + "FROM movimientos m LEFT JOIN monedas_movimientos mm ON mm.movimiento_id=m.id WHERE m.id=? "
                + "AND m.tipo IN ('ingreso','gasto') AND m.estado='completo' AND m.transferencia_id IS NULL "
                + "AND m.eliminado_ms IS NULL AND COALESCE(m.canal_legacy,'')<>'Conciliación'",
                new String[]{id})) {
            return c.moveToFirst() ? new Operacion(id, c.getString(0), c.getString(1), c.getLong(2)) : null;
        }
    }

    static final class Revision {
        final long guardada, centExtranjero;
        final String cambioMotivo, moneda;
        final boolean ingreso;
        final BigDecimal tasa, referencia;
        final Long comision;
        Revision(JSONObject v) {
            guardada = v.optLong("guardada");
            centExtranjero = v.optLong("centExtranjero");
            cambioMotivo = v.optString("motivo");
            moneda = v.optString("moneda");
            ingreso = v.optBoolean("ingreso");
            tasa = new BigDecimal(v.optString("tasa"));
            referencia = v.isNull("ref") ? null : new BigDecimal(v.optString("ref"));
            comision = v.isNull("comision") ? null : v.optLong("comision");
        }
    }

    private static JSONArray revisiones(SQLiteDatabase db, String id) {
        JSONArray arr = dato(db, CAMBIO + id).optJSONArray("revisiones");
        if (arr == null) return new JSONArray();
        if (arr.length() > MAX_REVISIONES) throw new IllegalStateException("Hay demasiadas revisiones.");
        return arr;
    }

    static ArrayList<Revision> historial(Context app, String id) {
        ArrayList<Revision> salida = new ArrayList<>();
        synchronized (Registro.class) {
            JSONArray historial = revisiones(base(app), id);
            for (int i = historial.length() - 1; i >= 0; i--) salida.add(new Revision(historial.optJSONObject(i)));
        }
        return salida;
    }

    static void registrarCambio(Context app, String id, BigDecimal aplicada, BigDecimal referencia, Long comision,
                                String motivo, int revisionesVistas) {
        synchronized (Registro.class) {
            SQLiteDatabase db = base(app);
            db.beginTransaction();
            try {
                Operacion mov = operacion(db, id);
                if (mov == null || "COP".equals(mov.moneda)) throw new IllegalArgumentException("El movimiento no admite una tasa de cambio.");
                JSONArray historial = revisiones(db, id);
                if (historial.length() != revisionesVistas)
                    throw new IllegalArgumentException("La ficha cambió. Vuelve a abrirla antes de guardar.");
                if (historial.length() >= MAX_REVISIONES)
                    throw new IllegalArgumentException("Se alcanzó el límite de revisiones; no se sobrescribió ninguna.");
                String m = motivo.trim();
                if ((revisionesVistas > 0 && m.isEmpty()) || m.length() > 100)
                    throw new IllegalArgumentException("Para corregir una tasa, explica el cambio en hasta 100 caracteres.");
                BigDecimal tasaValida = DetallePagoReview.tasa(aplicada.toPlainString());
                BigDecimal refValida = referencia == null ? null : DetallePagoReview.tasa(referencia.toPlainString());
                boolean ingreso = "ingreso".equals(mov.tipo);
                DetallePagoReview.cambio(mov.cent, tasaValida, refValida, comision, ingreso);
                historial.put(json("guardada", Instant.now().toEpochMilli(), "moneda", mov.moneda,
                    "centExtranjero", mov.cent, "ingreso", ingreso, "tasa", tasaValida.toPlainString(),
                    "ref", refValida == null ? null : refValida.toPlainString(), "comision", comision, "motivo", m));
                guardar(db, CAMBIO + id, json("revisiones", historial));
                db.setTransactionSuccessful();
            } finally { db.endTransaction(); }
        }
    }

    static final class Ficha {
        final String id, titulo, recibo;
        final boolean beneficio;
        final long bruto, deducciones;
        final Long recibidoManual;
        Ficha(String id, JSONObject o) {
            this.id = id;
            this.titulo = o.optString("titulo");
            this.beneficio = o.optBoolean("beneficio");
            this.bruto = o.optLong("bruto");
            this.deducciones = o.optLong("deducciones");
            this.recibo = o.optString("recibo", "");
            this.recibidoManual = o.isNull("recibidoManual") ? null : o.optLong("recibidoManual");
        }
    }

    static final class Recibo {
        final String id, motivo;
        final LocalDate fecha;
        final long cent;
        Recibo(Cursor c) {
            id = c.getString(0); fecha = LocalDate.parse(c.getString(1)); cent = c.getLong(2); motivo = c.getString(3);
        }
    }

    private static final String SQL_RECIBOS = "SELECT m.id,m.fecha,m.monto_cent,COALESCE(m.motivo,'') "
        + "FROM movimientos m LEFT JOIN monedas_movimientos mm ON mm.movimiento_id=m.id "
        + "WHERE m.tipo='ingreso' AND m.estado='completo' AND m.eliminado_ms IS NULL AND m.transferencia_id IS NULL "
        + "AND COALESCE(m.canal_legacy,'')<>'Conciliación' AND COALESCE(mm.moneda,'COP')='COP'";

    static ArrayList<Recibo> recibos(Context app, YearMonth mes, String texto) {
        ArrayList<Recibo> r = new ArrayList<>();
        synchronized (Registro.class) {
            try (Cursor c = base(app).rawQuery(SQL_RECIBOS + " AND m.fecha>=? AND m.fecha<? "
                    + "AND (?='' OR instr(lower(COALESCE(m.motivo,'')),lower(?))>0) ORDER BY m.fecha DESC,m.id LIMIT 151",
                    new String[]{mes.atDay(1).toString(),mes.plusMonths(1).atDay(1).toString(),texto,texto})) {
                while (c.moveToNext()) r.add(new Recibo(c));
            }
        }
        return r;
    }

    private static Recibo recibo(SQLiteDatabase db, String id) {
        if (id.isEmpty()) return null;
        try (Cursor c = db.rawQuery(SQL_RECIBOS + " AND m.id=?", new String[]{id})) {
            return c.moveToFirst() ? new Recibo(c) : null;
        }
    }

    static Recibo recibo(Context app, String id) {
        synchronized (Registro.class) { return recibo(base(app), id); }
    }

    private static ArrayList<Ficha> fichas(SQLiteDatabase db) {
        ArrayList<Ficha> salida = new ArrayList<>();
        try (Cursor c = db.rawQuery("SELECT clave,valor FROM preferencias WHERE clave GLOB ? LIMIT ?",
                new String[]{LABORAL + "*", String.valueOf(MAX_FICHAS + 1)})) {
            while (c.moveToNext()) salida.add(new Ficha(c.getString(0).substring(LABORAL.length()), objeto(c.getString(1))));
        }
        salida.sort((a,b) -> a.titulo.compareToIgnoreCase(b.titulo));
        return salida;
    }

    static ArrayList<Ficha> fichas(Context app) {
        synchronized (Registro.class) { return fichas(base(app)); }
    }

    static Ficha guardarFicha(Context app, Ficha antes, boolean beneficio, String titulo, long bruto,
                              long deducciones, Long recibidoManual, String idRecibo) {
        String etiqueta = titulo.trim();
        if (etiqueta.isEmpty() || etiqueta.length() > 64) throw new IllegalArgumentException("Escribe un título de 1 a 64 caracteres.");
        if (recibidoManual != null && (!beneficio || recibidoManual < 0 || !idRecibo.isEmpty()))
            throw new IllegalArgumentException("Usa solo un monto ingresado o un recibo, no ambos.");
        DetallePagoReview.esperado(beneficio, bruto, deducciones);
        synchronized (Registro.class) {
            SQLiteDatabase db = base(app);
            db.beginTransaction();
            try {
                ArrayList<Ficha> existentes = fichas(db);
                String id = antes == null ? UUID.randomUUID().toString() : antes.id;
                if (antes == null && existentes.size() >= MAX_FICHAS)
                    throw new IllegalArgumentException("Llegaste al límite de fichas.");
                if (antes != null && existentes.stream().noneMatch(f -> f.id.equals(id)))
                    throw new IllegalArgumentException("La ficha ya no está disponible.");
                if (!idRecibo.isEmpty()) {
                    if (recibo(db,idRecibo) == null)
                        throw new IllegalArgumentException("El recibo no es un ingreso confirmado elegible.");
                    for (Ficha f : existentes) if (!f.id.equals(id) && f.recibo.equals(idRecibo))
                        throw new IllegalArgumentException("Ese ingreso ya está vinculado a otra ficha.");
                }
                JSONObject o = json("titulo", etiqueta, "beneficio", beneficio, "bruto", bruto, "deducciones", deducciones,
                    "recibo", idRecibo, "recibidoManual", recibidoManual);
                guardar(db, LABORAL + id, o);
                db.setTransactionSuccessful();
                return new Ficha(id, o);
            } finally { db.endTransaction(); }
        }
    }

    static void quitarFicha(Context app, String id) {
        synchronized (Registro.class) {
            base(app).delete("preferencias", "clave=?", new String[]{LABORAL + id});
        }
    }
}
