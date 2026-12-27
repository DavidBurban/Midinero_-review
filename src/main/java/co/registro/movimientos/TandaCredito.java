package co.registro.movimientos;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.text.InputType;
import android.widget.Button;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Anotaciones de crédito locales. No registra asientos ni consulta bancos. */
final class TandaCredito {
    private final Activity app;
    private final Supplier<AlertDialog.Builder> dialogos;
    private final BiFunction<Long,String,String> monedaVisible;
    private final int tinta;
    TandaCredito(Activity app, Supplier<AlertDialog.Builder> dialogos,
                BiFunction<Long,String,String> monedaVisible, int tinta) {
        this.app=app; this.dialogos=dialogos; this.monedaVisible=monedaVisible; this.tinta=tinta;
    }
    static boolean disponible(Activity c) {
        if (!CanalApp.esPruebas(c)) return false;
        synchronized (Registro.class) {
            try (Cursor r=Registro.db(c).rawQuery("SELECT 1 FROM sqlite_master WHERE name='credito_compra' AND type='table'",null)) {
                return r.moveToFirst();
            }
        }
    }
    private SQLiteDatabase db() { return Registro.db(app); }
    private LocalDate hoy() { return LocalDate.now(Registro.BOGOTA); }
    private String monto(long n,String moneda) {return monedaVisible.apply(n,moneda);}
    private int dp(int n){return Math.round(n*app.getResources().getDisplayMetrics().density);}
    private LinearLayout cuerpo() {
        LinearLayout v=new LinearLayout(app); v.setOrientation(LinearLayout.VERTICAL); v.setPadding(dp(18),dp(12),dp(18),dp(12)); return v;
    }
    private ScrollView scroll(LinearLayout v) { ScrollView sv=new ScrollView(app); sv.addView(v); return sv; }
    private void texto(LinearLayout v, String s) {
        TextView t=new TextView(app); t.setTextColor(tinta); t.setTextSize(15); t.setPadding(0,dp(7),0,dp(7)); t.setText(s); v.addView(t);
    }
    private EditText campo(LinearLayout v,String titulo,String inicio) {
        texto(v,titulo); EditText e=new EditText(app); e.setTextColor(tinta); e.setSingleLine(true);
        e.setInputType(InputType.TYPE_CLASS_TEXT); e.setHint(titulo); e.setText(inicio); v.addView(e); return e;
    }
    private void accion(LinearLayout v,String texto,Runnable r) {
        Button b=new Button(app); b.setAllCaps(false); b.setText(texto); b.setOnClickListener(x->r.run()); v.addView(b);
    }
    private void mensaje(String t,String s) { dialogos.get().setTitle(t).setMessage(s).setNegativeButton("Cerrar",null).show(); }
    private void formulario(String titulo, LinearLayout v, String confirmar,Runnable guardar,Runnable despues) {
        AlertDialog d=dialogos.get().setTitle(titulo).setView(scroll(v)).setNegativeButton("Cancelar",null)
            .setPositiveButton(confirmar,null).show();
        d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(x -> {
            try { guardar.run(); }
            catch (IllegalArgumentException e) { mensaje("Revisa los datos",e.getMessage()); return; }
            catch (RuntimeException e) { mensaje("No se guardó","La fecha o vínculo ya existe o supera el importe que elegiste."); return; }
            d.dismiss(); despues.run();
        });
    }
    private long cent(EditText e) {return CreditoCalculos.monto(e.getText().toString());}
    private LocalDate fecha(EditText e, boolean historica) {
        try {
            LocalDate f=LocalDate.parse(e.getText().toString().trim());
            if (f.getYear()<1900 || f.getYear()>2199 || (historica && f.isAfter(hoy()))) throw new IllegalArgumentException();
            return f;
        } catch (RuntimeException ex) {
            throw new IllegalArgumentException("Escribe una fecha válida AAAA-MM-DD"+(historica ? " que no sea futura." : "."));
        }
    }
    private Cursor consulta(String sql,String... args){return db().rawQuery(sql,args);}

