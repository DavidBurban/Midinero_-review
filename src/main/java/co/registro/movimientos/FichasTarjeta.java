package co.registro.movimientos;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.text.InputFilter;
import android.text.InputType;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.UUID;
import java.util.function.BiFunction;
import java.util.function.Supplier;

/** Fichas informativas independientes de cuentas, extractos, movimientos y cupos al corte. */
final class FichasTarjeta {
    private static final String TABLA="ficha_tarjeta";
    private static final String[] PERIODOS={"mes","trimestre","semestre","anio","otro"};
    private static final String[] PERIODOS_NOMBRE={"Mensual","Trimestral","Semestral","Anual","Otro periodo"};
    private final Activity app;
    private final Supplier<AlertDialog.Builder> dialogos;
    private final BiFunction<Long,String,String> dinero;
    private final int tinta;
    private final boolean oculto;

    FichasTarjeta(Activity app,Supplier<AlertDialog.Builder> dialogos,BiFunction<Long,String,String> dinero,int tinta) {
        this.app=app;
        this.dialogos=dialogos;
        this.dinero=dinero;
        this.tinta=tinta;
        this.oculto=app.getSharedPreferences("privacidad_visual",Activity.MODE_PRIVATE).getBoolean("ocultar_montos",false);
    }

    static boolean disponible(Activity app) {
        if (!CanalApp.esPruebas(app)) return false;
        try(Cursor c=Registro.db(app).rawQuery("SELECT 1 FROM sqlite_master WHERE name=? AND type='table'",new String[]{TABLA})) {
            return c.moveToFirst();
        }
    }

    private static final class Ficha {
        final String id,nombre,moneda,fecha,fuente,base,periodo;
        final boolean credito;
        final Long limite,uso,fondos,tasa,manejo,comision;
        Ficha(String id,String nombre,boolean credito,String moneda,String fecha,Long limite,Long uso,String fuente,
                Long fondos,Long tasa,String base,Long manejo,String periodo,Long comision) {
            this.id=id;this.nombre=nombre;this.credito=credito;this.moneda=moneda;this.fecha=fecha;
            this.limite=limite;this.uso=uso;this.fuente=fuente;this.fondos=fondos;this.tasa=tasa;this.base=base;
            this.manejo=manejo;this.periodo=periodo;this.comision=comision;
        }
        Ficha(Cursor c) {
            this(c.getString(0),c.getString(1),"credito".equals(c.getString(2)),c.getString(3),c.getString(4),
                leer(c,5),leer(c,6),c.getString(7),leer(c,8),leer(c,9),c.getString(10),leer(c,11),c.getString(12),leer(c,13));
        }
        private static Long leer(Cursor c,int i) { return c.isNull(i)?null:c.getLong(i); }
    }
    private SQLiteDatabase db() { return Registro.db(app); }
    private LocalDate hoy() { return LocalDate.now(Registro.BOGOTA); }
    private String monto(Long n,String moneda) { return n==null?"Sin dato":dinero.apply(n,moneda); }
    private static String decimal(Long n,int escala) { return n==null?"":BigDecimal.valueOf(n,escala).stripTrailingZeros().toPlainString(); }
    private static String entrada(EditText e) { return e.getText().toString().trim(); }
    private void aviso(String titulo,String mensaje) {
        dialogos.get().setTitle(titulo).setMessage(mensaje).setPositiveButton("Cerrar",null).show();
    }
    private LinearLayout cuerpo() {
        LinearLayout l=new LinearLayout(app); l.setOrientation(LinearLayout.VERTICAL);
        int n=Math.round(18*app.getResources().getDisplayMetrics().density);
        l.setPadding(n,n,n,n); return l;
    }
    private ScrollView vista(LinearLayout l) { ScrollView s=new ScrollView(app);s.addView(l);return s; }
    private void texto(LinearLayout l,String s) {
        TextView t=new TextView(app);t.setTextColor(tinta);t.setTextSize(15);
        t.setPadding(0,Math.round(6*app.getResources().getDisplayMetrics().density),0,0);t.setText(s);l.addView(t);
    }
    private EditText campo(LinearLayout l,String etiqueta,String valor,int max,int tipo) {
        texto(l,etiqueta);
        EditText e=new EditText(app);e.setSingleLine(true);e.setTextColor(tinta);e.setContentDescription(etiqueta);
        e.setInputType(tipo);e.setFilters(new InputFilter[]{new InputFilter.LengthFilter(max)});e.setText(valor);l.addView(e);return e;
    }
    private EditText importe(LinearLayout l,String etiqueta,Long valor) {
        return campo(l,etiqueta,decimal(valor,2),15,InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_FLAG_DECIMAL);
    }
    private Spinner selector(LinearLayout l,String etiqueta,String[] opciones,int seleccion) {
        texto(l,etiqueta);
        Spinner s=new Spinner(app);s.setContentDescription(etiqueta);
        ArrayAdapter<String> adaptador=new ArrayAdapter<>(app,android.R.layout.simple_spinner_item,opciones);
        adaptador.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        s.setAdapter(adaptador);if(seleccion>=0)s.setSelection(seleccion);
        l.addView(s);return s;
    }
    private static int indice(String[] valores,String elegido) {
        if(elegido==null)return 0;
        for(int i=0;i<valores.length;i++) if(valores[i].equals(elegido))return i;
        return 0;
    }

