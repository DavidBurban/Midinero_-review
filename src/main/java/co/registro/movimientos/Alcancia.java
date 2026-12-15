package co.registro.movimientos;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.UUID;

final class Alcancia {
    static final String[] ICONOS = {"◇", "⌂", "✈", "★", "♫", "◎"};

    final String id;
    final String nombre;
    final long objetivo;
    final long guardado;
    final LocalDate limite;
    final String icono;
    final String moneda;

    Alcancia(String id, String nombre, long objetivo, long guardado, LocalDate limite, String icono, String moneda) {
        this.id = id;
        this.nombre = nombre;
        this.objetivo = objetivo;
        this.guardado = guardado;
        this.limite = limite;
        this.icono = icono;
        this.moneda = moneda;
    }

    static ArrayList<Alcancia> listar(Context contexto) {
        ArrayList<Alcancia> metas = new ArrayList<>();
        try (Cursor c = Registro.db(contexto).query("alcancias", null, null, null, null, null, "fecha_limite,nombre")) {
            while (c.moveToNext()) {
                metas.add(new Alcancia(c.getString(c.getColumnIndexOrThrow("id")),
                    c.getString(c.getColumnIndexOrThrow("nombre")), c.getLong(c.getColumnIndexOrThrow("objetivo_cent")),
                    c.getLong(c.getColumnIndexOrThrow("guardado_cent")), LocalDate.parse(c.getString(c.getColumnIndexOrThrow("fecha_limite"))),
                    c.getString(c.getColumnIndexOrThrow("icono")), c.getString(c.getColumnIndexOrThrow("moneda"))));
            }
        }
        return metas;
    }

    static void guardar(Context contexto, Alcancia meta) {
        ContentValues datos = new ContentValues();
        datos.put("nombre", meta.nombre.trim());
        datos.put("objetivo_cent", meta.objetivo);
        datos.put("guardado_cent", meta.guardado);
        datos.put("fecha_limite", meta.limite.toString());
        datos.put("icono", meta.icono);
        datos.put("moneda", meta.moneda);
        SQLiteDatabase db = Registro.db(contexto);
        if (meta.id == null) {
            datos.put("id", UUID.randomUUID().toString());
            db.insertOrThrow("alcancias", null, datos);
        } else if (db.update("alcancias", datos, "id=?", new String[]{meta.id}) != 1) {
            throw new IllegalStateException("La alcancía ya no existe");
        }
    }

    static void quitar(Context contexto, String id) {
        Registro.db(contexto).delete("alcancias", "id=?", new String[]{id});
    }

    long faltante() {
        return Math.max(0L, objetivo - guardado);
    }

    long sugerencia(LocalDate hoy, boolean quincenal) {
        long faltante = faltante();
        if (faltante == 0 || !limite.isAfter(hoy)) return faltante;
        long periodos = 0;
        YearMonth mes = YearMonth.from(hoy);
        for (YearMonth corte = mes; !corte.isAfter(YearMonth.from(limite)); corte = corte.plusMonths(1)) {
            if (quincenal && noFuera(corte.atDay(15), hoy, limite)) periodos++;
            if (noFuera(corte.atEndOfMonth(), hoy, limite)) periodos++;
        }
        long pagos = Math.max(1, periodos);
        return (faltante - 1) / pagos + 1;
    }

    private static boolean noFuera(LocalDate fecha, LocalDate desde, LocalDate hasta) {
        return !fecha.isBefore(desde) && !fecha.isAfter(hasta);
    }
}
