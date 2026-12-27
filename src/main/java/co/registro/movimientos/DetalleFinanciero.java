package co.registro.movimientos;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteConstraintException;
import android.database.sqlite.SQLiteDatabase;
import java.util.ArrayList;
import java.util.HashSet;

/** Anotaciones privadas del candidato; no contienen asientos de cuentas. */
final class DetalleFinanciero {
    private DetalleFinanciero() {}

    static final class Parte {
        final String categoria;
        final String nombre;
        final long monto;
        Parte(String categoria, String nombre, long monto) {
            this.categoria = categoria; this.nombre = nombre; this.monto = monto;
        }
    }

    static final class Cobro {
        final String id;
        final String fecha;
        final String motivo;
        final long monto;
        final boolean eliminado;
        Cobro(Cursor c) {
            id = c.getString(0); fecha = c.getString(1); motivo = c.getString(2);
            monto = c.getLong(3); eliminado = c.getInt(4) != 0;
        }
    }

    private static final String GASTO =
        "tipo='gasto' AND estado='completo' AND eliminado_ms IS NULL AND transferencia_id IS NULL "
        + "AND COALESCE(canal_legacy,'')<>'Conciliación'";

    static ArrayList<Parte> partes(Context contexto, String id) {
        ArrayList<Parte> lista = new ArrayList<>();
        synchronized (Registro.class) {
            try (Cursor c = Registro.db(contexto).rawQuery(
                    "SELECT d.categoria_id,c.nombre,d.monto_cent FROM division_movimiento d "
                        + "JOIN categorias c ON c.id=d.categoria_id WHERE d.movimiento_id=? ORDER BY c.nombre",
                    new String[]{id})) {
                while (c.moveToNext()) lista.add(new Parte(c.getString(0),c.getString(1),c.getLong(2)));
            }
        }
        return lista;
    }

    static void guardarPartes(Context contexto, String id, ArrayList<Parte> partes) {
        synchronized (Registro.class) {
            SQLiteDatabase db = Registro.db(contexto);
            db.beginTransaction();
            try {
                long total = gastoEditable(db, id);
                if (!partes.isEmpty()) {
                    if (partes.size() < 2 || partes.size() > 12)
                        throw new IllegalArgumentException("Divide el gasto en 2 a 12 categorías.");
                    long suma = 0L;
                    HashSet<String> categorias = new HashSet<>();
                    for (Parte p : partes) {
                        if (p.categoria == null || p.categoria.isEmpty() || !categorias.add(p.categoria) || p.monto <= 0)
                            throw new IllegalArgumentException("Usa categorías distintas y montos positivos.");
                        suma = Math.addExact(suma, p.monto);
                    }
                    if (suma != total) throw new IllegalArgumentException("Las partes deben sumar el importe del gasto.");
                }
                db.delete("division_movimiento", "movimiento_id=?", new String[]{id});
                for (Parte p : partes) {
                    ContentValues v = new ContentValues();
                    v.put("movimiento_id", id); v.put("categoria_id", p.categoria); v.put("monto_cent", p.monto);
                    db.insertOrThrow("division_movimiento", null, v);
                }
                db.setTransactionSuccessful();
            } catch (SQLiteConstraintException | ArithmeticException e) {
                throw new IllegalArgumentException("No se pudo guardar el reparto; el reparto anterior se conserva.", e);
            } finally { db.endTransaction(); }
        }
        Registro.notificarCambios(contexto);
    }

    static ArrayList<Cobro> reembolsos(Context contexto, String gasto) {
        return leerCobros(contexto,
            "SELECT i.id,i.fecha,COALESCE(i.motivo,''),r.monto_cent,i.eliminado_ms IS NOT NULL "
                + "FROM reembolsos_movimiento r JOIN movimientos i ON i.id=r.ingreso_id "
                + "WHERE r.gasto_id=? ORDER BY i.fecha DESC,i.id", new String[]{gasto});
    }

    static ArrayList<Cobro> reembolsosElegibles(Context contexto, String gasto) {
        return leerCobros(contexto,
            "SELECT i.id,i.fecha,COALESCE(i.motivo,''),i.monto_cent,0 FROM movimientos i "
                + "JOIN movimientos g ON g.id=? AND i.fecha>=g.fecha "
                + "WHERE i.tipo='ingreso' AND i.estado='completo' AND i.eliminado_ms IS NULL "
                + "AND i.transferencia_id IS NULL AND COALESCE(i.canal_legacy,'')<>'Conciliación' "
                + "AND NOT EXISTS(SELECT 1 FROM reembolsos_movimiento r WHERE r.ingreso_id=i.id) "
                + "AND COALESCE((SELECT mm.moneda FROM monedas_movimientos mm WHERE mm.movimiento_id=i.id),'COP')="
                + "COALESCE((SELECT mm.moneda FROM monedas_movimientos mm WHERE mm.movimiento_id=g.id),'COP') "
                + "ORDER BY i.fecha DESC,i.id LIMIT 100", new String[]{gasto});
    }

    private static ArrayList<Cobro> leerCobros(Context contexto, String sql, String[] args) {
        ArrayList<Cobro> lista = new ArrayList<>();
        synchronized (Registro.class) {
            try (Cursor c = Registro.db(contexto).rawQuery(sql,args)) {
                while (c.moveToNext()) lista.add(new Cobro(c));
            }
        }
        return lista;
    }

    static void guardarReembolso(Context contexto, String gasto, String ingreso, long monto, boolean editar) {
        if (monto <= 0) throw new IllegalArgumentException("Escribe un monto positivo.");
        synchronized (Registro.class) {
            SQLiteDatabase db = Registro.db(contexto);
            db.beginTransaction();
            try {
                gastoEditable(db, gasto);
                if (editar && db.delete("reembolsos_movimiento", "gasto_id=? AND ingreso_id=?",
                        new String[]{gasto,ingreso}) != 1)
                    throw new IllegalArgumentException("El vínculo ya no está disponible.");
                ContentValues v = new ContentValues();
                v.put("gasto_id", gasto); v.put("ingreso_id", ingreso); v.put("monto_cent", monto);
                db.insertOrThrow("reembolsos_movimiento", null, v);
                db.setTransactionSuccessful();
            } catch (SQLiteConstraintException e) {
                throw new IllegalArgumentException("Revisa el monto, que ambos movimientos sigan confirmados y que el ingreso no esté vinculado.",e);
            } finally { db.endTransaction(); }
        }
        Registro.notificarCambios(contexto);
    }

    static void quitarReembolso(Context contexto, String gasto, String ingreso) {
        synchronized (Registro.class) {
            SQLiteDatabase db = Registro.db(contexto);
            gastoEditable(db, gasto);
            db.delete("reembolsos_movimiento","gasto_id=? AND ingreso_id=?",new String[]{gasto,ingreso});
        }
        Registro.notificarCambios(contexto);
    }

    private static long gastoEditable(SQLiteDatabase db, String id) {
        try (Cursor c = db.rawQuery("SELECT monto_cent FROM movimientos WHERE id=? AND "+GASTO
                + " AND NOT EXISTS(SELECT 1 FROM meses_cerrados WHERE mes=substr(movimientos.fecha,1,7))",
                new String[]{id})) {
            if (c.moveToFirst()) return c.getLong(0);
        }
        throw new IllegalArgumentException("El gasto debe estar confirmado, disponible y en un mes abierto.");
    }
}
