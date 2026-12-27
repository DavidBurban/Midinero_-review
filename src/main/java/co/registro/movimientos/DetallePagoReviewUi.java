package co.registro.movimientos;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.res.ColorStateList;
import android.text.InputFilter;
import android.text.InputType;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Locale;
import java.util.function.BiFunction;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

final class DetallePagoReviewUi {
    private static final Locale CO = new Locale("es", "CO");
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("d MMM uuuu", CO);
    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("d MMM uuuu · HH:mm", CO);
    private static final int NUMERO = InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL;
    private final Activity app;
    private final Supplier<AlertDialog.Builder> fabrica;
    private final BiFunction<Long,String,String> mostrarMonto;
    private final BooleanSupplier discreto;
    private final int tinta, acento, fondo;

    DetallePagoReviewUi(Activity app, Supplier<AlertDialog.Builder> fabrica, BiFunction<Long,String,String> mostrarMonto,
                        BooleanSupplier discreto, int tinta, int acento, int fondo) {
        this.app=app; this.fabrica=fabrica; this.mostrarMonto=mostrarMonto; this.discreto=discreto;
        this.tinta=tinta; this.acento=acento; this.fondo=fondo;
    }

    private AlertDialog.Builder dialogo(String titulo) { return fabrica.get().setTitle(titulo); }
    private int dp(int n) { return Math.round(n*app.getResources().getDisplayMetrics().density); }
    private String cop(long cent) { return mostrarMonto.apply(cent, "COP"); }
    private String fecha(LocalDate f) { return f.format(FECHA); }
    private LinearLayout campos() {
        LinearLayout c = new LinearLayout(app);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(dp(20), dp(10), dp(20), dp(12));
        return c;
    }

    private ScrollView envolver(LinearLayout c) {
        ScrollView s = new ScrollView(app);
        s.addView(c);
        return s;
    }

    private void texto(LinearLayout c, String s) {
        TextView t = new TextView(app);
        t.setTextColor(tinta);
        t.setTextSize(15);
        t.setText(s);
        t.setPadding(0,dp(5),0,dp(6));
        c.addView(t);
    }

    private void accion(LinearLayout c, String s, Runnable r) {
        Button b = new Button(app);
        b.setAllCaps(false);
        b.setMinHeight(dp(48));
        b.setBackgroundTintList(ColorStateList.valueOf(fondo));
        b.setTextColor(tinta);
        b.setText(s);
        b.setOnClickListener(v -> seguro(r));
        c.addView(b,new LinearLayout.LayoutParams(-1,-2));
    }

    private EditText campo(LinearLayout c, String nombre, String valor, int tipo, int max) {
        TextView label = new TextView(app);
        label.setText(nombre);
        label.setTextColor(tinta);
        c.addView(label);
        EditText e = new EditText(app);
        e.setId(android.view.View.generateViewId());
        label.setLabelFor(e.getId());
        e.setTextColor(tinta);
        e.setBackgroundTintList(ColorStateList.valueOf(acento));
        e.setSingleLine();
        e.setInputType(tipo);
        e.setFilters(new InputFilter[]{new InputFilter.LengthFilter(max)});
        e.setText(valor);
        c.addView(e);
        return e;
    }

    private AlertDialog formulario(String titulo, LinearLayout c) {
        return dialogo(titulo).setView(envolver(c)).setNegativeButton("Cancelar", null)
            .setPositiveButton("Guardar", null).show();
    }

    private static String entrada(EditText e) { return e.getText().toString().trim(); }
    private static String editable(Long cent) {
        return cent == null ? "" : BigDecimal.valueOf(cent,2).stripTrailingZeros().toPlainString();
    }

    private static Long valor(EditText e, boolean opcional) {
        String s = entrada(e).replace(',', '.');
        if (s.isEmpty() && opcional) return null;
        if (!s.matches("[0-9]{1,12}(\\.[0-9]{1,2})?"))
            throw new IllegalArgumentException("Escribe un importe válido en pesos, sin separadores de miles.");
        return new BigDecimal(s).movePointRight(2).longValueExact();
    }

    private void seguro(Runnable r) {
        if (!CanalApp.esPruebas(app) || app.isFinishing() || app.isDestroyed()) return;
        if (discreto.getAsBoolean()) {
            dialogo("Modo discreto").setMessage("Desactívalo temporalmente para consultar o editar estos detalles.")
                .setPositiveButton("Cerrar",null).show();
            return;
        }
        try { r.run(); }
        catch (IllegalArgumentException e) {
            dialogo("Revisa el dato").setMessage(e.getMessage() == null ? "El valor no se pudo validar." : e.getMessage())
                .setPositiveButton("Cerrar",null).show();
        } catch (RuntimeException e) {
            dialogo("No se pudo completar").setMessage("Vuelve a abrir la ficha e inténtalo otra vez.")
                .setPositiveButton("Cerrar",null).show();
        }
    }

