package co.registro.movimientos;

import android.app.Activity;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Miniatura con información ficticia para comparar apariencias sin acceder a datos del usuario. */
final class PrevisualizacionTema {
    private PrevisualizacionTema() { }

    static View crear(Activity actividad, EstiloCristal estilo) {
        float densidad = actividad.getResources().getDisplayMetrics().density;
        LinearLayout tarjeta = new LinearLayout(actividad);
        tarjeta.setOrientation(LinearLayout.VERTICAL);
        int p = dp(densidad, 12);
        tarjeta.setPadding(p, p, p, p);
        tarjeta.setBackground(estilo.tarjetaLectura());

        LinearLayout encabezado = new LinearLayout(actividad);
        encabezado.setGravity(Gravity.CENTER_VERTICAL);
        TextView nombre = texto(actividad, "Mi Dinero", estilo.tinta, 13, true);
        encabezado.addView(nombre, new LinearLayout.LayoutParams(0, -2, 1));
        encabezado.addView(texto(actividad, "DICIEMBRE", estilo.gris, 9, true));
        tarjeta.addView(encabezado);

        TextView balance = texto(actividad, "$1.284.500", estilo.tinta, 22, true);
        balance.setPadding(0, dp(densidad, 4), 0, dp(densidad, 7));
        tarjeta.addView(balance);

        LinearLayout cifras = new LinearLayout(actividad);
        cifras.addView(texto(actividad, "↑ Ingresos  $2.100.000", estilo.verde, 10, true),
            new LinearLayout.LayoutParams(0, -2, 1));
        cifras.addView(texto(actividad, "↓ Gastos  $815.500", estilo.rojo, 10, true),
            new LinearLayout.LayoutParams(0, -2, 1));
        tarjeta.addView(cifras);

        View divisor = new View(actividad);
        divisor.setBackgroundColor(estilo.separador());
        LinearLayout.LayoutParams divisorParams = new LinearLayout.LayoutParams(-1, dp(densidad, 1));
        divisorParams.topMargin = dp(densidad, 8);
        divisorParams.bottomMargin = dp(densidad, 6);
        tarjeta.addView(divisor, divisorParams);

        LinearLayout movimiento = new LinearLayout(actividad);
        movimiento.setGravity(Gravity.CENTER_VERTICAL);
        movimiento.addView(texto(actividad, "Almuerzo · Nequi", estilo.tinta, 11, true),
            new LinearLayout.LayoutParams(0, -2, 1));
        movimiento.addView(texto(actividad, "− $18.500", estilo.rojo, 11, true));
        tarjeta.addView(movimiento);

        TextView boton = texto(actividad, "+  Registrar movimiento", estilo.sobrePrimario, 11, true);
        boton.setGravity(Gravity.CENTER);
        boton.setPadding(dp(densidad, 10), dp(densidad, 8), dp(densidad, 10), dp(densidad, 8));
        boton.setBackground(estilo.boton(18, true));
        LinearLayout.LayoutParams botonParams = new LinearLayout.LayoutParams(-1, -2);
        botonParams.topMargin = dp(densidad, 9);
        tarjeta.addView(boton, botonParams);

        TextView registro = texto(actividad, "REGISTRO · NUEVO MOVIMIENTO", estilo.gris, 9, true);
        registro.setPadding(0, dp(densidad, 10), 0, dp(densidad, 4));
        tarjeta.addView(registro);
        LinearLayout ejemplo = new LinearLayout(actividad);
        ejemplo.setGravity(Gravity.CENTER_VERTICAL);
        TextView monto = texto(actividad, "$15.000", estilo.tinta, 16, true);
        ejemplo.addView(monto, new LinearLayout.LayoutParams(0, -2, 1));
        TextView categoria = texto(actividad, "Alimentación  ·  Nequi", estilo.verde, 10, true);
        ejemplo.addView(categoria);
        tarjeta.addView(ejemplo);
        tarjeta.setContentDescription("Vista previa ficticia del tema: balance, ingresos, gastos y registro");
        return tarjeta;
    }

    private static TextView texto(Activity actividad, String texto, int color, int sp, boolean negrita) {
        TextView vista = new TextView(actividad);
        vista.setText(texto);
        vista.setTextColor(color);
        vista.setTextSize(sp);
        if (negrita) vista.setTypeface(vista.getTypeface(), android.graphics.Typeface.BOLD);
        vista.setMaxLines(1);
        vista.setEllipsize(android.text.TextUtils.TruncateAt.END);
        return vista;
    }

    private static int dp(float densidad, int valor) {
        return Math.round(valor * densidad);
    }
}
