package co.registro.movimientos;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.text.InputType;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.ArrayAdapter;
import android.widget.TextView;
import org.json.JSONObject;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Locale;

final class SeguimientoPantallas {
    private final Activity actividad;
    private final boolean discreto;
    private final boolean proteger;

    SeguimientoPantallas(Activity actividad, boolean discreto, boolean proteger) {
        this.actividad=actividad; this.discreto=discreto; this.proteger=proteger;
    }

    void extracto(CuentasLocales.Saldo cuenta) {
        SeguimientoLocal.Corte guardado=SeguimientoLocal.corte(actividad,cuenta.id);
        LocalDate hoy=LocalDate.now(Registro.BOGOTA);
        LinearLayout caja=formulario();
        text(caja,"Compara el saldo que dice el extracto con los movimientos confirmados que tienes anotados. No se consulta el banco.");
        if (guardado!=null) {
            CuentasLocales.Saldo enCorte=CuentasLocales.buscarSaldo(CuentasLocales.saldos(actividad,guardado.fecha),cuenta.id);
            CuentasLocales.Saldo actual=CuentasLocales.buscarSaldo(CuentasLocales.saldos(actividad,hoy),cuenta.id);
            if (enCorte!=null && actual!=null) {
                long despues=Math.subtractExact(actual.total,enCorte.total);
                long esperado=Math.addExact(guardado.saldo,despues);
                text(caja,"Saldo del extracto el "+guardado.fecha+": "+dinero(guardado.saldo,cuenta.moneda));
                text(caja,"Cambios confirmados después del corte: "+dinero(despues,cuenta.moneda));
                text(caja,"Esperado hoy desde el extracto: "+dinero(esperado,cuenta.moneda));
                text(caja,"Saldo registrado hoy: "+dinero(actual.total,cuenta.moneda));
                text(caja,"Diferencia pendiente de revisar: "+dinero(Math.subtractExact(actual.total,esperado),cuenta.moneda));
            } else text(caja,"No se pudo comparar el corte con esta cuenta.");
            if(!guardado.nota.isEmpty()) text(caja,"Nota: "+guardado.nota);
        } else text(caja,"Todavía no has anotado un corte.");
        ver(caja,"Extracto · "+cuenta.nombre,guardado==null?"Anotar corte":"Anotar o corregir corte",() -> editarCorte(cuenta,guardado,hoy));
    }

    private void editarCorte(CuentasLocales.Saldo c, SeguimientoLocal.Corte guardado,LocalDate hoy) {
        LinearLayout caja=formulario();
        LocalDate[] fecha=selectorFecha(caja,"Fecha del corte",guardado==null?hoy:guardado.fecha);
        text(caja,"Usa un saldo negativo si representa una deuda y positivo si es saldo a favor.");
        EditText valor=campo(caja,"Saldo del extracto en "+c.moneda,guardado==null||discreto?"":decimal(guardado.saldo),true);
        EditText nota=campo(caja,"Referencia o nota opcional",guardado==null?"":guardado.nota,false);
        guardar(caja,"Datos del extracto",() -> {
            Long saldo=numero(valor,true,true);
            if(saldo==null) throw new IllegalArgumentException("Escribe el saldo firmado del extracto.");
            if(nota.length()>160) throw new IllegalArgumentException("La nota debe tener máximo 160 caracteres.");
            SeguimientoLocal.guardarCorte(actividad,c.id,fecha[0],saldo,nota.getText().toString());
        },() -> extracto(c));
    }

    void prestamo(JSONObject salida) {
        String id=salida.optString("id"), moneda=salida.optString("moneda","COP");
        SeguimientoLocal.Prestamo p=SeguimientoLocal.prestamo(actividad,id);
        LinearLayout caja=formulario();
        if(p==null) {
            text(caja,"Vincula este gasto confirmado como principal del préstamo. Después añade abonos de ingresos ya registrados.");
            EditText alias=campo(caja,"Alias o nombre para identificar el préstamo","",false);
            guardar(caja,"Nuevo préstamo a otra persona",() -> SeguimientoLocal.crearPrestamo(actividad,id,alias.getText().toString()),
                () -> prestamo(salida));
            return;
        }
        text(caja,"Entregado: "+dinero(p.principal,moneda));
        text(caja,"Recuperado confirmado: "+dinero(p.recuperado,moneda));
        text(caja,"Pendiente: "+dinero(p.restante(),moneda));
        for(String ingreso:SeguimientoLocal.abonos(actividad,id)) {
            JSONObject abono=Registro.detalle(actividad,ingreso);
            String descripcion=abono==null?"Abono no visible (no cuenta en el saldo pendiente si se eliminó)"
                : "Abono del "+abono.optString("fechaCivil");
            text(caja,descripcion+" · "+dinero(SeguimientoLocal.montoAbono(actividad,ingreso),moneda));
        }
        ver(caja,p.nombre,p.restante()>0?"Vincular un abono":null,() -> elegirAbono(salida,p.restante()));
    }