    void menu(){
        if(!disponible(app)) return;
        dialogos.get().setTitle("Herramientas de crédito").setItems(
            new String[]{"Simular amortización", "Compras y pagos vinculados",
                "Comparar cargos financieros", "Historial de cupo por corte", "Cuándo salgo de esta deuda",
                "Fichas de tarjetas (crédito o débito)"},
            (d,i)->{
                if(i==0) simulacion();
                else if(i==1) planes();
                else if(i==2) elegirCuenta(false,this::cargos);
                else if(i==3) elegirCuenta(true,this::cortes);
                else if(i==4) salidaDeuda();
                else new FichasTarjeta(app,dialogos,monedaVisible,tinta).abrir();
            }).setNegativeButton("Cerrar",null).show();
    }
    private void simulacion(){
        LinearLayout v=cuerpo();
        texto(v,"Cuota fija aproximada con tasa mensual escrita por ti. No incluye seguros, comisiones ni impuestos y no guarda movimientos.");
        EditText capital=campo(v,"Capital (COP, sin separador de miles)","");
        EditText meses=campo(v,"Cantidad de cuotas mensuales","");
        EditText tasa=campo(v,"Interés efectivo mensual (%)","");
        EditText primera=campo(v,"Primera fecha AAAA-MM-DD",hoy().plusMonths(1).toString());
        final ArrayList<CreditoCalculos.Fila> filas=new ArrayList<>();
        formulario("Simular amortización",v,"Ver tabla",()->{
            String t=tasa.getText().toString().trim();
            String n=meses.getText().toString().trim();
            if(!t.matches("[0-9]{1,2}([.,][0-9]{1,6})?") || !n.matches("[0-9]{1,3}"))
                throw new IllegalArgumentException("Escribe cuotas y tasa mensual válidas (sin porcentaje ni separador de miles).");
            filas.clear();
            filas.addAll(CreditoCalculos.amortizar(cent(capital),new BigDecimal(t.replace(',','.')),
                Integer.parseInt(n),fecha(primera,false)));
        },()->{
            LinearLayout vista=cuerpo(); long total=0,interes=0;
            for(CreditoCalculos.Fila f:filas){total=Math.addExact(total,f.pago); interes=Math.addExact(interes,f.interes);}
            texto(vista,"Total simulado · "+monto(total,"COP")+" · Intereses · "+monto(interes,"COP"));
            for(CreditoCalculos.Fila f:filas) texto(vista,f.cuota+" · "+f.vence+" · Pago "+monto(f.pago,"COP")
                +"\nCapital "+monto(f.capital,"COP")+" · Intereses "+monto(f.interes,"COP")+" · Pendiente "+monto(f.pendiente,"COP"));
            dialogos.get().setTitle("Tabla de amortización").setView(scroll(vista)).setNegativeButton("Cerrar",null).show();
        });
    }

