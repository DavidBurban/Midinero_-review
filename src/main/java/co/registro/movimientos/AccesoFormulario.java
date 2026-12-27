package co.registro.movimientos;

import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.SpinnerAdapter;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;

final class AccesoFormulario {
    private AccesoFormulario() {}
    static boolean columna(float escalaTexto,int anchoDp) {return escalaTexto>=1.25f||anchoDp<=350;}
    static void id(View v) {if(v.getId()==View.NO_ID)v.setId(View.generateViewId());}
    static void etiqueta(TextView etiqueta,View campo){id(etiqueta);id(campo);etiqueta.setLabelFor(campo.getId());}
    static void seleccionarLegible(Spinner campo,int color) {
        SpinnerAdapter anterior=campo.getAdapter();
        if(anterior==null)return;
        int elegida=campo.getSelectedItemPosition();
        ArrayList<Object> contenido=new ArrayList<>();
        for(int i=0;i<anterior.getCount();i++)contenido.add(anterior.getItem(i));
        ArrayAdapter<Object> texto=new ArrayAdapter<Object>(campo.getContext(),android.R.layout.simple_spinner_item,contenido){
            @Override public View getView(int i,View reutilizar,ViewGroup padre) {return renglon(i,reutilizar,padre);}
            @Override public View getDropDownView(int i,View reutilizar,ViewGroup padre) {return renglon(i,reutilizar,padre);}
            private View renglon(int i,View reutilizar,ViewGroup padre){
                TextView t=reutilizar instanceof TextView?(TextView)reutilizar:new TextView(padre.getContext());
                t.setSingleLine(false);t.setMaxLines(Integer.MAX_VALUE);t.setEllipsize(null);
                t.setText(String.valueOf(getItem(i)));t.setTextSize(16);t.setTextColor(color);
                float d=t.getResources().getDisplayMetrics().density;
                t.setMinimumHeight(Math.round(48*d));t.setPadding(Math.round(8*d),Math.round(8*d),Math.round(8*d),Math.round(8*d));
                return t;
            }
        };
        campo.setAdapter(texto);
        if(elegida>=0&&elegida<contenido.size())campo.setSelection(elegida);
        campo.setMinimumHeight(Math.round(48*campo.getResources().getDisplayMetrics().density));
        ViewGroup.LayoutParams p=campo.getLayoutParams();p.height=ViewGroup.LayoutParams.WRAP_CONTENT;campo.setLayoutParams(p);
    }

    static void orden(List<View> foco,List<View> lectura) {
        for(int i=0;i<foco.size();i++){
            View v=foco.get(i);id(v);
            int antes=i==0?View.NO_ID:foco.get(i-1).getId();
            if(i+1<foco.size())id(foco.get(i+1));
            int despues=i+1==foco.size()?View.NO_ID:foco.get(i+1).getId();
            v.setNextFocusForwardId(despues);v.setNextFocusDownId(despues);v.setNextFocusUpId(antes);
        }
        for(int i=0;i<lectura.size();i++){
            View v=lectura.get(i);id(v);
            v.setAccessibilityTraversalAfter(i==0?View.NO_ID:lectura.get(i-1).getId());
        }
    }
    static void siguiente(EditText texto,java.util.function.Supplier<View> siguiente){
        texto.setImeOptions(EditorInfo.IME_ACTION_NEXT);
        texto.setOnEditorActionListener((v,accion,event)->{
            boolean fisico=event!=null && event.getKeyCode()==KeyEvent.KEYCODE_ENTER && event.hasNoModifiers();
            if(accion!=EditorInfo.IME_ACTION_NEXT && !fisico)return false;
            if(fisico && event.getAction()!=KeyEvent.ACTION_DOWN)return true;
            View destino=siguiente.get();
            if(destino!=null){
                destino.requestFocus();
                InputMethodManager teclado=texto.getContext().getSystemService(InputMethodManager.class);
                if(teclado!=null && !(destino instanceof EditText))teclado.hideSoftInputFromWindow(texto.getWindowToken(),0);
            }
            return true;
        });
    }
    static void quitarAtajosDuplicados(LinearLayout padre,Spinner selector){
        int despues=padre.indexOfChild(selector)+1;
        if(despues<padre.getChildCount()) {
            View carril=padre.getChildAt(despues);
            if(carril instanceof android.widget.HorizontalScrollView){
                carril.setFocusable(false);
                carril.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
                ViewGroup dentro=(ViewGroup)((android.widget.HorizontalScrollView)carril).getChildAt(0);
                for(int i=0;i<dentro.getChildCount();i++)dentro.getChildAt(i).setFocusable(false);
            }
        }
    }
}