    private void elegirAbono(JSONObject salida,long pendiente) {
        final String id=salida.optString("id"), moneda=salida.optString("moneda","COP");
        ArrayList<JSONObject> candidatos=new ArrayList<>();
        ArrayList<String> etiquetas=new ArrayList<>();
        for(String candidato:SeguimientoLocal.ingresosAbonables(actividad,id)) {
            JSONObject m=Registro.detalle(actividad,candidato);
            if(m==null)continue;
            candidatos.add(m); etiquetas.add(m.optString("fechaCivil")+" · "+m.optString("motivo","Ingreso")+" · "+dinero(cent(m),moneda));
        }
        if(candidatos.isEmpty()) {avisar("No hay un ingreso confirmado disponible para vincular."); return;}
        seguro(new AlertDialog.Builder(actividad).setTitle("Elige el ingreso de este abono")
            .setItems(etiquetas.toArray(new String[0]),(dialogo,i) -> {
                JSONObject ingreso=candidatos.get(i);
                LinearLayout caja=formulario();
                text(caja,etiquetas.get(i));
                text(caja,"Solo se anota el vínculo. El saldo de la cuenta no cambia.");
                long sugerido=Math.min(pendiente,cent(ingreso));
                EditText monto=campo(caja,"Parte de este ingreso aplicada al préstamo",discreto?"":decimal(sugerido),true);
                guardar(caja,"Monto del abono",() -> {
                    Long valor=numero(monto,false,false);
                    if(valor==null||valor>pendiente||valor>cent(ingreso))
                        throw new IllegalArgumentException("No puede superar el ingreso o lo que queda del préstamo.");
                    SeguimientoLocal.vincularAbono(actividad,id,ingreso.optString("id"),valor);
                },() -> prestamo(salida));
            }).setNegativeButton("Cancelar",null).show());
    }

    void disputa(JSONObject cargo) {
        String id=cargo.optString("id");
        SeguimientoLocal.Disputa anterior=SeguimientoLocal.disputa(actividad,id);
        LinearLayout caja=formulario();
        text(caja,"Seguimiento privado del cargo del "+cargo.optString("fechaCivil")+". La app no contacta al banco ni cambia el movimiento.");
        EditText referencia=campo(caja,"Referencia opcional",anterior==null?"":anterior.referencia,false);
        LocalDate[] fecha=selectorFecha(caja,"Fecha de apertura",anterior==null?LocalDate.now(Registro.BOGOTA):anterior.fecha);
        String[] ids={"abierta","en_revision","resuelta","cerrada"};
        String[] nombres={"Abierta","En revisión","Resuelta","Cerrada"};
        Spinner estado=new Spinner(actividad);
        ArrayAdapter<String> adapter=new ArrayAdapter<>(actividad,android.R.layout.simple_spinner_item,nombres);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        estado.setAdapter(adapter);
        if(anterior!=null) {
            for(int i=0;i<ids.length;i++) if(ids[i].equals(anterior.estado)) estado.setSelection(i);
        }
        caja.addView(estado);
        guardar(caja,"Disputa del cargo",() -> {
            if(referencia.length()>100) throw new IllegalArgumentException("Referencia: máximo 100 caracteres.");
            SeguimientoLocal.guardarDisputa(actividad,id,referencia.getText().toString(),fecha[0],ids[estado.getSelectedItemPosition()]);
        },null);
    }

    void conciliarVenta(JSONObject ingreso) {
        String id=ingreso.optString("id"), moneda=ingreso.optString("moneda","COP");
        SeguimientoLocal.Venta venta=SeguimientoLocal.venta(actividad,id);
        long recibido=cent(ingreso);
        LinearLayout caja=formulario();
        text(caja,"Neto recibido en este ingreso confirmado: "+dinero(recibido,moneda));
        if(venta!=null) {
            text(caja,"Venta bruta: "+dinero(venta.bruto,moneda));
            text(caja,"Comisiones: "+dinero(venta.comisiones,moneda));
            text(caja,"Neto esperado: "+dinero(venta.netoEsperado(),moneda));
            text(caja,venta.diferencia(recibido)==0?"Sin diferencia": "Diferencia (recibido menos esperado): "+dinero(venta.diferencia(recibido),moneda));
        }
        text(caja,"Es una revisión de este depósito. No se vuelve a registrar la venta ni la comisión.");
        ver(caja,"Conciliar venta","Anotar bruto y comisión",() -> {
            LinearLayout formulario=formulario();
            EditText bruto=campo(formulario,"Monto bruto",venta==null||discreto?"":decimal(venta.bruto),true);
            EditText comision=campo(formulario,"Comisión (0 si no se cobró)",venta==null||discreto?"":decimal(venta.comisiones),true);
            guardar(formulario,"Datos de la venta",() -> {
                Long b=numero(bruto,false,false), c=numero(comision,false,true);
                if(b==null||c==null||c>b) throw new IllegalArgumentException("Revisa el bruto y la comisión.");
                SeguimientoLocal.guardarVenta(actividad,id,b,c);
            },() -> conciliarVenta(ingreso));
        });
    }

