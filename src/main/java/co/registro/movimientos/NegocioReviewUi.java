package co.registro.movimientos;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.database.sqlite.SQLiteException;
import android.text.InputType;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

final class NegocioReviewUi {
    private final Activity host;
    private final Supplier<AlertDialog.Builder> dialogo;
    private final Function<BigDecimal,String> mostrarMonto;

    NegocioReviewUi(Activity host, Supplier<AlertDialog.Builder> dialogo,
                    Function<BigDecimal,String> mostrarMonto) {
        this.host=host; this.dialogo=dialogo; this.mostrarMonto=mostrarMonto;
    }

    void abrir() {
        if (!NegocioLocal.disponible(host)) return;
        dialogo.get().setTitle("Negocio local · COP").setItems(new String[]{
            "Margen por producto","Inventario por lote","Punto de equilibrio",
            "Coste de un recorrido","Ventas por cobrar"
        }, (d,i)->{
            switch(i) {
                case 0: elegirProducto(this::margen); break;
                case 1: elegirProducto(this::inventario); break;
                case 2: equilibrio(); break;
                case 3: recorrido(); break;
                default: ventas();
            }
        }).setNegativeButton("Cerrar",null).show();
    }

    private void elegirProducto(Consumer<NegocioLocal.Producto> abrirProducto) {
        ArrayList<NegocioLocal.Producto> lista=NegocioLocal.productos(host);
        if(lista.isEmpty()) { crearProducto(abrirProducto); return; }
        String[] opciones=new String[lista.size()+1];
        opciones[0]="Crear producto";
        for(int i=0;i<lista.size();i++) opciones[i+1]=lista.get(i).nombre;
        dialogo.get().setTitle("Selecciona un producto").setItems(opciones,(d,i)->{
            if(i==0) crearProducto(abrirProducto); else abrirProducto.accept(lista.get(i-1));
        }).setNegativeButton("Cerrar",null).show();
    }

    private void crearProducto(Consumer<NegocioLocal.Producto> siguiente) {
        LinearLayout cuerpo=cuerpo();
        EditText nombre=campo(cuerpo,"Nombre del producto",InputType.TYPE_CLASS_TEXT);
        formulario("Crear producto",cuerpo,"Guardar",v->{
            if(!validaTexto(nombre,80)) return;
            try {
                NegocioLocal.Producto p=NegocioLocal.crearProducto(host,nombre.getText().toString());
                v.dismiss(); siguiente.accept(p);
            } catch(SQLiteException error) { nombre.setError("No se pudo guardar. Revisa que no exista el nombre."); }
        });
    }

    private void margen(NegocioLocal.Producto p) {
        LinearLayout cuerpo=cuerpo();
        ArrayList<NegocioLocal.Vinculo> asignaciones=NegocioLocal.margen(host,p);
        BigInteger ingreso=BigInteger.ZERO, costo=BigInteger.ZERO;
        for(NegocioLocal.Vinculo n:asignaciones) {
            if (!n.vigente) continue;
            if("ingreso".equals(n.tipo)) ingreso=ingreso.add(BigInteger.valueOf(n.monto));
            else costo=costo.add(BigInteger.valueOf(n.monto));
        }
        texto(cuerpo,"Ingresos asignados · "+monto(ingreso));
        texto(cuerpo,"Gastos asignados · "+monto(costo));
        texto(cuerpo,"Margen registrado · "+monto(ingreso.subtract(costo)));
        texto(cuerpo,"Solo incluye importes que asignaste manualmente de movimientos COP confirmados. "
            +"No cambia el saldo ni usa automáticamente el coste del inventario.");
        AlertDialog ventana=mostrar("Margen · "+p.nombre,cuerpo);
        boton(cuerpo,"Vincular ingreso o gasto",()->eligeMovimiento(p,null,ventana));
        mostrarVinculos(cuerpo, asignaciones, v->confirmarQuitar(()->{
            NegocioLocal.quitarMargen(host,p,v);
            ventana.dismiss(); margen(p);
        }));
    }