    void abrirGmf(String id) { seguro(() -> gmf(id)); }

    private void gmf(String id) {
        DetallePagoReviewLocal.HuellaGmf h = DetallePagoReviewLocal.huellaGmf(app,id);
        LinearLayout c = campos();
        if (h == null) texto(c,"No se encontró una huella de cálculo para este movimiento.");
        else {
            texto(c, "Fecha actual del movimiento: " + fecha(h.fechaMovimiento) + " · Año guardado del cálculo: " + h.anio);
            texto(c, "Se muestra lo guardado al registrar el cálculo. No se aplica la regla de hoy ni se verifica un cobro bancario.");
            String estado = "exento".equals(h.estado) ? "Exento" : "gravado".equals(h.estado) ? "Gravado" : "Por confirmar";
            texto(c, "Estado registrado: " + estado + (h.estimacion ? " · estimación" : ""));
            if (h.base != null) {
                String base = "exceso".equals(h.base) ? "Solo el exceso" : "debito".equals(h.base) ? "Débito"
                    : "exencion_especial".equals(h.base) ? "Exención especial" : h.base;
                texto(c,"Método de base guardado: "+base);
            }
            if (h.tarifa != null) texto(c,"Tarifa: "+h.tarifa+" por mil");
            if (h.uvt != null) texto(c,"Valor de UVT guardado: "+cop(h.uvt));
            if (h.tope != null) texto(c,"Tope guardado: "+cop(h.tope));
            if (h.acumulado != null) texto(c,"Acumulado previo: "+cop(h.acumulado));
            if (h.gravable != null) texto(c,"Base gravable: "+cop(h.gravable));
            if (h.impuesto != null) texto(c,"Cargo calculado: "+cop(h.impuesto));
            mostrarDato(c,"Fuente enlazada de la regla",h.fuenteRegla);
            mostrarDato(c,"Vigencia enlazada desde",h.desdeRegla);
            mostrarDato(c,"Vigencia enlazada hasta (exclusiva)",h.hastaRegla);
            mostrarDato(c,"Fuente enlazada de la UVT",h.fuenteUvt);
            if ((h.fuenteRegla == null || h.fuenteRegla.isEmpty()) && (h.fuenteUvt == null || h.fuenteUvt.isEmpty()))
                texto(c,"No quedó una fuente enlazada.");
        }
        dialogo("Detalle del 4×1000 guardado").setView(envolver(c)).setPositiveButton("Cerrar",null).show();
    }

    private void mostrarDato(LinearLayout c,String etiqueta,String s) {
        if (s != null && !s.isEmpty()) texto(c,etiqueta+": "+s);
    }

    void abrirCambio(String id, String moneda) { seguro(() -> cambio(id, moneda)); }

    private void cambio(String id, String moneda) {
        ArrayList<DetallePagoReviewLocal.Revision> historial = DetallePagoReviewLocal.historial(app,id);
        LinearLayout c = campos();
        texto(c, "Registro manual por operación. Las correcciones añaden una revisión; no cambian el movimiento ni los saldos.");
        if (historial.isEmpty()) texto(c,"Todavía no hay una tasa registrada. No se consultan tasas en internet.");
        for (int i = 0; i < historial.size(); i++) {
            DetallePagoReviewLocal.Revision r = historial.get(i);
            DetallePagoReview.Cambio cal = DetallePagoReview.cambio(r.centExtranjero,r.tasa,r.referencia,r.comision,r.ingreso);
            texto(c, (i == 0 ? "Vigente" : "Anterior") + " · "
                + Instant.ofEpochMilli(r.guardada).atZone(Registro.BOGOTA).format(HORA));
            texto(c, "Importe tomado al guardar: " + mostrarMonto.apply(r.centExtranjero,r.moneda)
                + "\nTasa: " + r.tasa.toPlainString() + " COP por " + r.moneda
                + "\nEquivalente con la tasa registrada: " + cop(cal.equivalenteCop));
            if (cal.referenciaCop != null) texto(c,"Equivalente de referencia: "+cop(cal.referenciaCop)
                + "\nDiferencia por la tasa, en costo: "+cop(cal.diferenciaCop));
            if (r.comision != null) texto(c,"Comisión adicional anotada: "+cop(r.comision));
            if (cal.costoTotalCop != null) texto(c,"Diferencia más comisión: "+cop(cal.costoTotalCop));
            mostrarDato(c,"Motivo de la corrección",r.cambioMotivo);
        }
        dialogo("Tasa de cambio y costos").setView(envolver(c)).setNegativeButton("Cerrar",null)
            .setPositiveButton(historial.isEmpty() ? "Anotar tasa" : "Corregir tasa",
                (d,w) -> seguro(() -> editarCambio(id,moneda,historial))).show();
    }

