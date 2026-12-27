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
            "Coste de un recorrido","Ventas por cobrar","Precio, comisiones y utilidad","Comprobantes internos"
        }, (d,i)->{
            switch(i) {
                case 0: elegirProducto(this::margen); break;
                case 1: elegirProducto(this::inventario); break;
                case 2: equilibrio(); break;
                case 3: recorrido(); break;
                case 4: ventas(); break;
                case 5: simuladorVenta(); break;
                default: comprobantes();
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

    private void simuladorVenta() {
        LinearLayout cuerpo=cuerpo();
        texto(cuerpo,"Simula una venta con la tarifa de tu datáfono o medio de pago. Introduce la tasa efectiva que te cobra tu proveedor; no se consulta ni se presume una tarifa. No crea movimientos.");
        EditText precio=campoVenta(cuerpo,"Precio anunciado · COP","Ej. 100000");
        EditText descuento=campoVenta(cuerpo,"Descuento en pesos · COP","0");
        descuento.setText("0");
        EditText costo=campoVenta(cuerpo,"Coste variable del producto · COP","Ej. 60000");
        EditText tasa=campoVenta(cuerpo,"Comisión efectiva · %","Ej. 1,50");
        EditText fijo=campoVenta(cuerpo,"Cargo fijo por venta · COP","0");
        fijo.setText("0");
        EditText meta=campoVenta(cuerpo,"Utilidad que deseas ganar · COP","Ej. 30000");
        TextView salida=texto(cuerpo,"Completa los datos y elige un cálculo.");
        salida.setAccessibilityLiveRegion(android.view.View.ACCESSIBILITY_LIVE_REGION_POLITE);
        for (EditText entrada:new EditText[]{precio,descuento,costo,tasa,fijo,meta})
            entrada.addTextChangedListener(new android.text.TextWatcher() {
                public void beforeTextChanged(CharSequence s,int start,int count,int after) {}
                public void onTextChanged(CharSequence s,int start,int before,int count) {
                    salida.setText("Cambiaste los datos. Vuelve a calcular.");
                }
                public void afterTextChanged(android.text.Editable s) {}
            });
        boton(cuerpo,"Estimar cobro y margen",()->{
            Long p=centavos(precio,false), d=centavos(descuento,true), c=centavos(costo,true);
            Long t=centavos(tasa,true), f=centavos(fijo,true);
            if(p==null || d==null || c==null || t==null || f==null) return;
            try {
                CalculosNegocio.VentaEstimada v=CalculosNegocio.estimarVenta(p,d,c,t,f);
                salida.setText("Cobrado al comprador · "+monto(v.cobrado)
                    +"\nComisión total estimada · "+monto(v.comision)
                    +"\nNeto estimado después de comisiones · "+monto(v.neto)
                    +"\nUtilidad estimada · "+monto(v.utilidad)
                    +"\nMargen sobre el cobro · "+(v.margen==null?"No aplica":v.margen.toPlainString()+" %")
                    +(v.utilidad.signum()<0?"\nAdvertencia: venderías con pérdida.":"")
                    +"\nCalculado con los datos ingresados, no es una liquidación de tu entidad.");
            } catch(IllegalArgumentException e) { salida.setText(e.getMessage()); }
        });
        boton(cuerpo,"Calcular precio mínimo para mi objetivo",()->{
            Long c=centavos(costo,true), t=centavos(tasa,true), f=centavos(fijo,true), m=centavos(meta,true);
            if(c==null || t==null || f==null || m==null) return;
            try {
                BigInteger minimo=CalculosNegocio.precioMinimo(c,m,t,f);
                salida.setText("Cobro mínimo después de cualquier descuento · "+monto(minimo)
                    +"\nObjetivo de utilidad por venta: "+monto(m)
                    +"\nAntes de impuestos adicionales, otros gastos no ingresados o cambios de tarifa.");
            } catch(IllegalArgumentException e) { salida.setText(e.getMessage()); }
        });
        mostrar("Precio, comisiones y utilidad",cuerpo);
    }

    private EditText campoVenta(LinearLayout cuerpo,String etiqueta,String ejemplo) {
        TextView rotulo=texto(cuerpo,etiqueta);
        EditText entrada=campo(cuerpo,ejemplo,numero());
        entrada.setId(android.view.View.generateViewId());
        rotulo.setLabelFor(entrada.getId());
        return entrada;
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

    private boolean modoDiscreto() {
        return host.getSharedPreferences("privacidad_visual",Activity.MODE_PRIVATE).getBoolean("ocultar_montos",false);
    }

    private void comprobantes() {
        if(!NegocioLocal.hayComprobantes(host)) {
            aviso("Los comprobantes requieren una actualización de la base local."); return;
        }
        if(modoDiscreto()) {
            aviso("Desactiva el modo discreto para revisar o compartir nombres y valores de comprobantes."); return;
        }
        LinearLayout cuerpo=cuerpo();
        texto(cuerpo,"Comprobantes internos de ventas entregadas y servicios prestados. No son facturas electrónicas de la DIAN ni generan impuestos automáticamente.");
        texto(cuerpo,"Los nombres de clientes se guardan en este teléfono; comparte solo con quien corresponda.");
        AlertDialog ventana=mostrar("Comprobantes internos · últimos 100",cuerpo);
        boton(cuerpo,"Nueva venta o servicio",()->{ventana.dismiss(); nuevoComprobante();});
        if(NegocioLocal.hayPedidos(host))boton(cuerpo,"Pedidos de varios productos y servicios",()->{
            ventana.dismiss();new PedidoReviewUi(host,dialogo,mostrarMonto).abrir();
        });
        for(NegocioLocal.Comprobante c:NegocioLocal.comprobantes(host))
            boton(cuerpo,c.codigo()+" · "+c.fecha+" · "+c.cliente+" · "+monto(c.total),
                ()->{ventana.dismiss(); detalleComprobante(c);});
    }

    private void nuevoComprobante() {
        if(modoDiscreto()) {aviso("Desactiva el modo discreto para registrar un comprobante.");return;}
        dialogo.get().setTitle("¿Qué vendiste?")
            .setMessage("Registra productos entregados o servicios ya prestados. Una venta de producto descontará sus unidades del lote.")
            .setNegativeButton("Cancelar",null)
            .setNeutralButton("Servicio",(d,w)->formularioComprobante(null,null))
            .setPositiveButton("Producto",(d,w)->elegirProducto(this::loteComprobante)).show();
    }

    private void loteComprobante(NegocioLocal.Producto producto) {
        ArrayList<NegocioLocal.Lote> disponibles=new ArrayList<>();
        for(NegocioLocal.Lote l:NegocioLocal.lotes(host,producto)) if(l.saldo>0) disponibles.add(l);
        if(disponibles.isEmpty()) {
            dialogo.get().setTitle("Sin unidades disponibles").setMessage("Registra las existencias de "+producto.nombre+" antes de descontar la venta.")
                .setNegativeButton("Cancelar",null).setPositiveButton("Inventario",(d,w)->inventario(producto)).show();
            return;
        }
        String[] opciones=new String[disponibles.size()];
        for(int j=0;j<opciones.length;j++) {
            NegocioLocal.Lote l=disponibles.get(j);
            opciones[j]=l.fecha+" · "+l.nota+" · "+l.saldo+" disponibles";
        }
        dialogo.get().setTitle("Elige el lote de "+producto.nombre).setItems(opciones,
            (d,j)->formularioComprobante(producto,disponibles.get(j))).setNegativeButton("Cancelar",null).show();
    }

    private void formularioComprobante(NegocioLocal.Producto producto,NegocioLocal.Lote lote) {
        final String token=java.util.UUID.randomUUID().toString();
        LinearLayout cuerpo=cuerpo();
        texto(cuerpo,"Fecha de registro: "+NegocioLocal.dia()+" · COP");
        texto(cuerpo,lote==null?"Servicio sin descuento de inventario":
            "Producto: "+producto.nombre+" · lote "+lote.fecha+" · "+lote.saldo+" disponibles");
        texto(cuerpo,"No escribas documentos de identidad, claves ni otros datos innecesarios.");
        texto(cuerpo,"Cliente (nombre)");
        EditText cliente=campo(cuerpo,"Nombre del comprador",InputType.TYPE_CLASS_TEXT);
        texto(cuerpo,"Concepto");
        EditText concepto=campo(cuerpo,lote==null?"Ej. Suscripción Spotify":"Detalle del producto",InputType.TYPE_CLASS_TEXT);
        if(producto!=null) concepto.setText(producto.nombre);
        texto(cuerpo,"Cantidad entregada o servicios prestados");
        EditText cantidad=campo(cuerpo,"1",InputType.TYPE_CLASS_NUMBER); cantidad.setText("1");
        EditText precio=campoVenta(cuerpo,"Precio unitario cobrado o acordado · COP","Ej. 10000");
        EditText abono=campoVenta(cuerpo,"Dinero recibido ahora · COP (vacío si cobraste el total)","Opcional: importe parcial");
        texto(cuerpo,"Cuenta que recibió el pago (si es cobrado)");
        ArrayList<Registro.Opcion> cuentas=new ArrayList<>();
        cuentas.add(new Registro.Opcion("","Selecciona una cuenta"));
        for(Registro.Opcion opcion:Registro.cuentas(host))
            if(CatalogoLocal.COP.equals(opcion.moneda) && !CatalogoLocal.esCredito(host,opcion.id)) cuentas.add(opcion);
        android.widget.ArrayAdapter<Registro.Opcion> adaptador=new android.widget.ArrayAdapter<>(host,
            android.R.layout.simple_spinner_item,cuentas);
        adaptador.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        android.widget.Spinner cuenta=new android.widget.Spinner(host);
        cuenta.setAdapter(adaptador); cuerpo.addView(cuenta);
        texto(cuerpo,"Si recibiste dinero y ya registraste su ingreso (incluido un aviso bancario confirmado), vincúlalo. Si todavía hay un aviso pendiente, revísalo antes de crear un ingreso nuevo.");
        texto(cuerpo,"Solo registra como cobrado si recibiste el dinero. Mi Dinero no hace transferencias.");
        AlertDialog formulario=mostrar("Nuevo comprobante interno",cuerpo);
        Consumer<String> preparar=modo->{
            if(!validaTexto(cliente,80) || !validaTexto(concepto,90)) return;
            Long u=unidades(cantidad),p=centavos(precio,false);
            if(u==null || p==null) return;
            if(lote!=null && u>lote.saldo) {cantidad.setError("Supera las unidades del lote");return;}
            long total, importe;
            String nombre, detalle;
            try {
                total=ComprobanteVenta.total(u,p);
                if("pendiente".equals(modo)) importe=0;
                else if(abono.getText().toString().trim().isEmpty()) importe=total;
                else {
                    Long parcial=centavos(abono,false); if(parcial==null)return; importe=parcial;
                }
                ComprobanteVenta.pago(importe,total,modo);
                nombre=ComprobanteVenta.texto(cliente.getText().toString(),80,"el nombre del cliente");
                detalle=ComprobanteVenta.texto(concepto.getText().toString(),90,"el producto o servicio");
            } catch(IllegalArgumentException error) {aviso(error.getMessage());return;}
            Registro.Opcion destino=(Registro.Opcion)cuenta.getSelectedItem();
            if(!"pendiente".equals(modo) && (destino==null || destino.id.isEmpty())) {
                aviso("Selecciona una cuenta activa en COP donde recibiste el dinero."); return;
            }
            if("existente".equals(modo)) {
                ArrayList<NegocioLocal.MovimientoNegocio> candidatos=NegocioLocal.ingresosCoincidentes(
                    Registro.db(host),destino.id,importe,NegocioLocal.dia());
                if(candidatos.isEmpty()) {
                    aviso("No hay ingresos confirmados de hoy con el mismo importe recibido, cuenta y sin vínculo. Revisa tus movimientos o registra uno nuevo si corresponde.");return;
                }
                String[] rotulos=new String[candidatos.size()];
                for(int j=0;j<rotulos.length;j++) {
                    NegocioLocal.MovimientoNegocio mov=candidatos.get(j);
                    rotulos[j]=etiqueta(mov.fecha,mov.tipo,mov.motivo,mov.monto);
                }
                dialogo.get().setTitle("Elige el ingreso ya recibido").setItems(rotulos,(d,j)->
                    confirmarComprobante(formulario,token,nombre,detalle,lote,u,p,total,importe,modo,destino,candidatos.get(j).id))
                    .setNegativeButton("Cancelar",null).show();
            } else confirmarComprobante(formulario,token,nombre,detalle,lote,u,p,total,importe,modo,destino,null);
        };
        boton(cuerpo,"Registrar cobrado · nuevo ingreso",()->preparar.accept("nuevo"));
        boton(cuerpo,"Vincular ingreso que ya existe",()->preparar.accept("existente"));
        boton(cuerpo,"Registrar pendiente de cobrar",()->preparar.accept("pendiente"));
    }

    private void confirmarComprobante(AlertDialog formulario,String token,String cliente,String concepto,
            NegocioLocal.Lote lote,long cantidad,long precio,long total,long importe,String modo,Registro.Opcion cuenta,String existente) {
        if(modoDiscreto()) return;
        String entrega=lote==null?"No cambia inventario.":"Descuenta "+cantidad+" unidad(es) del lote.";
        String cobro="pendiente".equals(modo)?"Queda por cobrar, sin ingreso en el saldo.":
            ("existente".equals(modo)?"Vinculará el ingreso existente, sin crear otro.":"Registrará un ingreso confirmado de "+monto(importe)+" en "+cuenta.nombre+".");
        if(importe>0 && importe<total) cobro+="\nAbono recibido: "+monto(importe)+"; pendiente: "+monto(total-importe)+".";
        dialogo.get().setTitle("¿Confirmar comprobante interno?")
            .setMessage(cliente+" · "+concepto+"\n"+cantidad+" × "+monto(precio)+" = "+monto(total)
                +"\n"+entrega+"\n"+cobro+"\nNo es una factura fiscal ni una transferencia.")
            .setNegativeButton("Volver",null).setPositiveButton("Confirmar",(d,w)->{
                if(modoDiscreto()) return;
                try {
                    NegocioLocal.Comprobante c=Registro.guardarComprobanteVenta(host,token,cliente,concepto,
                        lote==null?null:lote.id,cantidad,precio,importe,modo,cuenta==null?null:cuenta.id,existente);
                    formulario.dismiss(); detalleComprobante(c);
                } catch(IllegalArgumentException | IllegalStateException error) {aviso(error.getMessage());}
                  catch(SQLiteException error) {aviso("No se registró la venta. Revisa que el lote conserve suficientes unidades y que el pago siga disponible.");}
            }).show();
    }

    private BigInteger recibidoComprobante(NegocioLocal.Comprobante c) {
        NegocioLocal.Venta venta=NegocioLocal.venta(host,c.ventaId);
        BigInteger recibido=BigInteger.ZERO;
        if(venta!=null) for(NegocioLocal.Vinculo v:NegocioLocal.cobros(host,venta))
            if(v.vigente) recibido=recibido.add(BigInteger.valueOf(v.monto));
        return recibido;
    }

    private void registrarAbono(NegocioLocal.Comprobante c) {
        if(modoDiscreto()) return;
        final String token=java.util.UUID.randomUUID().toString();
        BigInteger saldo=BigInteger.valueOf(c.total).subtract(recibidoComprobante(c)).max(BigInteger.ZERO);
        if(saldo.signum()==0) {aviso("No hay saldo pendiente de este comprobante.");return;}
        LinearLayout cuerpo=cuerpo();
        texto(cuerpo,"Pendiente actual · "+monto(saldo)+" COP");
        texto(cuerpo,"Registra solo dinero realmente recibido. Si el ingreso ya existe, vincúlalo; no se mueve dinero por esta aplicación.");
        EditText importe=campoVenta(cuerpo,"Abono recibido · COP","Ej. 5000");
        texto(cuerpo,"Cuenta que recibió el abono");
        ArrayList<Registro.Opcion> cuentas=new ArrayList<>();
        cuentas.add(new Registro.Opcion("","Selecciona una cuenta"));
        for(Registro.Opcion opcion:Registro.cuentas(host))
            if(CatalogoLocal.COP.equals(opcion.moneda) && !CatalogoLocal.esCredito(host,opcion.id)) cuentas.add(opcion);
        android.widget.ArrayAdapter<Registro.Opcion> adaptador=new android.widget.ArrayAdapter<>(host,
            android.R.layout.simple_spinner_item,cuentas);
        adaptador.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        android.widget.Spinner cuenta=new android.widget.Spinner(host);
        cuenta.setAdapter(adaptador); cuerpo.addView(cuenta);
        AlertDialog formulario=mostrar("Registrar abono · "+c.codigo(),cuerpo);
        Consumer<String> preparar=modo->{
            Long p=centavos(importe,false);
            if(p==null) return;
            if(BigInteger.valueOf(p).compareTo(saldo)>0) {importe.setError("Supera el saldo pendiente");return;}
            Registro.Opcion destino=(Registro.Opcion)cuenta.getSelectedItem();
            if(destino==null || destino.id.isEmpty()) {aviso("Selecciona la cuenta que recibió el abono.");return;}
            if("existente".equals(modo)) {
                ArrayList<NegocioLocal.MovimientoNegocio> candidatos=NegocioLocal.ingresosCoincidentes(
                    Registro.db(host),destino.id,p,NegocioLocal.dia());
                if(candidatos.isEmpty()) {aviso("No hay ingreso confirmado de hoy con ese importe y cuenta, sin vincular.");return;}
                String[] opciones=new String[candidatos.size()];
                for(int j=0;j<opciones.length;j++) {
                    NegocioLocal.MovimientoNegocio m=candidatos.get(j);
                    opciones[j]=etiqueta(m.fecha,m.tipo,m.motivo,m.monto);
                }
                dialogo.get().setTitle("Vincular abono existente").setItems(opciones,(d,j)->
                    confirmarAbono(formulario,c,token,p,modo,destino,candidatos.get(j).id))
                    .setNegativeButton("Cancelar",null).show();
            } else confirmarAbono(formulario,c,token,p,modo,destino,null);
        };
        boton(cuerpo,"Crear ingreso confirmado del abono",()->preparar.accept("nuevo"));
        boton(cuerpo,"Vincular abono que ya existe",()->preparar.accept("existente"));
    }

    private void confirmarAbono(AlertDialog formulario,NegocioLocal.Comprobante c,String token,
            long importe,String modo,Registro.Opcion destino,String existente) {
        if(modoDiscreto()) return;
        dialogo.get().setTitle("¿Confirmas que recibiste el abono?")
            .setMessage(monto(importe)+" en "+destino.nombre
                +("existente".equals(modo)?"\nSolo vinculará el ingreso existente.":"\nCreará un único ingreso confirmado de este abono.")
                +"\nNo cambia el inventario ni realiza una transferencia.")
            .setNegativeButton("Volver",null).setPositiveButton("Confirmar",(d,w)->{
                if(modoDiscreto()) return;
                try {
                    NegocioLocal.Comprobante actualizado=Registro.guardarAbonoComprobante(host,token,c.ventaId,
                        importe,modo,destino.id,existente);
                    formulario.dismiss(); detalleComprobante(actualizado);
                } catch(IllegalArgumentException | IllegalStateException error) {aviso(error.getMessage());}
                  catch(SQLiteException error) {aviso("No se anotó el abono. Revisa los cobros vinculados y el saldo pendiente antes de repetir.");}
            }).show();
    }

    private String resumenComprobante(NegocioLocal.Comprobante c) {
        BigInteger recibido=recibidoComprobante(c);
        BigInteger total=BigInteger.valueOf(c.total);
        BigInteger pendiente=total.subtract(recibido).max(BigInteger.ZERO);
        String estado=pendiente.signum()==0?"Cobro registrado":(recibido.signum()>0?"Cobrado parcialmente":"Pendiente o cobro no verificable actualmente");
        return "MI DINERO · COMPROBANTE INTERNO "+c.codigo()+"\n"
            +"Identificador interno: "+c.token+"\nFecha: "+c.fecha+"\nCliente: "+c.cliente+"\n"
            +("producto".equals(c.clase)?"Producto: ":"Servicio: ")+c.concepto+"\n"
            +"Cantidad: "+c.cantidad+"\nPrecio unitario: "+monto(c.precio)+" COP\nTOTAL: "+monto(c.total)+" COP\n"
            +"Cobro local vigente: "+monto(recibido)+"\nPendiente: "+monto(pendiente)+"\n"+estado+"\n"
            +"Comprobante de registro interno, no factura electrónica DIAN, no comprobante bancario.";
    }

    private void detalleComprobante(NegocioLocal.Comprobante c) {
        if(modoDiscreto()) {aviso("Desactiva el modo discreto para ver datos del comprobante.");return;}
        LinearLayout cuerpo=cuerpo();
        texto(cuerpo,resumenComprobante(c));
        AlertDialog ventana=mostrar("Comprobante "+c.codigo(),cuerpo);
        if(recibidoComprobante(c).compareTo(BigInteger.valueOf(c.total))<0)
            boton(cuerpo,"Registrar abono recibido",()->{ventana.dismiss(); registrarAbono(c);});
        boton(cuerpo,"Ver cobros vinculados",()->{
            NegocioLocal.Venta venta=NegocioLocal.venta(host,c.ventaId);
            if(venta!=null) {ventana.dismiss(); detalleVenta(venta);}
        });
        boton(cuerpo,"Compartir texto del comprobante",()->{
            if(modoDiscreto()) return;
            dialogo.get().setTitle("Compartir datos de esta venta")
                .setMessage("El texto contiene el nombre del cliente, el detalle y los importes. Elige personalmente la aplicación y el destinatario.")
                .setNegativeButton("Cancelar",null).setPositiveButton("Continuar",(d,w)->{
                    if(modoDiscreto()) return;
                    android.content.Intent intento=new android.content.Intent(android.content.Intent.ACTION_SEND);
                    intento.setType("text/plain"); intento.putExtra(android.content.Intent.EXTRA_TEXT,resumenComprobante(c));
                    try {host.startActivity(android.content.Intent.createChooser(intento,"Compartir comprobante"));}
                    catch(android.content.ActivityNotFoundException error) {aviso("No hay una aplicación disponible para compartir.");}
                }).show();
        });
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
        if(NegocioLocal.hayPedidos(host)){
            NegocioLocal.Pedido pedido=NegocioLocal.pedidoVenta(Registro.db(host),venta.id);
            if(pedido!=null){new PedidoReviewUi(host,dialogo,mostrarMonto).detalle(pedido);return;}
        }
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