    private void inventario(NegocioLocal.Producto p) {
        LinearLayout cuerpo=cuerpo();
        ArrayList<NegocioLocal.Lote> lotes=NegocioLocal.lotes(host,p);
        BigInteger cantidad=BigInteger.ZERO, valor=BigInteger.ZERO;
        for(NegocioLocal.Lote l:lotes) {
            cantidad=cantidad.add(BigInteger.valueOf(l.saldo)); valor=valor.add(l.valor());
        }
        texto(cuerpo,"Disponibles · "+cantidad+" unidad(es) · "+monto(valor)+" al coste");
        texto(cuerpo,"Las entradas y salidas de existencias son anotaciones locales, no movimientos de dinero.");
        AlertDialog ventana=mostrar("Inventario · "+p.nombre,cuerpo);
        boton(cuerpo,"Añadir lote",()->nuevoLote(p,ventana));
        for(NegocioLocal.Lote lote:lotes) {
            texto(cuerpo,"Lote "+lote.id+" · "+lote.fecha+" · "+lote.nota+" · "
                +lote.saldo+" de "+lote.inicial+" · coste unitario "+monto(lote.costo));
            if(lote.saldo>0) boton(cuerpo,"Registrar salida del lote "+lote.id,()->nuevaSalida(p,lote,ventana));
            boton(cuerpo,"Ver bitácora del lote "+lote.id,()->bitacora(lote));
        }
    }

    private void nuevoLote(NegocioLocal.Producto p, AlertDialog anterior) {
        LinearLayout cuerpo=cuerpo();
        EditText nota=campo(cuerpo,"Referencia del lote (opcional)",InputType.TYPE_CLASS_TEXT);
        EditText cantidad=campo(cuerpo,"Unidades",InputType.TYPE_CLASS_NUMBER);
        EditText costo=campo(cuerpo,"Coste por unidad en COP",numero());
        formulario("Añadir lote",cuerpo,"Guardar",v->{
            Long u=unidades(cantidad), precio=centavos(costo,true);
            if(u==null || precio==null) return;
            if(precio>99_999_999_999L) { costo.setError("Coste demasiado alto"); return; }
            String ref=nota.getText().toString();
            if(ref.length()>100) { nota.setError("Usa hasta 100 caracteres"); return; }
            try {
                NegocioLocal.crearLote(host,p,ref,u,precio);
                v.dismiss(); anterior.dismiss(); inventario(p);
            } catch(SQLiteException e) { aviso("No se pudo guardar el lote."); }
        });
    }

    private void nuevaSalida(NegocioLocal.Producto p, NegocioLocal.Lote lote, AlertDialog anterior) {
        LinearLayout cuerpo=cuerpo();
        texto(cuerpo,"Lote "+lote.id+" · "+lote.saldo+" unidades disponibles.");
        EditText cantidad=campo(cuerpo,"Unidades de la salida",InputType.TYPE_CLASS_NUMBER);
        formulario("Salida de inventario",cuerpo,"Confirmar salida",v->{
            Long u=unidades(cantidad);
            if(u==null) return;
            if(u>lote.saldo) { cantidad.setError("Supera las existencias del lote"); return; }
            try {
                NegocioLocal.sacarLote(host,lote,u);
                v.dismiss(); anterior.dismiss(); inventario(p);
            } catch(SQLiteException e) { aviso("Revisa las existencias y la fecha del lote."); }
        });
    }

    private void bitacora(NegocioLocal.Lote lote) {
        LinearLayout cuerpo=cuerpo();
        texto(cuerpo,"Entrada · "+lote.fecha+" · "+lote.inicial+" unidades");
        for(NegocioLocal.Salida s:NegocioLocal.salidas(host,lote))
            texto(cuerpo,"Salida · "+s.fecha+" · "+s.unidades+" unidades");
        mostrar("Últimas 30 salidas del lote",cuerpo);
    }

