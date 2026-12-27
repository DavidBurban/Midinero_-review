package co.registro.movimientos;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

final class PlanificacionReviewLocal {
    private static final String PREF = "plan_review_";
    private static final String PROYECTO = PREF + "proyecto_";
    static final int LIMITE_PROYECTOS = 30;
    static final int LIMITE_VINCULOS = 300;
    private static final long LIMITE = 99_999_999_999_999L;

    private PlanificacionReviewLocal() {}

    private static SQLiteDatabase base(Context app) {
        if (!CanalApp.esPruebas(app)) throw new IllegalStateException("Disponible solo en Review independiente.");
        return Registro.db(app);
    }

    private static JSONObject dato(SQLiteDatabase db, String clave) {
        try (Cursor c = db.query("preferencias", new String[]{"valor"}, "clave=?",
                new String[]{clave}, null, null, null)) {
            return c.moveToFirst() ? objeto(c.getString(0)) : new JSONObject();
        }
    }

    private static JSONObject objeto(String valor) {
        try { return new JSONObject(valor); }
        catch (JSONException e) { throw new IllegalStateException("El ajuste de planificación no es legible.", e); }
    }

    private static void escribir(SQLiteDatabase db, String clave, JSONObject dto) {
        ContentValues valores = new ContentValues();
        valores.put("clave", clave);
        valores.put("valor", dto.toString());
        db.replaceOrThrow("preferencias", null, valores);
    }

    private static JSONObject json(Object... campos) {
        JSONObject o = new JSONObject();
        try {
            for (int i = 0; i < campos.length; i += 2) o.put((String) campos[i], campos[i + 1]);
            return o;
        } catch (JSONException e) { throw new IllegalArgumentException(e); }
    }

    private static LinkedHashSet<String> leerIds(JSONObject datos, String clave, int max) {
        LinkedHashSet<String> ids = new LinkedHashSet<>();
        JSONArray arr = datos.optJSONArray(clave);
        if (arr != null) {
            if (arr.length() > max) throw new IllegalStateException("Hay demasiados vínculos guardados.");
            for (int i = 0; i < arr.length(); i++) {
                String id = arr.optString(i);
                if (idValido(id)) ids.add(id);
            }
        }
        return ids;
    }

    private static boolean idValido(String id) { return id != null && !id.isEmpty() && id.length() <= 120; }

    private static long tope(long cent) {
        if (cent <= 0 || cent > LIMITE) throw new IllegalArgumentException("Escribe un límite positivo en COP.");
        return cent;
    }

    private static JSONArray idsJson(Set<String> ids, int max) {
        if (ids.size() > max) throw new IllegalArgumentException("El límite de vínculos es " + max + ".");
        JSONArray arr = new JSONArray();
        for (String id : ids) {
            if (!idValido(id)) throw new IllegalArgumentException("Vínculo de planificación inválido.");
            arr.put(id);
        }
        return arr;
    }

    private static String grupoClave(PeriodoPresupuesto periodo, LocalDate inicio) {
        return PREF + "grupo_" + periodo.name() + "_" + periodo.inicio(inicio);
    }

    static final class Grupo {
        final long limite;
        final Set<String> categorias;
        Grupo(long limite, Set<String> categorias) {
            this.limite = limite;
            this.categorias = Collections.unmodifiableSet(categorias);
        }
    }

    static Grupo grupo(Context app, PeriodoPresupuesto periodo, LocalDate inicio) {
        synchronized (Registro.class) {
            JSONObject d = dato(base(app), grupoClave(periodo, inicio));
            return new Grupo(d.optLong("limite", 0), leerIds(d, "categorias", 64));
        }
    }

    static void guardarGrupo(Context app, PeriodoPresupuesto periodo, LocalDate inicio,
                             long limite, Set<String> categorias) {
        synchronized (Registro.class) {
            if (categorias.size() < 2) throw new IllegalArgumentException("Selecciona al menos dos categorías.");
            SQLiteDatabase db = base(app);
            escribir(db, grupoClave(periodo, inicio), json("limite", tope(limite), "categorias", idsJson(categorias, 64)));
        }
    }