    void abrir() {
        if (!disponible(app)) return;
        dialogos.get().setTitle("Fichas de tarjetas")
            .setItems(new String[]{"Ver mis fichas","Añadir tarjeta de crédito","Añadir tarjeta de débito"},(d,i)-> {
                if(i==0) listar();
                else if(oculto) aviso("Modo discreto","Para editar fichas, desactiva momentáneamente el modo discreto.");
                else editar(null,i==1);
            }).setNegativeButton("Cerrar",null).show();
    }
    void abrirCreditos() { listar(true); }

    private void listar() { listar(false); }

    private void listar(boolean soloCredito) {
        ArrayList<Ficha> fichas=new ArrayList<>();
        try(Cursor c=db().rawQuery("SELECT id,nombre,clase,moneda,fecha_observada,limite_cent,observacion_cent,origen_observacion,"
             +"fondos_cent,tasa_e6,base_tasa,manejo_cent,periodo_manejo,retiro_cent FROM "+TABLA
             +(soloCredito?" WHERE clase='credito'":"")+" ORDER BY nombre COLLATE NOCASE,id",null)) {
            while(c.moveToNext())fichas.add(new Ficha(c));
        }
        if(fichas.isEmpty()) { aviso("Sin fichas","Añade una ficha para mantener un apunte de la tarjeta. No se conecta al banco.");return; }
        String[] etiquetas=fichas.stream().map(f->f.nombre+" · "+(f.credito?"Crédito":"Débito")+" · "+f.moneda).toArray(String[]::new);
        dialogos.get().setTitle("Mis fichas").setItems(etiquetas,(d,i)->detalle(fichas.get(i))).setNegativeButton("Cerrar",null).show();
    }
    private String descripcion(Ficha f) {
        String m=f.moneda;
        StringBuilder s=new StringBuilder("Observación manual · ").append(f.fecha).append(" · ").append(m).append("\n");
        if(f.credito) {
            s.append("\nCupo aprobado informado: ").append(monto(f.limite,m));
            boolean extracto="extracto".equals(f.fuente);
            s.append(extracto?"\nTotal del extracto informado: ":"\nCupo usado informado: ").append(monto(f.uso,m));
            TarjetaFichaCalculos.Cupo c=extracto?null:TarjetaFichaCalculos.cupo(f.limite,f.uso);
            if(c==null) s.append("\nCupo disponible: sin estimar. ")
                .append(extracto?"Un extracto anterior no muestra cuánto cupo estás usando hoy.":"Hace falta el cupo aprobado y el cupo usado de la misma fecha.");
            else {
                s.append("\nCupo disponible calculado: ").append(monto(c.disponible,m));
                if(c.excedido>0)s.append("\nPor encima del cupo: ").append(monto(c.excedido,m));
            }
            s.append("\nTasa informada: ").append(oculto?"Oculta":f.tasa==null?"Sin dato":
                decimal(f.tasa,6)+" % "+("ea".equals(f.base)?"efectiva anual (E.A.)":"efectiva mensual"));
        } else s.append("\nFondos informados en esa fecha: ").append(monto(f.fondos,m))
            .append("\nDébito: no hay cupo de crédito ni interés por el retiro.");
        s.append("\n\nCuota de manejo informada: ").append(monto(f.manejo,m));
        if(f.manejo!=null)s.append(" · ").append(PERIODOS_NOMBRE[indice(PERIODOS,f.periodo)]);
        s.append("\nComisión informada por ").append(f.credito?"avance":"retiro").append(": ").append(monto(f.comision,m));
        s.append("\n\nEsta ficha no modifica saldos, extractos ni el historial de cupo al corte. En blanco significa sin dato.");
        return s.toString();
    }
    private void detalle(Ficha f) {
        AlertDialog.Builder b=dialogos.get().setTitle(f.nombre).setMessage(descripcion(f)).setNegativeButton("Cerrar",null);
        if(!oculto) {
            b.setPositiveButton(f.credito?"Simular avance":"Simular retiro",(d,w)->simular(f));
            if(!f.credito||!CiclosTarjetaLocal.disponible(app)) b.setNeutralButton("Editar ficha",(d,w)->editar(f,f.credito));
            else b.setNeutralButton("Más opciones",(d,w)->dialogos.get().setTitle(f.nombre)
                .setItems(new String[]{"Cortes y fechas de pago","Editar ficha"},(x,y)-> {
                    if(y==0) ciclos(f);else editar(f,true);
                }).setNegativeButton("Cerrar",null).show());
        } else if (f.credito&&CiclosTarjetaLocal.disponible(app)) {
            b.setNeutralButton("Cortes y fechas de pago",(d,w)->ciclos(f));
        }
        b.show();
    }
    private void ciclos(Ficha f) {
        new CiclosTarjetaPantalla(app,dialogos,dinero,tinta,oculto).listar(f.id,f.nombre,f.moneda);
    }