    private void equilibrio() {
        LinearLayout cuerpo=cuerpo();
        EditText fijo=campo(cuerpo,"Costes fijos en COP",numero());
        EditText precio=campo(cuerpo,"Precio por unidad en COP",numero());
        EditText variable=campo(cuerpo,"Coste variable por unidad en COP",numero());
        TextView salida=texto(cuerpo,"Estimación con tus datos; no registra movimientos.");
        formulario("Punto de equilibrio",cuerpo,"Calcular",d->{
            Long f=centavos(fijo,true),p=centavos(precio,false),v=centavos(variable,true);
            if(f==null || p==null || v==null) return;
            try { salida.setText(CalculosNegocio.equilibrio(f,p,v)+" unidad(es) para cubrir tus costes fijos."); }
            catch(IllegalArgumentException e) { precio.setError(e.getMessage()); }
        });
    }

    private void recorrido() {
        LinearLayout cuerpo=cuerpo();
        EditText distancia=campo(cuerpo,"Distancia manual en km",numero());
        EditText tasa=campo(cuerpo,"Coste por km en COP",numero());
        EditText nota=campo(cuerpo,"Referencia del recorrido (opcional)",InputType.TYPE_CLASS_TEXT);
        TextView salida=texto(cuerpo,"Sin GPS ni permisos de ubicación. No registra movimientos de dinero.");
        boton(cuerpo,"Calcular",()->{
            Long km=centavos(distancia,true), tarifa=centavos(tasa,true);
            if(km==null || tarifa==null) return;
            salida.setText("Coste estimado · "+monto(CalculosNegocio.costoRuta(km,tarifa)));
        });
        boton(cuerpo,"Ver recorridos anotados",this::historialRecorridos);
        formulario("Coste de un recorrido",cuerpo,"Guardar nota",d->{
            Long km=centavos(distancia,false), tarifa=centavos(tasa,true);
            if(km==null || tarifa==null) return;
            if(nota.length()>100) { nota.setError("Usa hasta 100 caracteres"); return; }
            try {
                NegocioLocal.guardarRecorrido(host,nota.getText().toString(),km,tarifa);
                d.dismiss(); historialRecorridos();
            } catch(SQLiteException error) { aviso("No se pudo anotar el recorrido."); }
        });
    }

    private void historialRecorridos() {
        LinearLayout cuerpo=cuerpo();
        ArrayList<NegocioLocal.Recorrido> lista=NegocioLocal.recorridos(host);
        if(lista.isEmpty()) texto(cuerpo,"No has anotado recorridos.");
        for(NegocioLocal.Recorrido r:lista)
            texto(cuerpo,r.fecha+" · "+r.nota+" · "+BigDecimal.valueOf(r.centesimasKm,2).stripTrailingZeros().toPlainString()
                +" km · "+monto(CalculosNegocio.costoRuta(r.centesimasKm,r.tarifa)));
        mostrar("Últimos 30 recorridos",cuerpo);
    }

    private void ventas() {
        LinearLayout cuerpo=cuerpo();
        texto(cuerpo,"Una venta por cobrar no cambia tu saldo. Vincula un ingreso que ya esté confirmado.");
        AlertDialog ventana=mostrar("Ventas por cobrar",cuerpo);
        boton(cuerpo,"Registrar venta sin cobrar",()->nuevaVenta(ventana));
        for(NegocioLocal.Venta venta:NegocioLocal.ventas(host)) boton(cuerpo,
            venta.referencia+" · "+venta.fecha+" · "+monto(venta.total),()->detalleVenta(venta));
    }

