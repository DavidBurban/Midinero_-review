package co.registro.movimientos;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.SystemClock;
import android.provider.Settings;
import java.time.LocalDate;

final class RelojRecurrencias {
    private static final String CLAVE="guardia_fecha_recurrencias_local";
    private RelojRecurrencias() {}
    private static IdentidadFecha momento(Context c) {
        int arranque;
        try { arranque=Settings.Global.getInt(c.getContentResolver(),Settings.Global.BOOT_COUNT,-1); }
        catch (SecurityException ex) { arranque=-1; }
        return new IdentidadFecha(System.currentTimeMillis(),SystemClock.elapsedRealtime(),arranque,false);
    }
    private static IdentidadFecha anterior(SQLiteDatabase db) {
        try(Cursor cur=db.rawQuery("SELECT valor FROM preferencias WHERE clave=?",new String[]{CLAVE})) {
            return cur.moveToFirst()?IdentidadFecha.leer(cur.getString(0)):null;
        }
    }
    static boolean pausado(Context c) {
        try { IdentidadFecha f=anterior(Registro.db(c)); return f!=null&&f.pausado; }
        catch (IllegalArgumentException ex) { return true; }
    }
    private static void marca(SQLiteDatabase db,IdentidadFecha f,boolean pausa) {
        db.execSQL("INSERT OR REPLACE INTO preferencias(clave,valor) VALUES(?,?)",new Object[]{CLAVE,f.guardar(pausa)});
    }
    /** Ejecutado dentro de la misma transacción de las ocurrencias. */
    static boolean permite(Context c,SQLiteDatabase db,LocalDate fechaCapturada) {
        IdentidadFecha m=momento(c);
        boolean pausa;
        try { pausa=IdentidadFecha.requiereConfirmacion(anterior(db),m); }
        catch (IllegalArgumentException ex) { pausa=true; }
        if (!fechaCapturada.equals(IdentidadFecha.dia(m.reloj))) return false;
        marca(db,m,pausa);
        return !pausa;
    }
    static boolean revisarFecha(Context c, LocalDate fecha) {
        SQLiteDatabase db=Registro.db(c);
        db.beginTransaction();
        try {
            boolean valida=permite(c,db,fecha);
            db.setTransactionSuccessful();
            return valida;
        } finally { db.endTransaction(); }
    }
    static boolean confirmar(Context c,LocalDate esperada) {
        SQLiteDatabase db=Registro.db(c);
        db.beginTransaction();
        try {
            IdentidadFecha m=momento(c);
            if (!esperada.equals(IdentidadFecha.dia(m.reloj))) return false;
            marca(db,m,false);
            db.setTransactionSuccessful();
            return true;
        } finally { db.endTransaction(); }
    }
}
