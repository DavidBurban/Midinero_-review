package co.registro.movimientos;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import java.io.File;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;

/** Una vista local previa a restaurar: no inserta ni modifica datos. */
final class CompararRespaldo {
    private CompararRespaldo() {}

    static final class Cuenta {
        final CuentasLocales.Saldo saldo;
        final PoliticaCuentas.Titular titular;
        Cuenta(CuentasLocales.Saldo saldo, PoliticaCuentas.Titular titular) {
            this.saldo=saldo; this.titular=titular;
        }
        boolean difiere(Cuenta otra) {
            return !saldo.nombre.equals(otra.saldo.nombre) || !saldo.moneda.equals(otra.saldo.moneda)
                || saldo.activa!=otra.saldo.activa || saldo.total!=otra.saldo.total
                || !titular.clave.equals(otra.titular.clave) || !titular.nombre.equals(otra.titular.nombre);
        }
    }

    static final class Cambio {
        final Cuenta actual, copia;
        Cambio(Cuenta actual,Cuenta copia) { this.actual=actual; this.copia=copia; }
    }

    static final class MovimientoLocal {
        final String fecha,motivo,moneda,estado;
        final long monto;
        MovimientoLocal(Cursor c) {
            fecha=c.getString(1); motivo=c.getString(2); moneda=c.getString(3); monto=c.getLong(4); estado=c.getString(5);
        }
    }

    static final class Resultado {
        int actuales, confirmados, cuentasActuales, cuentasCopia;
        int soloActuales, soloCopia, cuentasSinCambios;
        final ArrayList<Cambio> cambios=new ArrayList<>();
        final ArrayList<MovimientoLocal> muestra=new ArrayList<>();
    }

    static Resultado comparar(Context contexto,File archivo) {
        Resultado r=new Resultado();
        String sql="SELECT m.id,m.fecha,COALESCE(m.motivo,''),COALESCE(mm.moneda,'COP'),m.monto_cent,m.estado "
            + "FROM movimientos m LEFT JOIN monedas_movimientos mm ON mm.movimiento_id=m.id "
            + "WHERE m.eliminado_ms IS NULL ORDER BY m.id COLLATE BINARY";
        LocalDate hoy=LocalDate.now(Registro.BOGOTA);
        synchronized (Registro.class) {
            SQLiteDatabase actual=Registro.db(contexto);
            try (SQLiteDatabase copia=SQLiteDatabase.openDatabase(archivo.getAbsolutePath(),null,SQLiteDatabase.OPEN_READONLY);
                 Cursor a=actual.rawQuery(sql,null); Cursor b=copia.rawQuery(sql,null)) {
                LinkedHashMap<String,Cuenta> enActual=cuentas(actual,hoy), enCopia=cuentas(copia,hoy);
                r.cuentasActuales=enActual.size(); r.cuentasCopia=enCopia.size();
                LinkedHashSet<String> ids=new LinkedHashSet<>(enActual.keySet()); ids.addAll(enCopia.keySet());
                for (String id:ids) {
                    Cuenta aa=enActual.get(id),bb=enCopia.get(id);
                    if (aa!=null && bb!=null && !aa.difiere(bb)) r.cuentasSinCambios++;
                    else r.cambios.add(new Cambio(aa,bb));
                }
                boolean aa=a.moveToNext(),bb=b.moveToNext();
                while (aa || bb) {
                    int orden=!aa ? 1 : !bb ? -1 : compararId(a.getString(0),b.getString(0));
                    if (orden<=0) {
                        r.actuales++;
                        if ("completo".equals(a.getString(5))) r.confirmados++;
                        if (orden<0) {
                            r.soloActuales++;
                            if (r.muestra.size()<8) r.muestra.add(new MovimientoLocal(a));
                        }
                        aa=a.moveToNext();
                    }
                    if (orden>=0) {
                        if (orden>0) r.soloCopia++;
                        bb=b.moveToNext();
                    }
                }
            }
        }
        return r;
    }

    private static int compararId(String a,String b) {
        // BINARY en el catálogo SQLite compare bytes UTF-8, no puntos de código UTF-16.
        byte[] x=a.getBytes(java.nio.charset.StandardCharsets.UTF_8),y=b.getBytes(java.nio.charset.StandardCharsets.UTF_8);
        for (int i=0;i<Math.min(x.length,y.length);i++) {
            int d=(x[i]&255)-(y[i]&255); if (d!=0) return d;
        }
        return x.length-y.length;
    }

    private static LinkedHashMap<String,Cuenta> cuentas(SQLiteDatabase db,LocalDate corte) {
        LinkedHashMap<String,Cuenta> salida=new LinkedHashMap<>();
        for (CuentasLocales.Saldo saldo:CuentasLocales.saldos(db,corte)) {
            String nombre="";
            try (Cursor c=db.rawQuery("SELECT nombre_titular FROM cuentas WHERE id=?",new String[]{saldo.id})) {
                if (c.moveToFirst()) nombre=c.getString(0);
            }
            PoliticaCuentas.Titular t=new PoliticaCuentas.Titular(
                PoliticaCuentas.titularEnFecha(db,saldo.id,corte.toString()),nombre);
            salida.put(saldo.id,new Cuenta(saldo,t));
        }
        return salida;
    }
}
