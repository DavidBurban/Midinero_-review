package co.registro.movimientos;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import org.json.JSONObject;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Evidence only: never adjusts or deletes ledger entries. */
final class SaludDatos {
    private SaludDatos() {}

    static final class EdicionDesactualizada extends IllegalStateException {
        EdicionDesactualizada() { super("El movimiento cambió mientras lo editabas."); }
    }

    static boolean mismaEdicion(JSONObject antes, JSONObject despues) {
        if (antes == null || despues == null) return false;
        String[] claves = {"id","tipo","motivo","fechaCivil","monto","estado","cuentaOrigenId",
            "cuentaDestinoId","categoriaId","referencia","medio","moneda","comisionCent"};
        for (String clave : claves) {
            if (!Objects.equals(antes.optString(clave), despues.optString(clave))) return false;
        }
        return true;
    }

    static final String[] CAMPOS = {"tipo","fecha","monto_cent","cuenta_origen_id","cuenta_destino_id",
        "categoria_id","motivo","estado","eliminado_ms","fusionado_en_id","medio_legacy"};
    static final String[] TITULOS = {"Tipo","Fecha","Monto","Cuenta origen","Cuenta destino",
        "Categoría","Motivo","Estado","Eliminado","Fusionado en","Medio"};

    static final class Cambio {
        final long cuando;
        final String[] antes = new String[CAMPOS.length];
        final String[] despues = new String[CAMPOS.length];
        Cambio(Cursor fila) {
            cuando = fila.getLong(0);
            for (int i=0; i<CAMPOS.length; i++) {
                antes[i] = fila.getString(1+i*2);
                despues[i] = fila.getString(2+i*2);
            }
        }
    }

    static List<Cambio> historial(Context contexto, String id) {
        synchronized (Registro.class) {
            StringBuilder q = new StringBuilder("SELECT cambiado_ms");
            for (String campo : CAMPOS) q.append(",antes_").append(campo).append(",despues_").append(campo);
            q.append(" FROM auditoria_movimientos WHERE movimiento_id=? ORDER BY secuencia DESC LIMIT 100");
            ArrayList<Cambio> out = new ArrayList<>();
            try (Cursor c = Registro.db(contexto).rawQuery(q.toString(), new String[]{id})) {
                while (c.moveToNext()) out.add(new Cambio(c));
            }
            return out;
        }
    }

    static List<String> diagnosticar(SQLiteDatabase db) {
        ArrayList<String> hallazgos = new ArrayList<>();
        try (Cursor c = db.rawQuery("PRAGMA integrity_check", null)) {
            if (!c.moveToFirst() || !"ok".equalsIgnoreCase(c.getString(0)) || c.moveToNext())
                hallazgos.add("La estructura de SQLite requiere revisión.");
        }
        try (Cursor c = db.rawQuery("PRAGMA foreign_key_check", null)) {
            int n=0;
            while (c.moveToNext()) n++;
            if (n>0) hallazgos.add("Referencias entre tablas inconsistentes: " + n);
        }
        contar(db, hallazgos, "Comisiones activas sin una transferencia activa compatible",
            "SELECT count(*) FROM movimientos m LEFT JOIN movimientos padre ON padre.id=m.transferencia_id "
            + "WHERE m.eliminado_ms IS NULL AND m.transferencia_id IS NOT NULL AND "
            + "(padre.id IS NULL OR padre.eliminado_ms IS NOT NULL OR padre.tipo<>'transferencia')");
        contar(db, hallazgos, "Repartos de categorías que no suman el gasto original",
            "SELECT count(*) FROM (SELECT m.id FROM movimientos m JOIN division_movimiento r ON r.movimiento_id=m.id "
            + "WHERE m.eliminado_ms IS NULL GROUP BY m.id HAVING sum(r.monto_cent)<>m.monto_cent)");
        return hallazgos;
    }

    private static void contar(SQLiteDatabase db, List<String> lista, String nombre, String sql) {
        try (Cursor c = db.rawQuery(sql, null)) {
            if (c.moveToFirst() && c.getLong(0)>0) lista.add(nombre + ": " + c.getLong(0));
        }
    }

    private static final String PREFERENCIAS = "verificacion_respaldo_local";
    static void marcarVerificado(Context c) {
        c.getSharedPreferences(PREFERENCIAS, Context.MODE_PRIVATE).edit()
            .putLong("instante", System.currentTimeMillis()).apply();
    }

    static String estadoVerificacion(Context c) {
        long instante = c.getSharedPreferences(PREFERENCIAS, Context.MODE_PRIVATE).getLong("instante", 0);
        long ahora = System.currentTimeMillis();
        boolean reciente = instante>0 && instante<=ahora && ahora-instante<Duration.ofDays(7).toMillis();
        if (!reciente) return "Sin una copia cifrada comprobada en los últimos 7 días.";
        return "Última copia cifrada comprobada: " + Instant.ofEpochMilli(instante).atZone(Registro.BOGOTA).toLocalDate();
    }
}