    private void editar(Ficha previa,boolean credito) {
        LinearLayout l=cuerpo();
        texto(l,"Usa un apodo, no números de tarjeta, códigos de seguridad, claves ni otros identificadores. Deja en blanco lo que no sabes; escribe 0 solo si sabes que es cero.");
        EditText nombre=campo(l,"Apodo de la tarjeta",previa==null?"":previa.nombre,60,InputType.TYPE_CLASS_TEXT);
        java.util.LinkedHashSet<String> codigos=new java.util.LinkedHashSet<>(java.util.Arrays.asList("COP","USD","EUR"));
        for(String candidato:CatalogoLocal.monedas(app)) {
            try {
                if(java.util.Currency.getInstance(candidato).getDefaultFractionDigits()==2) codigos.add(candidato);
            } catch(IllegalArgumentException ignorado) {
                // Los códigos personalizados del catálogo no se equiparan a una divisa de dos decimales.
            }
        }
        String[] monedas=codigos.toArray(new String[0]);
        Spinner moneda=previa==null?selector(l,"Moneda de la ficha",monedas,indice(monedas,"COP")):null;
        if(previa!=null) texto(l,"Moneda de la ficha: "+previa.moneda);
        EditText fecha=campo(l,"Fecha observada (AAAA-MM-DD)",previa==null?hoy().toString():previa.fecha,10,InputType.TYPE_CLASS_TEXT);
        EditText limite=credito?importe(l,"Cupo aprobado por la entidad",previa==null?null:previa.limite):null;
        Spinner fuente=credito?selector(l,"Tipo de importe observado",new String[]{"Cupo usado a esa fecha","Total de un extracto"},
            previa!=null&&"extracto".equals(previa.fuente)?1:0):null;
        EditText uso=credito?importe(l,"Importe observado",previa==null?null:previa.uso):null;
        EditText fondos=credito?null:importe(l,"Fondos disponibles observados (opcional)",previa==null?null:previa.fondos);
        Spinner base=credito?selector(l,"Tipo de tasa",new String[]{"Efectiva anual (E.A.)","Efectiva mensual"},
            previa!=null&&"mensual".equals(previa.base)?1:0):null;
        EditText tasa=credito?campo(l,"Tasa informada (%)",previa==null?"":decimal(previa.tasa,6),11,
            InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_FLAG_DECIMAL):null;
        EditText manejo=importe(l,"Cuota de manejo",previa==null?null:previa.manejo);
        Spinner periodo=selector(l,"Periodo de la cuota de manejo",PERIODOS_NOMBRE,previa==null?0:indice(PERIODOS,previa.periodo));
        EditText comision=importe(l,credito?"Comisión por cada avance":"Comisión por cada retiro",previa==null?null:previa.comision);
        AlertDialog.Builder constructor=dialogos.get().setTitle(credito?"Ficha de crédito":"Ficha de débito").setView(vista(l))
            .setNegativeButton("Cancelar",null).setPositiveButton("Revisar",null);
        if(previa!=null)constructor.setNeutralButton("Quitar ficha",(d,w)->confirmarQuitar(previa));
        AlertDialog d=constructor.show();
        d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v-> {
            try {
                String alias=entrada(nombre);
                if(!alias.matches("(?s).*\\p{L}.*")||alias.replaceAll("[\\s-]+","").matches(".*[0-9]{4,}.*"))
                    throw new IllegalArgumentException("Escribe un apodo sin números de tarjeta.");
                LocalDate corte;
                try { corte=LocalDate.parse(entrada(fecha)); }
                catch(java.time.DateTimeException ex) { throw new IllegalArgumentException("Escribe la fecha como AAAA-MM-DD."); }
                if(corte.getYear()<1900||corte.isAfter(hoy())) throw new IllegalArgumentException("La fecha observada debe ser hoy o anterior.");
                Long u=credito?TarjetaFichaCalculos.montoOpcional(entrada(uso)):null;
                Long t=credito?TarjetaFichaCalculos.tasaOpcional(entrada(tasa)):null;
                Long cargo=TarjetaFichaCalculos.montoOpcional(entrada(manejo));
                Ficha f=new Ficha(previa==null?UUID.randomUUID().toString():previa.id,alias,credito,
                    previa==null?String.valueOf(moneda.getSelectedItem()):previa.moneda,corte.toString(),
                    credito?TarjetaFichaCalculos.montoOpcional(entrada(limite)):null,u,
                    u==null?null:fuente.getSelectedItemPosition()==0?"usado":"extracto",
                    credito?null:TarjetaFichaCalculos.montoOpcional(entrada(fondos)),t,
                    t==null?null:base.getSelectedItemPosition()==0?"ea":"mensual",cargo,
                    cargo==null?null:PERIODOS[periodo.getSelectedItemPosition()],TarjetaFichaCalculos.montoOpcional(entrada(comision)));
                dialogos.get().setTitle("Revisar ficha").setMessage(descripcion(f)).setNegativeButton("Volver",null)
                    .setPositiveButton("Guardar ficha",(x,y)-> {
                        try { guardar(f,previa!=null);d.dismiss();detalle(f); }
                        catch(android.database.SQLException ex) { aviso("No se guardó","Revisa que la ficha siga disponible."); }
                    }).show();
            } catch(IllegalArgumentException ex) { aviso("Revisa la ficha",ex.getMessage()); }
        });
    }
    private void confirmarQuitar(Ficha f) {
        dialogos.get().setTitle("¿Quitar la ficha?").setMessage("No cancela la tarjeta ni modifica cuentas o datos bancarios.")
            .setNegativeButton("Conservar",null).setPositiveButton("Quitar ficha",(d,w)-> {
                if(CiclosTarjetaLocal.tieneCiclos(app,f.id)) {
                    aviso("Se conserva esta ficha","Tiene ciclos anotados. No se borran fechas ni compromisos vinculados.");
                    return;
                }
                try { db().delete(TABLA,"id=?",new String[]{f.id});listar(); }
                catch(android.database.SQLException ex) { aviso("Se conserva esta ficha","Ya tiene un ciclo asociado."); }
            }).show();
    }
    private void guardar(Ficha f,boolean existente) {
        ContentValues v=new ContentValues();
        v.put("id",f.id);v.put("nombre",f.nombre);v.put("clase",f.credito?"credito":"debito");v.put("moneda",f.moneda);
        v.put("fecha_observada",f.fecha);v.put("limite_cent",f.limite);v.put("observacion_cent",f.uso);v.put("origen_observacion",f.fuente);
        v.put("fondos_cent",f.fondos);v.put("tasa_e6",f.tasa);v.put("base_tasa",f.base);
        v.put("manejo_cent",f.manejo);v.put("periodo_manejo",f.periodo);v.put("retiro_cent",f.comision);
        if(existente) {
            if(db().update(TABLA,v,"id=?",new String[]{f.id})!=1) throw new android.database.SQLException("Ficha no disponible");
        } else db().insertOrThrow(TABLA,null,v);
    }
    private void simular(Ficha f) {
        LinearLayout l=cuerpo();
        texto(l,f.moneda+" · Operación de ejemplo sin movimientos, saldo ni extracto. No incluye la cuota de manejo periódica.");
        EditText valor=importe(l,f.credito?"Efectivo del avance (capital)":"Efectivo que retirarías",null);
        EditText cargo=importe(l,"Comisión por esta operación (vacío = sin dato)",f.comision);
        EditText interes=f.credito?importe(l,"Interés total previsto para este avance (vacío = sin dato)",null):null;
        if(f.credito)texto(l,"No usamos la tasa general de la tarjeta para adivinar los intereses del avance. Si conoces el cargo aplicable, escríbelo; 0 significa cero real.");
        else if(f.fondos!=null)texto(l,"Comparación de fondos basada exclusivamente en tu apunte del "+f.fecha+".");
        AlertDialog d=dialogos.get().setTitle(f.credito?"Simular avance":"Simular retiro").setView(vista(l))
            .setNegativeButton("Cancelar",null).setPositiveButton("Calcular",null).show();
        d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v-> {
            try {
                long principal=CreditoCalculos.monto(entrada(valor));
                Long c=TarjetaFichaCalculos.montoOpcional(entrada(cargo));
                Long i=f.credito?TarjetaFichaCalculos.montoOpcional(entrada(interes)):null;
                TarjetaFichaCalculos.Retiro r=TarjetaFichaCalculos.retiro(f.credito,principal,c,i,f.credito?null:f.fondos);
                String m=f.moneda;
                String s=(f.credito?"Capital del avance: ":"Efectivo del retiro: ")+monto(principal,m)+"\nComisión: "+monto(c,m)
                    +(f.credito?"\nInterés informado: "+monto(i,m):"\nSin interés de crédito.");
                if(r.total==null)s+="\nSubtotal de importes conocidos: "+monto(r.subtotal,m)+". El total final no se puede estimar.";
                else s+=(f.credito?"\nTotal del avance si los cargos se aplican a la tarjeta: ":"\nTotal que saldría de tus fondos: ")+monto(r.total,m);
                if(r.fondosRestantes!=null) s+=r.fondosRestantes<0?"\nFaltante según fondos anotados: "+monto(-r.fondosRestantes,m)
                    :"\nFondos restantes según tu apunte: "+monto(r.fondosRestantes,m);
                if(f.credito)s+="\n\nNo se suma a tu extracto ni a tu saldo usado. Si un cargo ya figura en el extracto, no lo vuelvas a sumar al comparar.";
                d.dismiss();aviso("Resultado de ejemplo",s);
            } catch(IllegalArgumentException ex) { aviso("Revisa los importes",ex.getMessage()); }
        });
    }
}