    static void quitarGrupo(Context app, PeriodoPresupuesto periodo, LocalDate inicio) {
        synchronized (Registro.class) {
            base(app).delete("preferencias", "clave=?", new String[]{grupoClave(periodo, inicio)});
        }
    }

    static final String SQL_GRUPO = "SELECT COALESCE(SUM(m.monto_cent),0) FROM gastos_repartidos m "
        + "LEFT JOIN monedas_movimientos mm ON mm.movimiento_id=m.id "
        + "WHERE m.fecha>=? AND m.fecha<? AND m.tipo='gasto' AND m.estado='completo' "
        + "AND m.eliminado_ms IS NULL AND COALESCE(m.canal_legacy,'')<>'Conciliación' "
        + "AND COALESCE(mm.moneda,'COP')='COP' AND m.categoria_id IN (";

    static long gastoGrupo(Context app, LocalDate inicio, LocalDate siguiente, Set<String> categorias) {
        if (categorias.isEmpty()) return 0;
        ArrayList<String> args = new ArrayList<>();
        args.add(inicio.toString());
        args.add(siguiente.toString());
        args.addAll(categorias);
        String sql = SQL_GRUPO + String.join(",", Collections.nCopies(categorias.size(), "?")) + ")";
        synchronized (Registro.class) {
            try (Cursor c = base(app).rawQuery(sql, args.toArray(new String[0]))) {
                return c.moveToFirst() ? c.getLong(0) : 0;
            }
        }
    }

    static final class Proyecto {
        final String id;
        final String nombre;
        final long limite;
        final LocalDate fechaLimite;
        final Set<String> vinculados;
        Proyecto(String id, String nombre, long limite, LocalDate fechaLimite, Set<String> vinculados) {
            this.id = id;
            this.nombre = nombre;
            this.limite = limite;
            this.fechaLimite = fechaLimite;
            this.vinculados = Collections.unmodifiableSet(new LinkedHashSet<>(vinculados));
        }
    }

    private static Proyecto proyecto(String id, JSONObject datos) {
        try {
            return new Proyecto(id, datos.getString("nombre"), tope(datos.getLong("limite")),
                LocalDate.parse(datos.getString("fecha")), leerIds(datos, "vinculados", LIMITE_VINCULOS));
        } catch (JSONException e) {
            throw new IllegalStateException("El proyecto no es legible.", e);
        }
    }

    static ArrayList<Proyecto> proyectos(Context app) {
        ArrayList<Proyecto> lista = new ArrayList<>();
        synchronized (Registro.class) {
            try (Cursor c = base(app).rawQuery("SELECT clave,valor FROM preferencias WHERE clave GLOB ? ORDER BY clave LIMIT ?",
                    new String[]{PROYECTO + "*", String.valueOf(LIMITE_PROYECTOS)})) {
                while (c.moveToNext()) {
                    String id = c.getString(0).substring(PROYECTO.length());
                    lista.add(proyecto(id, objeto(c.getString(1))));
                }
            }
        }
        lista.sort((a, b) -> {
            int fecha = a.fechaLimite.compareTo(b.fechaLimite);
            return fecha == 0 ? a.nombre.compareToIgnoreCase(b.nombre) : fecha;
        });
        return lista;
    }

    static Proyecto guardarProyecto(Context app, Proyecto anterior, String nombre, long limite, LocalDate fecha) {
        String n = nombre.trim();
        if (n.isEmpty() || n.length() > 64) throw new IllegalArgumentException("Escribe un nombre de 1 a 64 caracteres.");
        if (fecha.getYear() < 1900 || fecha.getYear() > 9999) throw new IllegalArgumentException("Fecha no válida.");
        synchronized (Registro.class) {
            SQLiteDatabase db = base(app);
            if (anterior == null && proyectos(app).size() >= LIMITE_PROYECTOS)
                throw new IllegalArgumentException("Hay " + LIMITE_PROYECTOS + " proyectos. Quita uno para añadir otro.");
            String id = anterior == null ? UUID.randomUUID().toString() : anterior.id;
            Set<String> ids = anterior == null ? Collections.emptySet() :
                proyecto(id, dato(db, PROYECTO + id)).vinculados;
            escribir(db, PROYECTO + id, json("nombre", n, "limite", tope(limite),
                "fecha", fecha.toString(), "vinculados", idsJson(ids, LIMITE_VINCULOS)));
            return new Proyecto(id, n, limite, fecha, ids);
        }
    }

