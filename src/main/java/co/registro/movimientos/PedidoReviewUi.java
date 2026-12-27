package co.registro.movimientos;

import android.app.Activity;
import android.app.AlertDialog;
import android.database.sqlite.SQLiteException;
import android.text.InputType;
import android.content.Intent;
import android.widget.*;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.*;
import java.util.function.*;

/** Pedidos agrupados locales: no cobra al banco ni emite documentos fiscales. */
final class PedidoReviewUi {
    private final Activity host;
    private final Supplier<AlertDialog.Builder> dialogo;
    private final Function<BigDecimal,String> moneda;
    PedidoReviewUi(Activity host,Supplier<AlertDialog.Builder> dialogo,Function<BigDecimal,String> moneda){
        this.host=host;this.dialogo=dialogo;this.moneda=moneda;
    }
    private boolean discreto(){return host.getSharedPreferences("privacidad_visual",Activity.MODE_PRIVATE).getBoolean("ocultar_montos",false);}
    private boolean disponible(){
        if(!NegocioLocal.hayPedidos(host)){aviso("Los pedidos agrupados requieren la nueva base local.");return false;}
        if(discreto()){aviso("Desactiva el modo discreto para revisar nombres e importes.");return false;}
        return true;
    }
    void abrir(){
        if(!disponible())return;
        LinearLayout c=cuerpo();
        texto(c,"Une varios productos entregados y servicios prestados en un solo pedido interno. Cada pago real se registra una sola vez. No es una factura electrónica DIAN.");
        AlertDialog v=mostrar("Pedidos agrupados · últimos 100",c,"Cerrar",null);
        boton(c,"Nuevo pedido de varias líneas",()->{v.dismiss();nuevo();});
        for(NegocioLocal.Pedido p:NegocioLocal.pedidos(host))
            boton(c,p.codigo()+" · "+p.fecha+" · "+p.cliente+" · "+p.cantidadLineas+" líneas · "+monto(p.total),()->{v.dismiss();detalle(p);});
    }
    private static final class Borrador {
        final String token=UUID.randomUUID().toString(),cliente;
        final ArrayList<PedidoAgrupado.Linea> lineas=new ArrayList<>();
        Borrador(String c){cliente=c;}
    }
    private void nuevo(){
        if(!disponible())return;
        LinearLayout c=cuerpo();texto(c,"Nombre del cliente. No añadas documentos, contraseñas ni datos innecesarios.");
        EditText e=campo(c,"Nombre del comprador",InputType.TYPE_CLASS_TEXT);
        formulario("Nuevo pedido interno",c,"Continuar",v->{
            try{
                String cliente=ComprobanteVenta.texto(e.getText().toString(),80,"el nombre del cliente");
                v.dismiss();editor(new Borrador(cliente));
            }catch(IllegalArgumentException ex){e.setError(ex.getMessage());}
        },this::abrir);
    }
    private void editor(Borrador b){
        if(!disponible())return;
        LinearLayout c=cuerpo();texto(c,"Cliente: "+b.cliente+" · COP");
        texto(c,"Añade entre 2 y 20 líneas. El inventario solo cambia cuando confirmes el pedido completo.");
        long total=b.lineas.isEmpty()?0:PedidoAgrupado.total(b.lineas,false);
        texto(c,"Total provisional: "+monto(total));
        AlertDialog v=mostrar("Preparar pedido · "+b.lineas.size()+" líneas",c,"Cancelar borrador",null);
        for(int i=0;i<b.lineas.size();i++){
            final int pos=i;
            PedidoAgrupado.Linea l=b.lineas.get(i);
            texto(c,rotulo(l));
            boton(c,"Quitar línea "+(i+1)+" del borrador",()->{b.lineas.remove(pos);v.dismiss();editor(b);});
        }
        if(b.lineas.size()<PedidoAgrupado.MAX_LINEAS){
            boton(c,"Añadir producto de inventario",()->{v.dismiss();elegirProducto(b);});
            boton(c,"Añadir servicio",()->{v.dismiss();linea(b,null,null);});
        }
        if(b.lineas.size()>=2)boton(c,"Revisar pedido y cobro",()->{v.dismiss();pago(b,null);});
    }
    private void elegirProducto(Borrador b){
        ArrayList<NegocioLocal.Producto> productos=NegocioLocal.productos(host);
        if(productos.isEmpty()){
            avisoVolver("No hay productos. Crea un producto y registra sus existencias en Inventario por lote antes de venderlo.",()->editor(b));return;
        }
        String[] nombres=new String[productos.size()];
        for(int i=0;i<nombres.length;i++)nombres[i]=productos.get(i).nombre;
        dialogo.get().setTitle("Producto entregado").setItems(nombres,(d,i)->elegirLote(b,productos.get(i)))
            .setNegativeButton("Volver",(d,w)->editor(b)).show();
    }
    private void elegirLote(Borrador b,NegocioLocal.Producto p){
        ArrayList<NegocioLocal.Lote> lotes=new ArrayList<>();
        for(NegocioLocal.Lote l:NegocioLocal.lotes(host,p))if(l.saldo>0)lotes.add(l);
        if(lotes.isEmpty()){avisoVolver("No quedan unidades en los lotes de "+p.nombre+".",()->editor(b));return;}
        String[] opciones=new String[lotes.size()];
        for(int i=0;i<opciones.length;i++){
            NegocioLocal.Lote l=lotes.get(i);opciones[i]=l.fecha+" · "+l.nota+" · "+l.saldo+" disponibles";
        }
        dialogo.get().setTitle("Elegir lote de "+p.nombre).setItems(opciones,(d,i)->linea(b,p,lotes.get(i)))
            .setNegativeButton("Volver",(d,w)->editor(b)).show();
    }
    private void linea(Borrador b,NegocioLocal.Producto p,NegocioLocal.Lote lote){
        LinearLayout c=cuerpo();
        texto(c,lote==null?"Servicio ya prestado; no usa inventario.":"Lote "+lote.fecha+" · "+lote.nota+" · "+lote.saldo+" disponibles");
        EditText concepto=campo(c,lote==null?"Descripción del servicio":"Detalle del producto",InputType.TYPE_CLASS_TEXT);
        if(p!=null)concepto.setText(p.nombre);
        EditText cantidad=campo(c,"Cantidad",InputType.TYPE_CLASS_NUMBER);cantidad.setText("1");
        EditText precio=campo(c,"Precio unitario COP",numero());
        formulario("Añadir línea",c,"Añadir",v->{
            Long u=unidades(cantidad),costo=centavos(precio);if(u==null||costo==null)return;
            if(lote!=null&&u>lote.saldo){cantidad.setError("Supera las unidades del lote");return;}
            try{
                PedidoAgrupado.Linea l=new PedidoAgrupado.Linea(lote==null?null:lote.id,concepto.getText().toString(),u,costo);
                ArrayList<PedidoAgrupado.Linea> prueba=new ArrayList<>(b.lineas);prueba.add(l);
                PedidoAgrupado.total(prueba,false);
                b.lineas.add(l);v.dismiss();editor(b);
            }catch(IllegalArgumentException e){aviso(e.getMessage());}
        },()->editor(b));
    }
    private void pago(Borrador b,NegocioLocal.Pedido pedido){
        if(!disponible())return;
        final boolean abono=pedido!=null;
        final long pendiente;
        if(abono){
            NegocioLocal.CobroPedido cobro=NegocioLocal.cobroPedido(host,pedido);
            if(cobro.invalidados>0){aviso("Revisa los cobros vinculados que ya no están vigentes. No se duplicará un ingreso.");return;}
            BigInteger restante=BigInteger.valueOf(pedido.total).subtract(cobro.recibido);
            if(restante.signum()<=0){aviso("Este pedido no tiene saldo pendiente.");return;}
            if(restante.compareTo(BigInteger.valueOf(ComprobanteVenta.LIMITE_CENT))>0){
                aviso("El saldo pendiente no es compatible. Revisa los cobros.");return;
            }
            pendiente=restante.longValue();
        }else pendiente=PedidoAgrupado.total(b.lineas,true);
        final String token=abono?UUID.randomUUID().toString():b.token;
        LinearLayout c=cuerpo();
        texto(c,(abono?"Pendiente del pedido "+pedido.codigo():"Total del pedido")+" · "+monto(pendiente));
        texto(c,"Si el dinero ya figura en un ingreso confirmado de hoy, vincúlalo. No registres otro ingreso por el mismo cobro.");
        EditText importe=campo(c,"Recibido ahora (vacío = total)",numero());
        ArrayList<Registro.Opcion> cuentas=new ArrayList<>();
        cuentas.add(new Registro.Opcion("","Selecciona una cuenta"));
        for(Registro.Opcion o:Registro.cuentas(host))
            if(CatalogoLocal.COP.equals(o.moneda)&&!CatalogoLocal.esCredito(host,o.id))cuentas.add(o);
        ArrayAdapter<Registro.Opcion> a=new ArrayAdapter<>(host,android.R.layout.simple_spinner_item,cuentas);
        a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        Spinner spinner=new Spinner(host);spinner.setAdapter(a);c.addView(spinner);
        AlertDialog v=mostrar(abono?"Abono del pedido":"Cómo se cobró el pedido",c,"Volver",(d,w)->{if(abono)detalle(pedido);else editor(b);});
        Consumer<String> preparar=modo->{
            if(discreto())return;
            Long n;
            if("pendiente".equals(modo))n=0L;
            else if(importe.getText().toString().trim().isEmpty())n=pendiente;
            else n=centavos(importe);
            if(n==null)return;
            try{ComprobanteVenta.pago(n,pendiente,modo);}catch(IllegalArgumentException e){aviso(e.getMessage());return;}
            Registro.Opcion o=(Registro.Opcion)spinner.getSelectedItem();
            if(!"pendiente".equals(modo)&&(o==null||o.id.isEmpty())){aviso("Selecciona la cuenta que recibió el dinero.");return;}
            if("existente".equals(modo)){
                ArrayList<NegocioLocal.MovimientoNegocio> candidatos=NegocioLocal.ingresosCoincidentes(Registro.db(host),o.id,n,NegocioLocal.dia());
                if(candidatos.isEmpty()){aviso("No hay un ingreso confirmado de hoy con ese importe y cuenta, sin vincular.");return;}
                String[] opciones=new String[candidatos.size()];
                for(int i=0;i<opciones.length;i++){
                    NegocioLocal.MovimientoNegocio m=candidatos.get(i);
                    opciones[i]=m.fecha+" · "+m.motivo+" · "+monto(m.monto);
                }
                dialogo.get().setTitle("Ingreso ya recibido").setItems(opciones,
                    (d,i)->confirmar(v,b,pedido,token,n,modo,o,candidatos.get(i).id,pendiente)).setNegativeButton("Cancelar",null).show();
            }else confirmar(v,b,pedido,token,n,modo,"pendiente".equals(modo)?null:o,null,pendiente);
        };
        boton(c,"Registrar cobro · un único ingreso",()->preparar.accept("nuevo"));
        boton(c,"Vincular ingreso existente",()->preparar.accept("existente"));
        if(!abono)boton(c,"Dejar pedido pendiente de cobrar",()->preparar.accept("pendiente"));
    }
    private void confirmar(AlertDialog v,Borrador b,NegocioLocal.Pedido pedido,String token,long importe,String modo,
            Registro.Opcion cuenta,String existente,long pendiente){
        if(discreto())return;
        StringBuilder s=new StringBuilder();
        if(pedido==null){
            s.append("Cliente: ").append(b.cliente).append("\n");
            for(PedidoAgrupado.Linea l:b.lineas)s.append(rotulo(l)).append("\n");
            s.append("TOTAL: ").append(monto(pendiente)).append("\n");
            s.append("Descuenta una sola vez las existencias de cada lote. Servicios no cambian inventario.\n");
        }else s.append("Abono del pedido ").append(pedido.codigo()).append(". No cambia el inventario.\n");
        if("pendiente".equals(modo))s.append("No crea ingreso. Queda pendiente de cobro.");
        else s.append("Recibido: ").append(monto(importe)).append(" en ").append(cuenta.nombre)
            .append("existente".equals(modo)?"\nVinculará el ingreso existente sin otro asiento.":"\nCreará un único ingreso confirmado de este pago.");
        s.append("\nPendiente después: ").append(monto(pendiente-importe))
            .append("\nNo realiza transferencias ni emite una factura fiscal.");
        dialogo.get().setTitle(pedido==null?"¿Confirmar pedido interno?":"¿Confirmas el abono recibido?")
            .setMessage(s.toString()).setNegativeButton("Volver",null).setPositiveButton("Confirmar",(d,w)->{
                if(discreto())return;
                try{
                    NegocioLocal.Pedido guardado=pedido==null?
                        Registro.guardarPedidoAgrupado(host,token,b.cliente,new ArrayList<>(b.lineas),importe,modo,cuenta==null?null:cuenta.id,existente):
                        Registro.guardarAbonoPedido(host,token,pedido.ventaId,importe,modo,cuenta.id,existente);
                    v.dismiss();detalle(guardado);
                }catch(IllegalArgumentException|IllegalStateException e){aviso(e.getMessage());}
                 catch(SQLiteException e){aviso("No se registró la operación. Revisa existencias, cobros vinculados y saldo pendiente. No se aplicaron cambios parciales.");}
            }).show();
    }
    private String resumen(NegocioLocal.Pedido p,NegocioLocal.CobroPedido cobro){
        StringBuilder s=new StringBuilder("MI DINERO · PEDIDO INTERNO "+p.codigo()+"\nIdentificador: "+p.token
            +"\nFecha: "+p.fecha+"\nCliente: "+p.cliente+"\n");
        int i=0;
        for(PedidoAgrupado.Linea l:NegocioLocal.lineasPedido(host,p))s.append(++i).append(". ").append(rotulo(l)).append("\n");
        s.append("TOTAL: ").append(monto(p.total)).append(" COP\nCobro local vigente: ").append(monto(cobro.recibido))
            .append("\nPendiente: ").append(monto(BigInteger.valueOf(p.total).subtract(cobro.recibido).max(BigInteger.ZERO)));
        if(cobro.invalidados>0)s.append("\nADVERTENCIA: ").append(cobro.invalidados).append(" cobro(s) no vigente(s). Revisa el movimiento original.");
        s.append("\nRegistro interno, no factura electrónica DIAN ni comprobante bancario.");
        return s.toString();
    }
    void detalle(NegocioLocal.Pedido p){
        if(!disponible())return;
        NegocioLocal.CobroPedido cobro=NegocioLocal.cobroPedido(host,p);
        LinearLayout c=cuerpo();texto(c,resumen(p,cobro));
        AlertDialog v=mostrar("Pedido "+p.codigo(),c,"Cerrar",null);
        if(cobro.invalidados==0&&cobro.recibido.compareTo(BigInteger.valueOf(p.total))<0)
            boton(c,"Registrar abono recibido",()->{v.dismiss();pago(null,p);});
        texto(c,"Historial de cobros vinculados (solo lectura).");
        for(NegocioLocal.Vinculo l:cobro.vinculos)
            texto(c,l.fecha+" · "+l.motivo+" · "+monto(l.monto)+(l.vigente?"":" · No vigente"));
        boton(c,"Compartir texto del pedido",()->{
            if(discreto())return;
            dialogo.get().setTitle("Compartir datos del pedido").setMessage("El texto contiene nombre del cliente, líneas y valores. Elige tú la aplicación y destinatario.")
                .setNegativeButton("Cancelar",null).setPositiveButton("Continuar",(d,w)->{
                    if(discreto())return;
                    Intent i=new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,resumen(p,NegocioLocal.cobroPedido(host,p)));
                    try{host.startActivity(Intent.createChooser(i,"Compartir pedido interno"));}
                    catch(android.content.ActivityNotFoundException e){aviso("No hay una aplicación para compartir.");}
                }).show();
        });
    }
    private String rotulo(PedidoAgrupado.Linea l){return (l.servicio()?"Servicio: ":"Producto: ")+l.concepto+" · "+l.cantidad+" × "+monto(l.precioCent)+" = "+monto(l.totalCent);}
    private int numero(){return InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_FLAG_DECIMAL;}
    private String monto(long c){return moneda.apply(BigDecimal.valueOf(c,2));}
    private String monto(BigInteger c){return moneda.apply(new BigDecimal(c,2));}
    private LinearLayout cuerpo(){LinearLayout c=new LinearLayout(host);c.setOrientation(LinearLayout.VERTICAL);int p=Math.round(20*host.getResources().getDisplayMetrics().density);c.setPadding(p,0,p,p);return c;}
    private ScrollView scroll(LinearLayout c){ScrollView s=new ScrollView(host);s.addView(c);return s;}
    private void texto(LinearLayout c,String s){TextView t=new TextView(host);t.setText(s);t.setTextSize(16);c.addView(t);}
    private EditText campo(LinearLayout c,String h,int tipo){EditText e=new EditText(host);e.setHint(h);e.setInputType(tipo);e.setSingleLine();c.addView(e);return e;}
    private void boton(LinearLayout c,String s,Runnable r){Button b=new Button(host);b.setText(s);b.setOnClickListener(v->r.run());c.addView(b);}
    private AlertDialog mostrar(String titulo,LinearLayout c,String cancelar,android.content.DialogInterface.OnClickListener volver){
        return dialogo.get().setTitle(titulo).setView(scroll(c)).setNegativeButton(cancelar,volver).show();
    }
    private void formulario(String titulo,LinearLayout c,String aceptar,Consumer<AlertDialog> r,Runnable volver){
        AlertDialog v=dialogo.get().setTitle(titulo).setView(scroll(c)).setNegativeButton("Volver",(d,w)->volver.run()).setPositiveButton(aceptar,null).show();
        v.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(x->r.accept(v));
    }
    private void aviso(String m){dialogo.get().setMessage(m).setPositiveButton("Cerrar",null).show();}
    private void avisoVolver(String m,Runnable r){dialogo.get().setMessage(m).setPositiveButton("Volver",(d,w)->r.run()).show();}
    private static Long unidades(EditText e){
        String s=e.getText().toString().trim();if(s.matches("[1-9][0-9]{0,6}")){long n=Long.parseLong(s);if(n<=1_000_000)return n;}
        e.setError("Usa de 1 a 1.000.000 unidades.");return null;
    }
    private static Long centavos(EditText e){
        String s=e.getText().toString().trim().replace(',','.');
        if(s.matches("[0-9]{1,12}([.][0-9]{1,2})?")){long n=new BigDecimal(s).movePointRight(2).longValueExact();if(n>0)return n;}
        e.setError("Escribe un valor positivo con hasta dos decimales.");return null;
    }
}