    private LinearLayout formulario() {
        LinearLayout l=new LinearLayout(actividad);l.setOrientation(LinearLayout.VERTICAL);
        int p=(int)(16*actividad.getResources().getDisplayMetrics().density);
        l.setPadding(p,p,p,p);return l;
    }
    private void text(LinearLayout l,String s) {
        TextView t=new TextView(actividad); t.setTextSize(16);t.setText(s);
        t.setPadding(0,0,0,(int)(8*actividad.getResources().getDisplayMetrics().density));l.addView(t);
    }
    private EditText campo(LinearLayout l,String pista,String valor,boolean numero) {
        EditText e=new EditText(actividad);e.setHint(pista);e.setContentDescription(pista);e.setSingleLine(true);
        if(numero)e.setInputType(InputType.TYPE_CLASS_TEXT);e.setText(valor);l.addView(e);return e;
    }
    private LocalDate[] selectorFecha(LinearLayout l,String label,LocalDate valor) {
        LocalDate[] fecha={valor};
        Button b=new Button(actividad);b.setAllCaps(false);b.setText(label+" · "+valor);l.addView(b);
        b.setOnClickListener(v -> {
            LocalDate x=fecha[0];
            DatePickerDialog d=new DatePickerDialog(actividad,(p,y,m,day) -> {
                fecha[0]=LocalDate.of(y,m+1,day);b.setText(label+" · "+fecha[0]);
            },x.getYear(),x.getMonthValue()-1,x.getDayOfMonth());
            d.setTitle(label);d.show();seguro(d);
        });
        return fecha;
    }
    private AlertDialog.Builder dialogo(LinearLayout l,String titulo) {
        ScrollView scroll=new ScrollView(actividad);scroll.addView(l);
        return new AlertDialog.Builder(actividad).setTitle(titulo).setView(scroll);
    }
    private void ver(LinearLayout l,String titulo,String accion,Runnable siguiente) {
        AlertDialog.Builder b=dialogo(l,titulo).setNegativeButton("Cerrar",null);
        if(accion!=null)b.setPositiveButton(accion,(d,w)->siguiente.run());
        seguro(b.show());
    }
    private void guardar(LinearLayout l,String titulo,Runnable trabajo,Runnable despues) {
        AlertDialog d=dialogo(l,titulo).setNegativeButton("Cancelar",null).setPositiveButton("Guardar",null).show();
        seguro(d);d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            try {trabajo.run();d.dismiss();if(despues!=null)despues.run();else avisar("Anotación guardada. No se cambió el saldo.");}
            catch(IllegalArgumentException e){avisar(e.getMessage());}
            catch(RuntimeException e){avisar("No se pudo guardar. Revisa el movimiento, los importes y los datos elegidos.");}
        });
    }
    private void seguro(android.app.Dialog d) {
        Window w=d.getWindow(); if (w!=null && proteger) w.addFlags(WindowManager.LayoutParams.FLAG_SECURE);
    }
    private void avisar(String msg) {seguro(new AlertDialog.Builder(actividad).setMessage(msg).setPositiveButton("Entendido",null).show());}
    private String dinero(long monto,String moneda) {
        if(discreto)return "••••";
        NumberFormat f=NumberFormat.getNumberInstance(Locale.forLanguageTag("es-CO"));
        f.setMaximumFractionDigits(2);return moneda+" "+f.format(BigDecimal.valueOf(monto,2));
    }
    private static String decimal(long monto) {return BigDecimal.valueOf(monto,2).stripTrailingZeros().toPlainString();}
    private static long cent(JSONObject m) {return new BigDecimal(m.optString("monto")).movePointRight(2).longValueExact();}
    private static Long numero(EditText e,boolean conSigno,boolean cero) {
        String s=e.getText().toString().trim().replace('−','-');
        if(cero && s.matches("[-+]?0(?:[.,]0{1,2})?"))return 0L;
        boolean negativo=s.startsWith("-");
        if(negativo && !conSigno)return null;
        Long monto=MontoRapido.centavos(negativo?s.substring(1):s);
        return monto==null?null:negativo?-monto:monto;
    }
}