    static void quitarProyecto(Context app, Proyecto p) {
        synchronized (Registro.class) {
            base(app).delete("preferencias", "clave=?", new String[]{PROYECTO + p.id});
        }
    }

    static final String FILTRO_GASTO = "m.tipo='gasto' AND m.estado='completo' "
        + "AND m.eliminado_ms IS NULL AND COALESCE(m.canal_legacy,'')<>'Conciliación'";
    static final String SQL_MOV = "SELECT m.id,m.fecha,m.monto_cent,COALESCE(m.motivo,''),"
        + "COALESCE(mm.moneda,'COP') FROM movimientos m LEFT JOIN monedas_movimientos mm "
        + "ON mm.movimiento_id=m.id WHERE " + FILTRO_GASTO;

    static final class Importe {
        final String id, motivo, moneda;
        final LocalDate fecha;
        final long cent;
        Importe(String id, LocalDate fecha, long cent, String motivo, String moneda) {
            this.id = id; this.fecha = fecha; this.cent = cent; this.motivo = motivo; this.moneda = moneda;
        }
    }

    private static Importe importe(Cursor c) {
        return new Importe(c.getString(0), LocalDate.parse(c.getString(1)), c.getLong(2),
            c.getString(3), c.getString(4));
    }

    static ArrayList<Importe> elegibles(Context app, YearMonth mes, LocalDate max, String filtro) {
        ArrayList<Importe> gastos = new ArrayList<>();
        synchronized (Registro.class) {
            try (Cursor c = base(app).rawQuery(SQL_MOV + " AND COALESCE(mm.moneda,'COP')='COP' "
                    + "AND m.fecha>=? AND m.fecha<? AND m.fecha<=? AND (?='' OR instr(lower(COALESCE(m.motivo,'')),lower(?))>0) ORDER BY m.fecha DESC,m.id LIMIT ?",
                    new String[]{mes.atDay(1).toString(), mes.plusMonths(1).atDay(1).toString(),
                    max.toString(), filtro, filtro, String.valueOf(LIMITE_VINCULOS + 1)})) {
                while (c.moveToNext()) gastos.add(importe(c));
            }
        }
        return gastos;
    }

    static Proyecto vincular(Context app, Proyecto p, Set<String> visibles, Set<String> elegidos) {
        if (!visibles.containsAll(elegidos)) throw new IllegalArgumentException("Selecciona gastos de la lista actual.");
        synchronized (Registro.class) {
            SQLiteDatabase db = base(app);
            db.beginTransaction();
            try {
                Proyecto vigente = proyecto(p.id, dato(db, PROYECTO + p.id));
                if (!vigente.fechaLimite.equals(p.fechaLimite))
                    throw new IllegalStateException("Cambió la fecha del proyecto. Vuelve a abrir la selección.");
                LinkedHashSet<String> todos = new LinkedHashSet<>(vigente.vinculados);
                todos.removeAll(visibles);
                for (Importe gasto : gastosPorId(db, elegidos)) {
                    if (gasto.fecha.isAfter(vigente.fechaLimite)) throw new IllegalStateException("La fecha de un gasto cambió.");
                    todos.add(gasto.id);
                }
                if (!todos.containsAll(elegidos)) throw new IllegalStateException("Cambió un gasto. Vuelve a abrir la selección.");
                escribir(db, PROYECTO + p.id, json("nombre", vigente.nombre, "limite", vigente.limite,
                    "fecha", vigente.fechaLimite.toString(), "vinculados", idsJson(todos, LIMITE_VINCULOS)));
                db.setTransactionSuccessful();
                return new Proyecto(vigente.id, vigente.nombre, vigente.limite, vigente.fechaLimite, todos);
            } finally { db.endTransaction(); }
        }
    }

