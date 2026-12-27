package co.registro.movimientos;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.os.Build;
import android.text.InputFilter;
import android.widget.EditText;
import android.widget.LinearLayout;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Map;
import java.util.function.Supplier;

final class HerramientasSoporte {
    private final Context contexto;
    private final Supplier<AlertDialog.Builder> dialogo;
    private final boolean oculto;
    private final PreferenciasCorreccion preferencias;
    HerramientasSoporte(Context c,Supplier<AlertDialog.Builder> d,boolean o) {
        contexto=c; dialogo=d; oculto=o; preferencias=new PreferenciasCorreccion(c);
    }
    void abrir() {
        String[] opciones={"Diagnóstico técnico local","Ejemplo ficticio para soporte","Probar frase sin guardar","Correcciones de dictado"};
        dialogo.get().setTitle("Soporte y pruebas locales").setItems(opciones,(d,w)-> {
            switch(w) {
                case 0: diagnostico(); break;
                case 1: muestra(); break;
                case 2: pruebaFrase(); break;
                default: reglas();
            }
        }).setNegativeButton("Cerrar",null).show();
    }
    private void diagnostico() {
        String version="no disponible";
        long compilacion=0;
        try {
            PackageInfo i=contexto.getPackageManager().getPackageInfo(contexto.getPackageName(),0);
            version=i.versionName; compilacion=i.getLongVersionCode();
        } catch (android.content.pm.PackageManager.NameNotFoundException ignored) {}
        long bytesLibres=contexto.getFilesDir().getUsableSpace();
        int esquema=Registro.db(contexto).getVersion();
        compartir("Diagnóstico técnico local",SoporteSeguroDatos.diagnostico(version,compilacion,
            Build.VERSION.SDK_INT,bytesLibres,esquema,esquema>=20,ModeloVozLocal.disponible(contexto),
            preferencias.activa(),RelojRecurrencias.pausado(contexto)));
    }
    private void muestra() {
        String[] casos={"Traslado de un respaldo","Fechas y recurrencias","Dictado y vista previa"};
        dialogo.get().setTitle("Ejemplo ficticio para soporte").setItems(casos,(d,w)->
            compartir("Ejemplo ficticio (no importable)",SoporteSeguroDatos.muestra(w))).setNegativeButton("Cancelar",null).show();
    }
    private void compartir(String titulo,String contenido) {
        dialogo.get().setTitle(titulo)
            .setMessage("Revisa el contenido exacto que puedes compartir. No contiene datos de tus movimientos.\n\n"+contenido)
            .setNegativeButton("Cerrar sin enviar",null).setPositiveButton("Compartir…",(d,w)-> {
                Intent i=new Intent(Intent.ACTION_SEND);
                i.setType("text/plain"); i.putExtra(Intent.EXTRA_TEXT,contenido);
                try { contexto.startActivity(Intent.createChooser(i,"Elige cómo compartir")); }
                catch (android.content.ActivityNotFoundException e) { mensaje("No disponible","No hay una aplicación para compartir texto."); }
            }).show();
    }
    private void mensaje(String titulo,String detalle) {
        dialogo.get().setTitle(titulo).setMessage(detalle).setPositiveButton("Cerrar",null).show();
    }
    private LinearLayout caja() {
        LinearLayout caja=new LinearLayout(contexto); caja.setOrientation(LinearLayout.VERTICAL);
        int borde=(int)(contexto.getResources().getDisplayMetrics().density*20);
        caja.setPadding(borde,0,borde,0); return caja;
    }
    private EditText campo(LinearLayout caja,String sugerencia,int limite) {
        EditText e=new EditText(contexto); e.setHint(sugerencia); e.setContentDescription(sugerencia);
        e.setFilters(new InputFilter[]{new InputFilter.LengthFilter(limite)}); caja.addView(e); return e;
    }
    private void pruebaFrase() {
        LinearLayout caja=caja();
        EditText e=campo(caja,"Ejemplo: Gasté quince mil pesos en almuerzo",500);
        dialogo.get().setTitle("Probar frase sin guardar").setMessage("Usa datos de ejemplo. No se guarda el texto ni se consultan cuentas.")
            .setView(caja).setNegativeButton("Cancelar",null).setPositiveButton("Interpretar",(d,w)-> {
                String frase=e.getText().toString().trim();
                LocalDate hoy=LocalDate.now(Registro.BOGOTA);
                AsistenteMonai.Consulta consulta=AsistenteMonai.consulta(frase);
                if (consulta!=null) { mensaje("Prueba local","Detectó una pregunta ("+consulta+"). Aquí no se accede a tus saldos."); return; }
                java.util.List<AsistenteMonai.Parte> lote=AsistenteMonai.interpretarLote(frase,hoy);
                if(lote.size()>1) { mensaje("Prueba local","Detectó "+lote.size()+" partes. "+lote.stream().filter(x->x.lectura!=null).count()
                    +" tienen un monto interpretable. No se guardó nada."); return; }
                AsistenteMonai.Interpretacion i=AsistenteMonai.interpretar(frase,hoy);
                if(i==null) { mensaje("Prueba local",AsistenteMonai.requiereAclaracionMonto(frase)
                    ?"El importe mezcla escalas; prueba con pesos explícitos.":"No se reconoció un registro válido. Prueba con acción, importe y concepto."); return; }
                mensaje("Prueba local · sin guardar","Tipo: "+i.tipo+"\nFecha: "+i.fecha
                    +"\nImporte: "+(oculto?"Oculto":java.math.BigDecimal.valueOf(i.montoCent,2).toPlainString()+" COP")
                    +"\nConcepto: "+(oculto?"Oculto":i.motivo)
                    +"\n\nNo se validó ni se asignó una cuenta bancaria.");
            }).show();
    }
    private void reglas() {
        String[] acciones={preferencias.activa()?"Desactivar sugerencias":"Activar sugerencias",
            "Añadir una corrección","Ver o quitar una corrección","Deshacer último cambio"};
        dialogo.get().setTitle("Correcciones de dictado")
            .setItems(acciones,(d,w)-> {
                switch(w) {
                    case 0:
                        if(preferencias.activa()) { preferencias.activar(false); reglas(); }
                        else dialogo.get().setTitle("¿Activar correcciones?")
                            .setMessage("Estas reglas se guardan solo en este teléfono. Al dictar, antes de cambiar una frase tendrás que aceptar la vista previa.")
                            .setNegativeButton("Cancelar",null).setPositiveButton("Activar",(x,y)->{preferencias.activar(true);reglas();}).show();
                        break;
                    case 1: nuevaRegla(); break;
                    case 2: listarReglas(); break;
                    default:
                        if(!preferencias.tieneDeshacer()) { mensaje("Sin cambios","No hay un cambio de reglas que deshacer."); break; }
                        dialogo.get().setTitle("¿Deshacer último cambio?").setMessage("Restaura la lista anterior de correcciones.")
                            .setNegativeButton("Cancelar",null).setPositiveButton("Deshacer",(x,y)->{preferencias.deshacer();reglas();}).show();
                }
            }).setNegativeButton("Cerrar",null).show();
    }
    private void nuevaRegla() {
        LinearLayout caja=caja();
        EditText original=campo(caja,"Lo que escucha (ejemplo: Té Fictiño)",45),
            correcta=campo(caja,"Nombre correcto (ejemplo: Té Ficticio)",45);
        AlertDialog d=dialogo.get().setTitle("Nueva corrección literal")
            .setMessage("Solo para nombres al final de una frase después de «en» o «para». No cambian importes, fechas ni cuentas.")
            .setView(caja).setNegativeButton("Cancelar",null).setPositiveButton("Previsualizar",null).create();
        d.show();
        d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v-> {
            String de,a;
            try { de=CorreccionLiteral.nombre(original.getText().toString()); a=CorreccionLiteral.nombre(correcta.getText().toString()); }
            catch(IllegalArgumentException ex) { correcta.setError(ex.getMessage()); return; }
            Map<String,String> actual=preferencias.reglas();
            if(actual.size()>=20||CorreccionLiteral.conflicto(de,actual)
                    ||Movimiento.normalizar(de).equals(Movimiento.normalizar(a))) {
                correcta.setError("Ya existe una regla similar, se alcanzó el máximo de 20 o el nombre no cambia."); return;
            }
            d.dismiss();
            dialogo.get().setTitle("Revisa la corrección")
                .setMessage("Escuchado: "+de+"\nSugerido: "+a+"\n\nNunca se aplica sin que la aceptes.")
                .setNegativeButton("Cancelar",null).setPositiveButton("Guardar regla",(x,y)->{
                    Map<String,String> reciente=preferencias.reglas();
                    if(reciente.size()>=20||CorreccionLiteral.conflicto(de,reciente)) {
                        mensaje("Regla no guardada","La lista cambió y esa regla entró en conflicto."); return;
                    }
                    reciente.put(de,a); preferencias.guardar(reciente);
                }).show();
        });
    }
    private void listarReglas() {
        Map<String,String> datos=preferencias.reglas();
        if(datos.isEmpty()) { mensaje("Sin correcciones","Todavía no hay reglas guardadas."); return; }
        ArrayList<String> claves=new ArrayList<>(datos.keySet());
        String[] lineas=claves.stream().map(k->k+" → "+datos.get(k)).toArray(String[]::new);
        dialogo.get().setTitle("Reglas guardadas · "+(preferencias.activa()?"activadas":"desactivadas"))
            .setItems(lineas,(d,w)->dialogo.get().setTitle("¿Quitar esta corrección?")
                .setMessage(lineas[w]).setNegativeButton("Cancelar",null).setPositiveButton("Quitar",(x,y)-> {
                    Map<String,String> reciente=preferencias.reglas(); reciente.remove(claves.get(w)); preferencias.guardar(reciente);
                }).show()).setNegativeButton("Cerrar",null).show();
    }
    void sugerirDictado(EditText entrada,String frase,String anterior) {
        if(oculto || !preferencias.activa()) return;
        String sugerida=CorreccionLiteral.proponer(frase,preferencias.reglas(),LocalDate.now(Registro.BOGOTA));
        if(sugerida==null) return;
        String valorInicial=entrada.getText().toString(), valorNuevo=anterior.isEmpty()?sugerida:anterior+" "+sugerida;
        // Si el usuario cambió el texto entretanto, respeta la edición en lugar de sobrescribirla.
        dialogo.get().setTitle("Posible corrección del dictado").setMessage("Original: "+frase+"\nSugerencia: "+sugerida)
            .setNegativeButton("Dejar original",null).setPositiveButton("Usar sugerencia",(d,w)-> {
                if(entrada.isAttachedToWindow()&&entrada.isShown()&&entrada.getText().toString().equals(valorInicial)) {
                    entrada.setText(valorNuevo); entrada.setSelection(entrada.length());
                }
            }).show();
    }
}