    private void salidaDeuda() {
        LinearLayout v=cuerpo();
        texto(v,"Compara una deuda existente con y sin abonos extra a capital que reducen el plazo. No guarda movimientos ni realiza pagos.");
        EditText saldo=campo(v,"Saldo de capital pendiente (COP, sin miles)","");
        EditText cuota=campo(v,"Cuota mensual de capital e intereses (COP)","");
        texto(v,"No incluyas seguros, comisiones, otros cargos ni cuotas atrasadas.");
        Spinner unidad=new Spinner(app);
        unidad.setContentDescription("Tipo de tasa efectiva");
        ArrayAdapter<String> opciones=new ArrayAdapter<>(app,android.R.layout.simple_spinner_item,
            new String[]{"Tasa efectiva mensual", "Tasa efectiva anual (E.A.)"});
        opciones.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        unidad.setAdapter(opciones); v.addView(unidad);
        EditText tasa=campo(v,"Interés (%)","");
        EditText vence=campo(v,"Próximo vencimiento (AAAA-MM-DD)",hoy().plusMonths(1).toString());
        EditText porMes=campo(v,"Extra a capital en cada cuota (COP, opcional)","");
        EditText unaVez=campo(v,"Extra a capital por una sola vez (COP, opcional)","");
        EditText momento=campo(v,"Número de cuota del extra único (1 = próxima)","1");
        for(EditText e:new EditText[]{saldo,cuota,tasa,porMes,unaVez})
            e.setInputType(InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_FLAG_DECIMAL);
        momento.setInputType(InputType.TYPE_CLASS_NUMBER);
        AlertDialog d=dialogos.get().setTitle("Cuándo salgo de esta deuda").setView(scroll(v))
            .setNegativeButton("Cancelar",null).setPositiveButton("Comparar",null).show();
        d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(x-> {
            try {
                long s=cent(saldo), q=cent(cuota);
                BigDecimal r=SalidaDeuda.tasaMensual(tasa.getText().toString(),unidad.getSelectedItemPosition()==1);
                LocalDate inicio=fecha(vence,false);
                if(inicio.isBefore(hoy())) throw new IllegalArgumentException("Usa hoy o una fecha futura para el próximo vencimiento.");
                long recurrente=porMes.getText().toString().trim().isEmpty()?0:cent(porMes);
                long unico=unaVez.getText().toString().trim().isEmpty()?0:cent(unaVez);
                int numero=0;
                if(unico>0) {
                    String indice=momento.getText().toString().trim();
                    if(!indice.matches("[0-9]{1,3}")) throw new IllegalArgumentException("Escribe el número de cuota donde aplicarías el abono extra.");
                    numero=Integer.parseInt(indice);
                }
                SalidaDeuda.Resultado habitual=SalidaDeuda.calcular(s,q,r,inicio,0,0,0);
                SalidaDeuda.Resultado conExtra=SalidaDeuda.calcular(s,q,r,inicio,recurrente,unico,numero);
                LinearLayout resultado=cuerpo();
                texto(resultado,"Tasa mensual efectiva: "+r.setScale(6,java.math.RoundingMode.HALF_UP)
                    .stripTrailingZeros().toPlainString()+" %");
                texto(resultado,"Sin abonos extra\n"+resultadoSalida(habitual));
                if(recurrente>0||unico>0) {
                    texto(resultado,"Con abonos extra\n"+resultadoSalida(conExtra));
                    if(habitual.estado==SalidaDeuda.Estado.PAGADA&&conExtra.estado==SalidaDeuda.Estado.PAGADA)
                        texto(resultado,"Meses de pago ahorrados: "+(habitual.meses-conExtra.meses)
                            +" · Intereses ahorrados: "+monto(habitual.interesCent-conExtra.interesCent,"COP"));
                    else texto(resultado,"No hay una fecha de pago en ambos escenarios para calcular el ahorro.");
                    if(unico>0 && conExtra.estado==SalidaDeuda.Estado.PAGADA && numero>conExtra.meses)
                        texto(resultado,"El extra único no se usó: la deuda se habría liquidado antes de esa cuota.");
                }
                texto(resultado,"Estimación, no paz y salvo. Supone tasa fija, un mes de interés antes de cada pago, "
                    +"redondeo a centavos y que el extra se aplica a capital manteniendo la cuota ordinaria. "
                    +"Se conserva el día del próximo vencimiento cuando existe; no ajusta festivos. "
                    +"La entidad puede usar otras fechas o tratar el abono de otra forma.");
                d.dismiss();
                dialogos.get().setTitle("Estimación de pago de deuda").setView(scroll(resultado))
                    .setPositiveButton("Cerrar",null).show();
            } catch (IllegalArgumentException ex) {
                mensaje("Revisa los datos",ex.getMessage());
            }
        });
    }
    private String resultadoSalida(SalidaDeuda.Resultado r) {
        switch (r.estado) {
            case PAGADA: return r.meses+" cuotas mensuales · Última cuota: "+r.fechaFinal
                +"\nÚltimo pago estimado: "+monto(r.ultimoPagoCent,"COP")
                +" · Intereses estimados: "+monto(r.interesCent,"COP");
            case NO_AMORTIZA: return "La cuota ordinaria no cubre el interés o el plan no reduce el capital. "
                +"No se estima fecha de salida ni se simulan mora o recargos.";
            default: return "No se liquida dentro de "+SalidaDeuda.MAX_MESES
                +" cuotas. Saldo restante en ese punto: "+monto(r.saldoCent,"COP")+".";
        }
    }

