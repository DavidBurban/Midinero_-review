package co.registro.movimientos;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;

/** Registros auxiliares explicitos. No escribe en movimientos ni aplica ajustes automáticos. */
final class SeguimientoLocal {
    private SeguimientoLocal() {}
    static long diasVencidos(Compromiso c, LocalDate hoy) {
        return c.siguiente() == null ? 0L : Math.max(0L, ChronoUnit.DAYS.between(c.siguiente(),hoy));
    }

    static final class Corte {
        final LocalDate fecha;
        final long saldo;
        final String nota;
        Corte(String fecha,long saldo,String nota) {this.fecha=LocalDate.parse(fecha);this.saldo=saldo;this.nota=nota;}
    }
    static Corte corte(Context app,String cuenta) {
        try (Cursor c = db(app).rawQuery("SELECT fecha_corte,saldo_extracto,nota FROM seguimiento_extractos "
                + "WHERE cuenta_id=? ORDER BY fecha_corte DESC LIMIT 1", new String[]{cuenta})) {
            return c.moveToFirst() ? new Corte(c.getString(0),c.getLong(1),c.getString(2)) : null;
        }
    }
    static void guardarCorte(Context app,String cuenta,LocalDate fecha,long saldo,String nota) {
        if (fecha.isAfter(LocalDate.now(Registro.BOGOTA))) throw new IllegalArgumentException("El corte no puede estar en el futuro.");
        db(app).execSQL("INSERT OR REPLACE INTO seguimiento_extractos VALUES(?,?,?,?)",
            new Object[]{cuenta,fecha.toString(),saldo,nota.trim()});
    }

    static final class Prestamo {
        final String nombre;
        final long principal, recuperado;
        Prestamo(Cursor c) {nombre=c.getString(0);principal=c.getLong(1);recuperado=c.getLong(2);}
        long restante() { return Math.max(0L,Math.subtractExact(principal,recuperado)); }
    }
    static Prestamo prestamo(Context app,String id) {
        try (Cursor c = db(app).rawQuery("SELECT p.nombre,m.monto_cent,COALESCE((SELECT SUM(a.monto_cent) "
                + "FROM seguimiento_abonos a JOIN movimientos i ON i.id=a.ingreso_id WHERE a.principal_id=p.principal_id "
                + "AND i.estado='completo' AND i.eliminado_ms IS NULL),0) FROM seguimiento_prestamos p "
                + "JOIN movimientos m ON m.id=p.principal_id WHERE p.principal_id=?",new String[]{id})) {
            return c.moveToFirst()?new Prestamo(c):null;
        }
    }
    static void crearPrestamo(Context app,String id,String nombre) {
        if (nombre.trim().isEmpty() || nombre.trim().length()>80) throw new IllegalArgumentException("Usa un alias de 1 a 80 caracteres.");
        db(app).execSQL("INSERT INTO seguimiento_prestamos VALUES(?,?)",new Object[]{id,nombre.trim()});
    }
    static ArrayList<String> ingresosAbonables(Context app,String principal) {
        String sql="SELECT i.id FROM movimientos i JOIN movimientos p ON p.id=? "
            + "WHERE i.tipo='ingreso' AND i.estado='completo' AND i.eliminado_ms IS NULL AND i.transferencia_id IS NULL "
            + "AND i.fecha>=p.fecha AND COALESCE(i.canal_legacy,'')<>'Conciliación' "
            + "AND COALESCE((SELECT moneda FROM monedas_movimientos WHERE movimiento_id=i.id),'COP')="
            + "COALESCE((SELECT moneda FROM monedas_movimientos WHERE movimiento_id=p.id),'COP') "
            + "AND NOT EXISTS(SELECT 1 FROM seguimiento_abonos a WHERE a.ingreso_id=i.id) "
            + "AND NOT EXISTS(SELECT 1 FROM reembolsos_movimiento r WHERE r.ingreso_id=i.id) "
            + "ORDER BY i.fecha DESC,i.registrado_ms DESC,i.id LIMIT 100";
        return ids(app,sql,principal);
    }
    static ArrayList<String> abonos(Context app,String principal) {
        return ids(app,"SELECT ingreso_id FROM seguimiento_abonos WHERE principal_id=? ORDER BY ingreso_id",principal);
    }
    static long montoAbono(Context app,String id) {
        try (Cursor c = db(app).rawQuery("SELECT monto_cent FROM seguimiento_abonos WHERE ingreso_id=?",new String[]{id})) {
            return c.moveToFirst()?c.getLong(0):0L;
        }
    }
    static void vincularAbono(Context app,String principal,String ingreso,long centavos) {
        synchronized (Registro.class) {
            db(app).execSQL("INSERT INTO seguimiento_abonos VALUES(?,?,?)",new Object[]{ingreso,principal,centavos});
        }
    }

    static final class Disputa {
        final String referencia, estado;
        final LocalDate fecha;
        Disputa(Cursor c) {referencia=c.getString(0);fecha=LocalDate.parse(c.getString(1));estado=c.getString(2);}
    }
    static Disputa disputa(Context app,String cargo) {
        try (Cursor c = db(app).rawQuery("SELECT referencia,fecha_inicio,estado FROM seguimiento_disputas WHERE cargo_id=?",new String[]{cargo})) {
            return c.moveToFirst()? new Disputa(c):null;
        }
    }
    static void guardarDisputa(Context app,String cargo,String referencia,LocalDate fecha,String estado) {
        if (fecha.isAfter(LocalDate.now(Registro.BOGOTA))) throw new IllegalArgumentException("La fecha no puede estar en el futuro.");
        db(app).execSQL("INSERT OR REPLACE INTO seguimiento_disputas VALUES(?,?,?,?)",new Object[]{cargo,referencia.trim(),fecha.toString(),estado});
    }

    static final class Venta {
        final long bruto, comisiones;
        Venta(long bruto,long comisiones) {this.bruto=bruto;this.comisiones=comisiones;}
        long netoEsperado() {return Math.subtractExact(bruto,comisiones);}
        long diferencia(long netoRecibido) {return Math.subtractExact(netoRecibido,netoEsperado());}
    }
    static Venta venta(Context app,String id) {
        try (Cursor c = db(app).rawQuery("SELECT bruto,comisiones FROM seguimiento_ventas WHERE ingreso_id=?",new String[]{id})) {
            return c.moveToFirst()?new Venta(c.getLong(0),c.getLong(1)):null;
        }
    }
    static void guardarVenta(Context app,String id,long bruto,long comisiones) {
        if (bruto<=0 || comisiones<0 || comisiones>bruto) throw new IllegalArgumentException("Revisa el bruto y la comisión.");
        db(app).execSQL("INSERT OR REPLACE INTO seguimiento_ventas VALUES(?,?,?)",new Object[]{id,bruto,comisiones});
    }

    private static SQLiteDatabase db(Context app) { return Registro.db(app); }
    private static ArrayList<String> ids(Context app,String consulta,String id) {
        ArrayList<String> lista=new ArrayList<>();
        try (Cursor c=db(app).rawQuery(consulta,new String[]{id})) {
            while(c.moveToNext()) lista.add(c.getString(0));
        }
        return lista;
    }
}
