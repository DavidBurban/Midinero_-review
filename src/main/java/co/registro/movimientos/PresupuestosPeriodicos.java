package co.registro.movimientos;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;

final class PresupuestosPeriodicos {
    private static final class Serie {
        final String categoria;
        final String nombre;
        final TreeMap<LocalDate, PeriodoPresupuesto.Regla> reglas = new TreeMap<>();
        final TreeMap<LocalDate, Long> gastos = new TreeMap<>();
        final TreeMap<LocalDate, Long> mesesSueltos = new TreeMap<>();

        Serie(String categoria, String nombre) {
            this.categoria = categoria;
            this.nombre = nombre;
        }
    }

    private PresupuestosPeriodicos() {}

    static ArrayList<Registro.Presupuesto> leer(SQLiteDatabase db, PeriodoPresupuesto periodo, LocalDate desde) {
        return leer(db, periodo, desde, false);
    }

    static ArrayList<Registro.Presupuesto> leer(SQLiteDatabase db, PeriodoPresupuesto periodo, LocalDate desde,
                                                boolean dividido) {
        LinkedHashMap<String, Serie> series = new LinkedHashMap<>();
        boolean topeMensual = dividido && periodo == PeriodoPresupuesto.MENSUAL;
        String topeColumna = topeMensual ? ",p.valor" : ",NULL";
        String unirTope = topeMensual ? " LEFT JOIN preferencias p ON p.clave='"
            + PlanesPresupuestoLocales.PREFIJO_TOPE + "'||c.id||'/'||r.desde " : " ";
        try (Cursor c = db.rawQuery("SELECT c.id,c.nombre,r.desde,r.limite_cent,r.arrastra" + topeColumna
                + " FROM reglas_presupuesto_periodico r JOIN categorias c ON c.id=r.categoria_id"
                + unirTope + "WHERE r.periodo=? AND r.desde<=? ORDER BY c.nombre,r.desde",
                new String[]{periodo.name(), desde.toString()})) {
            while (c.moveToNext()) {
                String categoria = c.getString(0);
                Serie serie = series.get(categoria);
                if (serie == null) {
                    serie = new Serie(categoria, c.getString(1));
                    series.put(categoria, serie);
                }
                serie.reglas.put(LocalDate.parse(c.getString(2)), new PeriodoPresupuesto.Regla(c.getLong(3), c.getInt(4) != 0,
                    PlanesPresupuestoLocales.interpretarTope(c.getString(5))));
            }
        }
        series.values().removeIf(serie -> serie.reglas.lastEntry().getValue().limite == 0);
        ArrayList<Registro.Presupuesto> resultado = new ArrayList<>();
        if (series.isEmpty()) return resultado;

        LocalDate primera = desde;
        for (Serie serie : series.values()) {
            if (!serie.reglas.lastEntry().getValue().arrastra) continue;
            LocalDate fecha = serie.reglas.firstKey();
            if (fecha.isBefore(primera)) primera = fecha;
        }
        consultarGastos(db, periodo, primera, periodo.siguiente(desde), series, dividido);
        if (periodo == PeriodoPresupuesto.MENSUAL) consultarMesesSueltos(db, primera, desde, series);

        for (Serie serie : series.values()) {
            PeriodoPresupuesto.Regla activa = serie.reglas.lastEntry().getValue();
            long arrastre = activa.arrastra ? periodo.arrastre(desde, serie.reglas, serie.gastos, serie.mesesSueltos) : 0;
            resultado.add(new Registro.Presupuesto(serie.categoria, serie.nombre, activa.limite,
                serie.gastos.getOrDefault(desde, 0L), true, activa.arrastra, arrastre, activa.topeEntrada));
        }
        return resultado;
    }

    private static void consultarGastos(SQLiteDatabase db, PeriodoPresupuesto periodo, LocalDate primera,
                                        LocalDate hasta, Map<String, Serie> series, boolean dividido) {
        String sql = "SELECT m.categoria_id,m.fecha,SUM(m.monto_cent) FROM movimientos m "
            + "WHERE m.fecha>=? AND m.fecha<? AND m.tipo='gasto' AND m.estado='completo' AND m.eliminado_ms IS NULL "
            + "AND COALESCE(m.canal_legacy,'')<>'Conciliación' "
            + "AND NOT EXISTS (SELECT 1 FROM monedas_movimientos mm WHERE mm.movimiento_id=m.id AND mm.moneda<>'COP') "
            + "AND EXISTS (SELECT 1 FROM reglas_presupuesto_periodico r WHERE r.periodo=? AND r.categoria_id=m.categoria_id AND r.desde<=m.fecha) "
            + "GROUP BY m.categoria_id,m.fecha";
        if (dividido) sql = sql.replace("FROM movimientos m", "FROM gastos_repartidos m");
        try (Cursor c = db.rawQuery(sql, new String[]{primera.toString(), hasta.toString(), periodo.name()})) {
            while (c.moveToNext()) {
                Serie serie = series.get(c.getString(0));
                if (serie == null) continue;
                LocalDate inicio = periodo.inicio(LocalDate.parse(c.getString(1)));
                serie.gastos.merge(inicio, c.getLong(2), PeriodoPresupuesto::suma);
            }
        }
    }

    private static void consultarMesesSueltos(SQLiteDatabase db, LocalDate primera, LocalDate hasta,
                                              Map<String, Serie> series) {
        try (Cursor c = db.rawQuery("SELECT categoria_id,mes,limite_cent FROM presupuestos WHERE mes>=? AND mes<?",
                new String[]{YearMonth.from(primera).toString(), YearMonth.from(hasta).toString()})) {
            while (c.moveToNext()) {
                Serie serie = series.get(c.getString(0));
                if (serie != null) serie.mesesSueltos.put(LocalDate.parse(c.getString(1) + "-01"), c.getLong(2));
            }
        }
    }

    static void guardar(SQLiteDatabase db, PeriodoPresupuesto periodo, LocalDate desde, String categoria,
                        long limite, boolean arrastra, boolean convertirMes) {
        guardar(db, periodo, desde, categoria, limite, arrastra, convertirMes, false, null);
    }

    static void guardar(SQLiteDatabase db, PeriodoPresupuesto periodo, LocalDate desde, String categoria,
                        long limite, boolean arrastra, boolean convertirMes, boolean guardarTope, Long tope) {
        db.beginTransaction();
        try {
            ContentValues valores = new ContentValues();
            valores.put("periodo", periodo.name());
            String inicio = periodo.inicio(desde).toString();
            valores.put("desde", inicio);
            if (limite == 0) db.delete("reglas_presupuesto_periodico", "periodo=? AND categoria_id=? AND desde>?",
                new String[]{periodo.name(), categoria, inicio});
            valores.put("categoria_id", categoria);
            valores.put("limite_cent", limite);
            valores.put("arrastra", arrastra ? 1 : 0);
            db.replaceOrThrow("reglas_presupuesto_periodico", null, valores);
            if (guardarTope && periodo == PeriodoPresupuesto.MENSUAL)
                PlanesPresupuestoLocales.escribirTopeArrastre(db, categoria, inicio, arrastra ? tope : null);
            if (convertirMes && periodo == PeriodoPresupuesto.MENSUAL) {
                db.delete("presupuestos", "categoria_id=? AND mes=?",
                    new String[]{categoria, YearMonth.from(desde).toString()});
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }
}