    private void nuevaVenta(AlertDialog anterior) {
        LinearLayout cuerpo=cuerpo();
        EditText ref=campo(cuerpo,"Referencia de la venta",InputType.TYPE_CLASS_TEXT);
        EditText valor=campo(cuerpo,"Monto pactado en COP",numero());
        final LocalDate hoy=LocalDate.now(Registro.BOGOTA);
        LocalDate[] fecha={hoy};
        Button selector=new Button(host);
        selector.setText("Fecha · "+hoy);
        selector.setOnClickListener(v->{
            DatePickerDialog fechaDialogo=new DatePickerDialog(host,(d,y,m,dia)->{
                fecha[0]=LocalDate.of(y,m+1,dia); selector.setText("Fecha · "+fecha[0]);
            },fecha[0].getYear(),fecha[0].getMonthValue()-1,fecha[0].getDayOfMonth());
            fechaDialogo.show();
        });
        cuerpo.addView(selector);
        formulario("Registrar venta por cobrar",cuerpo,"Guardar",v->{
            if(!validaTexto(ref,100)) return;
            Long total=centavos(valor,false); if(total==null) return;
            if(fecha[0].isAfter(hoy)) { aviso("La fecha de la venta no puede ser futura."); return; }
            try {
                NegocioLocal.crearVenta(host,ref.getText().toString(),fecha[0],total);
                v.dismiss(); anterior.dismiss(); ventas();
            } catch(SQLiteException e) { aviso("No se pudo guardar la venta."); }
        });
    }

    private void detalleVenta(NegocioLocal.Venta venta) {
        LinearLayout cuerpo=cuerpo();
        ArrayList<NegocioLocal.Vinculo> cobros=NegocioLocal.cobros(host,venta);
        long recibido=0;
        for(NegocioLocal.Vinculo v:cobros) if(v.vigente) recibido+=v.monto;
        texto(cuerpo,"Monto pactado · "+monto(venta.total));
        texto(cuerpo,"Recibido y vinculado · "+monto(recibido));
        texto(cuerpo,"Por cobrar · "+monto(Math.max(0,venta.total-recibido)));
        texto(cuerpo,"Cuenta solo ingresos COP registrados como recibidos en una cuenta o en caja.");
        AlertDialog ventana=mostrar("Venta · "+venta.referencia,cuerpo);
        boton(cuerpo,"Vincular un cobro registrado",()->eligeMovimiento(null,venta,ventana));
        mostrarVinculos(cuerpo,cobros,v->confirmarQuitar(()->{
            NegocioLocal.quitarCobro(host,venta,v); ventana.dismiss(); detalleVenta(venta);
        }));
    }

    private void eligeMovimiento(NegocioLocal.Producto p, NegocioLocal.Venta venta, AlertDialog anterior) {
        ArrayList<NegocioLocal.MovimientoNegocio> lista=NegocioLocal.movimientos(host,venta);
        if(lista.isEmpty()) { aviso("No hay movimientos COP confirmados aptos para vincular."); return; }
        String[] opciones=new String[lista.size()];
        for(int i=0;i<lista.size();i++) {
            NegocioLocal.MovimientoNegocio m=lista.get(i);
            opciones[i]=etiqueta(m.fecha,m.tipo,m.motivo,m.monto);
        }
        dialogo.get().setTitle("Movimientos aptos · hasta 200 recientes").setItems(opciones,
            (d,i)->editarVinculo(p,venta,lista.get(i),anterior)).setNegativeButton("Cancelar",null).show();
    }

    private void editarVinculo(NegocioLocal.Producto p, NegocioLocal.Venta venta,
                                NegocioLocal.MovimientoNegocio m, AlertDialog anterior) {
        LinearLayout cuerpo=cuerpo();
        texto(cuerpo,etiqueta(m.fecha,m.tipo,m.motivo,m.monto));
        texto(cuerpo,"Este importe reemplaza cualquier vínculo previo de este movimiento a este registro.");
        EditText valor=campo(cuerpo,"Importe que quieres vincular COP",numero());
        formulario("Vincular movimiento existente",cuerpo,"Vincular",d->{
            Long parte=centavos(valor,false);
            if(parte==null) return;
            if(parte>m.monto) { valor.setError("Supera el total del movimiento"); return; }
            try {
                if(venta==null) NegocioLocal.asignarMargen(host,p,m,parte);
                else NegocioLocal.vincularCobro(host,venta,m,parte);
                d.dismiss(); anterior.dismiss();
                if(venta==null) margen(p); else detalleVenta(venta);
            } catch(SQLiteException|IllegalArgumentException e) {
                valor.setError("El monto supera el saldo asignable o el movimiento ya no está disponible.");
            }
        });
    }