    private void editarCambio(String id,String moneda,ArrayList<DetallePagoReviewLocal.Revision> historial) {
        DetallePagoReviewLocal.Revision anterior = historial.isEmpty()?null:historial.get(0);
        LinearLayout c = campos();
        texto(c,"Indica pesos COP por una unidad de "+moneda+". La referencia y comisión son opcionales.");
        texto(c,"Incluye como comisión solo un cargo que no esté incorporado en la tasa. No se registra otro gasto.");
        EditText aplicada = campo(c,"Tasa aplicada",anterior == null?"":anterior.tasa.toPlainString(),NUMERO,16);
        EditText ref = campo(c,"Tasa de referencia (opcional)",anterior == null || anterior.referencia == null
            ?"":anterior.referencia.toPlainString(),NUMERO,16);
        EditText comision = campo(c,"Comisión adicional en COP (opcional)",anterior == null?"":editable(anterior.comision),NUMERO,15);
        EditText motivo = anterior == null ? null : campo(c,"Motivo de la corrección","",InputType.TYPE_CLASS_TEXT,100);
        AlertDialog d = formulario(anterior==null?"Anotar tasa":"Añadir una corrección",c);
        d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> seguro(() -> {
            BigDecimal tasa = DetallePagoReview.tasa(entrada(aplicada));
            BigDecimal referencia = entrada(ref).isEmpty()?null:DetallePagoReview.tasa(entrada(ref));
            Long adicional = valor(comision,true);
            String porQue = motivo==null?"":entrada(motivo);
            Runnable guardar = () -> seguro(() -> {
                DetallePagoReviewLocal.registrarCambio(app,id,tasa,referencia,adicional,porQue,historial.size());
                d.dismiss(); cambio(id,moneda);
            });
            if (anterior==null) guardar.run();
            else dialogo("¿Guardar como nueva revisión?").setMessage("La tasa anterior y el movimiento quedarán intactos.")
                .setNegativeButton("Cancelar",null).setPositiveButton("Guardar revisión",(x,y)->guardar.run()).show();
        }));
    }

    void abrirLaboral(YearMonth mes) { seguro(() -> laboral(mes)); }

    private void laboral(YearMonth mes) {
        LinearLayout c = campos();
        texto(c,"Tus anotaciones en COP. No se estiman obligaciones laborales, impuestos ni montos legales, ni se crean ingresos.");
        ArrayList<DetallePagoReviewLocal.Ficha> fichas = DetallePagoReviewLocal.fichas(app);
        AlertDialog d = dialogo("Nómina y prestaciones").setView(envolver(c)).setNegativeButton("Cerrar",null).show();
        accion(c,"Nueva ficha de nómina",()->{d.dismiss(); editarLaboral(null,false,mes);});
        accion(c,"Nueva ficha de prestaciones",()->{d.dismiss(); editarLaboral(null,true,mes);});
        if (fichas.isEmpty()) texto(c,"No hay fichas guardadas.");
        for (DetallePagoReviewLocal.Ficha f:fichas)
            accion(c,(f.beneficio?"Prestación · ":"Nómina · ")+f.titulo,()->{d.dismiss(); verLaboral(f,mes);});
    }

    private void editarLaboral(DetallePagoReviewLocal.Ficha f,boolean beneficio,YearMonth mes) {
        LinearLayout c = campos();
        EditText nombre = campo(c,"Concepto o periodo",f==null?"":f.titulo,InputType.TYPE_CLASS_TEXT,64);
        EditText bruto = campo(c,beneficio?"Importe esperado (COP)":"Devengado bruto (COP)",
            f==null?"":editable(f.bruto),NUMERO,15);
        EditText deduc = beneficio?null:campo(c,"Deducciones (COP; 0 si no aplica)",f==null?"0":editable(f.deducciones),NUMERO,15);
        boolean manual = beneficio && (f==null || f.recibo.isEmpty());
        EditText recib = manual?campo(c,"Importe recibido anotado (opcional)",
            f==null?"":editable(f.recibidoManual),NUMERO,15):null;
        if (!manual) texto(c,"Puedes comparar con un ingreso que ya esté confirmado después de guardar.");
        AlertDialog d = formulario(beneficio?"Prestación":"Nómina",c);
        d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> seguro(() -> {
            DetallePagoReviewLocal.Ficha nueva = DetallePagoReviewLocal.guardarFicha(app,f,beneficio,entrada(nombre),
                valor(bruto,false),deduc==null?0:valor(deduc,false),recib==null?null:valor(recib,true),
                f==null?"":f.recibo);
            d.dismiss(); verLaboral(nueva,mes);
        }));
    }

    private String etiquetaRecibo(DetallePagoReviewLocal.Recibo r) {
        return fecha(r.fecha) + " · " + (r.motivo.isEmpty()?"Sin motivo":r.motivo) + " · " + cop(r.cent);
    }

    private void verLaboral(DetallePagoReviewLocal.Ficha f,YearMonth mes) {
        LinearLayout c = campos();
        long esperado = DetallePagoReview.esperado(f.beneficio,f.bruto,f.deducciones);
        if (!f.beneficio) texto(c,"Devengado: "+cop(f.bruto)+" · Deducciones: "+cop(f.deducciones));
        texto(c,(f.beneficio?"Esperado: ":"Neto esperado: ")+cop(esperado));
        DetallePagoReviewLocal.Recibo r = DetallePagoReviewLocal.recibo(app,f.recibo);
        Long recibido = r == null ? f.recibidoManual : Long.valueOf(r.cent);
        if (recibido != null) {
            texto(c,(r==null?"Recibido anotado: ":"Ingreso confirmado: ")+cop(recibido));
            texto(c,"Diferencia (recibido menos esperado): "+cop(Math.subtractExact(recibido,esperado)));
        } else texto(c,f.recibo.isEmpty()?"Aún no hay un importe recibido.":"El ingreso vinculado ya no está confirmado o disponible.");
        if (r != null) texto(c,etiquetaRecibo(r));
        AlertDialog d = dialogo(f.titulo).setView(envolver(c)).setNegativeButton("Volver",(v,w)->laboral(mes)).show();
        accion(c,"Editar ficha",()->{d.dismiss(); editarLaboral(f,f.beneficio,mes);});
        accion(c,f.recibo.isEmpty()?"Vincular ingreso confirmado":"Cambiar vínculo",
            ()->{d.dismiss(); buscarRecibo(f,mes);});
        if (!f.recibo.isEmpty()) accion(c,"Quitar vínculo",()->{
            DetallePagoReviewLocal.Ficha nueva = DetallePagoReviewLocal.guardarFicha(app,f,f.beneficio,f.titulo,
                f.bruto,f.deducciones,null,"");
            d.dismiss(); verLaboral(nueva,mes);
        });
        accion(c,"Quitar ficha",()->dialogo("¿Quitar esta ficha?")
            .setMessage("No se borrará ni modificará el ingreso registrado.")
            .setNegativeButton("Cancelar",null).setPositiveButton("Quitar",(x,y)->seguro(()->{
                DetallePagoReviewLocal.quitarFicha(app,f.id); d.dismiss(); laboral(mes);
            })).show());
    }

    private void buscarRecibo(DetallePagoReviewLocal.Ficha f,YearMonth mes) {
        LinearLayout c = campos();
        EditText entradaMes = campo(c,"Mes del ingreso (AAAA-MM)",mes.toString(),InputType.TYPE_CLASS_DATETIME,7);
        EditText filtro = campo(c,"Filtrar por motivo (opcional)","",InputType.TYPE_CLASS_TEXT,80);
        AlertDialog d = dialogo("Buscar ingreso confirmado en COP").setView(envolver(c)).setNegativeButton("Cancelar",null)
            .setPositiveButton("Buscar",null).show();
        d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> seguro(() -> {
            YearMonth consulta;
            try { consulta = YearMonth.parse(entrada(entradaMes)); }
            catch (java.time.DateTimeException e) { entradaMes.setError("Usa AAAA-MM."); return; }
            ArrayList<DetallePagoReviewLocal.Recibo> rs = DetallePagoReviewLocal.recibos(app,consulta,entrada(filtro));
            if (rs.isEmpty()) { entradaMes.setError("No hay coincidencias confirmadas en ese mes."); return; }
            if (rs.size()>150) { filtro.setError("Reduce los resultados filtrando por motivo."); return; }
            d.dismiss();
            String[] titulos = new String[rs.size()];
            for(int i=0;i<rs.size();i++) titulos[i]=etiquetaRecibo(rs.get(i));
            dialogo("Relacionar un ingreso").setItems(titulos,(x,i)->seguro(()-> {
                DetallePagoReviewLocal.Recibo r = rs.get(i);
                dialogo("¿Vincular este ingreso?").setMessage(etiquetaRecibo(r)
                    +(f.recibidoManual==null?"":"\nReemplaza el monto anotado en esta ficha, no un movimiento."))
                    .setNegativeButton("Cancelar",null)
                    .setPositiveButton("Vincular",(y,w)->seguro(()->verLaboral(DetallePagoReviewLocal.guardarFicha(app,f,
                        f.beneficio,f.titulo,f.bruto,f.deducciones,null,r.id),mes))).show();
            })).setNegativeButton("Cancelar",null).show();
        }));
    }
}
