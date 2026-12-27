package co.registro.movimientos;

import android.app.AlertDialog;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.text.InputType;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.function.BiFunction;
import java.util.function.Supplier;

final class TandaAnalitica {
    private static final String ACTIVO = "m.estado='completo' AND m.eliminado_ms IS NULL";
    private static final String COMUN = ACTIVO
        + " AND m.transferencia_id IS NULL AND COALESCE(m.canal_legacy,'')<>'Conciliación'";
    private static final String FROM = " FROM movimientos m LEFT JOIN monedas_movimientos mm ON mm.movimiento_id=m.id";
    private static final String PERIODO = " AND COALESCE(mm.moneda,'COP')=? AND m.fecha>=? AND m.fecha<=?";
    private static final String[] UNIDADES = {"und","g","kg","ml","l","m","cm","paquete"};
    private final Context contexto;
    private final Supplier<AlertDialog.Builder> dialogo;
    private final BiFunction<Long,String,String> dinero;
    private final boolean oculto;
    private SQLiteDatabase db() { return Registro.db(contexto); }
    static boolean disponible(Context c) {
        return CanalApp.esPruebas(c) && tabla(Registro.db(c), "movimiento_medida");
    }
    private static boolean tabla(SQLiteDatabase db, String nombre) {
        try (Cursor c = db.rawQuery("SELECT 1 FROM sqlite_master WHERE type='table' AND name=?", new String[]{nombre})) {
            return c.moveToFirst();
        }
    }
    TandaAnalitica(Context c, Supplier<AlertDialog.Builder> dialogo, BiFunction<Long,String,String> dinero, boolean oculto) {
        contexto=c; this.dialogo=dialogo; this.dinero=dinero; this.oculto=oculto;
    }
    private void mensaje(String titulo, String detalle) {
        dialogo.get().setTitle(titulo).setMessage(detalle).setPositiveButton("Cerrar",null).show();
    }
    private static final class Gasto {
        final long monto;
        final long n;
        Gasto(long monto, long n) { this.monto=monto; this.n=n; }
    }
    private Gasto grupo(String tipo, String join, String filtros, String moneda, LocalDate a, LocalDate b) {
        try (Cursor c = db().rawQuery("SELECT coalesce(sum(m.monto_cent),0),count(*)"+FROM+join
                +" WHERE "+COMUN+" AND m.tipo=?"+PERIODO+filtros,
                new String[]{tipo,moneda,a.toString(),b.toString()})) {
            c.moveToFirst();
            return new Gasto(c.getLong(0),c.getLong(1));
        }
    }
    private String monto(long cent,String moneda) { return dinero.apply(cent,moneda); }
    private String n(long valor) { return oculto ? "Oculto" : Long.toString(valor); }
    private static LocalDate hoy() { return LocalDate.now(Registro.BOGOTA); }
    void mostrar(YearMonth mes, String moneda) {
        String[] acciones = {"Frecuencia y gasto medio","Variación de ingresos","Días de cobertura líquida",
            "Cambios del patrimonio registrado"};
        dialogo.get().setTitle("Análisis del dinero · "+moneda).setItems(acciones,(d,i)-> {
            switch(i) {
                case 0: frecuencia(mes,moneda); break;
                case 1: ingresos(mes,moneda); break;
                case 2: cobertura(moneda); break;
                default: patrimonio(mes,moneda);
            }
        }).setNegativeButton("Cerrar",null).show();
    }
    private String frecuenciaLinea(YearMonth mes, LocalDate fin, String moneda) {
        Gasto gasto = grupo("gasto","","",moneda,mes.atDay(1),fin);
        Long media = AnaliticaCalculos.media(gasto.monto,gasto.n);
        return mes+" · días 1–"+fin.getDayOfMonth()+"\n"+n(gasto.n)+" compras · total "+monto(gasto.monto,moneda)
            +" · media "+(media==null?"sin datos":monto(media,moneda))+"\n";
    }
    private void frecuencia(YearMonth mes,String moneda) {
        YearMonth actual=YearMonth.from(hoy()), anterior=mes.minusMonths(1);
        if (mes.isAfter(actual)) { mensaje("Frecuencia y gasto medio","El periodo todavía no empezó."); return; }
        boolean parcial=mes.equals(actual);
        int dias = parcial ? Math.min(hoy().getDayOfMonth(),anterior.lengthOfMonth()) : mes.lengthOfMonth();
        LocalDate finAnterior=parcial?anterior.atDay(dias):anterior.atEndOfMonth();
        mensaje("Frecuencia y gasto medio", frecuenciaLinea(mes,mes.atDay(dias),moneda)+"\n"
            +frecuenciaLinea(anterior,finAnterior,moneda)
            +"\nFrecuencia = número de gastos confirmados; media = total ÷ número. Cada gasto dividido se cuenta una vez. "
            +(parcial?"Se comparan días equivalentes del mes, no meses completos.":"Se comparan meses calendario completos."));
    }
    private void ingresos(YearMonth seleccionado,String moneda) {
        YearMonth actual=YearMonth.from(hoy());
        if (seleccionado.isAfter(actual)) { mensaje("Variación de ingresos","El periodo todavía no empezó."); return; }
        boolean parcial=actual.equals(seleccionado);
        YearMonth fin=parcial?seleccionado.minusMonths(1):seleccionado;
        StringBuilder s=new StringBuilder();
        if (parcial) s.append(actual).append(" · incompleto (fuera del cálculo): ")
            .append(monto(grupo("ingreso","","",moneda,actual.atDay(1),hoy()).monto,moneda)).append("\n\n");
        long minimo=Long.MAX_VALUE,maximo=0,total=0; int conDatos=0;
        for (int i=5;i>=0;i--) {
            YearMonth mes=fin.minusMonths(i);
            Gasto g=grupo("ingreso","","",moneda,mes.atDay(1),mes.atEndOfMonth());
            s.append(mes).append(": ").append(g.n==0?"sin registros":monto(g.monto,moneda)).append("\n");
            if (g.n>0) { minimo=Math.min(minimo,g.monto); maximo=Math.max(maximo,g.monto); total+=g.monto; conDatos++; }
        }
        s.append("\n").append(conDatos>=2
            ? "Variación (máximo menos mínimo): "+monto(maximo-minimo,moneda)+"\nMedia: "
                +monto(AnaliticaCalculos.media(total,conDatos),moneda)
            : "Se necesitan dos meses con registros para estimar la variación.");
        s.append("\nSe utilizan ingresos confirmados de meses calendario completos con datos. Sin registros no significa cero.");
        mensaje("Variación de ingresos",s.toString());
    }
    private void cobertura(String moneda) {
        if (!tabla(db(),"movimiento_consumo")) { mensaje("Días de cobertura","Falta la clasificación de esenciales."); return; }
        LocalDate fecha=hoy(); YearMonth mes=YearMonth.from(fecha).minusMonths(1);
        Gasto esenciales=grupo("gasto"," JOIN movimiento_consumo t ON t.movimiento_id=m.id"," AND t.tipo='esencial'",
            moneda,mes.atDay(1),mes.atEndOfMonth());
        if (esenciales.n==0) { mensaje("Días de cobertura","Sin gastos confirmados marcados como esenciales en "+mes+". "
            +"Marca tus gastos esenciales antes de estimar la cobertura."); return; }
        java.util.ArrayList<CuentasLocales.Saldo> elegibles=new java.util.ArrayList<>();
        for (CuentasLocales.Saldo c:CuentasLocales.saldos(contexto,fecha))
            if (c.activa && !c.credito && moneda.equals(c.moneda)) elegibles.add(c);
        if (elegibles.isEmpty()) { mensaje("Días de cobertura","No hay cuentas activas sin crédito en "+moneda+"."); return; }
        String[] nombres=new String[elegibles.size()];
        boolean[] marcadas=new boolean[elegibles.size()];
        for (int k=0;k<nombres.length;k++) nombres[k]=elegibles.get(k).nombre;
        dialogo.get().setTitle("Elige cuentas con dinero disponible")
            .setMultiChoiceItems(nombres,marcadas,(d,k,valor)->marcadas[k]=valor)
            .setNegativeButton("Cancelar",null).setPositiveButton("Calcular",(d,w)->{
                long liquidez=0;
                int cantidad=0;
                for (int k=0;k<marcadas.length;k++) if (marcadas[k]) {
                    CuentasLocales.Saldo c=elegibles.get(k);
                    liquidez=Math.addExact(liquidez,Math.subtractExact(c.total,c.reservado));
                    cantidad++;
                }
                if (cantidad==0) { mensaje("Días de cobertura","Selecciona al menos una cuenta que puedas utilizar hoy."); return; }
                Long dias=AnaliticaCalculos.cobertura(liquidez,esenciales.monto,mes.lengthOfMonth());
                mensaje("Días de cobertura líquida","Estimación: "+n(dias)+" días completos\nSaldo de cuentas elegidas, "
                    +"menos reservas: "+monto(liquidez,moneda)+"\nEsenciales confirmados en "+mes+": "+monto(esenciales.monto,moneda)
                    +"\n\nDías = saldo disponible no negativo ÷ gasto esencial diario del último mes completo."
                    +" Solo incluye gastos marcados como esenciales y las cuentas elegidas en "+moneda+".");
            }).show();
    }
    private void patrimonio(YearMonth mes,String moneda) {
        if (mes.isAfter(YearMonth.from(hoy()))) { mensaje("Patrimonio registrado","El periodo todavía no empezó."); return; }
        LocalDate ini=mes.atDay(1), fin=mes.atEndOfMonth().isAfter(hoy())?hoy():mes.atEndOfMonth();
        long previa=0, posterior=0, aperturas=0, ajustes=0; int cuentas=0;
        for (CuentasLocales.Saldo c:CuentasLocales.saldos(contexto,ini.minusDays(1)))
            if (moneda.equals(c.moneda)) previa=Math.addExact(previa,c.total);
        for (CuentasLocales.Saldo c:CuentasLocales.saldos(contexto,fin))
            if (moneda.equals(c.moneda)) {
                cuentas++;
                posterior=Math.addExact(posterior,c.total);
                if (c.inicio!=null&&!LocalDate.parse(c.inicio).isBefore(ini))
                    aperturas=Math.addExact(aperturas,c.montoInicial);
            }
        if (cuentas==0) { mensaje("Patrimonio registrado","No hay cuentas registradas en "+moneda+"."); return; }
        long resultados=Math.subtractExact(grupo("ingreso","","",moneda,ini,fin).monto,
            grupo("gasto","","",moneda,ini,fin).monto);
        try (Cursor c=db().rawQuery("SELECT coalesce(sum(CASE WHEN m.tipo='ingreso' THEN m.monto_cent"
                +" WHEN m.tipo='gasto' THEN -m.monto_cent ELSE 0 END),0)"+FROM
                +" WHERE "+ACTIVO+" AND m.canal_legacy='Conciliación'"+PERIODO,
                new String[]{moneda,ini.toString(),fin.toString()})) {
            c.moveToFirst(); ajustes=c.getLong(0);
        }
        long sinExplicar=AnaliticaCalculos.cambioNoExplicado(previa,posterior,aperturas,resultados,ajustes);
        mensaje("Cambio del patrimonio registrado",ini+" al "+fin+"\nSaldo neto anterior: "+monto(previa,moneda)
            +"\nSaldo neto final: "+monto(posterior,moneda)+"\nCambio: "+monto(Math.subtractExact(posterior,previa),moneda)
            +"\nSaldos de apertura registrados: "+monto(aperturas,moneda)+"\nResultado (ingresos menos gastos): "+monto(resultados,moneda)
            +"\nAjustes de conciliación: "+monto(ajustes,moneda)+"\nSin explicar o no modelado: "+monto(sinExplicar,moneda)
            +"\n\nUsa saldos reconstruidos de las cuentas registradas, incluso inactivas; no es una valoración total. "
            +"No clasifica aportes no etiquetados como patrimonio ni supone causas para las diferencias.");
    }
    void medida(String id, boolean cerrado) {
        String sql="SELECT m.monto_cent,COALESCE(mm.moneda,'COP'),m.fecha,q.articulo,q.unidad,q.miles"
            +FROM+" LEFT JOIN movimiento_medida q ON q.movimiento_id=m.id WHERE "+COMUN+" AND m.tipo='gasto' AND m.id=?";
        try(Cursor c=db().rawQuery(sql,new String[]{id})) {
            if(!c.moveToFirst()) { mensaje("Precio por unidad","Este movimiento no admite medidas."); return; }
            long cent=c.getLong(0), mil=c.getLong(5);
            String moneda=c.getString(1), fecha=c.getString(2), articulo=c.getString(3), unidad=c.getString(4);
            String detalle=(mil==0?"Puedes anotar una cantidad para este gasto completo."
                :"Cantidad: "+nDecimal(mil)+" "+unidad+"\nPrecio por "+unidad+": "
                    +monto(AnaliticaCalculos.precio(cent,mil),moneda)+promedio(id,moneda,fecha,articulo,unidad))
                +"\n\nSolo compara el mismo artículo, unidad y moneda. No convierte unidades ni separa artículos de una compra.";
            AlertDialog.Builder b=dialogo.get().setTitle("Cantidad y precio por unidad").setMessage(detalle)
                .setNegativeButton("Cerrar",null);
            if (!cerrado) {
                b.setPositiveButton(mil==0?"Anotar":"Editar",(d,w)->editarMedida(id,articulo,unidad,mil));
                if (mil>0) b.setNeutralButton("Quitar",(d,w)->confirmarQuitar(id));
            }
            b.show();
        }
    }
    private String nDecimal(long mil) {
        return oculto ? "Oculto" : BigDecimal.valueOf(mil,3).stripTrailingZeros().toPlainString();
    }
    private String promedio(String id,String moneda,String fecha,String articulo,String unidad) {
        try (Cursor c=db().rawQuery("SELECT coalesce(sum(m.monto_cent),0),coalesce(sum(q.miles),0),count(*)"
            +FROM+" JOIN movimiento_medida q ON q.movimiento_id=m.id WHERE "+COMUN+" AND m.tipo='gasto'"
            +" AND COALESCE(mm.moneda,'COP')=? AND m.fecha<=? AND q.articulo=? AND q.unidad=? AND m.id<>?",
            new String[]{moneda,fecha,articulo,unidad,id})) {
            c.moveToFirst();
            return c.getLong(2)==0?"\nSin otras compras comparables.":"\nPrecio medio de "+n(c.getLong(2))
                +" compras comparables: "+monto(AnaliticaCalculos.precio(c.getLong(0),c.getLong(1)),moneda)
                +" por "+unidad+" (total pagado ÷ cantidad total).";
        }
    }
    private EditText entrada(LinearLayout caja,String etiqueta,int tipo) {
        TextView titulo=new TextView(contexto); titulo.setText(etiqueta); caja.addView(titulo);
        EditText e=new EditText(contexto); e.setInputType(tipo); e.setSingleLine(true); caja.addView(e);
        titulo.setLabelFor(e.getId()==android.view.View.NO_ID ? asignarId(e) : e.getId());
        return e;
    }
    private int asignarId(EditText e) {
        int id=android.view.View.generateViewId(); e.setId(id); return id;
    }
    private void editarMedida(String id,String articulo,String unidad,long mil) {
        if (oculto) { mensaje("Cantidad y precio por unidad","Desactiva el modo discreto para editar la medida."); return; }
        LinearLayout caja=new LinearLayout(contexto); caja.setOrientation(LinearLayout.VERTICAL);
        int margen=(int)(contexto.getResources().getDisplayMetrics().density*20); caja.setPadding(margen,0,margen,0);
        EditText nombre=entrada(caja,"Artículo",InputType.TYPE_CLASS_TEXT);
        nombre.setText(articulo);
        EditText cantidad=entrada(caja,"Cantidad",InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_FLAG_DECIMAL);
        if (mil>0) cantidad.setText(nDecimal(mil));
        Spinner unidades=new Spinner(contexto); unidades.setContentDescription("Unidad de medida");
        ArrayAdapter<String> adaptador=new ArrayAdapter<>(contexto,android.R.layout.simple_spinner_item,UNIDADES);
        adaptador.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item); unidades.setAdapter(adaptador);
        for(int i=0;i<UNIDADES.length;i++) if(UNIDADES[i].equals(unidad)) unidades.setSelection(i);
        caja.addView(unidades);
        AlertDialog d=dialogo.get().setTitle("Medida de un gasto").setView(caja).setPositiveButton("Guardar",null)
            .setNegativeButton("Cancelar",null).create();
        d.show();
        d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v-> {
            String item=AnaliticaCalculos.articulo(nombre.getText().toString());
            if (item.isEmpty()||item.length()>70) { nombre.setError("Escribe un nombre de 1 a 70 caracteres");return; }
            long medida;
            try { medida=AnaliticaCalculos.cantidad(cantidad.getText().toString()); }
            catch (RuntimeException ex) { cantidad.setError("Cantidad positiva de hasta 1.000.000, máximo tres decimales");return; }
            ContentValues valores=new ContentValues();
            valores.put("movimiento_id",id); valores.put("articulo",item);
            valores.put("unidad",String.valueOf(unidades.getSelectedItem())); valores.put("miles",medida);
            try { db().insertWithOnConflict("movimiento_medida",null,valores,SQLiteDatabase.CONFLICT_REPLACE); }
            catch (android.database.SQLException ex) { mensaje("Medida no guardada","El movimiento ya no admite cambios."); return; }
            d.dismiss();
            medida(id,false);
        });
    }
    private void confirmarQuitar(String id) {
        dialogo.get().setTitle("¿Quitar la medida?").setMessage("No se borrará ni cambiará el gasto.")
            .setNegativeButton("Cancelar",null).setPositiveButton("Quitar",(d,w)-> {
                db().delete("movimiento_medida","movimiento_id=? AND EXISTS(SELECT 1 FROM movimientos m"
                    +" WHERE m.id=movimiento_medida.movimiento_id AND NOT EXISTS(SELECT 1 FROM meses_cerrados c"
                    +" WHERE c.mes=substr(m.fecha,1,7)))",new String[]{id});
            }).show();
    }
}