    private void mostrarVinculos(LinearLayout cuerpo, ArrayList<NegocioLocal.Vinculo> lista,
                                Consumer<NegocioLocal.Vinculo> quitar) {
        for(NegocioLocal.Vinculo v:lista) {
            texto(cuerpo,etiqueta(v.fecha,v.tipo,v.motivo,v.monto)
                +(v.vigente?"":" · No se computa: revisa el movimiento original"));
            boton(cuerpo,"Quitar vínculo · "+v.fecha,()->quitar.accept(v));
        }
    }

    private void confirmarQuitar(Runnable borrar) {
        dialogo.get().setTitle("¿Quitar el vínculo?")
            .setMessage("El movimiento original se conserva intacto.")
            .setNegativeButton("Cancelar",null).setPositiveButton("Quitar",(d,w)->borrar.run()).show();
    }

    private String etiqueta(String fecha,String tipo,String motivo,long cent) {
        return fecha+" · "+tipo+" · "+(motivo==null?"Sin motivo":motivo)+" · "+monto(cent);
    }
    private int numero() { return InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_FLAG_DECIMAL; }
    private String monto(long cent) { return mostrarMonto.apply(BigDecimal.valueOf(cent,2)); }
    private String monto(BigInteger cent) { return mostrarMonto.apply(new BigDecimal(cent,2)); }
    private void aviso(String mensaje) { dialogo.get().setMessage(mensaje).setPositiveButton("Cerrar",null).show(); }

    private LinearLayout cuerpo() {
        LinearLayout c=new LinearLayout(host); c.setOrientation(LinearLayout.VERTICAL);
        int pad=Math.round(20*host.getResources().getDisplayMetrics().density);
        c.setPadding(pad,0,pad,pad); return c;
    }
    private ScrollView scroll(LinearLayout contenido) {
        ScrollView s=new ScrollView(host); s.addView(contenido); return s;
    }
    private AlertDialog mostrar(String titulo,LinearLayout contenido) {
        return dialogo.get().setTitle(titulo).setView(scroll(contenido)).setNegativeButton("Cerrar",null).show();
    }
    private void formulario(String titulo,LinearLayout contenido,String guardar,Consumer<AlertDialog> aceptar) {
        AlertDialog v=dialogo.get().setTitle(titulo).setView(scroll(contenido)).setNegativeButton("Cerrar",null)
            .setPositiveButton(guardar,null).show();
        v.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(x->aceptar.accept(v));
    }
    private TextView texto(LinearLayout c,String informacion) {
        TextView t=new TextView(host); t.setText(informacion); t.setTextSize(16); c.addView(t); return t;
    }
    private EditText campo(LinearLayout c,String descripcion,int tipo) {
        EditText v=new EditText(host); v.setHint(descripcion); v.setInputType(tipo); v.setSingleLine(); c.addView(v); return v;
    }
    private void boton(LinearLayout c,String titulo,Runnable accion) {
        Button b=new Button(host); b.setText(titulo); b.setOnClickListener(v->accion.run()); c.addView(b);
    }
    private static boolean validaTexto(EditText campo,int maximo) {
        int n=campo.getText().toString().trim().length();
        if(n>=1 && n<=maximo) return true;
        campo.setError("Usa entre 1 y "+maximo+" caracteres"); return false;
    }
    private static Long centavos(EditText campo,boolean cero) {
        String v=campo.getText().toString().trim().replace(',','.');
        if(v.matches("[0-9]{1,12}([.][0-9]{1,2})?")) {
            long n=new BigDecimal(v).movePointRight(2).longValueExact();
            if(cero || n>0) return n;
        }
        campo.setError("Escribe un valor válido (hasta dos decimales)"); return null;
    }
    private static Long unidades(EditText campo) {
        String s=campo.getText().toString().trim();
        if(s.matches("[1-9][0-9]{0,6}")) {
            long n=Long.parseLong(s); if(n<=1_000_000L) return n;
        }
        campo.setError("Escribe entre 1 y 1.000.000 unidades"); return null;
    }
}