    private static ArrayList<Importe> gastosPorId(SQLiteDatabase db, Set<String> ids) {
        ArrayList<Importe> totales = new ArrayList<>();
        if (ids.isEmpty()) return totales;
        String sql = SQL_MOV + " AND COALESCE(mm.moneda,'COP')='COP' AND m.id IN ("
            + String.join(",", Collections.nCopies(ids.size(), "?")) + ") ORDER BY m.fecha DESC,m.id";
        try (Cursor c = db.rawQuery(sql, ids.toArray(new String[0]))) {
            while (c.moveToNext()) totales.add(importe(c));
        }
        return totales;
    }

    static ArrayList<Importe> gastosProyecto(Context app, Proyecto p) {
        synchronized (Registro.class) { return gastosPorId(base(app), p.vinculados); }
    }

    static int corteGuardado(Context app, String cuentaId) {
        if (!idValido(cuentaId)) throw new IllegalArgumentException();
        synchronized (Registro.class) {
            int d = dato(base(app), PREF + "corte_" + cuentaId).optInt("dia", 0);
            return d >= 1 && d <= 31 ? d : 0;
        }
    }

    static void guardarCorte(Context app, String cuentaId, int dia) {
        if (!idValido(cuentaId) || dia < 1 || dia > 31) throw new IllegalArgumentException("Escribe un día del 1 al 31.");
        synchronized (Registro.class) {
            SQLiteDatabase db = base(app);
            if (!CatalogoLocal.esCredito(db, cuentaId)) throw new IllegalArgumentException("Elige una tarjeta de crédito existente.");
            escribir(db, PREF + "corte_" + cuentaId, json("dia", dia));
        }
    }

    static final class Cargo {
        final Importe gasto;
        final boolean contabilizacion;
        Cargo(Importe gasto, boolean contabilizacion) { this.gasto = gasto; this.contabilizacion = contabilizacion; }
    }

    private static boolean hayFechasComerciales(SQLiteDatabase db) {
        try (Cursor c = db.rawQuery("SELECT 1 FROM sqlite_master WHERE type='table' AND name='fechas_comerciales'",null)) {
            return c.moveToFirst();
        }
    }

    static ArrayList<Cargo> cargos(Context app, String cuenta, PlanificacionReview.Ciclo ciclo) {
        ArrayList<Cargo> cargos = new ArrayList<>();
        synchronized (Registro.class) {
            SQLiteDatabase db = base(app);
            if (!CatalogoLocal.esCredito(db, cuenta)) throw new IllegalArgumentException("Elige una tarjeta de crédito existente.");
            boolean conContabilizacion = hayFechasComerciales(db);
            String fecha = conContabilizacion ? "COALESCE(NULLIF(fc.fecha_contabilizacion,''),m.fecha)" : "m.fecha";
            String sql = "SELECT m.id," + fecha + ",m.monto_cent,COALESCE(m.motivo,''),COALESCE(mm.moneda,'COP'),"
                + (conContabilizacion ? "NULLIF(fc.fecha_contabilizacion,'') IS NOT NULL" : "0")
                + " FROM movimientos m LEFT JOIN monedas_movimientos mm ON mm.movimiento_id=m.id "
                + (conContabilizacion ? "LEFT JOIN fechas_comerciales fc ON fc.movimiento_id=m.id " : "")
                + "WHERE " + FILTRO_GASTO + " AND m.cuenta_origen_id=? AND " + fecha + ">=? AND "
                + fecha + "<=? ORDER BY 2 DESC,m.id";
            try (Cursor c = db.rawQuery(sql, new String[]{cuenta, ciclo.inicio.toString(), ciclo.cierre.toString()})) {
                while (c.moveToNext()) cargos.add(new Cargo(importe(c), c.getInt(5) != 0));
            }
        }
        return cargos;
    }
}
