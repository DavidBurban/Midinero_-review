package co.registro.movimientos;

import android.app.Activity;
import android.app.AlertDialog;
import android.text.InputFilter;
import android.text.InputType;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.UUID;
import java.util.function.BiFunction;
import java.util.function.Supplier;

final class CiclosTarjetaPantalla {
    private final Activity app;
    private final Supplier<AlertDialog.Builder> dialogos;
    private final BiFunction<Long,String,String> dinero;
    private final int tinta;
    private final boolean oculto;

    CiclosTarjetaPantalla(Activity app,Supplier<AlertDialog.Builder> dialogos,BiFunction<Long,String,String> dinero,
            int tinta,boolean oculto) {
        this.app=app;this.dialogos=dialogos;this.dinero=dinero;this.tinta=tinta;this.oculto=oculto;
    }
    private void aviso(String titulo,String detalle) {
        dialogos.get().setTitle(titulo).setMessage(detalle).setPositiveButton("Cerrar",null).show();
    }
    void listar(String ficha,String nombre,String moneda) {
        ArrayList<CicloPagoTarjeta> ciclos=CiclosTarjetaLocal.listar(app,ficha);
        int inicio=oculto?0:1;
        String[] filas=new String[ciclos.size()+inicio];
        if(inicio>0)filas[0]="Anotar otro ciclo";
        for(int i=0;i<ciclos.size();i++) {
            CicloPagoTarjeta c=ciclos.get(i);
            filas[i+inicio]=(c.corte==null?"Sin fecha de corte":"Corte: "+c.corte)+" · "+estado(c);
        }
        if(filas.length==0){aviso("Sin ciclos","Aún no hay cortes anotados para esta tarjeta.");return;}
        dialogos.get().setTitle("Cortes y pagos · "+nombre).setItems(filas,(d,w)-> {
            if(inicio>0&&w==0)editar(null,ficha,nombre,moneda);
            else detalle(ciclos.get(w-inicio));
        }).setNegativeButton("Cerrar",null).show();
    }
    private String estado(CicloPagoTarjeta c) {
        if("borrador".equals(c.estado))return "Apunte, no compromiso";
        Compromiso enlazado=CiclosTarjetaLocal.asociado(app,c);
        if(enlazado==null)return "Registro vinculado no disponible";
        return enlazado.terminado()?"Pago anotado":("vinculado".equals(c.estado)?"Vinculado":"En Compromisos");
    }
    private String descripcion(CicloPagoTarjeta c) {
        return "Tarjeta: "+c.nombre+" · "+c.moneda+"\nFecha de corte: "+(c.corte==null?"Sin dato":c.corte)
            +"\nFecha límite de pago: "+(c.limite==null?"Sin dato":c.limite)
            +"\nMonto elegido para ese pago: "+(c.pagoCent==null?"Sin dato":dinero.apply(c.pagoCent,c.moneda))
            +"\nEstado: "+estado(c)
            +"\n\nIndica un monto que quieras comprometer. No se toma del cupo, del saldo usado ni del extracto de la ficha.";
    }
    private void detalle(CicloPagoTarjeta c) {
        AlertDialog.Builder b=dialogos.get().setTitle("Ciclo de tarjeta").setMessage(descripcion(c)).setNegativeButton("Cerrar",null);
        if(!oculto&&"borrador".equals(c.estado)) {
            b.setNeutralButton("Editar apunte",(d,w)->editar(c,c.fichaId,c.nombre,c.moneda));
            b.setPositiveButton("Llevar a Compromisos",(d,w)->elegirAccion(c));
        } else if(!oculto&&"pendiente".equals(c.estado)) {
            b.setPositiveButton("Corregir monto o fecha",(d,w)->editar(c,c.fichaId,c.nombre,c.moneda));
        }
        b.show();
    }
    private void elegirAccion(CicloPagoTarjeta c) {
        if(!c.tieneDatos()) {
            aviso("Ciclo incompleto","Completa el corte, la fecha límite y un monto positivo explícito. Si es cero, no se crea un compromiso.");
            return;
        }
        String[] acciones={"Ya lo anoté: buscar compromiso existente","Crear un compromiso nuevo"};
        dialogos.get().setTitle("Un solo compromiso por ciclo").setItems(acciones,(d,w)-> {
            if(w==0)buscarManual(c);
            else dialogos.get().setTitle("¿Crear un compromiso nuevo?")
                .setMessage(descripcion(c)+"\n\nSe añadirá un solo pago previsto. Si ya existe, cancela y elige vincular. No se realiza ningún pago.")
                .setNegativeButton("Cancelar",null).setPositiveButton("Confirmar nuevo",(x,y)->activar(c,null)).show();
        }).setNegativeButton("Cancelar",null).show();
    }
    private void buscarManual(CicloPagoTarjeta c) {
        ArrayList<Compromiso> coincidencias=new ArrayList<>();
        for(Compromiso p:Registro.compromisos(app)) if(CicloPagoTarjeta.coincideManual(p,c))coincidencias.add(p);
        if(coincidencias.isEmpty()) {
            aviso("No hay compromisos compatibles","Solo se vincula uno manual en COP, de una cuota con la misma fecha y el mismo monto. "
                +"Si ya está anotado de otra forma, deja este ciclo como apunte para no duplicarlo.");
            return;
        }
        String[] opciones=coincidencias.stream().map(p->p.nombre+" · "+p.primera+" · "+(p.terminado()?"Pago anotado":"Pendiente"))
            .toArray(String[]::new);
        dialogos.get().setTitle("Elige el compromiso existente").setItems(opciones,(d,w)-> {
            Compromiso p=coincidencias.get(w);
            dialogos.get().setTitle("¿Vincular sin duplicar?").setMessage("Se conserva el compromiso «"+p.nombre
                +"» y su estado. No se crea otro ni se modifica un pago ya anotado.").setNegativeButton("Cancelar",null)
                .setPositiveButton("Vincular",(x,y)->activar(c,p.id)).show();
        }).setNegativeButton("Cancelar",null).show();
    }
    private void activar(CicloPagoTarjeta c,String manual) {
        try { CiclosTarjetaLocal.activar(app,c,manual);listar(c.fichaId,c.nombre,c.moneda); }
        catch(IllegalArgumentException|IllegalStateException ex) { aviso("No se cambió el ciclo",ex.getMessage()); }
        catch(android.database.SQLException ex) { aviso("No se cambió el ciclo","El compromiso ya tiene otro vínculo o el ciclo cambió."); }
    }
    private EditText campo(LinearLayout l,String etiqueta,String inicial,int max,int tipo) {
        TextView titulo=new TextView(app);titulo.setTextColor(tinta);titulo.setText(etiqueta);l.addView(titulo);
        EditText e=new EditText(app);e.setSingleLine(true);e.setTextColor(tinta);e.setHint(etiqueta);e.setContentDescription(etiqueta);
        e.setInputType(tipo);e.setFilters(new InputFilter[]{new InputFilter.LengthFilter(max)});e.setText(inicial);l.addView(e);return e;
    }
    private static LocalDate leerFecha(EditText e) {
        String s=e.getText().toString().trim();
        if(s.isEmpty()) return null;
        try {
            LocalDate f=LocalDate.parse(s);
            if(f.getYear()<1900||f.getYear()>2199)throw new IllegalArgumentException("La fecha está fuera del rango admitido.");
            return f;
        } catch(DateTimeParseException ex) {throw new IllegalArgumentException("Usa fechas AAAA-MM-DD.");}
    }
    private void editar(CicloPagoTarjeta previo,String tarjeta,String nombre,String m) {
        LinearLayout cuerpo=new LinearLayout(app);cuerpo.setOrientation(LinearLayout.VERTICAL);
        int margen=Math.round(18*app.getResources().getDisplayMetrics().density);cuerpo.setPadding(margen,margen,margen,margen);
        boolean publicado=previo!=null&&"pendiente".equals(previo.estado);
        EditText fc=campo(cuerpo,"Fecha de corte (AAAA-MM-DD)",previo==null||previo.corte==null?"":previo.corte.toString(),10,InputType.TYPE_CLASS_TEXT);
        if(publicado)fc.setEnabled(false);
        EditText fl=campo(cuerpo,"Fecha límite de pago (AAAA-MM-DD)",previo==null||previo.limite==null?"":previo.limite.toString(),10,InputType.TYPE_CLASS_TEXT);
        EditText valor=campo(cuerpo,"Monto a pagar en "+m+" (vacío = sin dato)",
            previo==null||previo.pagoCent==null?"":java.math.BigDecimal.valueOf(previo.pagoCent,2).stripTrailingZeros().toPlainString(),15,
            InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_FLAG_DECIMAL);
        ScrollView scroll=new ScrollView(app);scroll.addView(cuerpo);
        AlertDialog.Builder b=dialogos.get().setTitle(publicado?"Corregir compromiso":"Anotar ciclo sin crear pago").setView(scroll)
            .setNegativeButton("Cancelar",null).setPositiveButton(publicado?"Revisar cambio":"Guardar apunte",null);
        if(previo!=null&&!publicado) b.setNeutralButton("Quitar apunte",(d,w)->dialogos.get().setTitle("¿Quitar el apunte?")
            .setMessage("El borrador no está en Compromisos y no contiene un pago anotado.")
            .setNegativeButton("Cancelar",null).setPositiveButton("Quitar",(x,y)-> {
                CiclosTarjetaLocal.quitarBorrador(app,previo.id);listar(tarjeta,nombre,m);
            }).show());
        AlertDialog d=b.show();
        d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v-> {
            CicloPagoTarjeta p;
            try {
                p=new CicloPagoTarjeta(previo==null?UUID.randomUUID().toString():previo.id,tarjeta,nombre,m,
                    leerFecha(fc),leerFecha(fl),TarjetaFichaCalculos.montoOpcional(valor.getText().toString()),
                    publicado?"pendiente":"borrador",null);
                if(publicado&&!p.tieneDatos())throw new IllegalArgumentException("Un compromiso vigente necesita una fecha límite y un monto positivo.");
            } catch(IllegalArgumentException ex) { aviso("Revisa el ciclo",ex.getMessage()); return; }
            Runnable guardar=()-> {
                try {CicloPagoTarjeta guardado=CiclosTarjetaLocal.poner(app,previo,p);d.dismiss();detalle(guardado);}
                catch(IllegalArgumentException|IllegalStateException ex){aviso("No se guardó",ex.getMessage());}
                catch(android.database.SQLException ex){aviso("No se guardó","Verifica si ese corte ya está anotado en esta tarjeta.");}
            };
            if(publicado) dialogos.get().setTitle("¿Actualizar este mismo compromiso?").setMessage(descripcion(p))
                .setNegativeButton("Volver",null).setPositiveButton("Confirmar cambio",(x,y)->guardar.run()).show();
            else guardar.run();
        });
    }
}
