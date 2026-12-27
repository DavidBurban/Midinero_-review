package co.registro.movimientos;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.math.BigDecimal;
import java.math.RoundingMode;

final class OperacionLocal {
    private OperacionLocal() {}
    static final class Pedido {
        final long id, monto;
        final String etiqueta, moneda, fecha, estado, ingreso;
        Pedido(Cursor c) {
            id=c.getLong(0); etiqueta=c.getString(1); monto=c.getLong(2); moneda=c.getString(3);
            fecha=c.getString(4); estado=c.getString(5); ingreso=c.getString(6);
        }
    }
    static ArrayList<Pedido> pedidos(Context app) {
        ArrayList<Pedido> lista=new ArrayList<>();
        try (Cursor c=db(app).rawQuery("SELECT id,etiqueta,monto_cent,moneda,fecha,estado,ingreso_id "
                + "FROM pedidos_contraentrega ORDER BY fecha DESC,id DESC LIMIT 200",null)) {
            while(c.moveToNext())lista.add(new Pedido(c));
        }
        return lista;
    }
    static void pedidoNuevo(Context app,String etiqueta,long monto,String moneda,LocalDate fecha) {
        db(app).execSQL("INSERT INTO pedidos_contraentrega(etiqueta,monto_cent,moneda,fecha,estado) VALUES(?,?,?,?,'pedido')",
            new Object[]{etiqueta.trim(),monto,moneda,fecha.toString()});
    }
    static void estado(Context app,Pedido pedido,String estado) {
        db(app).execSQL("UPDATE pedidos_contraentrega SET estado=? WHERE id=? AND estado=?",
            new Object[]{estado,pedido.id,pedido.estado});
    }
    static ArrayList<String> ingresos(Context app,String moneda) {
        ArrayList<String> lista=new ArrayList<>();
        String sql="SELECT m.id FROM movimientos m WHERE m.tipo='ingreso' AND m.estado='completo' "
            + "AND m.eliminado_ms IS NULL AND m.transferencia_id IS NULL AND COALESCE(m.canal_legacy,'')<>'Conciliación' "
            + "AND COALESCE((SELECT moneda FROM monedas_movimientos WHERE movimiento_id=m.id),'COP')=? "
            + "AND NOT EXISTS(SELECT 1 FROM pedidos_contraentrega p WHERE p.ingreso_id=m.id) "
            + "ORDER BY m.fecha DESC,m.registrado_ms DESC,m.id LIMIT 100";
        try (Cursor c=db(app).rawQuery(sql,new String[]{moneda})) {while(c.moveToNext())lista.add(c.getString(0));}
        return lista;
    }
    static void asociarIngreso(Context app,Pedido pedido,String ingreso) {
        synchronized(Registro.class) {
            db(app).execSQL("UPDATE pedidos_contraentrega SET ingreso_id=? WHERE id=? AND estado='cobrado' AND ingreso_id IS NULL",
                new Object[]{ingreso,pedido.id});
        }
    }

    static long neto(long bruto,long retenido) {
        if(bruto<=0||retenido<0||retenido>=bruto)throw new IllegalArgumentException("La retención debe ser menor que el bruto.");
        return Math.subtractExact(bruto,retenido);
    }
    static long[] retenciones(Context app,String id) {
        try(Cursor c=db(app).rawQuery("SELECT bruto_cent,retenido_cent,neto_cent FROM retenciones_ingreso_local WHERE ingreso_id=?",new String[]{id})) {
            return c.moveToFirst()?new long[]{c.getLong(0),c.getLong(1),c.getLong(2)}:null;
        }
    }
    static void guardarRetencion(Context app,String id,long bruto,long retenido,long netoIngresado) {
        if(neto(bruto,retenido)!=netoIngresado)throw new IllegalArgumentException("Bruto menos retenciones no coincide con el neto anotado.");
        db(app).execSQL("INSERT OR REPLACE INTO retenciones_ingreso_local VALUES(?,?,?,?)",new Object[]{id,bruto,retenido,netoIngresado});
    }

    static final class Comercio {
        final String nombre;
        long suma, cantidad;
        Comercio(String nombre) {this.nombre=nombre;}
    }
    static final class Concentracion {
        long total, conocido, sinIdentificar;
        final List<Comercio> comercios=new ArrayList<>();
    }

    static Concentracion concentracion(Context app,YearMonth mes,String moneda) {
        Concentracion resultado=new Concentracion();
        Map<String,Comercio> grupos=new LinkedHashMap<>();
        String sql="SELECT TRIM(COALESCE(d.comercio,'')),SUM(m.monto_cent),COUNT(*) FROM movimientos m "
            + "LEFT JOIN datos_operacion d ON d.movimiento_id=m.id LEFT JOIN monedas_movimientos mm ON mm.movimiento_id=m.id "
            + "WHERE m.tipo='gasto' AND m.estado='completo' AND m.eliminado_ms IS NULL AND m.transferencia_id IS NULL "
            + "AND COALESCE(m.canal_legacy,'')<>'Conciliación' AND COALESCE(mm.moneda,'COP')=? "
            + "AND m.fecha>=? AND m.fecha<? GROUP BY 1 ORDER BY 1";
        try (Cursor c=db(app).rawQuery(sql,new String[]{moneda,mes.atDay(1).toString(),mes.plusMonths(1).atDay(1).toString()})) {
            while(c.moveToNext()) {
                String nombre=c.getString(0), clave=Movimiento.normalizarAlias(nombre);long suma=c.getLong(1);
                resultado.total=Math.addExact(resultado.total,suma);
                if(clave.isEmpty()) {resultado.sinIdentificar=Math.addExact(resultado.sinIdentificar,suma);continue;}
                resultado.conocido=Math.addExact(resultado.conocido,suma);
                Comercio comercio=grupos.computeIfAbsent(clave,k->new Comercio(nombre));
                comercio.suma=Math.addExact(comercio.suma,suma);comercio.cantidad=Math.addExact(comercio.cantidad,c.getLong(2));
            }
        }
        resultado.comercios.addAll(grupos.values());
        resultado.comercios.sort(Comparator.<Comercio>comparingLong(x->x.suma).reversed().thenComparing(x->x.nombre));
        return resultado;
    }
    static String porcentaje(long numerador,long total) {
        return total==0?"0":BigDecimal.valueOf(numerador).multiply(BigDecimal.valueOf(100))
            .divide(BigDecimal.valueOf(total),1,RoundingMode.HALF_UP).stripTrailingZeros().toPlainString().replace('.',',');
    }
    static Long menorCosto(Long[] costos) {
        Long menor=null;
        for(Long x:costos) {if(x!=null) {if(x<0)throw new IllegalArgumentException("Costo no negativo requerido.");if(menor==null||x<menor)menor=x;}}
        return menor;
    }
    private static SQLiteDatabase db(Context app) { return Registro.db(app); }
}