    private static final class OpcionMovimiento {
        final String id,fecha,detalle,moneda; final long total;
        OpcionMovimiento(Cursor r) {
            id=r.getString(0);fecha=r.getString(1);detalle=r.getString(2);moneda=r.getString(3);total=r.getLong(4);
        }
    }
    private void elegirMovimiento(boolean compra,String plan,Consumer<OpcionMovimiento> seleccionar) {
        ArrayList<OpcionMovimiento> valores=new ArrayList<>();
        ArrayList<String> opciones=new ArrayList<>();
        String sql="SELECT m.id,m.fecha,COALESCE(NULLIF(m.motivo,''),m.tipo),COALESCE(mm.moneda,'COP'),m.monto_cent "
            +"FROM movimientos m LEFT JOIN monedas_movimientos mm ON mm.movimiento_id=m.id "
            +"WHERE m.estado='completo' AND m.eliminado_ms IS NULL AND m.transferencia_id IS NULL "
            +"AND COALESCE(m.canal_legacy,'')<>'Conciliación' AND ";
        String[] args=compra ? new String[0] : new String[]{plan,plan};
        sql+=compra ? "m.tipo='gasto' AND NOT EXISTS(SELECT 1 FROM credito_compra c WHERE c.compra_id=m.id) AND NOT EXISTS(SELECT 1 FROM credito_abono a WHERE a.pago_id=m.id)"
            : "m.tipo IN ('gasto','transferencia') AND m.id<>? AND NOT EXISTS(SELECT 1 FROM credito_abono a WHERE a.pago_id=m.id) AND NOT EXISTS(SELECT 1 FROM credito_compra c WHERE c.compra_id=m.id)"
              +" AND EXISTS(SELECT 1 FROM credito_compra c JOIN movimientos p ON p.id=c.compra_id "
              +"WHERE c.compra_id=? AND c.moneda=COALESCE(mm.moneda,'COP') AND m.fecha>=p.fecha)";
        try(Cursor r=consulta(sql+" ORDER BY m.fecha DESC,m.registrado_ms DESC LIMIT 100",args)) {
            while(r.moveToNext()){
                OpcionMovimiento x=new OpcionMovimiento(r);valores.add(x);
                opciones.add(x.fecha+" · "+x.detalle+" · "+monto(x.total,x.moneda));
            }
        }
        if(valores.isEmpty()){mensaje("Sin movimientos para vincular","Primero registra y confirma el movimiento correspondiente.");return;}
        dialogos.get().setTitle(compra ? "Elige el gasto original (hasta 100 recientes)" : "Elige el abono ya registrado (hasta 100 recientes)")
            .setItems(opciones.toArray(new String[0]),(d,i)->seleccionar.accept(valores.get(i)))
            .setNegativeButton("Cancelar",null).show();
    }
    private void planes() {
        LinearLayout v=cuerpo(); texto(v,"Las compras, cuotas y pagos vinculados son anotaciones. No cambian el saldo registrado.");
        accion(v,"Vincular compra confirmada",()->elegirMovimiento(true,"",this::crearCompra));
        try(Cursor r=consulta("SELECT c.compra_id,m.fecha,COALESCE(NULLIF(m.motivo,''),'Compra'),c.moneda,c.capital_cent "
                +"FROM credito_compra c JOIN movimientos m ON m.id=c.compra_id WHERE m.eliminado_ms IS NULL ORDER BY m.fecha DESC LIMIT 100")){
            while(r.moveToNext()){
                OpcionMovimiento x=new OpcionMovimiento(r);
                accion(v,x.fecha+" · "+x.detalle,()->detallePlan(x));
            }
        }
        dialogos.get().setTitle("Compras a cuotas").setView(scroll(v)).setNegativeButton("Cerrar",null).show();
    }
    private void crearCompra(OpcionMovimiento compra){
        LinearLayout v=cuerpo(); texto(v,"Compra confirmada · "+monto(compra.total,compra.moneda));
        EditText capital=campo(v,"Capital financiado ("+compra.moneda+")","");
        formulario("Vincular la compra",v,"Guardar vínculo",()->{
            long n=cent(capital); if(n<=0 || n>compra.total) throw new IllegalArgumentException("El capital debe ser positivo y no superar la compra.");
            ContentValues x=new ContentValues(); x.put("compra_id",compra.id);x.put("capital_cent",n);x.put("moneda",compra.moneda);
            synchronized(Registro.class){db().insertOrThrow("credito_compra",null,x);}
        },this::planes);
    }
    private interface ConsumoCursor { void leer(Cursor r); }
    private void recorrer(String sql,String arg,ConsumoCursor consumo){
        try(Cursor r=consulta(sql,arg)){while(r.moveToNext()) consumo.leer(r);}
    }
    private void detallePlan(OpcionMovimiento plan){
        LinearLayout v=cuerpo(); texto(v,"Compra · "+plan.fecha+" · "+plan.detalle);
        long[] totales={0,0,0};
        recorrer("SELECT COALESCE(SUM(a.capital_cent),0), COALESCE(SUM(a.interes_cent),0),COALESCE(SUM(a.comision_cent),0) "
            +"FROM credito_abono a JOIN movimientos p ON p.id=a.pago_id WHERE a.compra_id=? AND p.eliminado_ms IS NULL",
            plan.id,r->{for(int i=0;i<3;i++)totales[i]=r.getLong(i);});
        texto(v,"Financiado · "+monto(plan.total,plan.moneda)+" · Pendiente · "+monto(Math.max(0,plan.total-totales[0]),plan.moneda));
        texto(v,"Pagado acumulado · Capital "+monto(totales[0],plan.moneda)+" · Intereses "+monto(totales[1],plan.moneda)
            +" · Comisiones "+monto(totales[2],plan.moneda));
        accion(v,"Anotar cuota prevista",()->editarCuota(plan));
        accion(v,"Vincular abono ya registrado",()->elegirMovimiento(false,plan.id,abono->editarAbono(plan,abono)));
        recorrer("SELECT q.vence,q.capital_cent,COALESCE((SELECT SUM(a.capital_cent) FROM credito_abono a "
            +"JOIN movimientos p ON p.id=a.pago_id WHERE a.cuota_id=q.id AND p.eliminado_ms IS NULL),0) "
            +"FROM credito_cuota q WHERE q.compra_id=? ORDER BY q.vence",plan.id,
            r->texto(v,"Cuota prevista "+r.getString(0)+" · Capital "+monto(r.getLong(1),plan.moneda)+" · Aplicado "+monto(r.getLong(2),plan.moneda)));
        recorrer("SELECT p.fecha,a.capital_cent,a.interes_cent,a.comision_cent,a.pago_id,p.eliminado_ms IS NOT NULL FROM credito_abono a "
            +"JOIN movimientos p ON p.id=a.pago_id WHERE a.compra_id=? ORDER BY p.fecha DESC",plan.id,r->{
            String id=r.getString(4);
            accion(v,"Abono "+r.getString(0)+(r.getInt(5)>0?" · En papelera, vínculo reservado":"")+" · Capital "+monto(r.getLong(1),plan.moneda)
                +" · Interés "+monto(r.getLong(2),plan.moneda)+" · Comisión "+monto(r.getLong(3),plan.moneda),()->{
                dialogos.get().setTitle("Quitar vínculo de este abono")
                    .setMessage("No elimina ni cambia el movimiento que ya registraste. Puedes volver a vincularlo.")
                    .setNegativeButton("Cancelar",null).setPositiveButton("Quitar vínculo",(d,i)->{
                        synchronized(Registro.class){db().delete("credito_abono","pago_id=? AND compra_id=?",new String[]{id,plan.id});}
                        mensaje("Vínculo retirado","El movimiento sigue registrado.");
                    }).show();
            });
        });
        dialogos.get().setTitle("Detalle del crédito").setView(scroll(v)).setNegativeButton("Cerrar",null).show();
    }
    private void editarCuota(OpcionMovimiento plan){
        LinearLayout v=cuerpo(); texto(v,"Solo capital previsto. No crea movimientos ni programa pagos.");
        EditText vence=campo(v,"Vencimiento AAAA-MM-DD",hoy().plusMonths(1).toString());
        EditText capital=campo(v,"Capital de la cuota","");
        formulario("Anotar cuota",v,"Guardar",()->{
            LocalDate f=fecha(vence,false); long n=cent(capital);
            if(n<=0||f.isBefore(LocalDate.parse(plan.fecha))) throw new IllegalArgumentException("Revisa la fecha y el capital previstos.");
            ContentValues x=new ContentValues();x.put("compra_id",plan.id);x.put("vence",f.toString());x.put("capital_cent",n);
            synchronized(Registro.class){db().insertOrThrow("credito_cuota",null,x);}
        },()->detallePlan(plan));
    }
    private void editarAbono(OpcionMovimiento plan,OpcionMovimiento abono){
        ArrayList<Long> ids=new ArrayList<>();ArrayList<String> opciones=new ArrayList<>();
        ids.add(null);opciones.add("Sin asociar a una cuota prevista");
        recorrer("SELECT id,vence,capital_cent FROM credito_cuota WHERE compra_id=? ORDER BY vence",plan.id,r->{
            ids.add(r.getLong(0));opciones.add(r.getString(1)+" · "+monto(r.getLong(2),plan.moneda));
        });
        dialogos.get().setTitle("¿A qué cuota corresponde?").setItems(opciones.toArray(new String[0]),(d,i)->
            detalleAbono(plan,abono,ids.get(i))).setNegativeButton("Cancelar",null).show();
    }
    private void detalleAbono(OpcionMovimiento plan,OpcionMovimiento abono,Long cuota){
        LinearLayout v=cuerpo();texto(v,"Movimiento ya registrado · "+abono.fecha+" · "+monto(abono.total,abono.moneda)
            +". Solo guarda el desglose que decidas aplicar a esta compra.");
        EditText cap=campo(v,"Capital aplicado","0"), intt=campo(v,"Interés pagado","0"), com=campo(v,"Comisión pagada","0");
        formulario("Desglose del abono",v,"Vincular abono",()->{
            long c=cent(cap),i=cent(intt),f=cent(com), n=c+i+f;
            if(n<=0 || n>abono.total) throw new IllegalArgumentException("El desglose debe ser positivo y no superar el movimiento elegido.");
            ContentValues x=new ContentValues();x.put("pago_id",abono.id);x.put("compra_id",plan.id);
            if(cuota==null)x.putNull("cuota_id");else x.put("cuota_id",cuota);
            x.put("capital_cent",c);x.put("interes_cent",i);x.put("comision_cent",f);
            synchronized(Registro.class){db().insertOrThrow("credito_abono",null,x);}
        },()->detallePlan(plan));
    }
    private void elegirCuenta(boolean soloCredito,Consumer<CuentasLocales.Saldo> elegir){
        ArrayList<CuentasLocales.Saldo> cuentas=new ArrayList<>();ArrayList<String> opciones=new ArrayList<>();
        for(CuentasLocales.Saldo c:CuentasLocales.saldos(app,hoy())){
            if(c.efectivo || (soloCredito&&!c.credito))continue;
            cuentas.add(c);opciones.add(c.nombre+(c.activa?"":" · Archivada")+" · "+c.moneda);
        }
        if(cuentas.isEmpty()){mensaje("Sin cuentas disponibles",soloCredito?"Añade primero una tarjeta o cuenta de crédito.":"Añade primero una cuenta financiera.");return;}
        dialogos.get().setTitle("Elige una cuenta").setItems(opciones.toArray(new String[0]),(d,i)->elegir.accept(cuentas.get(i)))
            .setNegativeButton("Cancelar",null).show();
    }
    private void cargos(CuentasLocales.Saldo cuenta){
        LinearLayout v=cuerpo();texto(v,"Comparaciones locales: no reconcilian, crean ni reclaman un cargo.");
        accion(v,"Anotar diferencia de un cargo",()->dialogos.get().setTitle("Tipo de cargo")
            .setItems(new String[]{"Intereses","Comisión","Otro"},(d,i)->nuevoCargo(cuenta,new String[]{"intereses","comision","otro"}[i]))
            .setNegativeButton("Cancelar",null).show());
        recorrer("SELECT fecha,moneda,clase,esperado_cent,cobrado_cent,ref FROM credito_cargo WHERE cuenta_id=? "
            +"ORDER BY fecha DESC,id DESC LIMIT 100",cuenta.id,r->texto(v,r.getString(0)+" · "+r.getString(2)
                +" · Esperado "+monto(r.getLong(3),r.getString(1))+" · Cobrado "+monto(r.getLong(4),r.getString(1))
                +" · Diferencia "+monto(r.getLong(4)-r.getLong(3),r.getString(1))
                +(r.getString(5).isEmpty()?"":" · Nota "+r.getString(5))));
        dialogos.get().setTitle("Cargos financieros · "+cuenta.nombre).setView(scroll(v)).setNegativeButton("Cerrar",null).show();
    }
    private void nuevoCargo(CuentasLocales.Saldo cuenta,String clase){
        LinearLayout v=cuerpo();EditText f=campo(v,"Fecha AAAA-MM-DD",hoy().toString());
        EditText esperado=campo(v,"Importe esperado · "+cuenta.moneda,""), cobrado=campo(v,"Importe cobrado · "+cuenta.moneda,"");
        EditText ref=campo(v,"Nota local opcional, sin datos bancarios o contraseñas","");
        formulario("Anotar comparación",v,"Guardar",()->{
            String nota=ref.getText().toString().trim();
            if(nota.length()>64)throw new IllegalArgumentException("Usa una nota de hasta 64 caracteres.");
            ContentValues x=new ContentValues();x.put("cuenta_id",cuenta.id);x.put("fecha",fecha(f,true).toString());x.put("moneda",cuenta.moneda);
            x.put("clase",clase);x.put("esperado_cent",cent(esperado));x.put("cobrado_cent",cent(cobrado));x.put("ref",nota);
            synchronized(Registro.class){db().insertOrThrow("credito_cargo",null,x);}
        },()->cargos(cuenta));
    }
    private void cortes(CuentasLocales.Saldo cuenta){
        LinearLayout v=cuerpo();texto(v,"Fotografías del cupo al corte registradas manualmente. No modifican el cupo ni el saldo de tu cuenta.");
        if(cuenta.activa)accion(v,"Registrar corte",()->nuevoCorte(cuenta));
        recorrer("SELECT fecha,moneda,limite_cent,usado_cent FROM credito_corte WHERE cuenta_id=? ORDER BY fecha DESC LIMIT 100",
            cuenta.id,r->{
                String usado=monto(r.getLong(3),r.getString(1)),limite=monto(r.getLong(2),r.getString(1));
                texto(v,r.getString(0)+" · "+usado+" / "+limite
                    +("••••".equals(usado)?"":" · "+CreditoCalculos.proporcion(r.getLong(3),r.getLong(2))+" %"));
            });
        dialogos.get().setTitle("Historial de cupo · "+cuenta.nombre).setView(scroll(v)).setNegativeButton("Cerrar",null).show();
    }
    private void nuevoCorte(CuentasLocales.Saldo cuenta){
        LinearLayout v=cuerpo();EditText f=campo(v,"Fecha de corte AAAA-MM-DD",hoy().toString());
        EditText limite=campo(v,"Cupo al corte · "+cuenta.moneda,""), usado=campo(v,"Cupo usado al corte · "+cuenta.moneda,"");
        formulario("Registrar corte de tarjeta",v,"Guardar",()->{
            long cap=cent(limite),deb=cent(usado);
            if(cap<=0)throw new IllegalArgumentException("El cupo debe ser mayor que cero.");
            ContentValues x=new ContentValues();x.put("cuenta_id",cuenta.id);x.put("fecha",fecha(f,true).toString());x.put("moneda",cuenta.moneda);
            x.put("limite_cent",cap);x.put("usado_cent",deb);
            synchronized(Registro.class){db().insertOrThrow("credito_corte",null,x);}
        },()->cortes(cuenta));
    }
}
