package co.registro.movimientos;

import android.app.Activity;
import android.app.AlertDialog;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;
import java.util.function.Consumer;

/** Previews and applies Review's launcher icon only after an explicit confirmation. */
final class SelectorIconoLanzador {
    private SelectorIconoLanzador() { }

    static View crearVista(Activity activity, EstiloCristal estilo, String elegido, Consumer<String> alElegir) {
        LinearLayout contenedor = new LinearLayout(activity);
        contenedor.setOrientation(LinearLayout.VERTICAL);
        contenedor.setPadding(dp(activity, 12), dp(activity, 8), dp(activity, 12), dp(activity, 8));
        RadioGroup grupo = new RadioGroup(activity);
        grupo.setOrientation(RadioGroup.VERTICAL);
        agregar(activity, estilo, grupo, IconoLanzador.CLASICO, "Clásico", R.mipmap.ic_launcher,
            elegido, alElegir);
        agregar(activity, estilo, grupo, IconoLanzador.CIRUELA, "Moneda Ciruela", R.mipmap.ic_launcher_ciruela,
            elegido, alElegir);
        contenedor.addView(grupo);
        TextView nota = new TextView(activity);
        nota.setText("Cambia el icono de Mi Dinero en la pantalla de inicio. Tus datos no cambian. Android podría tardar un momento en actualizarlo.");
        nota.setTextColor(estilo.gris);
        nota.setTextSize(13);
        contenedor.addView(nota);
        return contenedor;
    }

    static void mostrar(Activity activity, EstiloCristal estilo) {
        final String[] elegido = {IconoLanzador.seleccionado(activity)};
        View vista = crearVista(activity, estilo, elegido[0], valor -> elegido[0] = valor);
        AlertDialog dialogo = new AlertDialog.Builder(activity)
            .setTitle("Icono de Mi Dinero")
            .setView(vista)
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Aplicar", null)
            .create();
        dialogo.show();
        dialogo.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            if (IconoLanzador.aplicar(activity, elegido[0])) {
                Toast.makeText(activity, "Icono actualizado. Si no cambia de inmediato, espera o vuelve al inicio.", Toast.LENGTH_LONG).show();
                dialogo.dismiss();
            } else {
                Toast.makeText(activity, "No se pudo cambiar el icono. Se conservó Clásico.", Toast.LENGTH_LONG).show();
            }
        });
    }

    private static void agregar(Activity activity, EstiloCristal estilo, RadioGroup grupo, String valor,
            String titulo, int recurso, String elegido, Consumer<String> alElegir) {
        LinearLayout fila = new LinearLayout(activity);
        fila.setGravity(Gravity.CENTER_VERTICAL);
        fila.setPadding(dp(activity, 8), dp(activity, 4), dp(activity, 8), dp(activity, 4));
        ImageView imagen = new ImageView(activity);
        imagen.setImageResource(recurso);
        imagen.setContentDescription("Vista previa del icono " + titulo);
        imagen.setScaleType(ImageView.ScaleType.FIT_CENTER);
        int lado = dp(activity, 64);
        fila.addView(imagen, new LinearLayout.LayoutParams(lado, lado));
        RadioButton opcion = new RadioButton(activity);
        opcion.setText(titulo);
        opcion.setTextColor(estilo.tinta);
        opcion.setTextSize(16);
        opcion.setChecked(valor.equals(elegido));
        fila.addView(opcion, new LinearLayout.LayoutParams(0, -2, 1));
        grupo.addView(fila);
        View.OnClickListener elegir = v -> {
            alElegir.accept(valor);
            for (int i = 0; i < grupo.getChildCount(); i++) {
                LinearLayout otra = (LinearLayout) grupo.getChildAt(i);
                ((RadioButton) otra.getChildAt(1)).setChecked(otra == fila);
            }
        };
        fila.setOnClickListener(elegir);
        opcion.setOnClickListener(elegir);
    }

    private static int dp(Activity activity, int valor) {
        return Math.round(valor * activity.getResources().getDisplayMetrics().density);
    }
}
