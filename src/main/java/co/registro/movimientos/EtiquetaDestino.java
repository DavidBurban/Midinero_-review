package co.registro.movimientos;

import android.content.Context;
import android.graphics.Typeface;
import android.view.Gravity;
import android.widget.TextView;

/** Elige texto real que cabe; nunca reduce el tamaño de letra ni pinta un truncado parcial. */
final class EtiquetaDestino extends TextView {
    private final String completa;
    EtiquetaDestino(Context app,String etiqueta,int color,boolean seleccionada) {
        super(app);
        completa=etiqueta;
        setText(etiqueta);setTextColor(color);setTextSize(12);
        setTypeface(Typeface.DEFAULT,seleccionada?Typeface.BOLD:Typeface.NORMAL);
        setGravity(Gravity.CENTER);setMaxLines(1);setEllipsize(null);
        setPadding(0,Math.round(3*getResources().getDisplayMetrics().density),0,0);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    @Override protected void onMeasure(int ancho,int alto) {
        int limite=MeasureSpec.getMode(ancho)==MeasureSpec.UNSPECIFIED?Integer.MAX_VALUE:MeasureSpec.getSize(ancho);
        float libre=Math.max(0,limite-getCompoundPaddingLeft()-getCompoundPaddingRight()-1);
        String visible=RotuloVidrio.ajustar(completa,libre,t->getPaint().measureText(t));
        if(!visible.contentEquals(getText()))setText(visible);
        super.onMeasure(ancho,alto);
        if(visible.isEmpty())setMeasuredDimension(getMeasuredWidth(),0);
    }
}
